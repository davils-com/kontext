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
import com.davils.kontext.core.extension.Retention
import com.davils.kontext.core.fixture.DisabledLogger
import com.davils.kontext.core.fixture.EnglishGreeter
import com.davils.kontext.core.fixture.Failing
import com.davils.kontext.core.fixture.Greeter
import com.davils.kontext.core.fixture.HELLO
import com.davils.kontext.core.fixture.SESSION
import com.davils.kontext.core.fixture.Service
import com.davils.kontext.core.fixture.ThrowingLogger
import com.davils.kontext.core.fixture.containerOf
import com.davils.kontext.testing.FailingContainerSink
import com.davils.kontext.testing.LoggedRecord
import com.davils.kontext.testing.RecordingLogger
import com.davils.kore.kheck.LogLevel
import com.davils.kore.kheck.Logger
import com.davils.kore.kheck.LoggerName
import com.davils.kore.kheck.record.LogEvent
import com.davils.kore.kheck.record.LogValue
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.yield
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

private val app: Module = module("app") {
    single<Greeter> { EnglishGreeter() }
    factory { Service(get()) }
    scope(SESSION) { factory { "session" } }
}

private val CORE: LoggerName = LoggerName("kontext.core")
private const val SECRET: String = "s3cr3t-value"
private const val STARTED: String = "The container started"
private const val SINK_REFUSED: String =
    "A sink or the event bus of the container refused an event; later refusals are only counted"
private const val CREATED: String = "The container created an instance"
private const val FAILED: String = "A resolution failed"
private const val CHILD: String = "child"
private const val EXTRA: String = "extra"
private const val MODULES: String = "modules"
private const val ROOT_DEFINITIONS: Long = 3L

private fun RecordingLogger.messages(): List<String> = records.map { record -> record.message }

private fun RecordingLogger.single(message: String): LoggedRecord =
    records.single { record -> record.message == message }

private fun LoggedRecord.text(field: String): String? = (fields[field] as? LogValue.Text)?.value

