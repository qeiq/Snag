# Error Handling & Best Practices

## Exception Hierarchy

All errors raised by `Snag.fetch()` inherit from `SnagException`:

| Exception | When It Is Thrown | Key Properties |
| :--- | :--- | :--- |
| `SnagBlockedUrlException` | `SnagConfig.urlFilter` returned `false` (no network request made). | `url` |
| `SnagUnsupportedContentException` | Response `Content-Type` is not `text/html` or `application/xhtml+xml` (e.g., `application/json`, `application/pdf`). Immediately stops fallback retries. | `contentType`, `url` |
| `SnagHttpException` | Every User-Agent attempt failed with a non-2xx HTTP status code. | `statusCode`, `url` |
| `SnagException` | Network timeout, DNS/TLS error, or other unexpected failure across all attempts. | `message`, `cause` |

```kotlin
import io.github.qeiq.snag.error.SnagBlockedUrlException
import io.github.qeiq.snag.error.SnagException
import io.github.qeiq.snag.error.SnagHttpException
import io.github.qeiq.snag.error.SnagUnsupportedContentException

try {
    val metadata = snag.fetch(url)
    showCard(metadata)
} catch (e: SnagBlockedUrlException) {
    showBlockedNotice(e.url)
} catch (e: SnagUnsupportedContentException) {
    showPlainLink(e.url) // e.g., PDF or JSON endpoint
} catch (e: SnagHttpException) {
    showRetry("Server returned HTTP ${e.statusCode}")
} catch (e: SnagException) {
    showRetry("Unable to load preview")
}
```

### Coroutine Cancellation Safety

`fetch()`, `fetchOrNull()`, and `fetchCatching()` **never** swallow `kotlinx.coroutines.CancellationException`. Cancelling a screen's `CoroutineScope` (e.g., when navigating away from a chat screen) cancels in-flight requests cleanly.

---

## Production Recommendations

1. **Cache Results:** Link metadata rarely changes minute-to-minute. Wrap `snag.fetch(url)` behind an in-memory LRU cache or local database (Room/SQLDelight) keyed by `UrlResolver.normalize(url)` so scrolling a feed doesn't re-fetch the same URL.
2. **Reuse a Single `Snag` Instance:** Creating a new `Snag()` per request spins up a new HTTP client and connection pool each time. Keep one shared instance and close it on shutdown.
3. **Deduplicate In-Flight Requests:** If the same URL appears twice in a chat or list, coalesce concurrent `fetch(url)` calls via a `Deferred<LinkMetadata>` map.
4. **Testing Your App:** Inject `Snag { httpClient = HttpClient(MockEngine { ... }) }` or a fake `LinkFetcher` in your app's unit tests for instant, offline deterministic tests.
