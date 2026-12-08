package io.github.qeiq.snag.network

import io.github.qeiq.snag.error.SnagHttpException
import io.github.qeiq.snag.error.SnagUnsupportedContentException
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.readBuffer
import kotlinx.io.readByteArray

/**
 * Ktor-backed [LinkFetcher] with bounded streaming reads and HTML content-type validation.
 */
internal class KtorLinkFetcher(
    private val client: HttpClient,
    private val acceptLanguage: String,
    private val extraHeaders: Map<String, String>,
    private val maxBytes: Int,
    private val urlTransform: (String) -> String,
) : LinkFetcher {

    override suspend fun fetch(
        url: String,
        userAgent: String,
    ): FetchResponse {
        val requestUrl = urlTransform(url)
        val response = client.get(requestUrl) {
            header(HttpHeaders.UserAgent, userAgent)
            header(HttpHeaders.Accept, ACCEPT_HEADER)
            if (acceptLanguage.isNotBlank()) {
                header(HttpHeaders.AcceptLanguage, acceptLanguage)
            }
            for ((name, value) in extraHeaders) {
                header(name, value)
            }
        }

        if (!response.status.isSuccess()) {
            throw SnagHttpException(
                statusCode = response.status.value,
                url = url,
            )
        }

        val contentType = response.contentType()
        if (contentType != null && !contentType.isHtmlLike()) {
            throw SnagUnsupportedContentException(
                contentType = contentType.withoutParameters().toString(),
                url = url,
            )
        }

        val bytes = response.bodyAsChannel()
            .readBuffer(maxBytes.toLong())
            .readByteArray()

        val resolvedFinalUrl = if (requestUrl == url) {
            response.call.request.url.toString()
        } else {
            url
        }

        return FetchResponse(
            finalUrl = resolvedFinalUrl,
            html = bytes.decodeToString(),
            contentType = contentType?.withoutParameters()?.toString(),
        )
    }

    private fun ContentType.isHtmlLike(): Boolean {
        val normalized = withoutParameters()
        return normalized.match(ContentType.Text.Html) ||
            normalized.match(XHTML_CONTENT_TYPE)
    }

    private companion object {
        const val ACCEPT_HEADER = "text/html,application/xhtml+xml;q=0.9,*/*;q=0.1"
        val XHTML_CONTENT_TYPE = ContentType("application", "xhtml+xml")
    }
}
