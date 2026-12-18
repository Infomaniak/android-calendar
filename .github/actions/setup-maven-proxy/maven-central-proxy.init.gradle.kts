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
import org.gradle.api.artifacts.ArtifactRepositoryContainer
import org.gradle.api.artifacts.dsl.RepositoryHandler
import org.gradle.api.artifacts.repositories.MavenArtifactRepository
import org.gradle.api.logging.Logging
import org.gradle.kotlin.dsl.withType

val proxyUrl = "https://maven-proxy.dark.ik8s.ch/releases/"
val proxyLogger = Logging.getLogger("MavenCentralProxy")

fun RepositoryHandler.useMavenCentralProxy() {
    withType<MavenArtifactRepository>().configureEach {
        if (url.toString().trimEnd('/') == ArtifactRepositoryContainer.MAVEN_CENTRAL_URL.trimEnd('/')) {
            proxyLogger.lifecycle("[Maven Proxy] Redirecting $url to $proxyUrl")
            setUrl(proxyUrl)
        }
    }
}

if (System.getenv("INFOMANIAK_MAVEN_PROXY_ENABLED") == "true") {
    beforeSettings {
        pluginManagement.repositories.useMavenCentralProxy()
        dependencyResolutionManagement.repositories.useMavenCentralProxy()
    }

    allprojects {
        buildscript.repositories.useMavenCentralProxy()
        repositories.useMavenCentralProxy()
    }
}
