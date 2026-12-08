package io.github.qeiq.snag.network

/**
 * Raw HTML response returned by a [LinkFetcher].
 */
public data class FetchResponse(
    public val finalUrl: String,
    public val html: String,
    public val contentType: String? = null,
)

/**
 * Abstraction responsible for fetching HTML content for a target URL.
 */
public fun interface LinkFetcher {
    public suspend fun fetch(
        url: String,
        userAgent: String,
    ): FetchResponse
}
