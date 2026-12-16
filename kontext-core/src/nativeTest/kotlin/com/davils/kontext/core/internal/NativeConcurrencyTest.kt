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
package com.davils.kontext.core.internal

import com.davils.kontext.core.container
import com.davils.kontext.core.module
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val WORKERS: Int = 8
private const val ROUNDS: Int = 5_000
private const val RESOLUTIONS: Int = 200

private suspend fun onWorkers(work: (Int) -> Unit) {
    withContext(Dispatchers.Default) {
        coroutineScope { repeat(WORKERS) { worker -> launch { work(worker) } } }
    }
}

class NativeConcurrencyTest : FunSpec({
    context("the guard") {
        test("lets one thread in at a time") {
            val guard = platformGuard()
            val counter = IntArray(1)
            onWorkers { repeat(ROUNDS) { guard.locked { counter[0] += 1 } } }
            counter[0] shouldBe WORKERS * ROUNDS
        }

        test("lets the thread that holds it in again") {
            val guard = platformGuard()
            guard.locked { guard.locked { WORKERS } } shouldBe WORKERS
        }

        test("releases every hold while a thread waits and wakes it on a signal") {
            val guard = platformGuard()
            val signals = IntArray(1)
            val woken = IntArray(1)
            withContext(Dispatchers.Default) {
                coroutineScope {
                    launch {
                        guard.locked {
                            guard.locked {
                                while (signals[0] == 0) guard.await()
                                woken[0] += 1
                            }
                        }
                    }
                    launch {
                        guard.locked {
                            signals[0] += 1
                            guard.signalAll()
                        }
                    }
                }
            }
            guard.locked { woken[0] } shouldBe 1
        }

        test("names each thread with its own worker") {
            val here = currentWorker()
            val there = withContext(Dispatchers.Default) { currentWorker() }
            (here === currentWorker()) shouldBe true
            (here === there) shouldBe false
        }
    }

    context("reentry") {
        test("refuses a nested call of the same instance and allows another instance") {
            val first = platformReentry()
            val second = platformReentry()
            val nested = first.outermost<Int> { first.outermost { WORKERS } ?: 0 }
            val other = first.outermost<Int> { second.outermost { WORKERS } ?: 0 }
            nested shouldBe 0
            other shouldBe WORKERS
            second.outermost<Int> { second.outermost { WORKERS } ?: 0 } shouldBe 0
            first.outermost<Int> { WORKERS } shouldBe WORKERS
        }
    }

    context("a container") {
        test("creates a single once while many threads resolve it") {
            val created = IntArray(1)
            val container = container {
                modules(
                    module("app") {
                        single {
                            created[0] += 1
                            IntArray(1)
                        }
                    },
                )
            }
            onWorkers { repeat(RESOLUTIONS) { container.get<IntArray>() } }
            created[0] shouldBe 1
            container.close()
        }
    }
})
