package io.github.qeiq.snag.model

/**
 * Rich metadata extracted from a link or HTML document.
 */
public data class LinkMetadata(
    public val url: String,
    public val finalUrl: String = url,
    public val title: String? = null,
    public val description: String? = null,
    public val imageUrl: String? = null,
    public val faviconUrl: String? = null,
    public val siteName: String? = null,
    public val contentType: LinkContentType = LinkContentType.WEBPAGE,
    public val mediaType: String? = null,
    public val author: String? = null,
    public val themeColor: String? = null,
) {
    /**
     * Returns `true` if at least a usable title or description was extracted.
     */
    public val hasPreviewContent: Boolean
        get() = !title.isNullOrBlank() || !description.isNullOrBlank()
}
