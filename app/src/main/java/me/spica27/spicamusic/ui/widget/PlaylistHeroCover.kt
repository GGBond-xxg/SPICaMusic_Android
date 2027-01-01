package me.spica27.spicamusic.ui.widget

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

// Keep the known first-track URI while paging reloads on a subsequent visit. The image loader
// retains responsibility for disk/memory artwork caching; this cache contains no bitmap data.
private val firstCoverPreferences by lazy {
    me.spica27.spicamusic.App
        .getInstance()
        .getSharedPreferences("playlist_first_covers", android.content.Context.MODE_PRIVATE)
}
private val firstTrackCovers by lazy {
    mutableStateMapOf<String, Uri>().apply {
        firstCoverPreferences.all.forEach { (key, value) ->
            (value as? String)?.takeIf(String::isNotBlank)?.let { put(key, Uri.parse(it)) }
        }
    }
}

@Composable
internal fun rememberPlaylistFirstCover(
    key: String,
    uri: Uri?,
    empty: Boolean,
): Uri? {
    val retained = firstTrackCovers[key]
    LaunchedEffect(key, uri, empty) {
        when {
            empty && key in firstTrackCovers -> {
                firstTrackCovers.remove(key)
                firstCoverPreferences.edit().remove(key).apply()
            }
            !empty && uri != null && firstTrackCovers[key] != uri -> {
                firstTrackCovers[key] = uri
                val editor = firstCoverPreferences.edit().putString(key, uri.toString())
                if (firstTrackCovers.size > 64) {
                    val oldest = firstTrackCovers.keys.first { it != key }
                    firstTrackCovers.remove(oldest)
                    editor.remove(oldest)
                }
                editor.apply()
            }
        }
    }
    return if (empty) null else uri ?: retained
}

/** Playlist artwork, then first-track artwork (and its album), then a centered default icon. */
@Composable
fun PlaylistHeroCover(
    uri: Uri?,
    modifier: Modifier = Modifier,
    fallbackUri: Uri? = null,
    albumFallbackUri: Uri? = null,
) {
    Box(
        modifier.then(
            if (LocalConfiguration.current.screenWidthDp >=
                600
            ) {
                Modifier.clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            } else {
                Modifier
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        val placeholder: @Composable () -> Unit = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.MusicNote,
                    null,
                    Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                )
            }
        }
        val firstTrack: @Composable () -> Unit = {
            if (fallbackUri != null) {
                AudioCover(
                    uri = fallbackUri,
                    fallbackUri = albumFallbackUri,
                    modifier = Modifier.fillMaxSize(),
                    placeHolder = placeholder,
                )
            } else {
                placeholder()
            }
        }
        if (uri != null) {
            AudioCover(uri = uri, modifier = Modifier.fillMaxSize(), placeHolder = firstTrack)
        } else {
            firstTrack()
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                    0.35f to MaterialTheme.colorScheme.background.copy(alpha = 0f),
                    0.75f to MaterialTheme.colorScheme.background.copy(alpha = 0f),
                    1f to MaterialTheme.colorScheme.background,
                ),
            ),
        )
    }
}
