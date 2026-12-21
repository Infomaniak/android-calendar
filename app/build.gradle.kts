/*
 * Infomaniak Calendar - Android
 * Copyright (C) 2026 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(core.plugins.android.application)
    alias(core.plugins.compose.compiler)
    alias(core.plugins.kotlin.parcelize)
    alias(core.plugins.kotlin.serialization)
    alias(core.plugins.sentry.plugin)
    alias(kmpCalendar.plugins.metro)
    alias(core.plugins.google.services) apply false
    alias(libs.plugins.androidx.baselineprofile)
}

val appCompileSdk: Int by rootProject.extra
val appCompileSdkMinor: Int by rootProject.extra
val appMinSdk: Int by rootProject.extra
val javaVersion: JavaVersion by rootProject.extra

val localProperties = Properties().also { props ->
    rootProject.file("local.properties").takeIf { it.exists() }?.reader()?.use(props::load)
}

android {
    compileSdk = appCompileSdk
    compileSdkMinor = appCompileSdkMinor
    namespace = "com.infomaniak.calendar"

    defaultConfig {
        applicationId = "com.infomaniak.calendar"
        minSdk = appMinSdk
        targetSdk = appCompileSdk
        versionCode = 1_00_000_4
        versionName = "1.0.0-alpha3"

        buildConfigField("String", "CLIENT_ID", "\"019ED5E7-47D9-7C02-A0C0-F5EF862DB5A1\"")

        androidResources {
            localeFilters += listOf("en", "de", "es", "fr", "it", "da", "el", "fi", "nb", "nl", "pl", "pt", "sv")
            generateLocaleConfig = true
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("standard") {
            dimension = "distribution"
            // Like kDrive, but Gradle applies it to the whole module: its fdroid tasks are disabled below.
            apply(plugin = "com.google.gms.google-services")
            isDefault = true
        }
        create("fdroid") {
            dimension = "distribution"
        }
    }

    buildTypes {
        debug {
            // Declared here rather than in defaultConfig, so it doesn't exist at all in release.
            // Optional: empty means the platform default proxy address. See CaldavDebugConfig.
            val caldavDebugProxyUrl = localProperties.getProperty("caldavDebugProxyUrl").orEmpty()
            buildConfigField("String", "CALDAV_DEBUG_PROXY_URL", "\"$caldavDebugProxyUrl\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")

            // Opt-in (`profileableReleaseWithDebugSigning=true` in local.properties): local profiling builds
            // sign with the debug key so the APK installs, instead of staying unsigned.
            if (localProperties.getProperty("profileableReleaseWithDebugSigning")?.toBoolean() == true) {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
        // `benchmarkRelease` and `nonMinifiedRelease` are created by the androidx.baselineprofile plugin.
        // They keep R8 on (benchmarkRelease) or off (nonMinifiedRelease) and are overridden by the plugin
        // (isProfileable = true, isDebuggable = false, …). Release stays unsigned, so both must be signed
        // with the debug key to be installable by profile generation and benchmarks. The plugin's own
        // lazily-created `benchmarkRelease`/`nonMinifiedRelease` keystores can't be referenced here, as
        // they only exist after the project's configuration.
        create("benchmarkRelease") {
            signingConfig = signingConfigs.getByName("debug")
        }
        create("nonMinifiedRelease") {
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }
}

baselineProfile {
    // Profile generation needs a connected device; keep release assemblies device-independent
    // and generate the profile explicitly with `generateStandardReleaseBaselineProfile`.
    automaticGenerationDuringBuild = false
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(javaVersion.toString())
        freeCompilerArgs.add("-XXLanguage:+ExplicitBackingFields")
    }
}

base {
    archivesName.set("calendar-${android.defaultConfig.versionName} (${android.defaultConfig.versionCode})")
}

val isRelease = gradle.startParameter.taskNames.any { it.contains("release", ignoreCase = true) }

val envProperties = rootProject.file("env.properties")
    .takeIf { it.exists() }
    ?.let { file -> Properties().also { props -> file.reader().use(props::load) } }

val useCalendarCoreCompositeBuild = gradle.extra["useCalendarCoreCompositeBuild"] as Boolean

val sentryAuthToken = envProperties?.getProperty("sentryAuthToken")
    .takeUnless { it.isNullOrBlank() }
    ?: if (isRelease) error("The `sentryAuthToken` property in `env.properties` must be specified (see `env.example.properties`).") else ""

// A placeholder token marks a local profiling build: skip Sentry uploads instead of failing the build on them.
val isSentryTokenPlaceholder = sentryAuthToken.startsWith("PLACEHOLDER")

configurations.configureEach {
    // The Matomo SDK logs network issues to Timber, and the Sentry plugin detects the Timber dependency,
    // and adds its integration, which generates noise.
    // Since we're not using Timber for anything else, it's safe to completely disable it,
    // as specified in Sentry's documentation: https://docs.sentry.io/platforms/android/integrations/timber/#disable
    exclude(group = "io.sentry", module = "sentry-android-timber")
}

sentry {
    autoInstallation.sentryVersion.set(core.versions.sentry)
    org = "sentry"
    projectName = "calendar-android"
    authToken = sentryAuthToken
    url = "https://sentry-mobile.infomaniak.com"
    includeDependenciesReport = false
    includeSourceContext = isRelease && !isSentryTokenPlaceholder

    // Enables or disables the automatic upload of mapping files during a build.
    // If you disable this, you'll need to manually upload the mapping files with sentry-cli when you do a release.
    // Default is enabled.
    autoUploadProguardMapping = isRelease && !isSentryTokenPlaceholder

    // Disables or enables the automatic configuration of Native Symbols for Sentry.
    // This executes sentry-cli automatically so you don't need to do it manually.
    // Default is disabled.
    uploadNativeSymbols = isRelease && !isSentryTokenPlaceholder

    // Does or doesn't include the source code of native code for Sentry.
    // This executes sentry-cli with the --include-sources param. automatically so you don't need to do it manually.
    // Default is disabled.
    includeNativeSources = isRelease && !isSentryTokenPlaceholder
}

dependencies {
    // Walks the critical journeys on a connected device to collect the rules
    // (`:app:generateStandardReleaseBaselineProfile`).
    baselineProfile(project(":baselineprofile"))
    implementation(project(":CalendarComponents:AttendeesSearch"))
    implementation(project(":CalendarComponents:Calendar"))
    implementation(project(":CalendarComponents:Days"))
    implementation(project(":CalendarComponents:EventDetail"))
    implementation(project(":CalendarComponents:Foundation"))
    implementation(project(":CalendarComponents:Month"))
    implementation(project(":CalendarComponents:Planning"))
    implementation(project(":CalendarComponents:Resources"))
    implementation(project(":CalendarComponents:TimeZoneSearch"))
    implementation(project(":CalendarComponents:LocationSearch"))

    // Wraps the compiled Baseline Profile into ART-ready form at install time (and reads Startup Profiles).
    implementation(libs.androidx.profileinstaller)

    if (useCalendarCoreCompositeBuild) {
        implementation(libs.infomaniak.multiplatform.calendar.core.submodule)
    } else {
        implementation(libs.infomaniak.multiplatform.calendar.core)
    }

    implementation(core.infomaniak.core.auth)
    implementation(core.infomaniak.core.avatar)
    implementation(core.infomaniak.core.common)
    implementation(core.infomaniak.core.crossapplogin.front)
    implementation(core.infomaniak.core.matomo)
    implementation(core.infomaniak.core.network)
    implementation(core.infomaniak.core.notifications)
    "standardImplementation"(core.infomaniak.core.notifications.registration)
    "standardImplementation"(core.firebase.messaging.ktx)
    implementation(core.infomaniak.core.onboarding)
    implementation(core.infomaniak.core.privacymanagement)
    implementation(core.infomaniak.core.datavalue)
    implementation(core.infomaniak.core.sentry)
    implementation(core.infomaniak.core.twofactorauth.back.withuserdb)
    implementation(core.infomaniak.core.twofactorauth.front)
    implementation(core.infomaniak.core.ui.compose.basics)
    implementation(core.infomaniak.core.ui.compose.preview)
    implementation(core.infomaniak.core.ui.compose.theme)
    implementation(libs.infomaniak.designsystem.icons)
    implementation(libs.infomaniak.designsystem.theme.calendar)

    implementation(core.kotlinx.collections.immutable)
    implementation(core.kotlinx.serialization.json)
    implementation(kmpCalendar.androidx.room.runtime)

    implementation(platform(core.compose.bom))
    implementation(core.activity.compose)
    implementation(core.androidx.core.ktx)
    implementation(core.androidx.core.splashscreen)
    implementation(core.androidx.lifecycle.runtime.ktx)
    implementation(core.appcompat)
    implementation(core.coil)
    implementation(core.coil.network.okhttp)
    implementation(core.compose.ui)
    implementation(core.compose.ui.graphics)
    implementation(core.compose.ui.tooling.preview)
    implementation(core.androidx.adaptive)
    implementation(libs.androidx.adaptive.navigation3)
    implementation(core.material)
    implementation(core.okhttp)
    implementation(libs.compose.material3)
    implementation(libs.metrox.viewmodel.compose)

    // Glance (home screen widgets)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.glance.preview)
    debugImplementation(libs.androidx.glance.appwidget.preview)

    testImplementation(core.junit)
    testImplementation(core.robolectric)
    testImplementation(core.androidx.work.testing)
    testImplementation(core.kotlinx.coroutines.test)
    androidTestImplementation(platform(core.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(core.androidx.espresso.core)
    androidTestImplementation(core.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(core.compose.ui.tooling)
    implementation(kmpCalendar.kotlinx.datetime)

    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.haze.materials)

    // Navigation 3
    implementation(core.androidx.lifecycle.viewmodel.navigation3)
    implementation(core.androidx.navigation3.runtime)
    implementation(core.androidx.navigation3.ui)
}

// F-Droid builds have no Firebase config and must not get its generated resources.
tasks.matching { it.name.startsWith("processFdroid") && it.name.endsWith("GoogleServices") }.configureEach {
    enabled = false
}
