package com.ironlog.fitnesstracker.data.update

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun semVerComparison_handlesPrefixMultiDigitAndPreRelease() {
        assertTrue(SemVerComparator.isNewer("v1.2.0", "1.1.0"))
        assertTrue(SemVerComparator.isNewer("v1.10.0", "1.2.0"))
        assertTrue(SemVerComparator.isNewer("2.0.0", "1.9.9"))
        assertTrue(SemVerComparator.isNewer("1.2.1", "1.2.0"))
        assertTrue(SemVerComparator.isNewer("v1.2.0", "1.2.0-beta.1"))

        assertFalse(SemVerComparator.isNewer("v1.2.0", "1.2.0"))
        assertFalse(SemVerComparator.isNewer("v1.1.0", "1.2.0"))
        assertFalse(SemVerComparator.isNewer("v1.2.0-beta.1", "1.2.0"))
        assertFalse(SemVerComparator.isNewer("invalid-tag", "1.2.0"))
        assertNull(SemVerComparator.parse("not-a-version"))
    }

    @Test
    fun fileSizeFormatting_returnsReadableMbAndKb() {
        assertEquals("11.8 MB", SemVerComparator.formatFileSize((11.8 * 1024 * 1024).toLong()))
        assertEquals("512 KB", SemVerComparator.formatFileSize(512L * 1024L))
        assertEquals("Unknown size", SemVerComparator.formatFileSize(0L))
    }

    @Test
    fun parseReleaseJson_detectsNewerVersionAndSelectsApkAsset() {
        val json = Json { ignoreUnknownKeys = true }
        val payload = """
            {
              "tag_name": "v1.3.0",
              "name": "IronLog v1.3.0",
              "body": "- Added rest timer\n- Improved charts",
              "html_url": "https://github.com/Yusuf-l/ironlog/releases/tag/v1.3.0",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://example.com/checksums.txt",
                  "size": 120
                },
                {
                  "name": "IronLog-v1.3.0.apk",
                  "browser_download_url": "https://github.com/Yusuf-l/ironlog/releases/download/v1.3.0/IronLog-v1.3.0.apk",
                  "size": 12000000
                }
              ]
            }
        """.trimIndent()

        // Directly verify DTO + comparator logic identically to GitHubUpdateManager.parseReleaseJson
        val dto = json.decodeFromString<GitHubReleaseDto>(payload)
        assertTrue(SemVerComparator.isNewer(dto.tagName, "1.2.0"))
        assertFalse(SemVerComparator.isNewer(dto.tagName, "1.3.0"))
        val apk = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        assertEquals("IronLog-v1.3.0.apk", apk?.name)
        assertEquals(12000000L, apk?.size)
    }
}
