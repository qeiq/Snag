<p align="center">
  <img src="assets/snag-icon.png" width="160" alt="Snag Logo" />
</p>

<h1 align="center">Snag</h1>

<p align="center">
  A clean, lightweight <strong>Kotlin Multiplatform</strong> link metadata fetcher and HTML parser.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.qeiq/snag">
    <img src="https://img.shields.io/maven-central/v/io.github.qeiq/snag?label=Maven%20Central&color=blue" height="20" alt="Maven Central" />
  </a>
  <a href="https://github.com/qeiq/Snag/actions/workflows/ci.yml">
    <img src="https://github.com/qeiq/Snag/actions/workflows/ci.yml/badge.svg" height="20" alt="CI" />
  </a>
  <img src="https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?logo=kotlin&logoColor=white" height="20" alt="Kotlin 2.5.0" />
  <img src="https://img.shields.io/badge/License-Apache%202.0-blue.svg" height="20" alt="Apache 2.0 License" />
</p>

<p align="center">
  <sub>Android · iOS · macOS · tvOS · watchOS · JVM · JS · Wasm · Linux · Windows</sub>
</p>

---

## Features

- **100% `commonMain` core** powered by [Ktor Client](https://ktor.io/) and [Ksoup](https://github.com/fleeksoft/ksoup)
- **Multi-User-Agent fallback**: rotates through curated crawler and browser User-Agents until usable preview metadata is extracted
- **Smart content classification**: classifies links into `WEBPAGE`, `PROFILE`, `VIDEO`, `IMAGE`, `AUDIO`, and `ARTICLE` using URL rules and Open Graph signals
- **Rich metadata extraction**: Open Graph (`og:*`) → Twitter Cards (`twitter:*`) → standard HTML tags → large body `<img>` → optional icon fallback, with automatic relative URL resolution
- **Safe, bounded fetching**: validates HTML `Content-Type` and caps downloaded bytes (`maxBytes`) via streaming channels
- **Flexible configuration**: bring your own `HttpClient`, add custom headers, filter disallowed URLs (`urlFilter`), route Web requests through a CORS proxy (`urlTransform`), or plug in custom parsers/classifiers
- **Offline HTML parsing**: parse raw HTML strings without making network requests

## Supported Targets

| Platform | Targets | Default Ktor Engine |
| :--- | :--- | :--- |
| **Android** | `android` (minSdk 24) | `ktor-client-okhttp` |
| **JVM** | `jvm` (Java 17+) | `ktor-client-okhttp` |
| **Apple** | `iosArm64`, `iosSimulatorArm64`, `macosArm64`, `tvos*`, `watchos*` | `ktor-client-darwin` |
| **Web** | `js` (Browser & Node), `wasmJs` (Browser & Node) | `ktor-client-js` |
| **Linux** | `linuxX64`, `linuxArm64` | `ktor-client-curl` |
| **Windows** | `mingwX64` | `ktor-client-winhttp` |

## Installation

```kotlin
// Kotlin Multiplatform (commonMain)
implementation("io.github.qeiq:snag:0.1.0")
```

## Documentation

- [Getting Started](docs/getting-started.md) — Installation, quick start, lifecycle, and supported platforms
- [Configuration](docs/configuration.md) — `SnagConfig` DSL, User-Agent fallbacks, custom `HttpClient`, CORS proxy, and URL filtering
- [Parsing & Classification](docs/parsing-and-classification.md) — `LinkMetadata`, extraction priorities, `LinkContentType`, and custom plugins
- [Error Handling & Best Practices](docs/error-handling.md) — Exceptions, cancellation safety, caching, and testing

## Usage

### Basic Fetch

```kotlin
val snag = Snag()

val metadata = snag.fetch("https://example.com/article")
println(metadata.title)
println(metadata.description)
println(metadata.imageUrl)
println(metadata.faviconUrl)
println(metadata.contentType) // LinkContentType.ARTICLE, VIDEO, PROFILE, WEBPAGE, ...
```

Or use safe wrappers:

```kotlin
val metadata: LinkMetadata? = snag.fetchOrNull("https://example.com/article")
val result: Result<LinkMetadata> = snag.fetchCatching("https://example.com/article")
```

### Advanced Configuration

```kotlin
val snag = Snag {
    timeoutMillis = 10_000L
    maxBytes = 2 * 1024 * 1024
    fallbackImageToIcon = true
    userAgents = listOf(UserAgents.WHATSAPP, UserAgents.TWITTER_BOT, UserAgents.CHROME_DESKTOP)
    headers["X-Custom-Header"] = "value"

    // Optional: filter URLs before any network request
    urlFilter = { url -> !url.contains("blocked-domain.example") }

    // Optional: route JS/Wasm browser requests through a CORS proxy
    urlTransform = { url -> "https://proxy.example.com/?url=$url" }
}
```

### Offline HTML Parsing

```kotlin
val metadata = snag.parse(
    html = rawHtml,
    url = "https://example.com/post",
)
```

## Development & Testing

```bash
# macOS / Linux
./gradlew :snag:jvmTest :snag:testAndroidHostTest :snag:jsNodeTest :snag:wasmJsNodeTest

# Windows
.\gradlew.bat :snag:jvmTest :snag:testAndroidHostTest :snag:jsNodeTest :snag:wasmJsNodeTest :snag:mingwX64Test
```

## License

Apache License 2.0 — see [LICENSE](LICENSE).