class LoggingTest : FunSpec({
    context("the logger of a container") {
        test("hears the lifecycle below kontext.core, named after the container") {
            val logger = RecordingLogger()
            val container = containerOf(app) { this.logger = logger }

            container.get<Service>()
            container.openScope(SESSION).close()
            shouldThrow<ResolutionException> { container.get<Int>() }
            container.child { }
            container.close()

            logger.messages().distinct() shouldContainExactlyInAnyOrder listOf(
                STARTED,
                CREATED,
                "The container opened a scope",
                "The container closed a scope",
                FAILED,
                "The container opened a child",
                "The container is closing",
                "The container closed",
            )
            logger.records.map { record -> record.logger }.distinct() shouldBe listOf(CORE)
            val started = logger.records.first()
            started.level shouldBe LogLevel.Info
            started.text("container") shouldBe "root"
            started.text("profile") shouldBe Profile.DEFAULT.value
            started.fields["definitions"] shouldBe LogValue.Integer(ROOT_DEFINITIONS)
            val failed = logger.single(FAILED)
            failed.level shouldBe LogLevel.Warn
            failed.text("reason") shouldBe "missing"
            failed.text("key") shouldBe DefinitionKey.of<Int>().toString()
            val created = logger.records.first { record -> record.message == CREATED }
            created.level shouldBe LogLevel.Debug
            logger.single("The container opened a child").text(CHILD) shouldBe CHILD
        }

        test("names loaded and unloaded modules and failing extensions") {
            val logger = RecordingLogger()
            val container = containerOf {
                this.logger = logger
                extensions(Failing())
            }
            val handle = container.load(module(EXTRA) { single<Greeter> { EnglishGreeter() } }, eager = true)
            handle.unload()
            container.close()

            logger.single("The container loaded modules").text(MODULES) shouldBe EXTRA
            logger.single("The container unloaded modules").text(MODULES) shouldBe EXTRA
            logger.records.count { record -> record.message == "An extension of the container failed" } shouldBe 2
        }

        test("warns about a close function that fails when its instance expires, without its message") {
            val logger = RecordingLogger()
            val time = TestTimeSource()
            val context = currentCoroutineContext()
            val container = containerOf(
                module("app") {
                    single<Greeter>(retention = Retention.expireAfter(1.seconds), close = { error(SECRET) }) {
                        EnglishGreeter()
                    }
                },
            ) {
                this.logger = logger
                timeSource = time
                coroutineContext = context
            }
            container.get<Greeter>()

            time += 2.seconds
            container.get<Greeter>()
            yield()

            val failed = logger.single("A close function of the container failed")
            failed.level shouldBe LogLevel.Warn
            failed.text("key") shouldBe DefinitionKey.of<Greeter>().toString()
            logger.records.toString() shouldNotContain SECRET
            container.close()
        }

        test("warns once when a sink fails and only counts later failures") {
            val logger = RecordingLogger()
            val container = containerOf(app) {
                this.logger = logger
                sink = FailingContainerSink()
            }

            container.get<Greeter>().greet() shouldBe HELLO
            container.close()

            container.rejectedEvents shouldBeGreaterThan 2L
            logger.messages().count { message -> message == SINK_REFUSED } shouldBe 1
        }

        test("warns when a container closes with failures") {
            val logger = RecordingLogger()
            val failing = module("app") { single<Greeter>(close = { error(SECRET) }) { EnglishGreeter() } }
            val container = containerOf(failing) { this.logger = logger }
            container.get<Greeter>()
            container.close()

            logger.single("The container closed").level shouldBe LogLevel.Warn
        }

        test("is inherited by a child") {
            val logger = RecordingLogger()
            val container = containerOf { this.logger = logger }

            val child = container.child { }

            child.logger("app").name shouldBe LoggerName("app")
            logger.records.count { record -> record.text("container") == CHILD } shouldBe 1
            container.close()
        }
    }

    context("a logger that resolves from its own container") {
        test("is not called again while it runs on the same thread") {
            val recording = RecordingLogger()
            val owner = arrayOfNulls<Container>(1)
            val reentering = object : Logger by recording {
                override fun emit(level: LogLevel, event: LogEvent) {
                    recording.emit(level, event)
                    owner[0]?.let { container -> shouldThrow<ResolutionException> { container.get<Int>() } }
                }

                override fun child(name: String): Logger = this
            }
            val container = containerOf(app) { logger = reentering }
            owner[0] = container

            shouldThrow<ResolutionException> { container.get<Int>() }

            recording.records.count { record -> record.message == FAILED } shouldBe 1
            container.rejectedEvents shouldBe 0L
            container.close()
        }
    }

    context("logger") {
        test("hands out children of the logger of the container") {
            val logger = RecordingLogger()
            val container = containerOf { this.logger = logger }

            container.logger("app.payments").name shouldBe LoggerName("app.payments")
            container.logger<Service>().name shouldBe LoggerName.of(Service::class)
            container.close()
        }

        test("hands out Logger.None without a logger") {
            val container = containerOf()

            container.logger("app") shouldBe Logger.None
            container.close()
        }
    }

    context("a disabled level") {
        test("asks the logger once per record and builds nothing") {
            val logger = DisabledLogger()
            val container = containerOf(app) { this.logger = logger }

            container.get<Service>()
            container.close()

            logger.checks shouldBeGreaterThan 0L
            logger.emitted shouldBe 0L
            container.rejectedEvents shouldBe 0L
        }
    }

    context("a logger that throws") {
        listOf(ThrowingLogger.IS_ENABLED, ThrowingLogger.EMIT).forEach { step ->
            test("in $step changes nothing and is counted as a rejected event") {
                val container = containerOf(app) { logger = ThrowingLogger(step) }

                container.get<Service>().greeter.greet() shouldBe HELLO
                val report = container.close()

                report.isClean shouldBe true
                container.rejectedEvents shouldBeGreaterThan 0L
            }
        }

        test("in child leaves the container without a log") {
            val container = containerOf(app) { logger = ThrowingLogger(ThrowingLogger.CHILD) }

            container.get<Greeter>().greet() shouldBe HELLO
            container.close().isClean shouldBe true

            container.rejectedEvents shouldBe 0L
        }
    }
})
