package io.github.qeiq.snag.error

/**
 * Base exception for errors raised by Snag while fetching or parsing link metadata.
 */
public open class SnagException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Thrown when the target server responds with a non-2xx HTTP status code.
 */
public class SnagHttpException(
    public val statusCode: Int,
    public val url: String,
    message: String = "HTTP $statusCode while fetching $url",
) : SnagException(message)

/**
 * Thrown when the target response is not parseable HTML or XHTML.
 */
public class SnagUnsupportedContentException(
    public val contentType: String?,
    public val url: String,
) : SnagException("Unsupported content type '$contentType' for $url")

/**
 * Thrown when a URL is rejected by the configured `urlFilter`.
 */
public class SnagBlockedUrlException(
    public val url: String,
) : SnagException("URL blocked by configured filter: $url")
