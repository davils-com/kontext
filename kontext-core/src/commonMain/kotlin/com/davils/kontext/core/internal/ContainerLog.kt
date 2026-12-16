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

@file:OptIn(ExperimentalAtomicApi::class)

package com.davils.kontext.core.internal

import com.davils.kontext.core.ContainerName
import com.davils.kontext.core.DefinitionKey
import com.davils.kontext.core.ModuleName
import com.davils.kontext.core.Profile
import com.davils.kontext.core.ScopeKey
import com.davils.kontext.core.definition.Lifetime
import com.davils.kontext.core.error.ResolutionFailure
import com.davils.kore.core.failure.isolated
import com.davils.kore.core.identity.UuidV7
import com.davils.kore.kheck.LogLevel
import com.davils.kore.kheck.Logger
import com.davils.kore.kheck.log
import com.davils.kore.kheck.record.LogEventBuilder
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Duration

private const val LOGGER: String = "kontext.core"
private const val CONTAINER: String = "container"
private const val KEY: String = "key"
private const val SCOPE: String = "scope"
private const val ELAPSED: String = "elapsed"

internal class ContainerLog(
    root: Logger,
    private val container: ContainerName,
    private val reentry: Reentry,
    private val failed: () -> Unit,
) {
    private val logger: Logger = isolated { root.child(LOGGER) }.getOrDefault(Logger.None)
    private val isSinkFailureLogged = AtomicBoolean(false)

    fun started(profile: Profile, definitions: Int, elapsed: Duration) {
        write(LogLevel.Info) {
            named()
            field(name = "profile", value = profile.value)
            field(name = "definitions", value = definitions)
            duration(name = ELAPSED, value = elapsed)
            "The container started"
        }
    }

    fun closing() {
        write(LogLevel.Debug) {
            named()
            "The container is closing"
        }
    }

    fun closed(failures: Int, elapsed: Duration) {
        val level = LogLevel.Warn.takeIf { failures > 0 } ?: LogLevel.Info
        write(level) {
            named()
            field(name = "failures", value = failures)
            duration(name = ELAPSED, value = elapsed)
            "The container closed"
        }
    }

    fun childOpened(child: ContainerName) {
        write(LogLevel.Info) {
            named()
            field(name = "child", value = child.value)
            "The container opened a child"
        }
    }

    fun scopeOpened(scope: ScopeKey, id: UuidV7) {
        write(LogLevel.Debug) {
            named()
            field(name = SCOPE, value = scope.value)
            field(name = "id", value = id.toString())
            "The container opened a scope"
        }
    }

    fun scopeClosed(scope: ScopeKey, id: UuidV7, failures: Int) {
        write(LogLevel.Debug) {
            named()
            field(name = SCOPE, value = scope.value)
            field(name = "id", value = id.toString())
            field(name = "failures", value = failures)
            "The container closed a scope"
        }
    }

    fun created(key: DefinitionKey, lifetime: Lifetime, elapsed: Duration) {
        write(LogLevel.Debug) {
            named()
            field(name = KEY, value = key.toString())
            field(name = "lifetime", value = lifetime.name)
            duration(name = ELAPSED, value = elapsed)
            "The container created an instance"
        }
    }

    fun resolutionFailed(failure: ResolutionFailure) {
        write(LogLevel.Warn) {
            named()
            field(name = KEY, value = failure.key.toString())
            field(name = "reason", value = failure.reason)
            "A resolution failed"
        }
    }

    fun modulesLoaded(modules: List<ModuleName>) {
        write(LogLevel.Info) {
            named()
            field(name = "modules", value = modules.joinToString())
            "The container loaded modules"
        }
    }

    fun modulesUnloaded(modules: List<ModuleName>) {
        write(LogLevel.Info) {
            named()
            field(name = "modules", value = modules.joinToString())
            "The container unloaded modules"
        }
    }

    fun extensionFailed(extension: String, phase: String) {
        write(LogLevel.Warn) {
            named()
            field(name = "extension", value = extension)
            field(name = "phase", value = phase)
            "An extension of the container failed"
        }
    }

    fun disposalFailed(key: DefinitionKey) {
        write(LogLevel.Warn) {
            named()
            field(name = KEY, value = key.toString())
            "A close function of the container failed"
        }
    }

    fun sinkFailed() {
        val isFirst = isSinkFailureLogged.compareAndSet(expectedValue = false, newValue = true)
        if (!isFirst) return
        write(LogLevel.Warn) {
            named()
            "A sink or the event bus of the container refused an event; later refusals are only counted"
        }
    }

    private inline fun write(level: LogLevel, crossinline event: LogEventBuilder.() -> String) {
        val enabled = isolated { logger.isEnabled(level) }
        if (enabled.isFailure) return failed()
        if (enabled.getOrNull() != true) return
        val written = reentry.outermost { isolated { logger.log(level) { event() } } }
        val isFailed = written?.isFailure == true
        if (isFailed) failed()
    }

    private fun LogEventBuilder.named() {
        field(name = CONTAINER, value = container.value)
    }
}
