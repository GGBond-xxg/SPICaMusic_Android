package me.spica27.spicamusic.ui.theme

import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/** Activity and floating windows must use the same transparent system-bar policy. */
@Suppress("DEPRECATION")
internal fun applyTransparentSystemBars(
    window: Window,
    darkTheme: Boolean,
) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION or WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
    window.statusBarColor = Color.TRANSPARENT
    window.navigationBarColor = Color.TRANSPARENT
    if (Build.VERSION.SDK_INT >= 28) window.navigationBarDividerColor = Color.TRANSPARENT
    if (Build.VERSION.SDK_INT >= 29) {
        window.isNavigationBarContrastEnforced = false
        window.isStatusBarContrastEnforced = false
    }
    // Some tablet ROMs reapply the legacy flags after a palette/IME/window update.
    // Keep those flags consistent with the modern InsetsController appearance.
    val appearanceMask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    val legacyFlags = window.decorView.systemUiVisibility
    val requestedFlags = if (darkTheme) legacyFlags and appearanceMask.inv() else legacyFlags or appearanceMask
    if (legacyFlags != requestedFlags) window.decorView.systemUiVisibility = requestedFlags
    WindowCompat.getInsetsController(window, window.decorView).apply {
        isAppearanceLightStatusBars = !darkTheme
        isAppearanceLightNavigationBars = !darkTheme
    }
}

/** Observe only the focused app window; leave the IME's own navigation styling alone. */
internal fun installSystemBarGuard(
    view: View,
    window: Window,
    darkTheme: Boolean,
): android.view.ViewTreeObserver.OnPreDrawListener {
    var scheduled = false
    val listener =
        android.view.ViewTreeObserver.OnPreDrawListener {
            val imeVisible = ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (view.hasWindowFocus() &&
                !imeVisible &&
                !scheduled &&
                (controller.isAppearanceLightNavigationBars == darkTheme || controller.isAppearanceLightStatusBars == darkTheme)
            ) {
                scheduled = true
                view.post {
                    scheduled = false
                    if (view.hasWindowFocus()) applyTransparentSystemBars(window, darkTheme)
                }
            }
            true
        }
    view.viewTreeObserver.addOnPreDrawListener(listener)
    return listener
}

@Composable
internal fun TabletDialogSystemBars() {
    val view = LocalView.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    DisposableEffect(view, dark) {
        val window = (view.parent as? DialogWindowProvider)?.window

        fun apply() {
            if (window != null) applyTransparentSystemBars(window, dark)
        }
        val listener =
            android.view.ViewTreeObserver.OnWindowFocusChangeListener { focused ->
                if (focused) view.post { apply() }
            }
        view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        val guard = window?.let { installSystemBarGuard(view, it, dark) }
        view.post { apply() }
        onDispose {
            view.viewTreeObserver.removeOnWindowFocusChangeListener(listener)
            if (guard != null) view.viewTreeObserver.removeOnPreDrawListener(guard)
        }
    }
}
