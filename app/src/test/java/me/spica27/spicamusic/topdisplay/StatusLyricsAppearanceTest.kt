package me.spica27.spicamusic.topdisplay

import org.junit.Assert.assertEquals
import org.junit.Test

class StatusLyricsAppearanceTest {
    @Test
    fun oldAndUnknownAlignmentSettingsKeepCenteredDefault() {
        assertEquals(StatusLyricsAlignment.CENTER, StatusLyricsAlignment.fromKey(null))
        assertEquals(StatusLyricsAlignment.CENTER, StatusLyricsAlignment.fromKey("unknown"))
        StatusLyricsAlignment.entries.forEach { assertEquals(it, StatusLyricsAlignment.fromKey(it.key)) }
    }

    @Test
    fun colorUsesIndependentOpacityAndIgnoresEmbeddedAlpha() {
        val appearance = StatusLyricsAppearance(colorRgb = 0x1244AA66, opacityPercent = 50).sanitized()
        assertEquals(0x44AA66, appearance.colorRgb)
        assertEquals(0x7F44AA66, appearance.textColorArgb)
        assertEquals(0xFF44AA66.toInt(), appearance.copy(opacityPercent = 100).textColorArgb)
    }

    @Test
    fun largeFontAndExtremeOffsetsStayWithinLandscapeWindow() {
        assertEquals(StatusLyricsBounds(360, 80, 20, 40), statusLyricsBounds(400, 120, 360, 80, 180, 240))
    }

    @Test
    fun windowSmallerThanRequestedContentClampsBothAxes() {
        assertEquals(StatusLyricsBounds(100, 20, 0, 0), statusLyricsBounds(100, 20, 240, 40, -180, 100))
    }

    @Test
    fun restoredInvalidAppearanceCannotCreateUnboundedWindow() {
        assertEquals(
            StatusLyricsAppearance(
                xDp = -StatusLyricsAppearance.MAX_OFFSET_X_DP,
                yDp = StatusLyricsAppearance.MAX_OFFSET_Y_DP,
                widthDp = StatusLyricsAppearance.MIN_WIDTH_DP,
                textSizeSp = StatusLyricsAppearance.MAX_TEXT_SIZE_SP,
                opacityPercent = StatusLyricsAppearance.MIN_OPACITY_PERCENT,
            ),
            StatusLyricsAppearance(-9999, 99999, -1, 100, -1).sanitized(),
        )
    }

    @Test
    fun tabletSizedPositionIsKeptInsideUsableArea() {
        // 1238 x 760 dp landscape tablet usable area (density 2.5): a 400 x 40 dp lyric.
        val bounds = statusLyricsBounds(3095, 1900, 1000, 100, 5000, 5000)
        assertEquals(StatusLyricsBounds(1000, 100, 1047, 1800), bounds)
    }
}
