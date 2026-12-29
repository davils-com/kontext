# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 2.0.1 - 2026-12-29

### Changed

- **Kontext builds on Kore 3.5.0, konfetti 2.1.2, kollect 3.1.0, kontinuity 3.1.0, Konnect 2.3.0, Knot 4.0.1, kaml 1.3.0,
  krypt 2.1.1, Kreate 5.12.2 and the pipeline of kotlin-workflow 2.2.0.** The API of Kontext is unchanged.
- A build of main and a release no longer wait for a macOS runner, and every target is published from Linux. develop still tests on macOS when a runner is free.

### Fixed

- **`kontext-bom` manages the `-jvm` artifact of every module**, such as `com.davils:kontext-core-jvm`, so a Maven build that
  imports it needs no version of its own for them.

## 2.0.0 - 2026-12-17

### Added

- **Kontext runs on Kotlin/Native.** Every library is built for `linuxX64`, `macosArm64` and `mingwX64` as well. A
  host guards its singles with a pthread mutex and condition of the platform of each operating system, reentered by
  the thread that holds it, and keeps the reentry of a sink or a logger per thread; `NativeConcurrencyTest` races the
  guard, the reentry and a single on real threads. A resolution at `ContainerLimits.MAX_RESOLUTION_DEPTH` needs up
  to 1.25 MiB of stack in a debug binary, more than Windows reserves for the main thread of an executable, so the
  test binary of `mingwX64` reserves 8 MiB, as Linux and macOS give their main thread; SECURITY.md names the stack
  such a chain needs.
- **A container logs through the logging API of Kore.** `ContainerBuilder.logger` takes a `Logger` of `kore-kheck`,
  `Logger.None` by default and inherited by a child. The container logs below `kontext.core`: started and closed
  containers, children and scopes, created instances, loaded and unloaded modules and failed resolutions,
  extensions, close functions and sinks, the last once per container. A record names the container, its profile,
  keys, scopes and modules, never a value, a property or a secret. A disabled level builds no record and allocates
  nothing, and a logger that throws is contained and counted as a rejected event. `Resolver.logger(name)` and
  `logger<T>()` hand out children of that logger.
- **`RecordingLogger` and `LoggedRecord` in `kontext-testing`**, for tests of what a container logs.

### Changed

- **Breaking: `kontext-kheck` is removed.** Kontext depends on the logging API of Kore alone, never on an
  implementation; an application sets the logger of its container and backs it with kheck or another implementation
  of `kore-kheck`. `ModuleBuilder.logging` and `DEFAULT_LOGGING_CLOSE_TIMEOUT` are gone, and `Resolver.logger` takes
  no qualifier.
- **Breaking: `kontext-shutdown` and `kontext-failure` are folded into `kontext-core`.** `Shutdown.adopt` and
  `ContainerCloseException` live in `com.davils.kontext.core.shutdown`, `failures` and `Shutdown.adoptFailures` in
  `com.davils.kontext.core.failure`, with the same phases, task names and timeouts. `kontext-core` depends on
  `knot-shutdown` and `knot-failure` as an API.
- **Built on Kore 3.4.1, konfetti 2.1.1, kollect 3.0.0, kontinuity 3.0.0, Konnect 2.0.0, Knot 4.0.0, kaml 1.2.0 and
  krypt 2.0.0**, with kotlinx-coroutines 1.11.0.
- **Kontext is built with Kotlin 2.5.0, Kreate 5.12.0 and the pipeline of kotlin-workflow 2.1.1**, pinned to its
  released commit `13f8e89a1673009488ddf12e8f926ecccc255b42`, on Gradle 9.9.4. The pipeline runs on Linux, Windows and
  macOS and publishes from macOS, the only host that builds the klibs of every target. Every module is compiled with
  language version 2.5, so a consumer needs a Kotlin compiler that reads the metadata of Kotlin 2.5, and with API
  version 2.4, at which an exhaustive `when` keeps the fallback that the coverage engine recognises. The Wasm tests
  run on Node.js 24.22.1, verified against the `SHASUMS256.txt` of Node.js for every platform.
