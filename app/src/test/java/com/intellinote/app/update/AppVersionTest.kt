package com.intellinote.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

class AppVersionTest {
    @Test fun ordersReleasesAndPreReleases() {
        val ordered = listOf(
            "0.0-beta.1", "v0.0-beta.2", "0.0-beta.10", "0.0", "0.1.0-alpha", "0.1.0-beta.1",
            "0.1.0-beta.2", "0.1.0-rc.1", "0.1.0", "1.0.0-beta", "1.0.0", "1.0.1", "1.10.0",
        )
        assertEquals(ordered, ordered.shuffled(kotlin.random.Random(7)).sortedWith(AppVersion))
    }

    @Test fun equalAcrossFormatting() {
        assertEquals(0, AppVersion.compare("v1.0", "1.0.0"))
        assertEquals(0, AppVersion.compare("1.0.0+build.5", "1.0.0"))
    }

    @Test fun dotOrDashBeforePreRelease() {
        assertEquals(0, AppVersion.compare("0.0.beta.1", "v0.0-beta.1"))
        assertTrue(AppVersion.isNewer("0.0.beta.2", "0.0.beta.1"))
        assertTrue(AppVersion.isNewer("v0.0-beta.2", "0.0.beta.1"))
        assertTrue(AppVersion.isNewer("0.0", "0.0.beta.9"))
        assertTrue(AppVersion.isNewer("0.0.beta.10", "0.0.beta.9"))
    }

    @Test fun isNewer() {
        assertTrue(AppVersion.isNewer("0.0-beta.2", "0.0-beta.1"))
        assertTrue(AppVersion.isNewer("1.0.0", "1.0.0-beta.9"))
        assertFalse(AppVersion.isNewer("0.0-beta.1", "0.0-beta.1"))
        assertFalse(AppVersion.isNewer("0.0-beta.1", "0.1.0-beta"))
    }
}

/** org.json is Android's, so parsing runs under Robolectric. */
@RunWith(RobolectricTestRunner::class)
class ReleaseParsingTest {
    @Test fun keepsPublishedReleasesWithAnApk() {
        val json = """
            [
              {"tag_name":"v0.0-beta.3","draft":true,"html_url":"d","assets":[{"name":"IntelliNote-v0.0-beta.3.apk","browser_download_url":"u3","size":3}]},
              {"tag_name":"v0.0-beta.2","draft":false,"prerelease":true,"html_url":"p2",
               "assets":[{"name":"notes.txt","browser_download_url":"t","size":1},
                         {"name":"IntelliNote-v0.0-beta.2.apk","browser_download_url":"u2","size":2400000}]},
              {"tag_name":"v0.0-beta.1","draft":false,"html_url":"p1","assets":[]}
            ]
        """.trimIndent()
        assertEquals(
            listOf(Release(version = "0.0-beta.2", apkUrl = "u2", apkSize = 2_400_000, pageUrl = "p2")),
            UpdateRepository.parseReleases(json),
        )
    }
}
