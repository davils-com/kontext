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
@file:OptIn(ExperimentalAtomicApi::class, ExperimentalNativeApi::class)

package com.davils.kontext.core.internal

import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.Cleaner
import kotlin.native.ref.createCleaner

internal class MonitorGuard : Guard {
    private val monitor: Monitor = platformMonitor()
    private val owner: AtomicReference<Any?> = AtomicReference(null)
    private var holds: Int = 0

    val cleaner: Cleaner = createCleaner(monitor) { held -> held.release() }

    override fun <T> locked(block: () -> T): T {
        val worker = currentWorker()
        if (owner.load() === worker) return reentered(block)
        monitor.lock()
        owner.store(worker)
        holds = 1
        try {
            return block()
        } finally {
            holds = 0
            owner.store(null)
            monitor.unlock()
        }
    }

    override fun await() {
        val worker = currentWorker()
        val held = holds
        holds = 0
        owner.store(null)
        monitor.await()
        owner.store(worker)
        holds = held
    }

    override fun signalAll() {
        monitor.signalAll()
    }

    private inline fun <T> reentered(block: () -> T): T {
        holds += 1
        try {
            return block()
        } finally {
            holds -= 1
        }
    }
}