- **Foreign code that does not suspend runs through `isolated` of Kore.** Kore 3 removed `contained`. A factory, a
  close handler, a sink, a property source, a converter, a retention, a fallback, the tracer and the hooks and name of
  an extension still fail as before, but a `CancellationException` that such code throws is now contained as its
  failure instead of ending the calling coroutine silently. Awaiting the loading of the modules runs through
  `attempted`, which passes on only the cancellation of the calling coroutine.
- **Kontext takes part in the local development of Kreate.** Both settings files apply the settings plugin of Kreate
  and hand its local repository to the `exclusiveContent` of `com.davils`, so a build that `kreateLocalPublish`
  installed replaces a released one while local mode is on. `gradle/verification-metadata.xml` admits such builds by
  the one trust rule for `-local-SNAPSHOT` versions, which the pipeline removes before every CI build.
- **The tool classpaths are raised past their known vulnerabilities.** Jackson is held at 2.23.1 and Guava at
  33.8.0-jre, and lz4-java is substituted by `at.yawk.lz4:lz4-java` 1.16.0 on the classpaths of Detekt.
- **The code follows Kotlin 2.5.0 and Detekt 2.0.0-alpha.8.** The telemetry counts a rejected event without an
  unused result, the tests keep the state their lambdas write in fixtures, and the entries of a `when` with a block
  are braced.

### Migration

- Drop `com.davils:kontext-kheck`, `kontext-shutdown` and `kontext-failure` from the dependencies; `kontext-core`
  holds what the last two held.
- Import `Shutdown.adopt` and `ContainerCloseException` from `com.davils.kontext.core.shutdown`, and `failures` and
  `Shutdown.adoptFailures` from `com.davils.kontext.core.failure`.
- Replace `logging { ... }` with `logger = ...` in the builder of the container, with a `Logger` of `kore-kheck` that
  the application builds, such as the logging of kheck, and close that logging with the application. Import
  `Logger` and its functions from `com.davils.kore.kheck`.
- An application that uses Kontext moves to Kore 3.4.1, konfetti 2.1.1, kollect 3.0.0, kontinuity 3.0.0,
  Konnect 2.0.0, Knot 4.0.0 and a Kotlin compiler that reads the metadata of Kotlin 2.5.

## 1.3.0 - 2026-11-27

### Added

- **`kontext-krypt`, krypt in a container.** `cryptoEnvironment { }` declares the `Environment` of krypt as a single
  with the tracer, the meters and the event bus of the container, so the components krypt builds report next to the
  container. `secret` and `secretOrNull` read a property as a `SecretText` with `Converters.secretText` of krypt; the
  secret, its `toString` and a refused value never show the value.
- **`kontext-kheck`, kheck in a container.** `logging { }` declares a `Logging` of kheck on the time source and the
  event bus of the container, in a scope of its own, which the container flushes and closes within
  `DEFAULT_LOGGING_CLOSE_TIMEOUT` when it closes; a logging that does not close in time fails its close in the
  `CloseReport`. `logger(name)` and `logger<T>()` resolve its loggers.
- **`kontext-failure`, the failure handler of Knot in a container.** `failures { }` declares the `FailureHandler` of
  Knot with the tracer, the meters and the event bus of the container and the `Shutdown` it declares as the target of
  a fatal failure; the container drains it within `DEFAULT_FAILURE_DRAIN_TIMEOUT` and closes it when it closes.
  `Shutdown.adoptFailures` drains it in the drain phase of a shutdown of Knot and closes it in the release phase,
  next to `Shutdown.adopt` of `kontext-shutdown`.

### Changed

- **Built on Knot 1.3.0**, with krypt 1.2.0 and kheck 1.0.1 for the new modules.

## 1.2.0 - 2026-11-27

### Added

- **Kontext builds on kontinuity and Konnect directly.** `kontext-core` depends on `kontinuity-retry` and
  `konnect-internet-protocol`, so resilience and the network types of Davils are part of every container, not an
  extra module.
