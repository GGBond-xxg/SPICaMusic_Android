package me.spica27.spicamusic.ui.about

import android.content.Intent
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.spica27.spicamusic.BuildConfig
import me.spica27.spicamusic.R
import me.spica27.spicamusic.ui.theme.GlassDialogActions
import me.spica27.spicamusic.ui.theme.Spacing
import me.spica27.spicamusic.ui.theme.GlassAlertDialog as AlertDialog
import me.spica27.spicamusic.ui.theme.GlassTextButton as TextButton

@Composable
internal fun AppUpdateDialog(
    release: GitHubRelease,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val compactActions = LocalConfiguration.current.screenWidthDp < 600
    val downloader = remember { AppUpdateDownloader(context) }
    val asset = remember(release) { preferredDownloadAsset(release, BuildConfig.TELEGRAM_API_ENCRYPTED.isNotBlank()) }
    val flow = remember(asset, downloader) { asset?.let(downloader::observe) }
    val state = flow?.collectAsStateWithLifecycle(initialValue = UpdateDownloadState.Verifying)?.value ?: UpdateDownloadState.Idle
    var starting by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf(false) }
    val busy = starting || state is UpdateDownloadState.Downloading || state == UpdateDownloadState.Verifying
    LaunchedEffect(state) { if (state != UpdateDownloadState.Idle) starting = false }

    fun install() {
        val ready = state as? UpdateDownloadState.Ready ?: return
        try {
            context.startActivity(updateInstallIntent(context, ready.file))
        } catch (_: Exception) {
            Toast.makeText(context, R.string.about_update_install_failed, Toast.LENGTH_LONG).show()
        }
    }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (context.packageManager.canRequestPackageInstalls()) {
                install()
            } else {
                Toast.makeText(context, R.string.about_update_install_permission, Toast.LENGTH_LONG).show()
            }
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_update_available)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
            ) {
                Text(stringResource(R.string.about_update_message, BuildConfig.VERSION_NAME, release.tagName.removePrefix("v")))
                when {
                    asset == null -> Text(stringResource(R.string.about_update_no_asset))
                    state is UpdateDownloadState.Downloading -> {
                        val total = state.total.takeIf { it > 0 } ?: asset.size
                        if (total > 0) {
                            val progress = (state.downloaded.toDouble() / total).coerceIn(0.0, 1.0).toFloat()
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                            Text(
                                "${(progress * 100).toInt()}% · ${Formatter.formatFileSize(
                                    context,
                                    state.downloaded,
                                )} / ${Formatter.formatFileSize(context, total)}",
                            )
                        } else {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text(Formatter.formatFileSize(context, state.downloaded))
                        }
                        Text(stringResource(if (state.paused) R.string.about_update_waiting else R.string.about_update_background))
                    }
                    state == UpdateDownloadState.Verifying || starting -> {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text(stringResource(if (starting) R.string.about_update_downloading else R.string.about_update_verifying))
                    }
                    state is UpdateDownloadState.Ready -> Text(stringResource(R.string.about_update_ready))
                    state == UpdateDownloadState.Failed || actionError ->
                        Text(
                            stringResource(R.string.about_update_download_failed),
                            color = MaterialTheme.colorScheme.error,
                        )
                }
            }
        },
        confirmButton = {
            val actions: @Composable (Modifier) -> Unit = { buttonModifier ->
                val buttonPadding =
                    if (compactActions) {
                        PaddingValues(
                            horizontal = 4.dp,
                        )
                    } else {
                        androidx.compose.material3.ButtonDefaults.TextButtonContentPadding
                    }
                TextButton(onClick = onDismiss, modifier = buttonModifier, contentPadding = buttonPadding) {
                    Text(stringResource(R.string.about_update_close), maxLines = if (compactActions) 1 else Int.MAX_VALUE)
                }
                if (compactActions) {
                    TextButton(onClick = {
                        if (busy) {
                            scope.launch { asset?.let { downloader.cancel(it) } }
                        } else {
                            onDismiss()
                        }
                    }, modifier = buttonModifier, contentPadding = buttonPadding) {
                        Text(stringResource(R.string.cancel), maxLines = if (compactActions) 1 else Int.MAX_VALUE)
                    }
                } else if (state is UpdateDownloadState.Downloading) {
                    TextButton(onClick = {
                        scope.launch { asset?.let { downloader.cancel(it) } }
                    }) { Text(stringResource(R.string.about_update_cancel_download)) }
                } else if (!busy && state !is UpdateDownloadState.Ready) {
                    TextButton(onClick = {
                        IgnoredUpdateStore.ignore(context, release.tagName)
                        onDismiss()
                    }) { Text(stringResource(R.string.about_update_ignore)) }
                }
                TextButton(
                    modifier = buttonModifier,
                    contentPadding = buttonPadding,
                    enabled = asset != null && !busy,
                    onClick = {
                        if (state is UpdateDownloadState.Ready) {
                            if (context.packageManager.canRequestPackageInstalls()) {
                                install()
                            } else {
                                try {
                                    permissionLauncher.launch(
                                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri()),
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(context, R.string.about_update_install_permission, Toast.LENGTH_LONG).show()
                                }
                            }
                        } else {
                            starting = true
                            actionError = false
                            scope.launch {
                                try {
                                    downloader.start(checkNotNull(asset), release.tagName)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    starting = false
                                    actionError = true
                                }
                            }
                        }
                    },
                ) {
                    Text(
                        stringResource(
                            when {
                                state is UpdateDownloadState.Ready -> R.string.about_update_install
                                compactActions -> R.string.about_update_download_action
                                busy -> R.string.about_update_downloading
                                state == UpdateDownloadState.Failed || actionError -> R.string.about_update_retry
                                else -> R.string.about_update_upgrade
                            },
                        ),
                        maxLines = if (compactActions) 1 else Int.MAX_VALUE,
                    )
                }
            }
            if (compactActions) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { actions(Modifier) }
            } else {
                GlassDialogActions { actions(Modifier) }
            }
        },
    )
}
