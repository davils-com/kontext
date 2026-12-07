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

import com.davils.kontext.core.error.ResolutionException
import com.davils.kontext.core.parameter.Parameters
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class AnonymousTypesTest : FunSpec({
    test("a failure of an anonymous type is named as a throwable") {
        val container = container {
            modules(module("app") { single<String> { throw object : IllegalStateException("anonymous") {} } })
        }

        val failure = shouldThrow<ResolutionException> { container.get<String>() }.failure

        failure.toString() shouldContain "cause=Throwable"
    }

    test("a parameter of an anonymous type is named as a value") {
        Parameters.EMPTY.nameOf(object {}::class) shouldBe "value"
    }
})
