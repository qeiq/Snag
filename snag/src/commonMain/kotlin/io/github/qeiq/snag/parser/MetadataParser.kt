package io.github.qeiq.snag.parser

import io.github.qeiq.snag.model.LinkMetadata

/**
 * Parses an HTML document into [LinkMetadata].
 */
public fun interface MetadataParser {
    public fun parse(
        html: String,
        url: String,
        finalUrl: String,
    ): LinkMetadata
}
