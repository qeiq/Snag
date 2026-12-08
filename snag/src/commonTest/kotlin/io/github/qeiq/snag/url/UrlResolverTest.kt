package io.github.qeiq.snag.url

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UrlResolverTest {

    @Test
    fun normalizesMissingSchemeAndTrimsWhitespace() {
        assertEquals("https://example.com/post", UrlResolver.normalize("  example.com/post  "))
        assertEquals("http://example.com/post", UrlResolver.normalize("http://example.com/post"))
        assertEquals("", UrlResolver.normalize("   "))
    }

    @Test
    fun resolvesRelativeAndProtocolRelativeUrls() {
        val base = "https://example.com/blog/2026/article.html"

        assertEquals(
            "https://cdn.example.com/img.png",
            UrlResolver.resolve("//cdn.example.com/img.png", base),
        )
        assertEquals(
            "https://example.com/assets/hero.jpg",
            UrlResolver.resolve("/assets/hero.jpg", base),
        )
        assertEquals(
            "https://example.com/blog/2026/cover.webp",
            UrlResolver.resolve("cover.webp", base),
        )
        assertEquals(
            "https://other.org/pic.png",
            UrlResolver.resolve("https://other.org/pic.png", base),
        )
    }

    @Test
    fun decodesSafelyAndExtractsHost() {
        assertEquals("https://example.com/hello world", UrlResolver.decode("https://example.com/hello%20world"))
        assertEquals("https://example.com/%ZZ", UrlResolver.decode("https://example.com/%ZZ"))
        assertEquals("github.com", UrlResolver.extractHost("https://GitHub.com/qeiq/Snag"))
        assertNull(UrlResolver.extractHost(""))
    }
}
