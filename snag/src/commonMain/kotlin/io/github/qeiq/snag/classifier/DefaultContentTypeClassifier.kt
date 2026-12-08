package io.github.qeiq.snag.classifier

import io.github.qeiq.snag.model.LinkContentType
import io.github.qeiq.snag.url.UrlResolver

/**
 * Default rule-based [ContentTypeClassifier] combining URL patterns and Open Graph `og:type` signals.
 */
public class DefaultContentTypeClassifier : ContentTypeClassifier {

    override fun classify(
        url: String,
        ogType: String?,
    ): LinkContentType {
        val normalized = UrlResolver.decode(url).lowercase()

        if (directVideoExtension.containsMatchIn(normalized)) return LinkContentType.VIDEO
        if (directImageExtension.containsMatchIn(normalized)) return LinkContentType.IMAGE
        if (directAudioExtension.containsMatchIn(normalized)) return LinkContentType.AUDIO

        if (videoRules.any { it.matches(normalized) }) return LinkContentType.VIDEO
        if (profileRules.any { it.matches(normalized) }) return LinkContentType.PROFILE

        return classifyByOgType(ogType) ?: LinkContentType.WEBPAGE
    }

    private fun classifyByOgType(ogType: String?): LinkContentType? {
        val normalized = ogType?.trim()?.lowercase() ?: return null
        return when {
            normalized.startsWith("video") -> LinkContentType.VIDEO
            normalized == "profile" -> LinkContentType.PROFILE
            normalized.startsWith("article") -> LinkContentType.ARTICLE
            normalized.startsWith("music") || normalized.startsWith("audio") -> LinkContentType.AUDIO
            else -> null
        }
    }

    private sealed interface UrlRule {
        fun matches(url: String): Boolean
    }

    private class SubstringRule(private val token: String) : UrlRule {
        override fun matches(url: String): Boolean = url.contains(token)
    }

    private class RegexRule(private val regex: Regex) : UrlRule {
        override fun matches(url: String): Boolean = regex.containsMatchIn(url)
    }

    private companion object {
        val directVideoExtension = Regex(""".+\.(mp4|mov|avi|wmv|flv|webm|mkv|m3u8)(\?.*)?$""")
        val directImageExtension = Regex(""".+\.(png|jpe?g|gif|webp|svg|avif|bmp)(\?.*)?$""")
        val directAudioExtension = Regex(""".+\.(mp3|wav|ogg|flac|m4a|aac)(\?.*)?$""")

        val videoRules: List<UrlRule> = listOf(
            SubstringRule("youtube.com/watch"),
            SubstringRule("youtu.be/"),
            SubstringRule("youtube.com/shorts/"),
            SubstringRule("fb.watch/"),
            SubstringRule("dailymotion.com/video/"),
            SubstringRule("v.redd.it/"),
            RegexRule(Regex("""vimeo\.com/\d+""")),
            RegexRule(Regex("""tiktok\.com/@[^/]+/video/""")),
            RegexRule(Regex("""instagram\.com/(reel|p/.*/video)""")),
            RegexRule(Regex("""facebook\.com/(watch|video)""")),
            RegexRule(Regex("""(twitter|x)\.com/.*/status/.*/video""")),
            RegexRule(Regex("""twitch\.tv/(clip|videos)/""")),
            RegexRule(Regex("""reddit\.com/.*/comments/.*/video""")),
            RegexRule(Regex("""linkedin\.com/.*(video|activity-)""")),
            RegexRule(Regex("""/(video|videos|watch|embed|player|clip|stream)/""")),
        )

        val profileRules: List<UrlRule> = listOf(
            SubstringRule("medium.com/@"),
            SubstringRule("threads.net/@"),
            SubstringRule("wa.me/"),
            SubstringRule("chat.whatsapp.com/"),
            RegexRule(Regex("""(twitter|x)\.com/(?!.*(status|lists|search|explore|home|i/)).*""")),
            RegexRule(Regex("""instagram\.com/(?!p/|reel/|explore/|stories/)[^/?#]+/?(\?.*)?$""")),
            RegexRule(Regex("""facebook\.com/(?!posts|events|photos|watch|video|groups)[^/?#]+/?(\?.*)?$""")),
            RegexRule(Regex("""fb\.com/(?!posts|events|photos|watch|video|groups)[^/?#]+/?(\?.*)?$""")),
            RegexRule(Regex("""linkedin\.com/(in|profile)/""")),
            RegexRule(Regex("""pinterest\.com/(?!pin/|search/)[^/?#]+/?(\?.*)?$""")),
            RegexRule(Regex("""reddit\.com/(user|u)/""")),
            RegexRule(Regex("""github\.com/[^/?#]+/?(\?.*)?$""")),
            RegexRule(Regex("""twitch\.tv/(?!videos|clip|directory)[^/?#]+/?(\?.*)?$""")),
            RegexRule(Regex("""/(profile|profiles|user|users|member|members|people)/""")),
            RegexRule(Regex("""/@[^/?#]+""")),
            RegexRule(Regex(""".*/~[^/?#]+/?(\?.*)?$""")),
            RegexRule(Regex("""/u/(?!pload/)""")),
        )
    }
}
