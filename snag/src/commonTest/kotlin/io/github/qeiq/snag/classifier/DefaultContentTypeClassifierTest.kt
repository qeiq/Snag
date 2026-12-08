package io.github.qeiq.snag.classifier

import io.github.qeiq.snag.model.LinkContentType
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultContentTypeClassifierTest {

    private val classifier = DefaultContentTypeClassifier()

    @Test
    fun classifiesVideoUrls() {
        val videoUrls = listOf(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ",
            "https://youtube.com/shorts/abc123",
            "https://vimeo.com/123456789",
            "https://www.instagram.com/reel/CxYz123/",
            "https://www.tiktok.com/@creator/video/7234567890",
            "https://cdn.example.com/trailer.mp4?token=1",
        )

        for (url in videoUrls) {
            assertEquals(LinkContentType.VIDEO, classifier.classify(url, ogType = null), "Expected VIDEO for $url")
        }
    }

    @Test
    fun classifiesProfileUrls() {
        val profileUrls = listOf(
            "https://github.com/qeiq",
            "https://x.com/kotlin",
            "https://www.instagram.com/kotlinlang/",
            "https://www.linkedin.com/in/someone/",
            "https://medium.com/@author",
            "https://www.youtube.com/@Kotlin",
            "https://reddit.com/u/someone",
        )

        for (url in profileUrls) {
            assertEquals(LinkContentType.PROFILE, classifier.classify(url, ogType = null), "Expected PROFILE for $url")
        }
    }

    @Test
    fun classifiesDirectMediaAndOgTypes() {
        assertEquals(LinkContentType.IMAGE, classifier.classify("https://example.com/photo.webp", null))
        assertEquals(LinkContentType.AUDIO, classifier.classify("https://example.com/track.mp3", null))
        assertEquals(LinkContentType.ARTICLE, classifier.classify("https://example.com/news/1", "article"))
        assertEquals(LinkContentType.VIDEO, classifier.classify("https://example.com/custom", "video.other"))
        assertEquals(LinkContentType.WEBPAGE, classifier.classify("https://github.com/qeiq/Snag", "website"))
    }
}
