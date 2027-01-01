package me.spica27.spicamusic.topdisplay

enum class StatusLyricsAlignment(
    val key: String,
) {
    LEFT("left"),
    CENTER("center"),
    RIGHT("right"),
    ;

    companion object {
        fun fromKey(key: String?): StatusLyricsAlignment = entries.firstOrNull { it.key == key } ?: CENTER
    }
}

data class StatusLyricsAppearance(
    /** Offset from the horizontal center of the usable screen area. */
    val xDp: Int = 0,
    /** Distance from the top of the usable screen area. */
    val yDp: Int = 0,
    val widthDp: Int = 240,
    val textSizeSp: Int = 14,
    val opacityPercent: Int = 90,
    val colorRgb: Int = 0xFFFFFF,
    val alignment: StatusLyricsAlignment = StatusLyricsAlignment.CENTER,
) {
    val textColorArgb: Int
        get() = ((opacityPercent.coerceIn(MIN_OPACITY_PERCENT, MAX_OPACITY_PERCENT) * 255 / 100) shl 24) or (colorRgb and 0xFFFFFF)

    // Position is kept intentionally broad: phones, foldables and tablets have very different
    // usable areas. The actual on-screen bounds are clamped against the current window geometry
    // by [statusLyricsBounds] every time the overlay is laid out.
    fun sanitized(): StatusLyricsAppearance =
        copy(
            xDp = xDp.coerceIn(-MAX_OFFSET_X_DP, MAX_OFFSET_X_DP),
            yDp = yDp.coerceIn(0, MAX_OFFSET_Y_DP),
            widthDp = widthDp.coerceIn(MIN_WIDTH_DP, MAX_WIDTH_DP),
            textSizeSp = textSizeSp.coerceIn(MIN_TEXT_SIZE_SP, MAX_TEXT_SIZE_SP),
            opacityPercent = opacityPercent.coerceIn(MIN_OPACITY_PERCENT, MAX_OPACITY_PERCENT),
            colorRgb = colorRgb and 0xFFFFFF,
        )

    companion object {
        const val MIN_WIDTH_DP = 120
        const val MAX_WIDTH_DP = 2000
        const val MIN_TEXT_SIZE_SP = 10
        const val MAX_TEXT_SIZE_SP = 40
        const val MIN_OPACITY_PERCENT = 20
        const val MAX_OPACITY_PERCENT = 100
        const val MAX_OFFSET_X_DP = 2000
        const val MAX_OFFSET_Y_DP = 3000
    }
}

internal data class StatusLyricsBounds(
    val width: Int,
    val height: Int,
    val x: Int,
    val y: Int,
)

/** Coordinates are relative to the usable area; x is an offset from its horizontal center. */
internal fun statusLyricsBounds(
    availableWidth: Int,
    availableHeight: Int,
    requestedWidth: Int,
    requestedHeight: Int,
    requestedX: Int,
    requestedY: Int,
): StatusLyricsBounds {
    val width = requestedWidth.coerceIn(1, availableWidth.coerceAtLeast(1))
    val height = requestedHeight.coerceIn(1, availableHeight.coerceAtLeast(1))
    val maxX = (availableWidth - width).coerceAtLeast(0) / 2
    return StatusLyricsBounds(
        width,
        height,
        requestedX.coerceIn(-maxX, maxX),
        requestedY.coerceIn(0, (availableHeight - height).coerceAtLeast(0)),
    )
}
