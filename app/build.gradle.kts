import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.baselineprofile)
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

// Version numbers and release signing are shared with the watch app; see the root build.gradle.kts.
val appVersionCode = rootProject.extra["appVersionCode"] as Int
val appVersionName = rootProject.extra["appVersionName"] as String

@Suppress("UNCHECKED_CAST")
val releaseSigning = rootProject.extra["releaseSigning"] as Map<String, String>?

/**
 * The app used to be installed as com.example.basketballrotation. Android can't update that install
 * to the new ID, and apps can't read each other's data, so moving to the new app goes through a
 * transition build: `./gradlew installDebug -PlegacyAppId` installs this code *over* the old app
 * (migrating its data like any update), labelled "Old Coaches Assistant", with a note in
 * Settings → Backup. Back up there, then restore in the new app. See README, "Moving from the old app".
 */
val legacyTransitionBuild: Boolean = providers.gradleProperty("legacyAppId").isPresent

android {
    namespace = "com.lonrad.coachesassistant"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = if (legacyTransitionBuild) "com.example.basketballrotation" else "com.lonrad.coachesassistant"
        buildConfigField("boolean", "LEGACY_TRANSITION_BUILD", legacyTransitionBuild.toString())
        manifestPlaceholders["appLabel"] = if (legacyTransitionBuild) "@string/app_name_legacy" else "@string/app_name"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        releaseSigning?.let { values ->
            create("release") {
                storeFile = rootProject.file(values.getValue("RELEASE_STORE_FILE"))
                storePassword = values.getValue("RELEASE_STORE_PASSWORD")
                keyAlias = values.getValue("RELEASE_KEY_ALIAS")
                keyPassword = values.getValue("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        // A development convenience only: anything in BuildConfig ships inside the APK, where a key
        // can be pulled out in seconds, so release builds never carry one. Users enter their own.
        debug {
            val apiKey = localProperties.getProperty("GEMINI_API_KEY") ?: ""
            buildConfigField("String", "GEMINI_API_KEY", "\"$apiKey\"")
        }
        release {
            buildConfigField("String", "GEMINI_API_KEY", "\"\"")
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // Lists the app's languages (from the values-<lang> folders, plus English from
        // res/resources.properties) so Android offers a per-app language choice in Settings once
        // there's a translation.
        generateLocaleConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        // The transition build alone compiles the code that moves keys out of the deprecated encrypted
        // store (src/legacy); the published app has none of it.
        if (legacyTransitionBuild) {
            getByName("main") {
                java.srcDir("src/legacy/java")
                resources.srcDir("src/legacy/resources")
            }
        }
        // Room's MigrationTestHelper loads each version's exported schema JSON as an asset at
        // "<schemaLocation>/<db qualified name>/<version>.json". Robolectric (used by
        // AppDatabaseMigrationTest) resolves unit test assets from the *debug variant's* merged
        // assets rather than a test-specific set, so this goes on "debug" — exposing app/schemas
        // directly (where `ksp { arg("room.schemaLocation", ...) }` already writes them) avoids
        // keeping a second copy in sync. It never reaches a release build.
        getByName("debug") {
            assets.srcDirs(rootProject.layout.projectDirectory.dir("app/schemas"))
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    // The data layer (Room database, repositories, backup and CSV formats); see :shared.
    implementation(project(":shared"))
    // Sends substitution alerts to a paired watch, and receives its Sub now requests; see ui/WatchSubAlerts.kt.
    implementation(libs.play.services.wearable)

    implementation(libs.material)

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)

    implementation(libs.androidx.core.ktx)
    // Per-app language (Settings → Language) on Android versions before 13; see ui/AppLanguage.kt.
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // collectAsStateWithLifecycle, so screens stop collecting (and Room stops querying) in the background.
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.windowSizeClass)
    implementation(libs.compose.material.icons.extended)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    testImplementation(libs.androidx.room.testing)

    // Applies the app's baseline profile (src/release/generated/baselineProfiles) on installs that
    // don't come from Play, which applies it itself. Generated by the :baselineprofile module.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    // Reads the encrypted API keys that pre-4.2 builds saved, so only the transition build includes it (src/legacy).
    if (legacyTransitionBuild) implementation(libs.androidx.security.crypto)
    // Asks for the phone's own unlock before showing a key, moving a backup, or deleting data; see ui/DeviceAuth.kt.
    implementation(libs.androidx.biometric)
    implementation(libs.okhttp)
    // Call.executeAsync(), so leaving the Training tab cancels a drill request in flight.
    implementation(libs.okhttp.coroutines)

    testImplementation(libs.junit)
    // A local HTTP server, so DrillTextGeneratorsTest runs the real request and reply handling.
    testImplementation(libs.okhttp.mockwebserver)
    // Real org.json implementation for JVM unit tests: the android.jar used to compile/run
    // `test` sources only stubs org.json (as it does the rest of the Android SDK), so
    // MvpVotesTest needs a working implementation on the unit test classpath.
    testImplementation(libs.json)
    // Robolectric provides a real SQLite implementation so GameRepositoryTest can run an
    // in-memory Room database as a fast JVM unit test instead of an emulator-backed androidTest.
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    // Compose UI tests run as JVM unit tests on Robolectric (no emulator), using the
    // ComponentActivity that ui-test-manifest adds to the debug manifest.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.compose.ui.junit4)
    debugImplementation(libs.compose.ui.manifest)

    // The on-device smoke test (src/androidTest), for what Robolectric can't check; see README, "Testing".
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.compose.ui.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    // Newer than the one ui-test-junit4 brings, which calls an InputManager method recent Android removed.
    androidTestImplementation(libs.androidx.test.espresso)
}
