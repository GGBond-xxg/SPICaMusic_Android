package me.spica27.spicamusic.ui.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Keep the canvas edge-to-edge; only the last scroll item needs room above system buttons. */
@Composable
internal fun adaptivePageBottomPadding(phonePadding: Dp = 200.dp): Dp =
    if (LocalConfiguration.current.screenWidthDp >= 600) {
        24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        phonePadding
    }
