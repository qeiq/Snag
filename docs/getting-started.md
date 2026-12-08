# Getting Started

**Snag** is a pure-Kotlin Multiplatform (`commonMain`) library for fetching and parsing link preview metadata across Android, iOS, macOS, tvOS, watchOS, JVM, JS, Wasm, Linux, and Windows.

## Installation

### Kotlin Multiplatform (`build.gradle.kts`)

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.qeiq:snag:0.1.0")
        }
    }
}
```

### Android or JVM Only (`build.gradle.kts`)

```kotlin
dependencies {
    implementation("io.github.qeiq:snag:0.1.0")
}
```

### Version Catalog (`gradle/libs.versions.toml`)

```toml
[versions]
snag = "0.1.0"

[libraries]
snag = { module = "io.github.qeiq:snag", version.ref = "snag" }
```

### Android Permission

Ensure your Android app declares internet access in `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

---

## Quick Start

Create a `Snag` instance and call `fetch()` from any coroutine:

```kotlin
import io.github.qeiq.snag.Snag

val snag = Snag()

suspend fun loadPreview(url: String) {
    val metadata = snag.fetch(url)

    println("Title:       ${metadata.title}")
    println("Description: ${metadata.description}")
    println("Image:       ${metadata.imageUrl}")
    println("Favicon:     ${metadata.faviconUrl}")
    println("Site Name:   ${metadata.siteName}")
    println("Type:        ${metadata.contentType}")
    println("Final URL:   ${metadata.finalUrl}")
}
```

### Safe Wrappers

If you prefer non-throwing calls, use `fetchOrNull()` or `fetchCatching()`. Both preserve structured concurrency by rethrowing `CancellationException`.

```kotlin
// Returns null on any HTTP, content-type, filter, or network error
val metadata = snag.fetchOrNull("https://example.com/article")

// Returns kotlin.Result<LinkMetadata>
snag.fetchCatching("https://example.com/article")
    .onSuccess { meta -> renderPreviewCard(meta) }
    .onFailure { error -> logError(error) }
```

### Lifecycle & Resource Cleanup

`Snag` implements `AutoCloseable`. Reuse a single `Snag` instance across your app (for example, as a singleton or DI-managed dependency) so connection pools are shared, and call `close()` when shutting down:

```kotlin
// One-off usage
Snag().use { snag ->
    val metadata = snag.fetch("https://kotlinlang.org/multiplatform/")
}
```

If you provide your own Ktor `HttpClient` via `SnagConfig.httpClient`, calling `snag.close()` will **not** close your shared client.

---

## Supported Platforms

Snag bundles the native/standard Ktor engine for each target automatically:

| Platform | Targets | Default Ktor Engine |
| :--- | :--- | :--- |
| **Android** | `android` (`minSdk 24`, JVM 17) | `ktor-client-okhttp` |
| **JVM** | `jvm` (JVM 17+) | `ktor-client-okhttp` |
| **iOS** | `iosArm64`, `iosSimulatorArm64` | `ktor-client-darwin` |
| **macOS** | `macosArm64` | `ktor-client-darwin` |
| **tvOS / watchOS** | `tvosArm64`, `tvosSimulatorArm64`, `watchosArm64`, `watchosSimulatorArm64` | `ktor-client-darwin` |
| **Web (JS)** | `js` (Browser & Node.js) | `ktor-client-js` |
| **Web (Wasm)** | `wasmJs` (Browser & Node.js) | `ktor-client-js` |
| **Linux Native** | `linuxX64`, `linuxArm64` | `ktor-client-curl` |
| **Windows Native** | `mingwX64` | `ktor-client-winhttp` |
