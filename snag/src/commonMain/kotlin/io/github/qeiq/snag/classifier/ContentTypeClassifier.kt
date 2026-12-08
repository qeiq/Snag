package io.github.qeiq.snag.classifier

import io.github.qeiq.snag.model.LinkContentType

/**
 * Classifies a link into a [LinkContentType] based on its URL and optional Open Graph type.
 */
public fun interface ContentTypeClassifier {
    public fun classify(
        url: String,
        ogType: String?,
    ): LinkContentType
}
