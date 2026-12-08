package io.github.qeiq.snag

/**
 * Curated User-Agent presets for reliable metadata extraction across social and web platforms.
 */
public object UserAgents {
    public const val WHATSAPP: String = "WhatsApp/2.24.8.76 A"
    public const val FACEBOOK_BOT: String = "facebookexternalhit/1.1"
    public const val TWITTER_BOT: String = "Twitterbot/1.0"
    public const val CHROME_DESKTOP: String =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
    public const val MOZILLA_GENERIC: String = "Mozilla/5.0"

    /**
     * Ordered fallback list tried until usable preview metadata is extracted.
     */
    public val DEFAULT_FALLBACK_CHAIN: List<String> = listOf(
        WHATSAPP,
        FACEBOOK_BOT,
        TWITTER_BOT,
        CHROME_DESKTOP,
    )
}
