import java.util.Properties

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.spotless)
}

// Version numbers and release signing, shared by the phone app (app/) and the watch app (wear/),
// which Play ties together by their common application ID. Each reads them from extra.
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

/**
 * versionCode must increase with every release (Google Play rejects an upload that doesn't), so
 * it's the number of commits in the current history, which only grows because master is linear
 * (PRs are rebase-merged). Pass -PversionCode=N to set it explicitly. It needs the full history:
 * in a shallow clone the count is too low, so that's warned about (CI checks out full history).
 */
fun gitOutput(vararg args: String): String? = runCatching {
    providers.exec { commandLine("git", *args) }.standardOutput.asText.get().trim()
}.getOrNull()

val appVersionCode: Int = providers.gradleProperty("versionCode").orNull?.toInt()
    ?: run {
        if (gitOutput("rev-parse", "--is-shallow-repository") == "true") {
            logger.warn("Shallow git clone: versionCode is derived from the commit count and will be too low.")
        }
        gitOutput("rev-list", "--count", "HEAD")?.toIntOrNull()
            ?: 1.also { logger.warn("Couldn't count git commits; using versionCode 1. Pass -PversionCode=N.") }
    }

/**
 * versionName comes from the latest release tag (vX.Y.Z, e.g. "v1.2.0" -> "1.2.0"). A build of a
 * later commit gets how far past it it is ("1.2.0-dev.5"), so it can't be mistaken for the release.
 * Pass -PversionName=... to set it explicitly; with no release tag yet it's "1.0".
 */
val appVersionName: String = providers.gradleProperty("versionName").orNull
    ?: gitOutput("describe", "--tags", "--match", "v[0-9]*", "--long")
        ?.let { Regex("""^v(.+)-(\d+)-g[0-9a-f]+$""").find(it) }
        ?.let { match ->
            val (release, commitsSince) = match.destructured
            if (commitsSince == "0") release else "$release-dev.$commitsSince"
        }
    ?: "1.0"

/**
 * Release signing, for uploading to Google Play. The keystore and its passwords are never
 * committed: each value is read from a Gradle property (e.g. in ~/.gradle/gradle.properties), an
 * environment variable (as CI sets from its secrets), or the gitignored local.properties. With none
 * set, release builds stay unsigned, as before; with only some set, the build fails rather than
 * silently producing an unsigned release. See README, "Publishing".
 */
fun releaseSigningValue(name: String): String? =
    providers.gradleProperty(name).orNull
        ?: providers.environmentVariable(name).orNull
        ?: localProperties.getProperty(name)

val releaseSigningNames = listOf("RELEASE_STORE_FILE", "RELEASE_STORE_PASSWORD", "RELEASE_KEY_ALIAS", "RELEASE_KEY_PASSWORD")
val releaseSigning: Map<String, String>? = releaseSigningNames.associateWith { releaseSigningValue(it) }.let { values ->
    val missing = values.filterValues { it.isNullOrBlank() }.keys
    when {
        missing.size == values.size -> null
        missing.isNotEmpty() -> throw GradleException("Release signing is partly configured; also set: ${missing.joinToString()}")
        else -> values.mapValues { it.value!! }
    }
}

extra["appVersionCode"] = appVersionCode
extra["appVersionName"] = appVersionName
extra["releaseSigning"] = releaseSigning

// Formatting, checked in CI: `./gradlew spotlessApply` fixes what it can. ktlint's Android Studio
// style, adjusted to how this project is written: trailing commas, hand-chosen line wrapping (so
// the rules that re-wrap lines are off), and whole-package imports allowed in the Compose screens.
val ktlintRules = mapOf(
    "ktlint_code_style" to "android_studio",
    "max_line_length" to "off",
    "ij_kotlin_allow_trailing_comma" to true,
    "ij_kotlin_allow_trailing_comma_on_call_site" to true,
    "ij_kotlin_packages_to_use_import_on_demand" to "java.util.*,androidx.compose.**,com.lonrad.coachesassistant.**",
    "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
    "ktlint_standard_function-signature" to "disabled",
    "ktlint_standard_class-signature" to "disabled",
    "ktlint_standard_function-expression-body" to "disabled",
    "ktlint_standard_multiline-expression-wrapping" to "disabled",
    "ktlint_standard_chain-method-continuation" to "disabled",
    "ktlint_standard_argument-list-wrapping" to "disabled",
    "ktlint_standard_parameter-list-wrapping" to "disabled",
    "ktlint_standard_binary-expression-wrapping" to "disabled",
    "ktlint_standard_if-else-wrapping" to "disabled",
    "ktlint_standard_filename" to "disabled",
)

spotless {
    kotlin {
        target("app/src/**/*.kt", "shared/src/**/*.kt", "wear/src/**/*.kt", "baselineprofile/src/**/*.kt")
        ktlint(libs.versions.ktlint.get()).editorConfigOverride(ktlintRules)
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts", "shared/*.gradle.kts", "wear/*.gradle.kts", "baselineprofile/*.gradle.kts")
        ktlint(libs.versions.ktlint.get()).editorConfigOverride(ktlintRules)
    }
}
