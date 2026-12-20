package com.ivor.ivormusic.ui.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.ivor.ivormusic.R
import com.ivor.ivormusic.data.PlaylistDisplayItem
import com.ivor.ivormusic.data.isUnknownArtist
import com.ivor.ivormusic.data.isUnknownTitle
import com.ivor.ivormusic.ui.components.LikeBurstIcon
import com.ivor.ivormusic.ui.theme.GlassCapsule
import com.ivor.ivormusic.ui.theme.GlassSurface
import com.ivor.ivormusic.ui.theme.LocalGlassTokens
import com.ivor.ivormusic.ui.theme.MontserratFamily
import com.ivor.ivormusic.ui.theme.toGlassTokens
import kotlin.math.PI
import kotlin.math.atan2

/**
 * Vinyl Turntable Player — 33 1/3 RPM studio vinyl platter with centered
 * album art label, articulated S-curve brushed-aluminum tonearm that tracks
 * and scrubs playback, ambient album-art refraction backdrop, and floating
 * iOS 26 Liquid Glass transport controls.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VinylPlayerSheetContent(
    viewModel: PlayerViewModel,
    ambientBackground: Boolean = true,
    onCollapse: () -> Unit,
    onLoadMore: () -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    onWatchAsVideo: (() -> Unit)? = null,
    onAlbumClick: (String) -> Unit = {},
    onOpenAlbum: (PlaylistDisplayItem) -> Unit = {}
) {
    val styleWheel = LocalPlayerStyleWheelController.current

    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playerHaptics = rememberPlayerHaptics()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val playWhenReady by viewModel.playWhenReady.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val shuffleModeEnabled by viewModel.shuffleModeEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val currentQueue by viewModel.currentQueue.collectAsState()
    val currentQueueItemId by viewModel.currentQueueItemId.collectAsState()
    val isFavorite by viewModel.isCurrentSongLiked.collectAsState()
    val lyricsResult by viewModel.lyricsResult.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()

    var showQueue by rememberPlayerQueueOpen()
    var showLyrics by remember { mutableStateOf(false) }
    var showOptions by rememberNowPlayingOptionsOpen()

    val swipeToSkip = rememberSwipeToSkip(
        onNext = { playerHaptics.skip(); viewModel.skipToNext() },
        onPrevious = { playerHaptics.skip(); viewModel.skipToPrevious() }
    )

    val scheme = MaterialTheme.colorScheme
    val isLight = scheme.surface.luminance() > 0.5f
    val ground = if (isLight) {
        lerp(scheme.surfaceContainerLow, scheme.primaryContainer, 0.28f)
    } else {
        lerp(scheme.surface, scheme.primaryContainer, 0.20f)
    }
    val ink = scheme.onSurface
    val accent = scheme.primary
    val onAccent = scheme.onPrimary
    val baseGlassTokens = LocalGlassTokens.current ?: scheme.toGlassTokens(accentOverride = accent)
    val glassTokens = remember(baseGlassTokens, accent, isLight) {
        baseGlassTokens.copy(
            tintColor = if (isLight) {
                Color.White.copy(alpha = 0.46f)
            } else {
                lerp(Color(0xFF121418), accent, 0.20f).copy(alpha = 0.62f)
            },
            blurRadius = 22.dp,
            frost = 0.26f
        )
    }

    val sleepTimer = rememberSleepTimerControl(viewModel = viewModel)
    val togglePlay: () -> Unit = {
        playerHaptics.playPause(!viewModel.isPlaying.value)
        viewModel.togglePlayPause()
    }

    // Smooth 33 1/3 RPM rotation accumulator (1 revolution = 1.8s = 200 deg/sec)
    var baseRotationDeg by remember { mutableFloatStateOf(0f) }
    val infiniteTransition = rememberInfiniteTransition(label = "VinylSpin")
    val spinDelta by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing)
        ),
        label = "VinylSpinAngle"
    )
    var frozenAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            baseRotationDeg = frozenAngle % 360f
        }
    }
    val discAngle = if (isPlaying) {
        val current = (baseRotationDeg + spinDelta) % 360f
        frozenAngle = current
        current
    } else {
        baseRotationDeg
    }

    val albumArtUrl = currentSong?.let { it.thumbnailUrl ?: it.albumArtUri?.toString() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ground)
    ) {
        // Live album-art chromatic backdrop so Liquid Glass capsules refract album colors
        ChromaticMistBackground(
            albumArtUrl = albumArtUrl,
            enabled = ambientBackground,
            fallbackColor = ground,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle studio vignette for crisp text & platter contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ground.copy(alpha = if (isLight) 0.30f else 0.36f),
                        0.5f to Color.Transparent,
                        1.0f to (if (isLight) scheme.surfaceContainerLowest else Color(0xFF08090C)).copy(alpha = 0.62f)
                    )
                )
        )

        Crossfade(targetState = showQueue, label = "VinylQueueTransition") { queueVisible ->
            if (queueVisible) {
                EditorialQueueView(
                    queue = currentQueue,
                    currentQueueItemId = currentQueueItemId,
                    onQueueItemClick = { item -> viewModel.skipToQueueItem(item.id) },
                    onRemoveItem = { item -> viewModel.removeQueueItem(item.id) },
                    onMoveSong = { from, to -> viewModel.moveQueueItem(from, to) },
                    onUndoRemove = { viewModel.undoQueueRemoval() },
                    onLoadMore = onLoadMore,
                    isLoadingMore = isLoadingMore,
                    onCollapse = onCollapse,
                    onBackToPlayer = { showQueue = false },
                    onSaveQueue = { name, description, onSaved ->
                        viewModel.saveQueueAsPlaylist(name, description, onSaved)
                    },
                    field = ground,
                    accent = accent
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // ========== FLOATING LIQUID GLASS TOP BAR ==========
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VinylGlassChromeButton(
                            onClick = onCollapse,
                            tokens = glassTokens,
                            ink = ink
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, "Collapse", modifier = Modifier.size(24.dp))
                        }

                        Spacer(Modifier.weight(1f))

                        VinylGlassChromeButton(
                            onClick = { showLyrics = !showLyrics },
                            tokens = glassTokens,
                            ink = ink,
                            checked = showLyrics,
                            accent = accent,
                            onAccent = onAccent
                        ) {
                            Icon(Icons.Rounded.Lyrics, "Lyrics", modifier = Modifier.size(20.dp))
                        }

                        VinylGlassChromeButton(
                            onClick = sleepTimer.open,
                            tokens = glassTokens,
                            ink = ink,
                            checked = sleepTimer.active,
                            accent = accent,
                            onAccent = onAccent
                        ) {
                            Icon(Icons.Rounded.Bedtime, "Sleep timer", modifier = Modifier.size(20.dp))
                        }

                        VinylGlassChromeButton(
                            onClick = { showOptions = true },
                            tokens = glassTokens,
                            ink = ink
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                stringResource(R.string.cd_more_options),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // ========== VINYL PLATTER OR SYNCED LYRICS ==========
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .swipeToSkipFollow(swipeToSkip, SwipeToSkipDefaults.ArtFollow)
                            .swipeToSkip(swipeToSkip, enabled = !showLyrics)
                            .styleWheelHold(styleWheel),
                        contentAlignment = Alignment.Center
                    ) {
                        Crossfade(targetState = showLyrics, label = "VinylStageLyrics") { lyricsVisible ->
                            if (lyricsVisible) {
                                SyncedLyricsView(
                                    lyricsResult = lyricsResult,
                                    currentPositionMs = progress,
                                    isPlaying = isPlaying,
                                    onSeekTo = { viewModel.seekTo(it) },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    primaryColor = accent,
                                    onSurfaceColor = ink,
                                    onSurfaceVariantColor = ink.copy(alpha = 0.62f),
                                    backgroundColor = Color.Transparent
                                )
                            } else {
                                VinylTurntableStage(
                                    song = currentSong,
                                    isPlaying = isPlaying,
                                    discAngle = discAngle,
                                    progressFraction = if (duration > 0L) {
                                        (progress.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                                    } else 0f,
                                    accent = accent,
                                    isLight = isLight,
                                    onTogglePlay = togglePlay,
                                    onScrubFraction = { frac ->
                                        if (duration > 0L) {
                                            viewModel.seekTo((frac.coerceIn(0f, 1f) * duration).toLong())
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // ========== EDITORIAL TRACK TITLE + LIKE ==========
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val title = currentSong?.title?.takeIf { !isUnknownTitle(it) }
                                ?: stringResource(R.string.untitled_song)
                            Crossfade(targetState = title, label = "VinylTitle") { shown ->
                                Text(
                                    text = shown,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = MontserratFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.015).sp
                                    ),
                                    color = ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            val artistName = currentSong?.artist?.takeIf { !isUnknownArtist(it) }
                            Text(
                                text = artistName ?: stringResource(R.string.unknown_artist),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = ink.copy(alpha = 0.76f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = artistName != null) {
                                        artistName?.let(onArtistClick)
                                    }
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        VinylGlassChromeButton(
                            onClick = { viewModel.toggleCurrentSongLike() },
                            tokens = glassTokens,
                            ink = ink
                        ) {
                            LikeBurstIcon(isFavorite = isFavorite, iconSize = 21.dp)
                        }
                    }

                    // ========== FLOATING LIQUID GLASS TRANSPORT DECK ==========
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp),
                        cornerRadius = 30.dp,
                        tokens = glassTokens,
                        enableTextScrim = true
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to (if (isLight) Color.White.copy(alpha = 0.58f) else Color(0xFF101216).copy(alpha = 0.68f)),
                                        1.0f to (if (isLight) Color.White.copy(alpha = 0.72f) else Color(0xFF0B0C0F).copy(alpha = 0.80f))
                                    )
                                )
                        ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            var scrubPosition by remember { mutableStateOf<Float?>(null) }
                            val displayedProgress = scrubPosition?.toLong() ?: progress
                            val scrubReturnPoint = LocalScrubReturnPoint.current
                            val smoothProgress = rememberSmoothProgress(
                                positionMs = progress,
                                durationMs = duration,
                                isPlaying = isPlaying,
                                scrubPositionMs = scrubPosition
                            )
                            val lineStroke = Stroke(
                                width = with(LocalDensity.current) { 3.5.dp.toPx() },
                                cap = StrokeCap.Round
                            )
                            var trackWidthPx by remember { mutableFloatStateOf(1f) }
                            val rangeEnd = duration.toFloat().coerceAtLeast(1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                                    .pointerInput(duration) {
                                        detectTapGestures { offset ->
                                            val target = (offset.x / trackWidthPx).coerceIn(0f, 1f) * rangeEnd
                                            viewModel.seekTo(target.toLong())
                                        }
                                    }
                                    .pointerInput(duration) {
                                        detectDragGestures(
                                            onDragEnd = {
                                                val cancelled = scrubReturnPoint.release()
                                                if (!cancelled) scrubPosition?.let { viewModel.seekTo(it.toLong()) }
                                                scrubPosition = null
                                            },
                                            onDragCancel = {
                                                scrubReturnPoint.release()
                                                scrubPosition = null
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val raw = (change.position.x / trackWidthPx).coerceIn(0f, 1f) * rangeEnd
                                                scrubPosition = scrubReturnPoint.follow(
                                                    value = raw,
                                                    rangeEnd = rangeEnd
                                                ) { smoothProgress.value }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                ExpressiveScrubber(
                                    progress = { smoothProgress.value },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(scrubberTrackHeight(12.dp)),
                                    color = accent,
                                    trackColor = ink.copy(alpha = 0.20f),
                                    stroke = lineStroke,
                                    trackStroke = lineStroke,
                                    amplitude = { if (isPlaying) 0.85f else 0f }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatEditorialTime(displayedProgress),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ink.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = formatEditorialTime(duration),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ink.copy(alpha = 0.72f)
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            // Transport Row inside Liquid Glass Deck
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VinylDeckIconButton(
                                    onClick = { viewModel.toggleShuffle() },
                                    tint = if (shuffleModeEnabled) accent else ink.copy(alpha = 0.72f)
                                ) {
                                    Icon(
                                        Icons.Default.Shuffle,
                                        stringResource(R.string.cd_shuffle),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                VinylDeckIconButton(
                                    onClick = { playerHaptics.skip(); viewModel.skipToPrevious() },
                                    tint = ink
                                ) {
                                    Icon(Icons.Default.SkipPrevious, "Previous", modifier = Modifier.size(32.dp))
                                }

                                // Primary Play/Pause Pill
                                val playInteraction = remember { MutableInteractionSource() }
                                val playPressed by playInteraction.collectIsPressedAsState()
                                val playScale by animateFloatAsState(
                                    targetValue = if (playPressed) 0.91f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "VinylPlayScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .graphicsLayer { scaleX = playScale; scaleY = playScale }
                                        .clip(CircleShape)
                                        .background(accent)
                                        .clickable(
                                            interactionSource = playInteraction,
                                            indication = null,
                                            onClick = togglePlay
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isBuffering && playWhenReady && !isPlaying) {
                                        LoadingIndicator(
                                            modifier = Modifier.size(32.dp),
                                            color = onAccent,
                                            polygons = listOf(
                                                MaterialShapes.SoftBurst,
                                                MaterialShapes.Cookie9Sided,
                                                MaterialShapes.Pill
                                            )
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else stringResource(R.string.cd_play),
                                            tint = onAccent,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                VinylDeckIconButton(
                                    onClick = { playerHaptics.skip(); viewModel.skipToNext() },
                                    tint = ink
                                ) {
                                    Icon(Icons.Default.SkipNext, "Next", modifier = Modifier.size(32.dp))
                                }

                                VinylDeckIconButton(
                                    onClick = {
                                        if (repeatMode == Player.REPEAT_MODE_OFF) showQueue = true
                                        else viewModel.toggleRepeat()
                                    },
                                    tint = if (repeatMode != Player.REPEAT_MODE_OFF) accent else ink.copy(alpha = 0.72f)
                                ) {
                                    Icon(
                                        imageVector = when (repeatMode) {
                                            Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne
                                            Player.REPEAT_MODE_ALL -> Icons.Default.Repeat
                                            else -> Icons.AutoMirrored.Filled.QueueMusic
                                        },
                                        contentDescription = "Repeat or Queue",
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    if (showOptions) {
        currentSong?.let { song ->
            NowPlayingOptionsSheet(
                song = song,
                viewModel = viewModel,
                onDismiss = { showOptions = false },
                onArtistClick = onArtistClick,
                onWatchAsVideo = onWatchAsVideo,
                onAlbumClick = onAlbumClick,
                onOpenAlbum = onOpenAlbum
            )
        }
    }
}

@Composable
private fun VinylTurntableStage(
    song: com.ivor.ivormusic.data.Song?,
    isPlaying: Boolean,
    discAngle: Float,
    progressFraction: Float,
    accent: Color,
    isLight: Boolean,
    onTogglePlay: () -> Unit,
    onScrubFraction: (Float) -> Unit
) {
    var draggingArm by remember { mutableStateOf(false) }
    var dragArmAngle by remember { mutableFloatStateOf(13f) }

    // Tonearm rests parked at 2 deg when paused; sweeps 20 deg (outer groove) -> 39 deg (inner groove)
    val targetArmAngle = when {
        draggingArm -> dragArmAngle
        !isPlaying -> 2f
        else -> 13f + progressFraction * 13f
    }
    val animatedArmAngle by animateFloatAsState(
        targetValue = targetArmAngle,
        animationSpec = if (draggingArm) spring(stiffness = Spring.StiffnessHigh)
        else spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessLow),
        label = "TonearmAngle"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        val discSize = min(maxWidth - 12.dp, maxHeight - 12.dp).coerceAtLeast(220.dp)
        val labelSize = discSize * 0.37f

        Box(
            modifier = Modifier.size(discSize),
            contentAlignment = Alignment.Center
        ) {
            // Smoked studio plinth mat + accent aura behind the platter
            Box(
                modifier = Modifier
                    .fillMaxSize(1.01f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            0.0f to Color.Black.copy(alpha = if (isLight) 0.06f else 0.34f),
                            0.78f to accent.copy(alpha = if (isPlaying) 0.24f else 0.10f),
                            1.0f to Color.Transparent
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f),
                        shape = CircleShape
                    )
            )

            // 1. Studio Matte-Black Vinyl Platter + Brushed Plinth Rim + Micro-Grooves
            Box(
                modifier = Modifier
                    .fillMaxSize(0.95f)
                    .shadow(
                        elevation = 26.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.65f)
                    )
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTogglePlay
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Brushed aluminum turntable platter lip
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to Color(0xFF4A4D57),
                            0.25f to Color(0xFF8C92A4),
                            0.5f to Color(0xFF3E414A),
                            0.75f to Color(0xFF9AA0B2),
                            1.0f to Color(0xFF4A4D57),
                            center = center
                        ),
                        radius = radius,
                        center = center
                    )

                    val vinylRadius = radius * 0.972f

                    // Deep pressed vinyl base
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFF19191E),
                            0.42f to Color(0xFF111115),
                            0.74f to Color(0xFF0A0A0D),
                            0.96f to Color(0xFF17171C),
                            1.0f to Color(0xFF26262E),
                            center = center,
                            radius = vinylRadius
                        ),
                        radius = vinylRadius,
                        center = center
                    )

                    // Rotating vinyl grooves + dual anisotropic light cones
                    rotate(degrees = discAngle, pivot = center) {
                        val grooveStart = vinylRadius * 0.43f
                        val grooveEnd = vinylRadius * 0.945f
                        val step = (grooveEnd - grooveStart) / 30f
                        for (i in 0..30) {
                            val r = grooveStart + i * step
                            val isTrackBand = (i == 9 || i == 19)
                            drawCircle(
                                color = Color.White.copy(
                                    alpha = when {
                                        isTrackBand -> 0.13f
                                        i % 3 == 0 -> 0.075f
                                        else -> 0.032f
                                    }
                                ),
                                radius = r,
                                center = center,
                                style = Stroke(width = if (isTrackBand) 1.8f else 1.05f)
                            )
                        }

                        // Dual diagonal specular reflections across grooves
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.00f to Color.Transparent,
                                0.07f to Color.White.copy(alpha = 0.17f),
                                0.15f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.57f to Color.White.copy(alpha = 0.15f),
                                0.65f to Color.Transparent,
                                1.00f to Color.Transparent,
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = true,
                            size = Size(vinylRadius * 1.92f, vinylRadius * 1.92f),
                            topLeft = Offset(center.x - vinylRadius * 0.96f, center.y - vinylRadius * 0.96f)
                        )
                    }

                    // Run-out inner dead-wax ring around label
                    drawCircle(
                        color = Color.White.copy(alpha = 0.16f),
                        radius = vinylRadius * 0.405f,
                        center = center,
                        style = Stroke(width = 1.5f)
                    )
                }

                // 2. Rotating Center Album Art Label + Brushed Spindle Cap
                Box(
                    modifier = Modifier
                        .size(labelSize)
                        .align(Alignment.Center)
                        .graphicsLayer { rotationZ = discAngle }
                        .clip(CircleShape)
                        .border(2.5.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val artSong = song?.takeIf { it.thumbnailUrl != null || it.albumArtUri != null }
                    if (artSong != null) {
                        PlayerArtwork(
                            song = artSong,
                            contentDescription = "Vinyl Label",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(accent.copy(alpha = 0.42f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    // Subtle inner label ring
                    Box(
                        modifier = Modifier
                            .fillMaxSize(0.84f)
                            .clip(CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    )

                    // Center brushed-steel spindle pin
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0E0F12))
                            .border(2.5.dp, Color(0xFFD8DCE6), CircleShape)
                    )
                }
            }

            // 3. Articulated S-Curve Brushed-Metal Tonearm (Top-Right Gimbal, Draggable to Seek)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val pivot = Offset(size.width * 0.84f, size.height * 0.16f)
                        detectDragGestures(
                            onDragStart = { draggingArm = true },
                            onDragEnd = {
                                if (draggingArm) {
                                    val frac = ((dragArmAngle - 13f) / 13f).coerceIn(0f, 1f)
                                    onScrubFraction(frac)
                                }
                                draggingArm = false
                            },
                            onDragCancel = { draggingArm = false },
                            onDrag = { change, _ ->
                                change.consume()
                                val dx = pivot.x - change.position.x
                                val dy = change.position.y - pivot.y
                                val angleDeg = (atan2(dx, dy) * (180.0 / PI)).toFloat()
                                dragArmAngle = angleDeg.coerceIn(13f, 26f)
                            }
                        )
                    }
            ) {
                val pivot = Offset(size.width * 0.84f, size.height * 0.16f)
                val armLength = size.minDimension * 0.56f
                val armMetal = if (isLight) Color(0xFF4C515C) else Color(0xFFE2E6F0)
                val armHighlight = if (isLight) Color(0xFF7B8190) else Color.White
                val armShadow = Color.Black.copy(alpha = 0.42f)

                rotate(degrees = animatedArmAngle, pivot = pivot) {
                    // Weighted cylindrical counterweight behind gimbal
                    drawLine(
                        color = Color(0xFF23262E),
                        start = Offset(pivot.x, pivot.y - armLength * 0.17f),
                        end = pivot,
                        strokeWidth = 22f,
                        cap = StrokeCap.Butt
                    )
                    drawLine(
                        color = armMetal,
                        start = Offset(pivot.x, pivot.y - armLength * 0.145f),
                        end = Offset(pivot.x, pivot.y - armLength * 0.065f),
                        strokeWidth = 23f,
                        cap = StrokeCap.Butt
                    )

                    // Authentic S-curve tonearm path from gimbal to headshell
                    val sCurve = Path().apply {
                        moveTo(pivot.x, pivot.y)
                        cubicTo(
                            pivot.x + armLength * 0.04f, pivot.y + armLength * 0.34f,
                            pivot.x - armLength * 0.12f, pivot.y + armLength * 0.56f,
                            pivot.x - armLength * 0.13f, pivot.y + armLength * 0.85f
                        )
                    }
                    val shadowCurve = Path().apply {
                        moveTo(pivot.x + 5f, pivot.y + 8f)
                        cubicTo(
                            pivot.x + armLength * 0.04f + 5f, pivot.y + armLength * 0.34f + 8f,
                            pivot.x - armLength * 0.12f + 5f, pivot.y + armLength * 0.56f + 8f,
                            pivot.x - armLength * 0.13f + 5f, pivot.y + armLength * 0.85f + 8f
                        )
                    }

                    // Drop shadow under S-curve
                    drawPath(
                        path = shadowCurve,
                        color = armShadow,
                        style = Stroke(width = 9.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Main brushed-metal S-tube
                    drawPath(
                        path = sCurve,
                        color = armMetal,
                        style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Specular highlight along top of S-tube
                    drawPath(
                        path = sCurve,
                        color = armHighlight.copy(alpha = 0.65f),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Angled Headshell & Cartridge
                    val neck = Offset(pivot.x - armLength * 0.13f, pivot.y + armLength * 0.85f)
                    val tip = Offset(pivot.x - armLength * 0.22f, pivot.y + armLength * 0.99f)
                    drawLine(
                        color = Color(0xFF1F222A),
                        start = neck,
                        end = tip,
                        strokeWidth = 14f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = armMetal,
                        start = neck,
                        end = Offset(
                            neck.x + (tip.x - neck.x) * 0.62f,
                            neck.y + (tip.y - neck.y) * 0.62f
                        ),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round
                    )
                    // Precision stylus jewel tip
                    drawCircle(
                        color = accent,
                        radius = 5.5f,
                        center = tip
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.2f,
                        center = tip
                    )
                }

                // Heavy dual-ring turntable gimbal housing
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = 28f,
                    center = Offset(pivot.x + 2f, pivot.y + 4f)
                )
                drawCircle(
                    color = Color(0xFF1C1E26),
                    radius = 27f,
                    center = pivot
                )
                drawCircle(
                    color = armMetal,
                    radius = 21f,
                    center = pivot,
                    style = Stroke(width = 3.2f)
                )
                drawCircle(
                    color = armMetal,
                    radius = 12f,
                    center = pivot
                )
                drawCircle(
                    color = Color(0xFF1C1E26),
                    radius = 4.5f,
                    center = pivot
                )
            }
        }
    }
}

@Composable
private fun VinylGlassChromeButton(
    onClick: () -> Unit,
    tokens: com.ivor.ivormusic.ui.theme.GlassTokens,
    ink: Color,
    checked: Boolean = false,
    accent: Color = ink,
    onAccent: Color = Color.White,
    content: @Composable () -> Unit
) {
    val activeTokens = remember(tokens, checked, accent) {
        if (checked) tokens.copy(tintColor = accent.copy(alpha = 0.88f)) else tokens
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
        label = "VinylChromeScale"
    )
    GlassCapsule(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        tokens = activeTokens
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides (if (checked) onAccent else ink)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun VinylDeckIconButton(
    onClick: () -> Unit,
    tint: Color,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
        label = "VinylDeckIconScale"
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides tint
        ) {
            content()
        }
    }
}