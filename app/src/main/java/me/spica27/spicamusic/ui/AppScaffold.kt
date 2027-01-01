package me.spica27.spicamusic.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.spica27.navkit.stack.NavigationStack
import me.spica27.spicamusic.common.entity.GlassSettings
import me.spica27.spicamusic.common.entity.ThemeColorStyle
import me.spica27.spicamusic.common.entity.ThemeMode
import me.spica27.spicamusic.core.preferences.PreferencesManager
import me.spica27.spicamusic.ui.home.HomeScene
import me.spica27.spicamusic.ui.player.LocalPlayerViewModel
import me.spica27.spicamusic.ui.player.PlayerViewModel
import me.spica27.spicamusic.ui.theme.SPICaMusicTheme
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinActivityViewModel

/**
 * 应用主框架
 * PlayerViewModel 在此处创建，作为 Activity 级别的单例共享
 */
@Composable
fun AppScaffold() {
    val preferencesManager = koinInject<PreferencesManager>()
    val initialThemeMode =
        remember(preferencesManager) {
            preferencesManager.getInitialThemeMode()
        }

    val savedThemeMode by
        preferencesManager
            .getString(PreferencesManager.Keys.THEME_MODE, "")
            .collectAsStateWithLifecycle(initialThemeMode)
    val legacyDarkMode by
        preferencesManager
            .getBoolean(PreferencesManager.Keys.DARK_MODE)
            .collectAsStateWithLifecycle(false)
    val systemDarkMode = isSystemInDarkTheme()
    val themeMode =
        if (savedThemeMode.isBlank()) {
            if (legacyDarkMode) ThemeMode.DARK else ThemeMode.SYSTEM
        } else {
            ThemeMode.fromString(savedThemeMode)
        }
    val isDarkMode = themeMode.resolve(systemDarkMode)

    val initialThemeColorStyle =
        remember(preferencesManager) {
            preferencesManager.getInitialString(
                PreferencesManager.Keys.THEME_COLOR_STYLE,
                ThemeColorStyle.Textured.value,
            )
        }
    val themeColorStyleValue by
        preferencesManager
            .getString(PreferencesManager.Keys.THEME_COLOR_STYLE, ThemeColorStyle.Textured.value)
            .collectAsStateWithLifecycle(initialThemeColorStyle)
    val glassEffects by preferencesManager
        .getString(PreferencesManager.Keys.GLASS_EFFECTS, "")
        .collectAsStateWithLifecycle(preferencesManager.getInitialString(PreferencesManager.Keys.GLASS_EFFECTS, ""))
    val playerViewModel: PlayerViewModel = koinActivityViewModel()
    val color by playerViewModel.playerThemeColor.collectAsStateWithLifecycle()
    val keepScreenOn by
        preferencesManager
            .getBoolean(PreferencesManager.Keys.KEEP_SCREEN_ON)
            .collectAsStateWithLifecycle(false)
    val isPlaying by playerViewModel.isPlaying.collectAsStateWithLifecycle()

    KeepScreenOnEffect(enabled = keepScreenOn && isPlaying)

    AppThemeContent(
        darkTheme = isDarkMode,
        themeColor = color,
        themeColorStyle = ThemeColorStyle.fromString(themeColorStyleValue),
        glassSettings = GlassSettings.decode(glassEffects),
        playerViewModel = playerViewModel,
    )
}

@Composable
private fun AppThemeContent(
    darkTheme: Boolean,
    themeColor: Color,
    themeColorStyle: ThemeColorStyle,
    glassSettings: GlassSettings,
    playerViewModel: PlayerViewModel,
) {
    val themedView = LocalView.current
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(themedView, lifecycle, darkTheme) {
        fun applySystemBarAppearance() {
            val window = (themedView.context as Activity).window
            me.spica27.spicamusic.ui.theme
                .applyTransparentSystemBars(window, darkTheme)
        }
        // Some OEM windows restore edge-to-edge defaults when an IME/dialog loses focus.
        // Reapply after focus/resume, after the platform has committed those defaults.
        val focusListener =
            android.view.ViewTreeObserver.OnWindowFocusChangeListener { focused ->
                if (focused) themedView.post { applySystemBarAppearance() }
            }
        val observer =
            androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) themedView.post { applySystemBarAppearance() }
            }
        themedView.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        val guard =
            me.spica27.spicamusic.ui.theme
                .installSystemBarGuard(themedView, (themedView.context as Activity).window, darkTheme)
        lifecycle.addObserver(observer)
        themedView.post { applySystemBarAppearance() }
        onDispose {
            themedView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            themedView.viewTreeObserver.removeOnPreDrawListener(guard)
            lifecycle.removeObserver(observer)
        }
    }
    androidx.compose.runtime.SideEffect {
        val window = (themedView.context as Activity).window
        me.spica27.spicamusic.ui.theme
            .applyTransparentSystemBars(window, darkTheme)
    }
    SPICaMusicTheme(
        darkTheme = darkTheme,
        themeColor = themeColor,
        themeColorStyle = themeColorStyle,
        glassSettings = glassSettings,
        // Album artwork changes are animated by the player's retained backdrop. Animating the
        // entire Material color scheme at the same time invalidates the full navigation subtree
        // and can expose the sheet's plain surface for one frame during Media3 hand-off.
        animateColors = false,
    ) {
        CompositionLocalProvider(LocalPlayerViewModel provides playerViewModel) {
            if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) {
                me.spica27.spicamusic.ui.home
                    .TabletHome()
            } else {
                NavigationStack(
                    initialScene = { HomeScene() },
                    content = {},
                )
            }
        }
    }
}

@Composable
private fun KeepScreenOnEffect(enabled: Boolean) {
    val view = LocalView.current

    DisposableEffect(view, enabled) {
        val previous = view.keepScreenOn
        view.keepScreenOn = enabled

        onDispose {
            view.keepScreenOn = previous
        }
    }
}
