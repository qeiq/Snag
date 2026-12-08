# Configuration

Configure Snag with the `Snag { ... }` DSL backed by `SnagConfig`.

```kotlin
import io.github.qeiq.snag.Snag
import io.github.qeiq.snag.UserAgents

val snag = Snag {
    timeoutMillis = 10_000L
    maxBytes = 2 * 1024 * 1024
    followRedirects = true
    fallbackImageToIcon = true
    acceptLanguage = "en-US,en;q=0.9"
    userAgents = UserAgents.DEFAULT_FALLBACK_CHAIN
    headers["X-App-Client"] = "MyApp/1.0"
}
```

---

## Options Reference

| Property / Function | Default | Description |
| :--- | :--- | :--- |
| `httpClient` | `null` | Supply your own Ktor `HttpClient`. When `null`, Snag creates and owns a platform-backed client. |
| `fetcher` | `null` | Custom `LinkFetcher` implementation (overrides the default Ktor fetcher). |
| `userAgents` | `UserAgents.DEFAULT_FALLBACK_CHAIN` | Ordered list of `User-Agent` strings tried until usable metadata is found. |
| `userAgent(value)` | — | Convenience helper to set a single `User-Agent` instead of a fallback chain. |
| `acceptLanguage` | `"en-US,en;q=0.9"` | `Accept-Language` header sent with every request. |
| `headers` | empty map | Additional HTTP headers appended to every request. |
| `timeoutMillis` | `10_000L` | Request, connect, and socket timeout (ms) for Snag's default `HttpClient`. |
| `maxBytes` | `2 * 1024 * 1024` (2 MiB) | Maximum response bytes read via streaming channels. |
| `followRedirects` | `true` | Automatically follow HTTP redirects in Snag's default `HttpClient`. |
| `fallbackImageToIcon` | `true` | Fall back to `apple-touch-icon` / favicon for `imageUrl` when no preview image exists. |
| `urlTransform` | `{ it }` | Transforms the request URL before fetching (ideal for JS/Wasm CORS proxies). |
| `urlFilter` | `{ true }` | Predicate checked before any network call; returning `false` throws `SnagBlockedUrlException`. |
| `classifier` | `DefaultContentTypeClassifier()` | Custom `ContentTypeClassifier` used by `HtmlMetadataParser`. |
| `parser` | `null` | Custom `MetadataParser` implementation (defaults to `HtmlMetadataParser`). |

---

## Common Patterns

### 1. User-Agent Fallback Chain

Many social platforms serve rich Open Graph tags only to specific crawler User-Agents while blocking others. By default, Snag tries `UserAgents.DEFAULT_FALLBACK_CHAIN` in order:

1. `UserAgents.WHATSAPP`
2. `UserAgents.FACEBOOK_BOT`
3. `UserAgents.TWITTER_BOT`
4. `UserAgents.CHROME_DESKTOP`

Snag stops immediately as soon as a response produces usable preview content (`title` or `description`). To lock to a single User-Agent:

```kotlin
val snag = Snag {
    userAgent("MyBot/1.0 (+https://myapp.example)")
}
```

### 2. Sharing Your Existing Ktor `HttpClient`

If your app already configures an `HttpClient` (with logging, caching, auth, or custom TLS), pass it directly:

```kotlin
val snag = Snag {
    httpClient = myAppHttpClient
}
```

> When `httpClient` is provided, Snag respects that client's timeout and redirect settings and will never close it when `snag.close()` is called.

### 3. Web (`js` / `wasmJs`) CORS Proxy

Browsers block cross-origin `fetch()` calls to arbitrary external websites. On browser targets, use `urlTransform` to route requests through your own backend or serverless proxy while preserving the original URL for metadata resolution:

```kotlin
import io.ktor.http.encodeURLParameter

val snag = Snag {
    urlTransform = { targetUrl ->
        "https://preview-proxy.myapp.com/fetch?url=${targetUrl.encodeURLParameter()}"
    }
}
```

### 4. Blocking Specific Domains or Schemes (`urlFilter`)

Reject restricted domains, private network addresses, or non-HTTPS URLs before any network request is made:

```kotlin
import io.github.qeiq.snag.url.UrlResolver

val blockedHosts = setOf("internal.corp", "localhost", "127.0.0.1")

val snag = Snag {
    urlFilter = { url ->
        val host = UrlResolver.extractHost(url)
        url.startsWith("https://") && host != null && host !in blockedHosts
    }
}
```

### 5. Tuning Response Size (`maxBytes`)

Snag streams only up to `maxBytes` bytes (default **2 MiB**) instead of downloading unbounded files. The 2 MiB default accommodates heavy web apps (such as Google Play listings) whose `<meta>` tags appear after large inline stylesheets. For bandwidth-constrained mobile apps fetching mostly lightweight articles, you can lower it:

```kotlin
val snag = Snag {
    maxBytes = 512 * 1024 // 512 KiB
}
```
