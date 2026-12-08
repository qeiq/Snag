package io.github.qeiq.snag

import io.github.qeiq.snag.error.SnagBlockedUrlException
import io.github.qeiq.snag.error.SnagHttpException
import io.github.qeiq.snag.error.SnagUnsupportedContentException
import io.github.qeiq.snag.model.LinkContentType
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SnagFetchTest {

    @Test
    fun fetchesAndParsesHtmlFromMockEngine() = runTest {
        val mockEngine = MockEngine { request ->
            assertEquals("https://www.youtube.com/watch?v=abc123", request.url.toString())
            respond(
                content = """
                    <html>
                    <head>
                        <meta property="og:title" content="Kotlin Multiplatform Demo" />
                        <meta property="og:description" content="Watch this demo." />
                        <meta property="og:image" content="https://i.ytimg.com/vi/abc123/hqdefault.jpg" />
                    </head>
                    </html>
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "text/html; charset=utf-8"),
            )
        }

        val snag = Snag {
            httpClient = HttpClient(mockEngine)
        }

        val metadata = snag.fetch("https://www.youtube.com/watch?v=abc123")

        assertEquals("Kotlin Multiplatform Demo", metadata.title)
        assertEquals("Watch this demo.", metadata.description)
        assertEquals("https://i.ytimg.com/vi/abc123/hqdefault.jpg", metadata.imageUrl)
        assertEquals(LinkContentType.VIDEO, metadata.contentType)
    }

    @Test
    fun fallsBackAcrossUserAgentsUntilUsableMetadataIsReturned() = runTest {
        val seenAgents = mutableListOf<String>()
        val mockEngine = MockEngine { request ->
            val agent = request.headers[HttpHeaders.UserAgent].orEmpty()
            seenAgents += agent

            when (agent) {
                UserAgents.WHATSAPP -> respond(
                    content = "Forbidden",
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )
                UserAgents.FACEBOOK_BOT -> respond(
                    content = "<html><head></head><body>Empty shell</body></html>",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )
                else -> respond(
                    content = """
                        <html>
                        <head>
                            <meta property="og:title" content="Recovered via Fallback UA" />
                        </head>
                        </html>
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "text/html"),
                )
            }
        }

        val snag = Snag {
            httpClient = HttpClient(mockEngine)
            userAgents = listOf(UserAgents.WHATSAPP, UserAgents.FACEBOOK_BOT, UserAgents.TWITTER_BOT)
        }

        val metadata = snag.fetch("https://example.com/protected")

        assertEquals("Recovered via Fallback UA", metadata.title)
        assertEquals(
            listOf(UserAgents.WHATSAPP, UserAgents.FACEBOOK_BOT, UserAgents.TWITTER_BOT),
            seenAgents,
        )
    }

    @Test
    fun rejectsNonHtmlContentTypesImmediately() = runTest {
        var requestCount = 0
        val mockEngine = MockEngine {
            requestCount++
            respond(
                content = """{"status":"ok"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val snag = Snag {
            httpClient = HttpClient(mockEngine)
        }

        assertFailsWith<SnagUnsupportedContentException> {
            snag.fetch("https://example.com/api.json")
        }
        assertEquals(1, requestCount)
    }

    @Test
    fun blocksDisallowedUrlsBeforeMakingNetworkRequest() = runTest {
        var requestCount = 0
        val mockEngine = MockEngine {
            requestCount++
            respond("<html></html>", HttpStatusCode.OK)
        }

        val snag = Snag {
            httpClient = HttpClient(mockEngine)
            urlFilter = { url -> !url.contains("blocked.example.com") }
        }

        assertFailsWith<SnagBlockedUrlException> {
            snag.fetch("https://blocked.example.com/item")
        }
        assertNull(snag.fetchOrNull("https://blocked.example.com/item"))
        assertEquals(0, requestCount)
    }

    @Test
    fun throwsSnagHttpExceptionWhenAllAgentsFailWithHttpError() = runTest {
        val mockEngine = MockEngine {
            respond(
                content = "Not Found",
                status = HttpStatusCode.NotFound,
                headers = headersOf(HttpHeaders.ContentType, "text/html"),
            )
        }

        val snag = Snag {
            httpClient = HttpClient(mockEngine)
            userAgent(UserAgents.CHROME_DESKTOP)
        }

        val error = assertFailsWith<SnagHttpException> {
            snag.fetch("https://example.com/missing")
        }
        assertEquals(404, error.statusCode)
    }

    @Test
    fun appliesUrlTransformAndRespectsMaxBytes() = runTest {
        var requestedUrl = ""
        val mockEngine = MockEngine { request ->
            requestedUrl = request.url.toString()
            val padding = " ".repeat(2048)
            respond(
                content = "<html><head><title>Proxied Page</title></head><body>$padding</body></html>",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "text/html"),
            )
        }

        val snag = Snag {
            httpClient = HttpClient(mockEngine)
            maxBytes = 256
            urlTransform = { target -> "https://proxy.example.com/?url=$target" }
        }

        val result = snag.fetchCatching("https://example.com/page")

        assertTrue(result.isSuccess)
        assertEquals("https://proxy.example.com/?url=https://example.com/page", requestedUrl)
        assertEquals("Proxied Page", result.getOrThrow().title)
        assertEquals("https://example.com/page", result.getOrThrow().finalUrl)
    }
}
