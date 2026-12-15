import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(core.plugins.infomaniak.android.library.flavor.aware)
    alias(core.plugins.compose.compiler)
    alias(core.plugins.kotlin.parcelize)
}

val appCompileSdk: Int by rootProject.extra
val appCompileSdkMinor: Int by rootProject.extra
val appMinSdk: Int by rootProject.extra
val javaVersion: JavaVersion by rootProject.extra

android {
    namespace = "com.infomaniak.calendar.components.foundation"
    compileSdk = appCompileSdk
    compileSdkMinor = appCompileSdkMinor

    defaultConfig {
        minSdk = appMinSdk
    }

    compileOptions {
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(javaVersion.toString()))
        }
    }
}

dependencies {
    implementation(project(":CalendarComponents:Resources"))

    implementation(core.infomaniak.core.avatar)
    implementation(core.infomaniak.core.common)
    implementation(core.infomaniak.core.ui.compose.basics)
    implementation(core.infomaniak.core.ui.compose.theme)
    implementation(libs.infomaniak.designsystem.foundation)
    implementation(libs.infomaniak.designsystem.icons)

    implementation(core.coil.compose)

    implementation(kmpCalendar.kotlinx.datetime)

    implementation(platform(core.compose.bom))
    implementation(core.compose.foundation)
    implementation(core.compose.ui.android)
    implementation(core.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    debugImplementation(core.compose.ui.tooling)

    testImplementation(core.junit)
    testImplementation(core.robolectric)
    testImplementation(core.activity.compose)
}
