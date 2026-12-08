# AGENTS.md — Snag

Guidelines and architectural conventions for AI coding agents and contributors working on **Snag**, a Kotlin Multiplatform (KMP) link metadata fetcher and HTML parser.

## Project Goals

- Provide a clean, lightweight, idiomatic Kotlin Multiplatform library for extracting link preview metadata (title, description, image, favicon, site name, canonical URL, author, theme color, and content classification) across **all KMP targets**:
  - Android (`com.android.kotlin.multiplatform.library`)
  - JVM (Desktop & Server)
  - Apple (`iosArm64`, `iosSimulatorArm64`, `macosArm64`, `tvosArm64`, `tvosSimulatorArm64`, `watchosArm64`, `watchosSimulatorArm64`)
  - Web (`js` & `wasmJs` — browser and Node.js)
  - Linux Native (`linuxX64`, `linuxArm64`)
  - Windows Native (`mingwX64`)
- Keep **100% of library logic in `commonMain`** so every platform target shares the exact same tested implementation.

## Module & Package Architecture

Every package under `snag/src/commonMain/kotlin/io/github/qeiq/snag/` has a single, clear responsibility:

```text
io.github.qeiq.snag/
├── Snag.kt                         # Public entry point (fetch, fetchOrNull, fetchCatching, parse, close)
├── SnagConfig.kt                   # DSL configuration (httpClient, userAgents, headers, filters, parsers)
├── UserAgents.kt                   # Curated User-Agent presets and ordered fallback chain
├── model/
│   ├── LinkMetadata.kt             # Immutable extracted metadata model
│   └── LinkContentType.kt          # Enum: WEBPAGE, PROFILE, VIDEO, IMAGE, AUDIO, ARTICLE
├── error/
│   └── SnagException.kt            # Exception hierarchy (Http, UnsupportedContent, BlockedUrl)
├── network/
│   ├── LinkFetcher.kt              # FetchResponse + LinkFetcher interface
│   └── KtorLinkFetcher.kt          # Ktor implementation (bounded streaming reads, content-type check)
├── parser/
│   ├── MetadataParser.kt           # Extensible HTML -> LinkMetadata interface
│   ├── HtmlMetadataParser.kt       # Default Ksoup parser combining extractors + classifier
│   └── HtmlExtractors.kt           # Single-responsibility tag extractors (OG, Twitter, HTML, large <img>)
├── classifier/
│   ├── ContentTypeClassifier.kt    # Link classification interface
│   └── DefaultContentTypeClassifier.kt # URL pattern + og:type classification rules
└── url/
    └── UrlResolver.kt              # Pure KMP URL normalization, decoding, and relative resolution
```

## Coding & Architecture Rules

1. **Pure `commonMain` Only:**
   - Never use JVM-only APIs (`java.net.*`, `java.io.*`, `Jsoup`, `OkHttp`) in `commonMain`.
   - Use **Ktor Client** (`io.ktor.*`), **Ksoup** (`com.fleeksoft.ksoup.*`), **kotlinx-coroutines**, and Kotlin stdlib.
   - Avoid `expect`/`actual` unless strictly unavoidable; platform HTTP engines are wired via Ktor's per-target dependencies in `snag/build.gradle.kts`.
2. **Explicit API Mode:**
   - `kotlin { explicitApi() }` is enforced in `snag/build.gradle.kts`.
   - Every public type, constructor, property, and function must declare `public` and explicit return types.
   - Keep implementation details `internal` or `private`.
3. **Clean Separation & Readability:**
   - Keep classes small, focused, and cohesive. Put new extraction logic in `parser/`, new URL rules in `classifier/`, and new URL helpers in `url/`.
   - Prefer immutable data classes, enums over integer constants, and constructor injection of interfaces (`LinkFetcher`, `MetadataParser`, `ContentTypeClassifier`) for effortless testing.
4. **Networking, Resilience & Coroutines:**
   - Never swallow `kotlinx.coroutines.CancellationException` — always rethrow it before catching general `Throwable`.
   - If the caller passes a custom `HttpClient`, `Snag.close()` must **never** close it.
   - Preserve bounded response reads (`maxBytes` via `ByteReadChannel.readRemaining(limit)`) and HTML `Content-Type` checks.
   - Preserve the ordered User-Agent fallback loop in `Snag.fetch()` so sites that block one crawler UA automatically fall back to the next until `metadata.hasPreviewContent` is true.
   - Preserve `urlTransform` (Web CORS proxy support) and `urlFilter` (caller-controlled domain/platform allow/deny filtering).
5. **Testing Standards:**
   - Every layer has dedicated offline tests in `snag/src/commonTest/kotlin/io/github/qeiq/snag/`.
   - Use Ktor's `MockEngine` (`ktor-client-mock`) for all default unit tests — never rely on live external websites in `commonTest`.
   - Opt-in live network smoke tests live in `snag/src/liveTest/kotlin/io/github/qeiq/snag/` (compiled only when `-Psnag.liveTests=true` is passed) and run across all platforms (including iOS Simulator) via `.github/workflows/live-tests.yml`.
   - Every new feature, extraction fallback, classifier rule, or bug fix must add or update unit tests in `commonTest`.

## Build & Test Commands

Host-incompatible Kotlin/Native targets are skipped automatically (`kotlin.native.ignoreDisabledTargets=true`) and verified across OS runners in CI.

```bash
# Run host tests locally (use .\gradlew.bat on Windows)
./gradlew :snag:jvmTest :snag:testAndroidHostTest :snag:jsNodeTest :snag:wasmJsNodeTest

# Fast inner-loop test run
./gradlew :snag:jvmTest

# Publish locally to ~/.m2/repository
./gradlew :snag:publishToMavenLocal
```

### CI Verification (`.github/workflows/ci.yml`)
- `ubuntu-latest`: `:snag:jvmTest`, `:snag:testAndroidHostTest`, `:snag:linuxX64Test`, `:snag:compileKotlinLinuxArm64`, `:snag:jsNodeTest`, `:snag:wasmJsNodeTest`
- `macos-latest`: `:snag:iosSimulatorArm64Test`, `:snag:macosArm64Test`, `:snag:compileKotlinIosArm64`, `:snag:compileKotlinTvosArm64`, `:snag:compileKotlinWatchosArm64`
- `windows-latest`: `:snag:mingwX64Test`

## Dependencies & Publishing

- Centralize all versions in `gradle/libs.versions.toml`.
- Before adding any `commonMain` dependency, verify on Maven Central that it publishes artifacts for every target in `snag/build.gradle.kts`.
- Maven Central publishing is configured with `com.vanniktech.maven.publish` using coordinates and POM metadata from `gradle.properties`, triggered on `v*` git tags via `.github/workflows/publish.yml` on `macos-latest`.
