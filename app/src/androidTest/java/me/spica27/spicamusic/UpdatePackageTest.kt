package me.spica27.spicamusic

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Environment
import androidx.core.content.ContextCompat
import androidx.test.platform.app.InstrumentationRegistry
import me.spica27.spicamusic.ui.about.APK_MIME_TYPE
import me.spica27.spicamusic.ui.about.ReleaseAsset
import me.spica27.spicamusic.ui.about.updateInstallIntent
import me.spica27.spicamusic.ui.about.verifyUpdateApk
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class UpdatePackageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun notificationIconHasFourSeparateBarsAndNoOpaqueTile() {
        val drawable = checkNotNull(ContextCompat.getDrawable(context, R.drawable.ic_notification_music))
        val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, 96, 96)
        drawable.draw(Canvas(bitmap))
        assertEquals(0, Color.alpha(bitmap.getPixel(0, 0)))
        assertEquals(0, Color.alpha(bitmap.getPixel(48, 1)))
        val pixels = (0 until 96).map { Color.alpha(bitmap.getPixel(it, 48)) > 128 }
        assertEquals(4, pixels.indices.count { pixels[it] && (it == 0 || !pixels[it - 1]) })
        bitmap.recycle()
    }

    @Test
    fun installerReceivesReadableContentUriAndSameVersionApkIsRejected() {
        val folder = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "updates").apply { mkdirs() }
        val fixture = File(folder, "instrumentation-${System.nanoTime()}.apk")
        try {
            File(context.applicationInfo.sourceDir).copyTo(fixture)
            val intent = updateInstallIntent(context, fixture)
            assertEquals("content", intent.data?.scheme)
            assertEquals("${context.packageName}.fileprovider", intent.data?.authority)
            assertEquals(APK_MIME_TYPE, intent.type)
            assertTrue(intent.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            context.contentResolver.openInputStream(intent.data!!)!!.use { assertTrue(it.read() >= 0) }
            assertTrue(runCatching { verifyUpdateApk(context, fixture, ReleaseAsset("fixture.apk", "", fixture.length())) }.isFailure)
        } finally {
            fixture.delete()
        }
    }
}
