package me.spica27.spicamusic.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch
import me.spica27.spicamusic.R
import me.spica27.spicamusic.common.entity.ProgressBarStyle
import me.spica27.spicamusic.core.preferences.PreferencesManager
import me.spica27.spicamusic.ui.player.pages.CurrentPlaylistPage
import me.spica27.spicamusic.ui.theme.LocalGlassBackdrop
import me.spica27.spicamusic.ui.theme.LocalGlassEnabled
import me.spica27.spicamusic.ui.theme.LocalGlassOverlay
import me.spica27.spicamusic.ui.widget.FluidMusicBackground
import me.spica27.spicamusic.ui.widget.LyricsDisplayMode
import me.spica27.spicamusic.ui.widget.StableAudioCover
import me.spica27.spicamusic.utils.albumCoverFallbackUri
import me.spica27.spicamusic.utils.rememberRetainedDominantColorFromUri
import org.koin.compose.koinInject

/** Tablet-only playback workspace. No phone player layout is changed. */
@Composable
internal fun TabletPlayer(
    fullscreen: Boolean,
    onFullscreen: () -> Unit,
    onClose: () -> Unit,
    showBackground: Boolean = true,
    visibilityProgressProvider: () -> Float = { 1f },
    retainedCoverPainter: Painter? = null,
    onCoverPainterReady: (Painter) -> Unit = {},
    coverAlpha: () -> Float = { 1f },
    onCoverCoordinates: (LayoutCoordinates) -> Unit = {},
) {
    val compactPager = rememberPagerState(pageCount = { 3 })
    val readingPager = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    var editor by rememberSaveable { mutableStateOf(false) }
    val player = LocalPlayerViewModel.current
    val media by player.currentMediaItem.collectAsStateWithLifecycle()
    val coverUri = media?.mediaMetadata?.artworkUri ?: media?.mediaMetadata?.albumCoverFallbackUri()
    val preparedCoverColor =
        rememberRetainedDominantColorFromUri(
            uri = coverUri,
            fallbackColor = MaterialTheme.colorScheme.primary,
        )
    val coverColor by
        animateColorAsState(
            targetValue = preparedCoverColor,
            animationSpec = tween(durationMillis = 720, easing = EaseOutCubic),
            label = "TabletPlayerBackdropColor",
        )
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var isAppInForeground by
        remember(lifecycle) {
            mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        }
    DisposableEffect(lifecycle) {
        val observer =
            LifecycleEventObserver { _, _ ->
                isAppInForeground = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val playerBackdrop = rememberLayerBackdrop()
    val glass = LocalGlassEnabled.current

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    if (fullscreen) {
                        MaterialTheme.colorScheme.background
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ),
    ) {
        // Tablet players previously had no dynamic background at all. Share the phone player's
        // spectrum/cover backdrop so the configured effect also works in the pad workspace.
        if (showBackground) {
            FluidMusicBackground(
                modifier = Modifier.matchParentSize(),
                glassBackdrop = if (glass) playerBackdrop else null,
                coverColor = coverColor,
                isDarkMode = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
                coverUri = { coverUri },
                active = isAppInForeground,
                foreground = isAppInForeground,
                visibilityProgressProvider = visibilityProgressProvider,
            )
        }
        CompositionLocalProvider(
            LocalGlassBackdrop provides playerBackdrop,
            LocalGlassOverlay provides false,
        ) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (fullscreen) {
                            Modifier.safeDrawingPadding()
                        } else {
                            Modifier
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                                ).navigationBarsPadding()
                        },
                    ),
            ) {
                val wide = fullscreen && maxWidth >= 840.dp
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(
                            if (fullscreen) {
                                PaddingValues(24.dp)
                            } else {
                                PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)
                            },
                        ),
                ) {
                    if (wide) {
                        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = onClose) {
                                Icon(Icons.Default.CloseFullscreen, stringResource(R.string.tablet_exit_fullscreen))
                            }
                        }
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                            Box(Modifier.weight(0.46f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                TabletNowPlaying(
                                    Modifier.widthIn(max = 480.dp).fillMaxSize(),
                                    fullscreen = true,
                                    retainedPainter = retainedCoverPainter,
                                    onCoverPainterReady = onCoverPainterReady,
                                    coverAlpha = coverAlpha,
                                    onCoverCoordinates = onCoverCoordinates,
                                )
                            }
                            Surface(
                                Modifier.weight(0.54f).fillMaxHeight(),
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
                            ) {
                                Box(Modifier.fillMaxSize().padding(16.dp)) {
                                    Column(Modifier.fillMaxSize()) {
                                        TabletPlayerTitleBar(
                                            tab = readingPager.currentPage,
                                            labels = listOf(stringResource(R.string.tablet_lyrics), stringResource(R.string.queue)),
                                            onSelect = { scope.launch { readingPager.animateScrollToPage(it) } },
                                        )
                                        HorizontalPager(state = readingPager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                                            TabletPlayerReadingPane(
                                                queue = page == 1,
                                                editor = editor && readingPager.currentPage == page,
                                                onEditorDismiss = { editor = false },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                    // Keep the lyrics editor action at the bottom-right corner where it
                                    // is easy to reach on a tablet, instead of the top tab bar.
                                    if (readingPager.currentPage == 0 && media != null) {
                                        SmallFloatingActionButton(
                                            onClick = { editor = true },
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                                        ) {
                                            Icon(Icons.Default.EditNote, stringResource(R.string.lyrics_editor))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TabletPlayerTitleBar(
                                compactPager.currentPage,
                                listOf(
                                    stringResource(R.string.playing),
                                    stringResource(R.string.tablet_lyrics),
                                    stringResource(R.string.queue),
                                ),
                                onSelect = { scope.launch { compactPager.animateScrollToPage(it) } },
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = if (fullscreen) onClose else onFullscreen) {
                                Icon(
                                    if (fullscreen) Icons.Default.CloseFullscreen else Icons.Default.Fullscreen,
                                    stringResource(if (fullscreen) R.string.tablet_exit_fullscreen else R.string.tablet_fullscreen_player),
                                )
                            }
                        }
                        HorizontalPager(state = compactPager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                            if (page == 0) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    TabletNowPlaying(
                                        Modifier.widthIn(max = 480.dp).fillMaxSize(),
                                        fullscreen,
                                        retainedPainter = retainedCoverPainter,
                                        onCoverPainterReady = onCoverPainterReady,
                                        coverAlpha = coverAlpha,
                                        onCoverCoordinates = onCoverCoordinates,
                                    )
                                }
                            } else {
                                Box(Modifier.fillMaxSize()) {
                                    TabletPlayerReadingPane(
                                        queue = page == 2,
                                        editor = editor && compactPager.currentPage == page,
                                        onEditorDismiss = { editor = false },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (page == 1 && media != null) {
                                        SmallFloatingActionButton(
                                            onClick = { editor = true },
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                                        ) {
                                            Icon(Icons.Default.EditNote, stringResource(R.string.lyrics_editor))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletPlayerTitleBar(
    tab: Int,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { index, label ->
            val selected = tab == index
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = if (selected) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TabletPlayerReadingPane(
    queue: Boolean,
    editor: Boolean,
    onEditorDismiss: () -> Unit,
    modifier: Modifier,
) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
        if (queue) {
            MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(inversePrimary = MaterialTheme.colorScheme.onSurfaceVariant)) {
                CurrentPlaylistPage(Modifier.fillMaxSize())
            }
        } else {
            LyricsPanel(Modifier.fillMaxSize(), showEditor = editor, onEditorDismiss = onEditorDismiss)
        }
    }
}

@Composable
private fun TabletNowPlaying(
    modifier: Modifier,
    fullscreen: Boolean,
    retainedPainter: Painter? = null,
    onCoverPainterReady: (Painter) -> Unit = {},
    coverAlpha: () -> Float = { 1f },
    onCoverCoordinates: (LayoutCoordinates) -> Unit = {},
) {
    val player = LocalPlayerViewModel.current
    val media by player.currentMediaItem.collectAsStateWithLifecycle()
    val duration by player.currentDuration.collectAsStateWithLifecycle()
    var quality by rememberSaveable { mutableStateOf(false) }
    var sources by rememberSaveable { mutableStateOf(false) }
    val sourceState by player.playbackSourcePickerState.collectAsStateWithLifecycle()
    val qualityInfo = remember(media) { media.toAudioQualityInfo() }
    val cover = media?.mediaMetadata?.artworkUri ?: media?.mediaMetadata?.albumCoverFallbackUri()

    if (quality) {
        PlayerAudioQualitySheet(
            qualityInfo,
            player,
            onPlaybackSourceClick =
                if (qualityInfo.cloudProvider != null) {
                    (
                        {
                            quality = false
                            sources = true
                            player.refreshPlaybackSources()
                        }
                    )
                } else {
                    null
                },
            onDismiss = { quality = false },
        )
    }
    if (sources) {
        PlaybackSourceDialog(state = sourceState, onSelect = {
            player.selectPlaybackSource(it)
            sources = false
        }, onDismiss = {
            sources =
                false
        })
    }
    BoxWithConstraints(modifier) {
        val viewportHeight = maxHeight
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // Measure the real controls/lyric height first, then give the cover the remaining room.
            // Progress styles and larger fonts can change the body height independently.
            SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
                val horizontalPadding = 16.dp.roundToPx()
                val verticalPadding = 12.dp.roundToPx()
                val gap = 16.dp.roundToPx()
                val contentWidth = (constraints.maxWidth - horizontalPadding * 2).coerceAtLeast(1)
                val header =
                    subcompose("header") {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    media
                                        ?.mediaMetadata
                                        ?.title
                                        ?.toString()
                                        ?.takeIf { it.isNotBlank() }
                                        ?: stringResource(if (media == null) R.string.tablet_player_empty else R.string.unknown_song),
                                    style = if (fullscreen) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth().basicMarquee(),
                                )
                                Text(
                                    media
                                        ?.mediaMetadata
                                        ?.artist
                                        ?.toString()
                                        ?.takeIf { it.isNotBlank() }
                                        ?: stringResource(if (media == null) R.string.tablet_choose_music else R.string.unknown_artist),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(onClick = { quality = true }, enabled = media != null) {
                                Text(stringResource(R.string.player_audio_quality_and_effects))
                            }
                        }
                    }.single().measure(Constraints(minWidth = contentWidth, maxWidth = contentWidth))
                val controls =
                    subcompose("controls") { TabletPlaybackControls(duration) }
                        .single()
                        .measure(Constraints(minWidth = contentWidth, maxWidth = contentWidth))
                val bodyGap = 12.dp.roundToPx()
                val maxArtwork = minOf(contentWidth, (if (fullscreen) 340.dp else 220.dp).roundToPx())
                val minArtwork = minOf(maxArtwork, 96.dp.roundToPx())
                // Controls keep their natural height. Only the lyric viewport and artwork share
                // the remaining space; unusually short windows can still scroll the whole group.
                val lyricHeight =
                    if (fullscreen) {
                        0
                    } else {
                        (
                            viewportHeight.roundToPx() - verticalPadding * 2 - gap - minArtwork -
                                header.height - controls.height - bodyGap * 2
                        ).coerceIn(64.dp.roundToPx(), 128.dp.roundToPx())
                    }
                val lyric =
                    if (fullscreen) {
                        null
                    } else {
                        subcompose("lyric") { TabletLyricPreview() }
                            .single()
                            .measure(Constraints.fixed(contentWidth, lyricHeight))
                    }
                val bodyHeight =
                    header.height + controls.height + (lyric?.height ?: 0) +
                        bodyGap * (if (lyric == null) 1 else 2)
                val artworkEdge =
                    (viewportHeight.roundToPx() - verticalPadding * 2 - gap - bodyHeight)
                        .coerceIn(minArtwork, maxArtwork)
                val artwork =
                    subcompose("artwork") {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .onGloballyPositioned { onCoverCoordinates(it) }
                                .graphicsLayer { alpha = coverAlpha() }
                                .clip(RoundedCornerShape(if (fullscreen) 28.dp else 22.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (cover != null) {
                                StableAudioCover(
                                    uri = cover,
                                    retainedPainter = retainedPainter,
                                    modifier = Modifier.fillMaxSize(),
                                    onPainterReady = onCoverPainterReady,
                                    placeHolder = {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.MusicNote,
                                                null,
                                                Modifier.size(64.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    },
                                )
                            } else {
                                Icon(
                                    Icons.Default.MusicNote,
                                    null,
                                    Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }.single().measure(Constraints.fixed(artworkEdge, artworkEdge))
                val groupHeight = artworkEdge + gap + bodyHeight
                val height = maxOf(viewportHeight.roundToPx(), groupHeight + verticalPadding * 2)
                layout(constraints.maxWidth, height) {
                    val top = (height - groupHeight) / 2
                    artwork.placeRelative((constraints.maxWidth - artworkEdge) / 2, top)
                    var bodyTop = top + artworkEdge + gap
                    header.placeRelative(horizontalPadding, bodyTop)
                    bodyTop += header.height + bodyGap
                    lyric?.let {
                        it.placeRelative(horizontalPadding, bodyTop)
                        bodyTop += it.height + bodyGap
                    }
                    controls.placeRelative(horizontalPadding, bodyTop)
                }
            }
        }
    }
}

/** The same renderer, timing, typography preferences and word effects as the lyrics page. */
@Composable
private fun TabletLyricPreview() {
    LyricsPanel(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    // A short lyric viewport needs soft edges instead of visibly cut off lines.
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.08f to Color.Black,
                                0.8f to Color.Black,
                                1f to Color.Transparent,
                            ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        displayMode = LyricsDisplayMode.PlayerPreview,
    )
}

/** Position is collected in this leaf so the cover, reader and browser do not recompose every tick. */
@Composable
private fun TabletPlaybackControls(duration: Long) {
    val player = LocalPlayerViewModel.current
    val media by player.currentMediaItem.collectAsStateWithLifecycle()
    val position by player.currentPosition.collectAsStateWithLifecycle()
    val playing by player.isPlaying.collectAsStateWithLifecycle()
    val mode by player.playMode.collectAsStateWithLifecycle()
    val liked by player.currentSongIsLike.collectAsStateWithLifecycle()
    val remaining by player.sleepTimerRemainingMs.collectAsStateWithLifecycle()
    val timerDuration by player.sleepTimerDurationMs.collectAsStateWithLifecycle()
    val finishSong by player.sleepTimerFinishCurrentSong.collectAsStateWithLifecycle()
    val preferences: PreferencesManager = koinInject()
    val progressStyle by preferences
        .getString(PreferencesManager.Keys.PROGRESS_BAR_STYLE, ProgressBarStyle.ExpressiveWavy.value)
        .collectAsStateWithLifecycle(ProgressBarStyle.ExpressiveWavy.value)
    var seeking by remember(media?.mediaId) { mutableStateOf(false) }
    var seek by remember(media?.mediaId) { mutableFloatStateOf(0f) }
    Box(Modifier.fillMaxWidth()) {
        PlayerPlaybackBottomSection(
            adaptiveControls = true,
            progressKey = media?.mediaId,
            progress =
                if (seeking) {
                    seek
                } else if (duration >
                    0
                ) {
                    (position.toFloat() / duration).coerceIn(0f, 1f)
                } else {
                    0f
                },
            currentPosition = if (seeking) (seek * duration).toLong() else position,
            duration = duration,
            isPlaying = playing,
            isSeeking = seeking,
            playMode = mode,
            isLike = liked,
            progressBarStyle = ProgressBarStyle.fromString(progressStyle),
            fftDrawData = player.fftDrawData,
            amplitudes = LocalTabletWaveform.current.value,
            onProgressChange = {
                if (media != null && duration > 0) {
                    seeking = true
                    seek = it
                }
            },
            onProgressChangeFinished = {
                if (seeking) player.seekTo((seek * duration).toLong())
                seeking = false
            },
            onPlayPauseClick = { if (media != null) player.togglePlayPause() },
            onPreviousClick = { if (media != null) player.skipToPrevious() },
            onNextClick = { if (media != null) player.skipToNext() },
            onPlayModeClick = player::togglePlayMode,
            onFavoriteClick = player::toggleLikeCurrentSong,
            sleepTimerRemainingMs = remaining,
            sleepTimerDurationMs = timerDuration,
            onSleepTimerSet = player::setSleepTimer,
            onSleepTimerCancel = player::cancelSleepTimer,
            sleepTimerFinishCurrentSong = finishSong,
            onSleepTimerFinishCurrentSongChange = player::setSleepTimerFinishCurrentSong,
        )
    }
}

internal val LocalTabletWaveform = staticCompositionLocalOf<State<List<Int>>> { error("Tablet waveform owner missing") }

/** One waveform extraction shared by the sidebar and fullscreen player. */
@Composable
internal fun rememberTabletWaveform(): State<List<Int>> {
    val player = LocalPlayerViewModel.current
    val media by player.currentMediaItem.collectAsStateWithLifecycle()
    val preferences: PreferencesManager = koinInject()
    val style by preferences
        .getString(PreferencesManager.Keys.PROGRESS_BAR_STYLE, ProgressBarStyle.ExpressiveWavy.value)
        .collectAsStateWithLifecycle(ProgressBarStyle.ExpressiveWavy.value)
    val amplituda: com.linc.amplituda.Amplituda = koinInject()
    val songs: me.spica27.spicamusic.feature.library.domain.SongUseCases = koinInject()
    val cache = remember { linkedMapOf<String, List<Int>>() }
    return produceState(emptyList(), media?.mediaId, style) {
        val id = media?.mediaId ?: return@produceState
        val mode = ProgressBarStyle.fromString(style)
        if (mode != ProgressBarStyle.TimeDomainWaveform && mode != ProgressBarStyle.SongStructureWave) {
            value = emptyList()
            return@produceState
        }
        val preview = createImmediateWaveform(id)
        value = cache[id]?.ifEmpty { preview } ?: preview
        if (id !in cache) {
            val samples = loadAmplitudeData(media, amplituda, songs)
            if (cache.size >= 3) cache.remove(cache.keys.first())
            cache[id] = samples
            value = samples.ifEmpty { preview }
        }
    }
}
