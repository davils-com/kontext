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

package com.davils.kontext.core

import com.davils.kontext.core.container.ContainerBuilder
import com.davils.kontext.core.error.ResolutionException
import com.davils.kontext.core.fixture.Counter
import com.davils.kontext.core.fixture.EnglishGreeter
import com.davils.kontext.core.fixture.Greeter
import com.davils.kontext.core.fixture.containerOf
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

@OptIn(ExperimentalKotest::class)
class CreationRetryTest : FunSpec({
    coroutineTestScope = true

    test("a suspending single whose creation throws is created again by the default retry") {
        val calls = Counter()
        val container = containerOf(
            module("app") {
                singleAsync<Greeter> {
                    calls.increment()
                    check(calls.count >= ContainerBuilder.DEFAULT_CREATION_RETRY.maxAttempts) { "not up yet" }
                    EnglishGreeter()
                }
            },
        )

        container.await<Greeter>().shouldBeInstanceOf<EnglishGreeter>()

        calls.count shouldBe ContainerBuilder.DEFAULT_CREATION_RETRY.maxAttempts
    }

    test("a creation that keeps failing fails once the attempts are used up") {
        val calls = Counter()
        val container = containerOf(
            module("app") {
                singleAsync<Greeter> {
                    calls.increment()
                    error("down")
                }
            },
        )

        shouldThrow<ResolutionException> { container.await<Greeter>() }

        calls.count shouldBe ContainerBuilder.DEFAULT_CREATION_RETRY.maxAttempts
    }

    test("a missing definition is never created again") {
        val calls = Counter()
        val container = containerOf(
            module("app") {
                singleAsync<Greeter> {
                    calls.increment()
                    get<String>()
                    EnglishGreeter()
                }
            },
        )

        shouldThrow<ResolutionException> { container.await<Greeter>() }

        calls.count shouldBe 1
    }

    test("a container without a retry creates once") {
        val calls = Counter()
        val container = containerOf(
            module("app") {
                singleAsync<Greeter> {
                    calls.increment()
                    error("down")
                }
            },
        ) { creationRetry = null }

        shouldThrow<ResolutionException> { container.await<Greeter>() }

        calls.count shouldBe 1
        container.resilience().meters shouldBe null
    }
})
