package io.github.qeiq.snag.parser

import com.fleeksoft.ksoup.nodes.Document
import io.github.qeiq.snag.url.UrlResolver

/**
 * Focused, single-responsibility HTML metadata extractors backed by Ksoup.
 */
internal object HtmlExtractors {

    private const val MIN_FALLBACK_IMAGE_DIMENSION = 200

    fun extractTitle(document: Document): String? = firstSanitized(
        { document.metaProperty("og:title") },
        { document.metaName("twitter:title") },
        { document.title() },
    )

    fun extractDescription(document: Document): String? = firstSanitized(
        { document.metaProperty("og:description") },
        { document.metaName("twitter:description") },
        { document.metaName("description") },
    )

    fun extractImageUrl(
        document: Document,
        baseUrl: String,
        fallbackToIcon: Boolean,
    ): String? {
        val rawCandidate = firstSanitized(
            { document.metaProperty("og:image:secure_url") },
            { document.metaProperty("og:image") },
            { document.metaName("twitter:image") },
            { document.metaName("twitter:image:src") },
            { document.selectFirst("meta[itemprop=image]")?.attr("content") },
            { document.metaName("image") },
            { document.linkHref("link[rel=image_src]") },
            { document.firstLargeImageSrc() },
        ) ?: if (fallbackToIcon) extractFaviconRaw(document) else null

        return rawCandidate?.let { UrlResolver.resolve(it, baseUrl) }
    }

    fun extractFaviconUrl(
        document: Document,
        baseUrl: String,
    ): String? = extractFaviconRaw(document)?.let { UrlResolver.resolve(it, baseUrl) }

    fun extractSiteName(document: Document): String? = firstSanitized(
        { document.metaProperty("og:site_name") },
        { document.metaName("application-name") },
    )

    fun extractMediaType(document: Document): String? = firstSanitized(
        { document.metaProperty("og:type") },
    )

    fun extractAuthor(document: Document): String? = firstSanitized(
        { document.metaName("author") },
        { document.metaProperty("article:author") },
    )

    fun extractThemeColor(document: Document): String? = firstSanitized(
        { document.metaName("theme-color") },
    )

    fun extractCanonicalUrl(
        document: Document,
        baseUrl: String,
    ): String {
        val raw = firstSanitized(
            { document.metaProperty("og:url") },
            { document.linkHref("link[rel=canonical]") },
        )
        return raw?.let { UrlResolver.resolve(it, baseUrl) } ?: baseUrl
    }

    private fun extractFaviconRaw(document: Document): String? = firstSanitized(
        { document.linkHref("link[rel~=apple-touch-icon]") },
        { document.linkHref("link[rel~=shortcut icon]") },
        { document.linkHref("link[rel=icon]") },
        { document.linkHref("link[rel~=icon]") },
    )

    private fun Document.firstLargeImageSrc(): String? =
        select("img[src][width][height]")
            .firstOrNull { element ->
                val width = element.attr("width").toIntOrNull() ?: 0
                val height = element.attr("height").toIntOrNull() ?: 0
                val src = element.attr("src").trim()
                width >= MIN_FALLBACK_IMAGE_DIMENSION &&
                    height >= MIN_FALLBACK_IMAGE_DIMENSION &&
                    src.isNotEmpty() &&
                    !src.startsWith("data:", ignoreCase = true)
            }
            ?.attr("src")

    private fun Document.metaProperty(property: String): String? =
        selectFirst("meta[property=$property]")?.attr("content")

    private fun Document.metaName(name: String): String? =
        selectFirst("meta[name=$name]")?.attr("content")

    private fun Document.linkHref(selector: String): String? =
        selectFirst(selector)?.attr("href")

    private fun firstSanitized(vararg suppliers: () -> String?): String? {
        for (supplier in suppliers) {
            val cleaned = sanitize(supplier())
            if (cleaned != null) return cleaned
        }
        return null
    }

    private fun sanitize(value: String?): String? {
        val trimmed = value?.trim() ?: return null
        if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) {
            return null
        }
        return trimmed
    }
}
