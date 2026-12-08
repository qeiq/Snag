package io.github.qeiq.snag.url

import io.ktor.http.Url
import io.ktor.http.decodeURLPart

/**
 * Multiplatform URL normalization, decoding, and relative-to-absolute resolution utilities.
 */
public object UrlResolver {

    /**
     * Trims whitespace and ensures an `http://` or `https://` scheme is present.
     */
    public fun normalize(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return trimmed
        return if (trimmed.contains("://")) trimmed else "https://$trimmed"
    }

    /**
     * Resolves a potentially relative [candidate] URL against [baseUrl].
     */
    public fun resolve(candidate: String, baseUrl: String): String {
        val trimmed = candidate.trim()
        if (trimmed.isEmpty()) return trimmed
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        if (trimmed.startsWith("data:", ignoreCase = true)) {
            return trimmed
        }

        val base = runCatching { Url(normalize(baseUrl)) }.getOrNull() ?: return trimmed
        val origin = buildOrigin(base)

        return when {
            trimmed.startsWith("//") -> "${base.protocol.name}:$trimmed"
            trimmed.startsWith("/") -> "$origin$trimmed"
            else -> {
                val basePath = base.encodedPath.substringBeforeLast('/', missingDelimiterValue = "")
                val normalizedPath = if (basePath.isEmpty()) "/$trimmed" else "$basePath/$trimmed"
                "$origin$normalizedPath"
            }
        }
    }

    /**
     * Safely percent-decodes a URL string without throwing on malformed escape sequences.
     */
    public fun decode(url: String): String =
        runCatching { url.decodeURLPart() }.getOrElse { url }

    /**
     * Extracts the lowercase host name from [url], or `null` if the URL cannot be parsed.
     */
    public fun extractHost(url: String): String? {
        val normalized = normalize(url)
        if (normalized.isEmpty()) return null
        return runCatching { Url(normalized).host.lowercase().ifBlank { null } }.getOrNull()
    }

    private fun buildOrigin(url: Url): String {
        val defaultPort = url.protocol.defaultPort
        val portSuffix = if (url.specifiedPort == 0 || url.specifiedPort == defaultPort) {
            ""
        } else {
            ":${url.specifiedPort}"
        }
        return "${url.protocol.name}://${url.host}$portSuffix"
    }
}
