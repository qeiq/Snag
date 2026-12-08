package io.github.qeiq.snag.parser

import com.fleeksoft.ksoup.Ksoup
import io.github.qeiq.snag.classifier.ContentTypeClassifier
import io.github.qeiq.snag.classifier.DefaultContentTypeClassifier
import io.github.qeiq.snag.model.LinkMetadata

/**
 * Default [MetadataParser] implementation backed by Ksoup.
 *
 * Extraction priority:
 * 1. Open Graph (`og:*`)
 * 2. Twitter Card (`twitter:*`)
 * 3. Standard HTML `<title>`, `<meta>`, `<link>`, and content `<img>` fallbacks
 */
public class HtmlMetadataParser(
    private val classifier: ContentTypeClassifier = DefaultContentTypeClassifier(),
    private val fallbackImageToIcon: Boolean = true,
) : MetadataParser {

    override fun parse(
        html: String,
        url: String,
        finalUrl: String,
    ): LinkMetadata {
        val document = Ksoup.parse(html = html, baseUri = finalUrl)
        val mediaType = HtmlExtractors.extractMediaType(document)
        val canonicalUrl = HtmlExtractors.extractCanonicalUrl(document, finalUrl)

        return LinkMetadata(
            url = url,
            finalUrl = canonicalUrl,
            title = HtmlExtractors.extractTitle(document),
            description = HtmlExtractors.extractDescription(document),
            imageUrl = HtmlExtractors.extractImageUrl(
                document = document,
                baseUrl = finalUrl,
                fallbackToIcon = fallbackImageToIcon,
            ),
            faviconUrl = HtmlExtractors.extractFaviconUrl(document, finalUrl),
            siteName = HtmlExtractors.extractSiteName(document),
            contentType = classifier.classify(url = finalUrl, ogType = mediaType),
            mediaType = mediaType,
            author = HtmlExtractors.extractAuthor(document),
            themeColor = HtmlExtractors.extractThemeColor(document),
        )
    }
}
