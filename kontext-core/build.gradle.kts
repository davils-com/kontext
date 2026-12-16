/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

plugins {
    id("kontext.kotlin-library")
}

kreate {
    project {
        description = "Dependency injection for Davils applications: modules, profiles, scopes, child containers, " +
            "verification and telemetry, without reflection and without a global container by default."
    }
}

dependencies {
    commonMainApi(libs.kore.core)
    commonMainApi(libs.kore.kheck)
    commonMainApi(libs.kollect.core)
    commonMainApi(libs.konfetti.core)
    commonMainApi(libs.kontinuity.retry)
    commonMainApi(libs.konnect.internet.protocol)
    commonMainApi(libs.knot.shutdown)
    commonMainApi(libs.knot.failure)
    commonMainApi(libs.kotlinx.coroutines.core)
}

val testConfigurations: Set<String> = setOf(
    "commonUnitTestImplementation",
    "wasmJsTestImplementation",
    "linuxX64TestImplementation",
    "macosArm64TestImplementation",
    "mingwX64TestImplementation",
    "jvmIntegrationTestImplementation",
)

configurations.matching { configuration -> configuration.name in testConfigurations }.configureEach {
    dependencies.add(project.dependencies.project(":kontext-testing"))
}
