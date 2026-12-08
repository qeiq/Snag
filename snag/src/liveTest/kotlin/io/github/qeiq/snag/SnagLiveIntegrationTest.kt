package io.github.qeiq.snag

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.seconds

/**
 * Live network smoke tests verifying Snag's default platform HTTP engines against real websites.
 *
 * Excluded from default offline test runs. Run explicitly with:
 * `./gradlew :snag:jvmTest -Psnag.liveTests=true --tests "*SnagLiveIntegrationTest*"`
 */
class SnagLiveIntegrationTest {

    @Test
    fun fetchesGooglePlaySavrMetadata() = verifyLiveUrl(
        url = "https://play.google.com/store/apps/details?id=com.zarnth.savr",
        requireImage = true,
    )

    @Test
    fun fetchesGooglePlayDeclutrMetadata() = verifyLiveUrl(
        url = "https://play.google.com/store/apps/details?id=com.zarnth.declutr",
        requireImage = true,
    )

    @Test
    fun fetchesKotlinMultiplatformMetadata() = verifyLiveUrl(
        url = "https://kotlinlang.org/multiplatform/",
        requireImage = true,
    )

    @Test
    fun fetchesKtorHomepageMetadata() = verifyLiveUrl(
        url = "https://ktor.io/",
        requireImage = true,
    )

    private fun verifyLiveUrl(
        url: String,
        requireImage: Boolean,
    ) = runTest(timeout = 45.seconds) {
        val metadata = try {
            withContext(Dispatchers.Default) {
                Snag().use { snag ->
                    snag.fetch(url)
                }
            }
        } catch (error: Throwable) {
            println(
                "[SnagLive ERROR] $url => ${error::class.simpleName}: ${error.message} | " +
                    "cause=${error.cause?.let { "${it::class.simpleName}: ${it.message}" }}",
            )
            throw error
        }

        println(
            "[SnagLive] $url => title=${metadata.title} | " +
                "desc=${metadata.description?.take(80)} | " +
                "image=${metadata.imageUrl} | " +
                "type=${metadata.contentType}",
        )

        assertNotNull(metadata.title, "Expected non-null title for $url")
        assertFalse(metadata.title.isNullOrBlank(), "Expected non-blank title for $url")
        assertNotNull(metadata.description, "Expected non-null description for $url")
        assertFalse(metadata.description.isNullOrBlank(), "Expected non-blank description for $url")
        if (requireImage) {
            assertNotNull(metadata.imageUrl, "Expected non-null imageUrl for $url")
            assertFalse(metadata.imageUrl.isNullOrBlank(), "Expected non-blank imageUrl for $url")
        }
    }
}
