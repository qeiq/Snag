package io.github.qeiq.snag

import io.github.qeiq.snag.error.SnagBlockedUrlException
import io.github.qeiq.snag.error.SnagException
import io.github.qeiq.snag.error.SnagUnsupportedContentException
import io.github.qeiq.snag.model.LinkMetadata
import io.github.qeiq.snag.network.KtorLinkFetcher
import io.github.qeiq.snag.network.LinkFetcher
import io.github.qeiq.snag.parser.HtmlMetadataParser
import io.github.qeiq.snag.parser.MetadataParser
import io.github.qeiq.snag.url.UrlResolver
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import kotlinx.coroutines.CancellationException

/**
 * Multiplatform link metadata fetcher and parser.
 *
 * Fetches HTML using an ordered User-Agent fallback strategy, validates response type and size,
 * extracts Open Graph / Twitter Card / HTML metadata, and classifies the link content type.
 */
public class Snag private constructor(
    private val userAgents: List<String>,
    private val urlFilter: (String) -> Boolean,
    private val fetcher: LinkFetcher,
    private val parser: MetadataParser,
    private val ownedClient: HttpClient?,
) : AutoCloseable {

    public constructor(block: SnagConfig.() -> Unit = {}) : this(
        config = SnagConfig().apply(block),
    )

    private constructor(config: SnagConfig) : this(
        config = config,
        ownedClient = if (config.fetcher == null && config.httpClient == null) {
            createDefaultHttpClient(config)
        } else {
            null
        },
    )

    private constructor(
        config: SnagConfig,
        ownedClient: HttpClient?,
    ) : this(
        userAgents = config.userAgents.ifEmpty { listOf(UserAgents.CHROME_DESKTOP) },
        urlFilter = config.urlFilter,
        fetcher = config.fetcher ?: KtorLinkFetcher(
            client = config.httpClient ?: requireNotNull(ownedClient),
            acceptLanguage = config.acceptLanguage,
            extraHeaders = config.headers.toMap(),
            maxBytes = config.maxBytes,
            urlTransform = config.urlTransform,
        ),
        parser = config.parser ?: HtmlMetadataParser(
            classifier = config.classifier,
            fallbackImageToIcon = config.fallbackImageToIcon,
        ),
        ownedClient = ownedClient,
    )

    /**
     * Fetches [url] and extracts its [LinkMetadata].
     *
     * Tries each configured User-Agent in order until usable preview metadata is extracted.
     *
     * @throws SnagBlockedUrlException if [url] is rejected by `SnagConfig.urlFilter`.
     * @throws SnagUnsupportedContentException if the server returns non-HTML content.
     * @throws SnagException if all fetch attempts fail.
     */
    public suspend fun fetch(url: String): LinkMetadata {
        val normalizedUrl = UrlResolver.normalize(url)
        require(normalizedUrl.isNotEmpty()) { "URL must not be blank." }

        if (!urlFilter(normalizedUrl)) {
            throw SnagBlockedUrlException(normalizedUrl)
        }

        var lastParsed: LinkMetadata? = null
        var lastError: Throwable? = null

        for (agent in userAgents) {
            try {
                val response = fetcher.fetch(url = normalizedUrl, userAgent = agent)
                val metadata = parser.parse(
                    html = response.html,
                    url = normalizedUrl,
                    finalUrl = response.finalUrl,
                )
                if (metadata.hasPreviewContent) {
                    return metadata
                }
                lastParsed = metadata
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (unsupported: SnagUnsupportedContentException) {
                throw unsupported
            } catch (error: Throwable) {
                lastError = error
            }
        }

        if (lastParsed != null) {
            return lastParsed
        }

        throw when (val error = lastError) {
            is SnagException -> error
            null -> SnagException("Failed to fetch metadata for $normalizedUrl")
            else -> SnagException("Failed to fetch metadata for $normalizedUrl", error)
        }
    }

    /**
     * Fetches [url] and returns `null` if fetching or parsing fails.
     */
    public suspend fun fetchOrNull(url: String): LinkMetadata? =
        fetchCatching(url).getOrNull()

    /**
     * Fetches [url] and wraps the outcome in a [Result], preserving coroutine cancellation.
     */
    public suspend fun fetchCatching(url: String): Result<LinkMetadata> =
        try {
            Result.success(fetch(url))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            Result.failure(error)
        }

    /**
     * Parses raw [html] directly without performing a network request.
     */
    public fun parse(
        html: String,
        url: String,
        finalUrl: String = url,
    ): LinkMetadata {
        val normalizedUrl = UrlResolver.normalize(url)
        val normalizedFinalUrl = UrlResolver.normalize(finalUrl)
        return parser.parse(
            html = html,
            url = normalizedUrl,
            finalUrl = normalizedFinalUrl,
        )
    }

    override fun close() {
        ownedClient?.close()
    }

    private companion object {
        fun createDefaultHttpClient(config: SnagConfig): HttpClient = HttpClient {
            followRedirects = config.followRedirects
            install(HttpTimeout) {
                requestTimeoutMillis = config.timeoutMillis
                connectTimeoutMillis = config.timeoutMillis
                socketTimeoutMillis = config.timeoutMillis
            }
        }
    }
}
