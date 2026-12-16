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

import com.davils.kontext.core.ContainerName
import com.davils.kontext.core.DefinitionKey
import com.davils.kontext.core.Profile
import com.davils.kontext.core.ScopeKey
import com.davils.kontext.core.definition.Lifetime
import com.davils.kontext.core.error.ResolutionFailure
import com.davils.kontext.core.fixture.Counter
import com.davils.kontext.core.fixture.DisabledLogger
import com.davils.kore.core.identity.UuidV7
import com.davils.kore.kheck.Logger
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import java.lang.management.ManagementFactory
import kotlin.time.Duration.Companion.milliseconds
import com.sun.management.ThreadMXBean as AllocationBean

private const val WARM_UP: Int = 20_000
private const val CALLS: Int = 200_000
private const val BUDGET_BYTES: Long = 64L * 1024L
private const val RECORDS_PER_CALL: Long = 6L

private fun allocatedBy(run: (Int) -> Unit): Long {
    val bean = ManagementFactory.getThreadMXBean() as AllocationBean
    val thread = Thread.currentThread().threadId()
    run(WARM_UP)
    val before = bean.getThreadAllocatedBytes(thread)
    run(CALLS)
    return bean.getThreadAllocatedBytes(thread) - before
}

private fun runAll(log: ContainerLog, calls: Int) {
    val key = DefinitionKey.of<String>()
    val failure = ResolutionFailure.Missing(key, emptyList())
    val scope = ScopeKey("session")
    val id = UuidV7.parse("01890a5d-ac96-774b-bcce-b302099a8057")
    val tick = 1.milliseconds
    repeat(calls) {
        log.started(Profile.DEFAULT, definitions = 3, elapsed = tick)
        log.created(key, Lifetime.Single, tick)
        log.scopeOpened(scope, id)
        log.resolutionFailed(failure)
        log.disposalFailed(key)
        log.closed(failures = 1, elapsed = tick)
    }
}

class LoggingCostTest : FunSpec({
    test("a disabled level costs one level check per record and allocates nothing") {
        val logger = DisabledLogger()
        val failures = Counter()
        val log = ContainerLog(logger, ContainerName("root"), platformReentry()) { failures.increment() }
        val allocated = allocatedBy { calls ->
            logger.checks = 0L
            runAll(log, calls)
        }
        logger.checks shouldBe CALLS * RECORDS_PER_CALL
        logger.emitted shouldBe 0L
        failures.count shouldBe 0
        allocated shouldBeLessThan BUDGET_BYTES
    }

    test("Logger.None allocates nothing") {
        val log = ContainerLog(Logger.None, ContainerName("root"), platformReentry()) { }
        val allocated = allocatedBy { calls -> runAll(log, calls) }
        allocated shouldBeLessThan BUDGET_BYTES
    }
})
