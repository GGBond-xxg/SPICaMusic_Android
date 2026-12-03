package me.spica27.spicamusic.ui.about

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class AppUpdateDownloadTest {
    @Test
    fun onlyProjectHttpsReleaseApksAreDownloadable() {
        val url = "https://github.com/GGBond-xxg/SPICaMusic_Android/releases/download/v1.8.5/app.apk"
        assertTrue(isProjectApkUrl(url))
        assertFalse(isProjectApkUrl(url.replace("https:", "http:")))
        assertFalse(isProjectApkUrl(url.replace("github.com/", "github.com.evil.test/")))
        assertFalse(isProjectApkUrl(url.replace("GGBond-xxg", "someone-else")))
        assertFalse(isProjectApkUrl(url.replace("app.apk", "index.html")))
    }

    @Test
    fun checksumAndLengthRejectIncompleteOrChangedDownloads() {
        val file = File.createTempFile("update-download", ".apk")
        try {
            val data = "APK fixture bytes".toByteArray()
            file.writeBytes(data)
            val asset =
                ReleaseAsset(
                    "app.apk",
                    "https://example.test/app.apk",
                    data.size.toLong(),
                    "sha256:" + MessageDigest.getInstance("SHA-256").digest(data).toHex(),
                )
            verifyDownloadBytes(file, asset)
            file.writeBytes(data.dropLast(1).toByteArray())
            assertTrue(runCatching { verifyDownloadBytes(file, asset) }.isFailure)
            file.writeBytes(ByteArray(data.size))
            assertTrue(runCatching { verifyDownloadBytes(file, asset) }.isFailure)
            file.writeBytes(data)
            assertTrue(runCatching { verifyDownloadBytes(file, asset.copy(digest = "sha256:invalid")) }.isFailure)
        } finally {
            file.delete()
        }
    }

    @Test
    fun variantSelectionDoesNotUseDiagnosticOrAnotherVersion() {
        val release =
            GitHubRelease(
                "v1.8.5",
                "https://example.test",
                listOf(
                    ReleaseAsset("SPICaMusic-1.8.5-diagnostic-with-telegram-api.apk", "diagnostic"),
                    ReleaseAsset("SPICaMusic-1.8.4-with-telegram-api.apk", "old"),
                    ReleaseAsset("SPICaMusic-1.8.5-no-telegram-api.apk", "normal"),
                ),
            )
        assertNull(preferredDownloadAsset(release, true))
        assertEquals("normal", preferredDownloadAsset(release, false)?.downloadUrl)
    }
}
