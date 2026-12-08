plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The watch companion to the phone app. It has the phone's application ID, which is how Play
// ties the two together in one listing, and it's signed with the same key, which the Wear Data
// Layer requires before the two can talk. Version numbers and signing come from the root
// build.gradle.kts, shared with app/.
@Suppress("UNCHECKED_CAST")
val releaseSigning = rootProject.extra["releaseSigning"] as Map<String, String>?

/**
 * Play needs every upload in a listing to have its own versionCode, so the watch's is the phone's
 * plus this offset: the two builds of a commit never collide, and the watch's still grows with it.
 */
val watchVersionCodeOffset = 1_000_000_000

android {
    namespace = "com.lonrad.coachesassistant.wear"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.lonrad.coachesassistant"
        minSdk = 30
        targetSdk = 37
        versionCode = watchVersionCodeOffset + rootProject.extra["appVersionCode"] as Int
        versionName = rootProject.extra["appVersionName"] as String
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
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.play.services.wearable)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.wear.compose.material3)
    implementation(libs.wear.compose.foundation)
    // Previews of the screen on small and large watches; see SubAlertScreen.kt.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}