- **A suspending creation that throws is tried again.** `ContainerBuilder.creationRetry` starts as
  `DEFAULT_CREATION_RETRY`, three attempts with an exponential backoff from 100 milliseconds to 2 seconds and a
  proportional jitter, and is inherited by a child: a suspending single that connects to a service which starts with
  the application waits for it instead of failing the container. The errors of Kontext itself, such as a missing
  definition, are never tried again, an instance created while the container closes is still closed, and
  `creationRetry = null` creates once.
- **The environment of kontinuity of a container.** `Resolver.resilience()` and `ContainerConfiguration.resilience`
  report to the tracer, the meters and the event bus of the container and measure time on its time source, so a retry,
  a circuit breaker or a cache a definition builds reports next to the container.
- **Network properties.** `port`, `portOrNull`, `portRange`, `ipAddress`, `ipAddressOrNull` and `ipNetwork` read a
  property as a `Port`, `PortRange`, `IpAddress` or `IpNetwork` of Konnect, with the constant reasons of its
  converters, which never show the value.

### Changed

- **Built on kontinuity 1.2.0 and Konnect 1.2.0.**

## 1.1.0 - 2026-11-26

### Added

- **`kontext-kaml`, properties from YAML.** `YamlPropertySource.parse(text)` and `properties { yaml(text) }` read the
  single document of a YAML text the application supplies, parsed by kaml within its limits, with nested mappings as
  dotted keys; a sequence, a key that is no property key or a document kaml refuses is refused at once.

### Changed

- **Built with Kreate 5.5.2 and Gradle 9.9.2 on Kore 2.5.0, konfetti 1.1.0, kollect 1.1.0 and Knot 1.2.0**, with the
  version floors of the build tools raised.

## 1.0.0 - 2026-11-25

The first version of Kontext: the dependency injection of kide as an open source library under the Apache License
2.0, for Kotlin on the JVM and on `wasmJs`, built with Kreate 5.4.1 on Kore 2.3.2, kollect 1.0.0, konfetti 1.0.0 and
Knot 1.0.0 and published to `https://repo.davils.com`. It offers what `kide-common-di` offers without a
third-party engine and without anything of kide.

### Added

- **The build** of Kontext with Kreate 5.4.1: one convention plugin per concern, strict dependency locking and
  verification, Detekt with every rule over main and test sources, unit tests on the JVM and Node.js, integration
  tests on the JVM, Kover at 97 %, the API and semver check, Trivy, the standards audit, the assurance gate and JMH
  benchmarks.
- **`kontext-core`**: modules with singles, factories, assisted factories, suspending definitions, constructor
  definitions for 0 to 22 parameters, scopes nested within scopes, scoped and provided definitions, bindings,
  includes, variants per `Profile` and lazy modules; containers with validation of every configuration at once,
  thread-safe and suspending resolution with typed failures and their path, typed parameters, named and typed
  qualifiers, properties from `PropertySource`s, child containers, loading and unloading modules at runtime, runtime
  declarations, scope ids, links and close handlers, coroutine scopes per container and scope, close functions run
  in the reverse order of creation and a `CloseReport`; `ContainerHolder`, the opt-in `GlobalContainer`, components
  with `by inject()`; the `ContainerExtension`, `ResolutionFallback` and `Retention` extension points; `verify { }`
  and `verifyStatically { }`; the `ContainerSink`, the `TextSink`, an event flow, meters of kollect, spans, health and
  events on a konfetti topic, without a log or a file of its own; and Java interop on the JVM.
- **`kontext-environment`**: `EnvironmentPropertySource` and `PropertiesBuilder.environment` over the environment
  variables of Knot.
- **`kontext-shutdown`**: `Shutdown.adopt`, which closes a container in its phase of a shutdown of Knot.
- **`kontext-testing`**: `testContainer { }` and `withTestContainer { }` with replaced modules and declared fakes,
  `TestProfiles`, `RecordingContainerSink`, `FailingContainerSink` and `RecordingTextSink`.
- **`kontext-bom`**: the bill of materials of every module.
