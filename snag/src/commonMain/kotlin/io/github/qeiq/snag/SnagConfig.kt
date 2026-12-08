package io.github.qeiq.snag

import io.github.qeiq.snag.classifier.ContentTypeClassifier
import io.github.qeiq.snag.classifier.DefaultContentTypeClassifier
import io.github.qeiq.snag.network.LinkFetcher
import io.github.qeiq.snag.parser.MetadataParser
import io.ktor.client.HttpClient

/**
 * Configuration DSL for [Snag].
 */
public class SnagConfig {
    /**
     * Optional custom Ktor [HttpClient]. When `null`, Snag creates and manages a default platform client.
     */
    public var httpClient: HttpClient? = null

    /**
     * Optional custom [LinkFetcher]. When set, overrides the default Ktor fetcher.
     */
    public var fetcher: LinkFetcher? = null

    /**
     * Ordered User-Agent fallback chain tried until usable metadata is found.
     */
    public var userAgents: List<String> = UserAgents.DEFAULT_FALLBACK_CHAIN

    /**
     * Convenience setter for configuring a single User-Agent instead of a fallback chain.
     */
    public fun userAgent(value: String) {
        userAgents = listOf(value)
    }

    /**
     * `Accept-Language` header sent with metadata requests.
     */
    public var acceptLanguage: String = "en-US,en;q=0.9"

    /**
     * Additional HTTP headers appended to every request.
     */
    public val headers: MutableMap<String, String> = mutableMapOf()

    /**
     * Request, connect, and socket timeout in milliseconds for the default [HttpClient].
     */
    public var timeoutMillis: Long = 10_000L

    /**
     * Maximum number of bytes read from the response body to avoid downloading large payloads.
     * Defaults to 2 MiB to accommodate heavy pages (such as app store listings) whose `<head>`
     * metadata appears after large inline stylesheets or scripts.
     */
    public var maxBytes: Int = 2 * 1024 * 1024

    /**
     * Whether HTTP redirects are followed automatically by the default [HttpClient].
     */
    public var followRedirects: Boolean = true

    /**
     * Whether image extraction should fall back to `apple-touch-icon` / favicon when no preview image exists.
     */
    public var fallbackImageToIcon: Boolean = true

    /**
     * Optional URL transformer (useful on JS/Wasm targets to route requests through a CORS proxy).
     */
    public var urlTransform: (String) -> String = { it }

    /**
     * Optional predicate allowing callers to reject restricted or disallowed URLs before any network request.
     * Return `true` to allow the URL, or `false` to reject it with [io.github.qeiq.snag.error.SnagBlockedUrlException].
     */
    public var urlFilter: (String) -> Boolean = { true }

    /**
     * Content type classifier used by the default [io.github.qeiq.snag.parser.HtmlMetadataParser].
     */
    public var classifier: ContentTypeClassifier = DefaultContentTypeClassifier()

    /**
     * Optional custom [MetadataParser]. When `null`, Snag uses [io.github.qeiq.snag.parser.HtmlMetadataParser].
     */
    public var parser: MetadataParser? = null
}
