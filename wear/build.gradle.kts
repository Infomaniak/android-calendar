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

plugins {
    alias(core.plugins.android.application)
    alias(core.plugins.compose.compiler)
    alias(kmpCalendar.plugins.metro)
}

val appCompileSdk: Int by rootProject.extra
val javaVersion: JavaVersion by rootProject.extra

android {
    compileSdk = appCompileSdk
    namespace = "com.infomaniak.calendar.wear"

    defaultConfig {
        // Same id as the phone app: the Data Layer API only carries DataItems and messages between
        // the SAME application on both devices — with a distinct id the watch sees nothing.
        applicationId = "com.infomaniak.calendar"
        // Wear OS 4 is the minimum target: the watch app relies on the standalone
        // app model and the Wear Compose 1.7 stack which is optimized for API 30.
        minSdk = 30
        targetSdk = appCompileSdk
        versionCode = 1
        versionName = "0.1-dev"
    }

    buildFeatures {
        compose = true
    }

    // The CalendarComponents UI modules are flavor-aware (their dependency chain reaches
    // core.infomaniak.core.avatar), so this app must declare the same dimension to resolve their
    // variants. Only the `standard` variant is built/distributed: the watch app is inherently tied
    // to Google Play Services (the Data Layer transport), an F-Droid build makes no sense here.
    flavorDimensions += "distribution"
    productFlavors {
        create("standard") {
            dimension = "distribution"
            isDefault = true
        }
        create("fdroid") {
            dimension = "distribution"
        }
    }

    compileOptions {
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(javaVersion.toString())
    }
}

dependencies {
    implementation(core.activity.compose)
    implementation(platform(core.compose.bom))
    implementation(core.compose.ui.android)
    implementation(libs.wear.compose.foundation)
    implementation(libs.wear.compose.material3)
    implementation(libs.wear.compose.navigation)
    implementation(libs.metrox.viewmodel.compose)
    implementation(libs.play.services.wearable)

    implementation(project(":CalendarComponents:WearProtocol"))
    implementation(project(":CalendarComponents:PlanningWear"))
    implementation(project(":CalendarComponents:EventDetailWear"))
    implementation(project(":CalendarComponents:Resources"))
    // Explicit despite the api re-export of PlanningWear: the mapping code uses Foundation models directly.
    implementation(project(":CalendarComponents:Foundation"))

    implementation(kmpCalendar.kotlinx.datetime)
}
