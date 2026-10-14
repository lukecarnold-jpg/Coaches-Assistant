plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The watch companion to the phone app. It has the phone's application ID, which is how Play
// ties the two together in one listing. Its version numbers follow the phone's (see
// app/build.gradle.kts), so the two stay in step.
fun gitOutput(vararg args: String): String? = runCatching {
    providers.exec { commandLine("git", *args) }.standardOutput.asText.get().trim()
}.getOrNull()

val appVersionCode: Int = providers.gradleProperty("versionCode").orNull?.toInt()
    ?: gitOutput("rev-list", "--count", "HEAD")?.toIntOrNull()
    ?: 1

val appVersionName: String = providers.gradleProperty("versionName").orNull
    ?: gitOutput("describe", "--tags", "--match", "v[0-9]*", "--long")
        ?.let { Regex("""^v(.+)-(\d+)-g[0-9a-f]+$""").find(it) }
        ?.let { match ->
            val (release, commitsSince) = match.destructured
            if (commitsSince == "0") release else "$release-dev.$commitsSince"
        }
    ?: "1.0"

android {
    namespace = "com.lonrad.coachesassistant.wear"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.lonrad.coachesassistant"
        minSdk = 30
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
    }

    buildTypes {
        release {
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
}
