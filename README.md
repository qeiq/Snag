# Snag

A clean, lightweight **Kotlin Multiplatform (KMP)** library for fetching and parsing link preview metadata across Android, iOS, macOS, tvOS, watchOS, JVM, JS, Wasm, Linux, and Windows.

## Features

- **100% `commonMain` core** powered by [Ktor Client](https://ktor.io/) and [Ksoup](https://github.com/fleeksoft/ksoup)
- **Multi-User-Agent fallback**: automatically rotates through curated crawler and browser User-Agents until usable preview metadata is extracted
- **Smart content classification**: classifies links into `WEBPAGE`, `PROFILE`, `VIDEO`, `IMAGE`, `AUDIO`, and `ARTICLE` using URL rules and Open Graph signals
- **Rich metadata extraction**: Open Graph (`og:*`) → Twitter Cards (`twitter:*`) → standard HTML tags → large body `<img>` → optional icon fallback, with automatic relative URL resolution
- **Safe, bounded fetching**: validates HTML `Content-Type` and caps downloaded bytes (`maxBytes`) via streaming channels
- **Flexible configuration**: bring your own `HttpClient`, add custom headers, filter restricted URLs (`urlFilter`), route Web requests through a CORS proxy (`urlTransform`), or plug in custom `MetadataParser` / `ContentTypeClassifier` / `LinkFetcher` implementations
- **Offline HTML parsing**: parse raw HTML strings without making network requests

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
    maxBytes = 256 * 1024
    fallbackImageToIcon = true
    userAgents = listOf(UserAgents.WHATSAPP, UserAgents.TWITTER_BOT, UserAgents.CHROME_DESKTOP)
    headers["X-Custom-Header"] = "value"

    // Optional: block specific domains or restricted platforms before any network request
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

All library logic lives in `snag/src/commonMain`. GitHub Actions (`.github/workflows/ci.yml`) runs verification on pushes to `main` and all pull requests across:

- **Linux**: JVM, Android host, JS (Node), WasmJs (Node), Linux Native (`x64` tests + `arm64` compilation)
- **macOS**: iOS Simulator (`iosSimulatorArm64Test`), macOS (`macosArm64Test`), and iOS/tvOS/watchOS device compilation
- **Windows**: MinGW Native (`mingwX64Test`)

### Running Tests Locally

```bash
# macOS / Linux
./gradlew :snag:jvmTest :snag:testAndroidHostTest :snag:jsNodeTest :snag:wasmJsNodeTest

# Windows
.\gradlew.bat :snag:jvmTest :snag:testAndroidHostTest :snag:jsNodeTest :snag:wasmJsNodeTest :snag:mingwX64Test
```

## Publishing to Maven Central

1. Update `GROUP`, `VERSION_NAME`, and `POM_*` in `gradle.properties`.
2. Configure these GitHub repository secrets:
   - `MAVEN_CENTRAL_USERNAME`
   - `MAVEN_CENTRAL_PASSWORD`
   - `SIGNING_IN_MEMORY_KEY`
   - `SIGNING_IN_MEMORY_KEY_ID`
   - `SIGNING_IN_MEMORY_KEY_PASSWORD`
3. Push a release tag (`git tag v0.1.0 && git push origin v0.1.0`) to build and publish all targets from `macos-latest`.

## License

Apache License 2.0 — see [LICENSE](LICENSE).
