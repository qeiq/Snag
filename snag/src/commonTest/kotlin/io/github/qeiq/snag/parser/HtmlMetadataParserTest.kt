package io.github.qeiq.snag.parser

import io.github.qeiq.snag.model.LinkContentType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HtmlMetadataParserTest {

    private val parser = HtmlMetadataParser()

    @Test
    fun extractsOpenGraphMetadataAndResolvesRelativeUrls() {
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
                <title>Fallback Title</title>
                <meta property="og:title" content="Snag KMP Library" />
                <meta property="og:description" content="Multiplatform link metadata fetcher." />
                <meta property="og:image" content="/assets/preview.png" />
                <meta property="og:site_name" content="Snag Docs" />
                <meta property="og:type" content="article" />
                <meta property="og:url" content="https://example.com/snag" />
                <meta name="author" content="qeiq" />
                <meta name="theme-color" content="#0F172A" />
                <link rel="icon" href="/favicon.ico" />
            </head>
            <body></body>
            </html>
        """.trimIndent()

        val metadata = parser.parse(
            html = html,
            url = "https://example.com/snag?ref=test",
            finalUrl = "https://example.com/snag",
        )

        assertEquals("https://example.com/snag?ref=test", metadata.url)
        assertEquals("https://example.com/snag", metadata.finalUrl)
        assertEquals("Snag KMP Library", metadata.title)
        assertEquals("Multiplatform link metadata fetcher.", metadata.description)
        assertEquals("https://example.com/assets/preview.png", metadata.imageUrl)
        assertEquals("https://example.com/favicon.ico", metadata.faviconUrl)
        assertEquals("Snag Docs", metadata.siteName)
        assertEquals(LinkContentType.ARTICLE, metadata.contentType)
        assertEquals("article", metadata.mediaType)
        assertEquals("qeiq", metadata.author)
        assertEquals("#0F172A", metadata.themeColor)
    }

    @Test
    fun fallsBackToLargeBodyImageWhenMetaImageMissing() {
        val html = """
            <html>
            <head>
                <title>Gallery Post</title>
                <meta name="description" content="A page with no OG image." />
            </head>
            <body>
                <img src="/tiny-spacer.png" width="16" height="16" />
                <img src="/uploads/banner.jpg" width="800" height="450" />
            </body>
            </html>
        """.trimIndent()

        val metadata = parser.parse(
            html = html,
            url = "https://example.com/gallery",
            finalUrl = "https://example.com/gallery",
        )

        assertEquals("Gallery Post", metadata.title)
        assertEquals("https://example.com/uploads/banner.jpg", metadata.imageUrl)
    }

    @Test
    fun respectsFallbackImageToIconSettingAndSanitizesLiteralNull() {
        val html = """
            <html>
            <head>
                <meta property="og:title" content="null" />
                <title>Actual Title</title>
                <link rel="apple-touch-icon" href="/apple-icon.png" />
            </head>
            </html>
        """.trimIndent()

        val withFallback = HtmlMetadataParser(fallbackImageToIcon = true).parse(
            html = html,
            url = "https://example.com",
            finalUrl = "https://example.com",
        )
        val withoutFallback = HtmlMetadataParser(fallbackImageToIcon = false).parse(
            html = html,
            url = "https://example.com",
            finalUrl = "https://example.com",
        )

        assertEquals("Actual Title", withFallback.title)
        assertEquals("https://example.com/apple-icon.png", withFallback.imageUrl)
        assertEquals("https://example.com/apple-icon.png", withFallback.faviconUrl)
        assertNull(withoutFallback.imageUrl)
        assertEquals("https://example.com/apple-icon.png", withoutFallback.faviconUrl)
    }
}
