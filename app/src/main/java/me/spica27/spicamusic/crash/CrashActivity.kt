package me.spica27.spicamusic.crash

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.launch
import me.spica27.spicamusic.MainActivity
import me.spica27.spicamusic.R
import me.spica27.spicamusic.common.entity.ThemeColorStyle
import me.spica27.spicamusic.ui.theme.ProvideAppInteractionIndication
import me.spica27.spicamusic.ui.theme.SPICaMusicTheme
import me.spica27.spicamusic.ui.theme.applyTransparentSystemBars
import me.spica27.spicamusic.ui.theme.installSystemBarGuard
import kotlin.system.exitProcess
import me.spica27.spicamusic.ui.theme.GlassIconButton as IconButton
import me.spica27.spicamusic.ui.theme.GlassScaffold as Scaffold
import me.spica27.spicamusic.ui.theme.GlassTextButton as TextButton
import me.spica27.spicamusic.ui.theme.GlassTopAppBar as TopAppBar

@kotlin.OptIn(ExperimentalMaterial3Api::class)
class CrashActivity :
    ComponentActivity(),
    me.jessyan.autosize.internal.CustomAdapt {
    override fun isBaseOnWidth() = resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE

    override fun getSizeInDp(): Float {
        if (android.content.res.Resources
                .getSystem()
                .configuration.smallestScreenWidthDp < 600
        ) {
            return 375f
        }
        val density =
            android.content.res.Resources
                .getSystem()
                .configuration.densityDpi / 160f
        val bounds = if (Build.VERSION.SDK_INT >= 30) windowManager.currentWindowMetrics.bounds else null
        val shortEdge =
            bounds?.let { minOf(it.width(), it.height()) }
                ?: minOf(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)
        return shortEdge / density
    }

    companion object {
        const val ARG_CLASH_MODEL = "CRASH_MODEL"
    }

    @OptIn(UnstableApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val crash =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(ARG_CLASH_MODEL, Crash::class.java)
            } else {
                intent.getParcelableExtra(ARG_CLASH_MODEL)
            }
        if (crash == null) {
            finish()
            return
        }
        val nativeResources =
            android.content.res.Resources
                .getSystem()
        val tablet = nativeResources.configuration.smallestScreenWidthDp >= 600
        if (tablet) enableEdgeToEdge()
        setContent {
            if (tablet) {
                val density = Density(nativeResources.configuration.densityDpi / 160f, LocalDensity.current.fontScale)
                val dark = isSystemInDarkTheme()
                val view = LocalView.current
                DisposableEffect(view, dark) {
                    applyTransparentSystemBars(window, dark)
                    val guard = installSystemBarGuard(view, window, dark)
                    onDispose { if (view.viewTreeObserver.isAlive) view.viewTreeObserver.removeOnPreDrawListener(guard) }
                }
                CompositionLocalProvider(LocalDensity provides density) {
                    SPICaMusicTheme(
                        darkTheme = dark,
                        themeColor = Color(0xFF45618E),
                        themeColorStyle = ThemeColorStyle.Flat,
                        animateColors = false,
                    ) {
                        TabletCrashContent(crash, onClose = { finish() }, onShare = {
                            lifecycleScope.launch { CrashHandler.shareLog(this@CrashActivity, crash) }
                        }, onRestart = {
                            val target = Intent(this@CrashActivity, MainActivity::class.java)
                            startActivity(Intent.makeRestartActivityTask(target.component))
                            exitProcess(0)
                        })
                    }
                }
            } else {
                ProvideAppInteractionIndication {
                    val scrollState = rememberScrollState()
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                navigationIcon = {
                                    IconButton(
                                        onClick = {
                                            finish()
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = null,
                                        )
                                    }
                                },
                                title = {
                                    Text(stringResource(R.string.crash_app_crashed))
                                },
                            )
                        },
                    ) { paddingValues ->
                        Box(modifier = Modifier.padding(paddingValues)) {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(
                                            scrollState,
                                        ).padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    TextButton(
                                        onClick = {
                                            lifecycleScope.launch {
                                                CrashHandler.shareLog(this@CrashActivity, crash)
                                            }
                                        },
                                    ) {
                                        Text(stringResource(R.string.crash_share_log))
                                    }
                                    TextButton(
                                        onClick = {
                                            val intent =
                                                Intent(this@CrashActivity, MainActivity::class.java)
                                            val restartIntent =
                                                Intent.makeRestartActivityTask(intent.component)
                                            startActivity(restartIntent)
                                            exitProcess(0)
                                        },
                                    ) {
                                        Text(stringResource(R.string.crash_restart_app))
                                    }
                                }
                                ListItem(
                                    headlineContent = {
                                        Text(crash.title)
                                    },
                                )
                                ListItem(
                                    headlineContent = {
                                        Text("Crash Message")
                                    },
                                    supportingContent = {
                                        Text(crash.message)
                                    },
                                )
                                ListItem(
                                    headlineContent = {
                                        Text("Cause Class Name")
                                    },
                                    supportingContent = {
                                        Text(crash.causeClass)
                                    },
                                )
                                ListItem(
                                    headlineContent = {
                                        Text("Crash File")
                                    },
                                    supportingContent = {
                                        Text(crash.causeFile)
                                    },
                                )
                                ListItem(
                                    headlineContent = {
                                        Text("Crash Line")
                                    },
                                    supportingContent = {
                                        Text(crash.causeLine)
                                    },
                                )
                                ListItem(
                                    headlineContent = {
                                        Text("Android Version")
                                    },
                                    supportingContent = {
                                        Text(crash.buildVersion)
                                    },
                                )
                                ListItem(
                                    headlineContent = {
                                        Text("Device Info")
                                    },
                                    supportingContent = {
                                        Text(crash.deviceInfo)
                                    },
                                )
                                ListItem(
                                    headlineContent = {
                                        Text("Stack Trace")
                                    },
                                    supportingContent = {
                                        Text(crash.stackTrace)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Crash reporting stays independent of player/preferences initialization. */
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabletCrashContent(
    crash: Crash,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onRestart: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.crash_app_crashed)) },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Default.Close, stringResource(R.string.close)) } },
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.TopCenter) {
            val wide = maxWidth >= 840.dp
            val summary: @Composable (Modifier) -> Unit = { modifier ->
                Surface(
                    modifier,
                    shape =
                        androidx.compose.foundation.shape
                            .RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            crash.title.substringAfterLast('.'),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            crash.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.crash_restart_app)) }
                        OutlinedButton(
                            onClick = onShare,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.crash_share_log)) }
                    }
                }
            }
            val details: @Composable (Modifier) -> Unit = { modifier ->
                Surface(
                    modifier,
                    shape =
                        androidx.compose.foundation.shape
                            .RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    SelectionContainer {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            Text(
                                stringResource(R.string.crash_log),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            val fields =
                                listOf(
                                    "Exception" to crash.title,
                                    "Crash Message" to crash.message,
                                    "Cause Class Name" to crash.causeClass,
                                    "Crash File" to crash.causeFile,
                                    "Crash Line" to crash.causeLine,
                                    "Android Version" to crash.buildVersion,
                                    "Device Info" to crash.deviceInfo,
                                    "Stack Trace" to crash.stackTrace,
                                )
                            fields.forEach { (label, value) ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        value.ifBlank { "—" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = if (label == "Stack Trace") FontFamily.Monospace else FontFamily.Default,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (wide) {
                Row(Modifier.widthIn(max = 1120.dp).fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    summary(Modifier.width(300.dp))
                    details(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.widthIn(max = 840.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    summary(Modifier.fillMaxWidth())
                    details(Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
}
