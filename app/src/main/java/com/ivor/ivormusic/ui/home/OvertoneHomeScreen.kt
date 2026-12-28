package com.ivor.ivormusic.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivor.ivormusic.data.PlaylistDisplayItem
import com.ivor.ivormusic.data.Song
import com.ivor.ivormusic.data.isUnknownArtist
import com.ivor.ivormusic.data.isUnknownTitle
import com.ivor.ivormusic.ui.player.PlayerArtwork

object OvertoneThemeState {
    val homeStyle = androidx.compose.runtime.mutableStateOf(OvertoneHomeStyle.CLASSIC)
}

enum class OvertoneHomeStyle(val label: String) {
    CLASSIC("Classic"),
    OVERTONE("Overtone")
}

private enum class OvertoneSection {
    HERO_PAGER,
    RECOMMENDED,
    CHARTS,
    QUICK_PICKS,
    CONTINUE_LISTENING
}

private data class OvertoneHeroSlide(
    val id: String,
    val kicker: String,
    val heading: String,
    val subtitle: String,
    val cardTitle: String,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector,
    val queue: List<Song>,
    val targetPlaylist: PlaylistDisplayItem? = null,
    val openLiked: Boolean = false,
    val spinTrigger: Boolean = false
)

private data class OvertoneChartCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OvertoneHomeScreen(
    songs: List<Song>,
    recentlyPlayed: List<Song>,
    likedSongs: List<Song>,
    playlists: List<PlaylistDisplayItem>,
    currentSongId: String?,
    isPlaying: Boolean,
    isInitialLoading: Boolean,
    onSongLongPress: (Song) -> Unit,
    onSongClick: (Song) -> Unit,
    onPlaySongs: (List<Song>, Song?) -> Unit,
    onRecentClick: (Song) -> Unit,
    onPlaylistClick: (PlaylistDisplayItem) -> Unit,
    onOpenLiked: () -> Unit,
    onSpinClick: (String) -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    isDarkMode: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel? = null,
    videoMode: Boolean = false,
    onVideoModeToggle: ((Boolean) -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    hiddenSections: Set<Any> = emptySet()
) {
    if (false) {
        onProfileClick(); onSettingsClick(); onDownloadsClick()
        viewModel?.hashCode(); videoMode.hashCode(); onVideoModeToggle?.hashCode()
    }

    val haptics = LocalHapticFeedback.current
    val baseBg = MaterialTheme.colorScheme.background
    val isAmoledPureBlack = isDarkMode && baseBg.luminance() < 0.015f

    val pageBackground = when {
        isAmoledPureBlack -> Color.Black
        isDarkMode -> lerp(baseBg, Color(0xFF0A0D12), 0.35f)
        else -> lerp(baseBg, Color(0xFFF6F7FA), 0.55f)
    }

    val cardSurface = when {
        isAmoledPureBlack -> Color(0xFF101216)
        isDarkMode -> lerp(MaterialTheme.colorScheme.surfaceContainerHigh, Color.White, 0.03f)
        else -> Color.White
    }

    val hairlineColor = if (isDarkMode) {
        Color.White.copy(alpha = if (isAmoledPureBlack) 0.10f else 0.08f)
    } else {
        Color.Black.copy(alpha = 0.06f)
    }

    val primaryText = MaterialTheme.colorScheme.onBackground
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = MaterialTheme.colorScheme.primary

    val quickPickSongs: List<Song> = remember(songs, recentlyPlayed) {
        val primary = songs.filter { !isUnknownTitle(it.title) }.take(8)
        if (primary.isNotEmpty()) primary else recentlyPlayed.take(8)
    }

    val recommendedSongs: List<Song> = remember(songs, recentlyPlayed, likedSongs) {
        (likedSongs + recentlyPlayed + songs)
            .distinctBy { it.id }
            .take(12)
    }

    val continueListeningSongs: List<Song> = remember(recentlyPlayed, songs) {
        (recentlyPlayed + songs)
            .distinctBy { it.id }
            .take(10)
    }

    val heroSlides: List<OvertoneHeroSlide> = remember(songs, likedSongs, recommendedSongs, playlists) {
        val dailyQueue = (likedSongs + songs).distinctBy { it.id }.ifEmpty { songs }
        val newReleasesQueue = recommendedSongs.ifEmpty { songs }
        listOf(
            OvertoneHeroSlide(
                id = "mixed_daily",
                kicker = "Daily picks",
                heading = "Mixed for you",
                subtitle = "Tailored blends from what you spin most",
                cardTitle = "Daily Mix",
                startColor = Color(0xFFFF4B5C),
                endColor = Color(0xFFE11D48),
                icon = Icons.Rounded.CalendarMonth,
                queue = dailyQueue,
                spinTrigger = true
            ),
            OvertoneHeroSlide(
                id = "new_releases",
                kicker = "Fresh drops",
                heading = "New releases",
                subtitle = "Recent tracks and albums ready to queue",
                cardTitle = "New Releases",
                startColor = Color(0xFF8B5CF6),
                endColor = Color(0xFF5B21B6),
                icon = Icons.Rounded.NewReleases,
                queue = newReleasesQueue,
                targetPlaylist = playlists.firstOrNull()
            ),
            OvertoneHeroSlide(
                id = "liked_blend",
                kicker = "Saved rotation",
                heading = "Your favorites",
                subtitle = "Instant access to your liked tracks",
                cardTitle = "Liked Songs",
                startColor = Color(0xFF2563EB),
                endColor = Color(0xFF0EA5E9),
                icon = Icons.Rounded.AutoAwesome,
                queue = likedSongs.ifEmpty { songs },
                openLiked = true
            )
        )
    }

    val chartCards: List<OvertoneChartCardItem> = remember(songs, likedSongs, recommendedSongs) {
        val topPool = songs.ifEmpty { recommendedSongs }
        val likedPool = likedSongs.ifEmpty { topPool }
        listOf(
            OvertoneChartCardItem(
                id = "chart_top",
                title = "Top 20 Picks",
                subtitle = "Most played tracks",
                startColor = Color(0xFFEA580C),
                endColor = Color(0xFFBE123C),
                icon = Icons.Rounded.TrendingUp,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (topPool.isNotEmpty()) onPlaySongs(topPool, topPool.first())
                }
            ),
            OvertoneChartCardItem(
                id = "chart_pulse",
                title = "Fresh Pulse",
                subtitle = "Energetic queue",
                startColor = Color(0xFF0D9488),
                endColor = Color(0xFF1D4ED8),
                icon = Icons.Rounded.LocalFireDepartment,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (likedPool.isNotEmpty()) onPlaySongs(likedPool.shuffled(), null)
                }
            )
        )
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(pageBackground),
        contentPadding = PaddingValues(
            start = 0.dp,
            end = 0.dp,
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item(key = "overtone_collapsing_header", contentType = "header") {
            val collapseProgress by remember(listState) {
                derivedStateOf {
                    when {
                        listState.firstVisibleItemIndex > 0 -> 1f
                        else -> (listState.firstVisibleItemScrollOffset / 150f).coerceIn(0f, 1f)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 12.dp,
                        bottom = 8.dp
                    )
                    .graphicsLayer {
                        val s = 1f - 0.24f * collapseProgress
                        scaleX = s
                        scaleY = s
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        translationY = -6f * collapseProgress
                    }
            ) {
                Text(
                    text = "Home",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6f).sp
                    ),
                    color = primaryText,
                    maxLines = 1
                )
            }
        }

        if (OvertoneSection.HERO_PAGER !in hiddenSections) {
            item(key = "overtone_hero_pager") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(
                        items = heroSlides,
                        key = { "hero_${it.id}" }
                    ) { slide ->
                        OvertoneHeroPagerCard(
                            slide = slide,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when {
                                    slide.openLiked -> onOpenLiked()
                                    slide.targetPlaylist != null -> onPlaylistClick(slide.targetPlaylist)
                                    slide.spinTrigger -> onSpinClick("overtone_hero_${slide.id}")
                                    slide.queue.isNotEmpty() -> onPlaySongs(slide.queue, slide.queue.first())
                                }
                            }
                        )
                    }
                }
            }
        }

        if (OvertoneSection.RECOMMENDED !in hiddenSections) {
            item(key = "overtone_recommended_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Recommended for you",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2f).sp
                        ),
                        color = primaryText,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    if (isInitialLoading && recommendedSongs.isEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(4) {
                                OvertoneRecommendedShimmer(cardSurface = cardSurface)
                            }
                        }
                    } else if (recommendedSongs.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                items = recommendedSongs,
                                key = { "rec_${it.id}" }
                            ) { song ->
                                OvertoneRecommendedCard(
                                    song = song,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    cardSurface = cardSurface,
                                    hairlineColor = hairlineColor,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSongClick(song)
                                    },
                                    onLongPress = { onSongLongPress(song) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (OvertoneSection.CHARTS !in hiddenSections) {
            item(key = "overtone_charts_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Charts",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2f).sp
                        ),
                        color = primaryText,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    val chartSongs = remember(songs, recommendedSongs) {
                            (songs + recommendedSongs).distinctBy { it.id }.take(10)
                        }
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                items = chartSongs,
                                key = { "chart_song_${it.id}" }
                            ) { song ->
                                OvertoneRecommendedCard(
                                    song = song,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    cardSurface = cardSurface,
                                    hairlineColor = hairlineColor,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPlaySongs(chartSongs, song)
                                    },
                                    onLongPress = { onSongLongPress(song) }
                                )
                            }
                        }
                }
            }
        }

        if (OvertoneSection.QUICK_PICKS !in hiddenSections) {
            item(key = "overtone_quick_picks_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Quick picks",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2f).sp
                            ),
                            color = primaryText
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OvertoneRoundAction(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (quickPickSongs.isNotEmpty()) {
                                        onPlaySongs(quickPickSongs.shuffled(), null)
                                    }
                                },
                                containerColor = cardSurface,
                                borderColor = hairlineColor,
                                contentColor = primaryText,
                                icon = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle Quick picks"
                            )
                            OvertoneRoundAction(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (quickPickSongs.isNotEmpty()) {
                                        onPlaySongs(quickPickSongs, quickPickSongs.first())
                                    }
                                },
                                containerColor = primaryText,
                                borderColor = Color.Transparent,
                                contentColor = pageBackground,
                                icon = Icons.Rounded.PlayArrow,
                                contentDescription = "Play Quick picks"
                            )
                        }
                    }

                    if (isInitialLoading && quickPickSongs.isEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(4) {
                                OvertoneQuickPickShimmer(
                                    cardSurface = cardSurface,
                                    hairlineColor = hairlineColor
                                )
                            }
                        }
                    } else if (quickPickSongs.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            quickPickSongs.forEach { song ->
                                val isCurrent = currentSongId == song.id
                                OvertoneQuickPickRow(
                                    song = song,
                                    isCurrent = isCurrent,
                                    isPlaying = isCurrent && isPlaying,
                                    accentColor = accentColor,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    rowSurface = cardSurface,
                                    hairlineColor = hairlineColor,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSongClick(song)
                                    },
                                    onLongPress = { onSongLongPress(song) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (OvertoneSection.CONTINUE_LISTENING !in hiddenSections && continueListeningSongs.isNotEmpty()) {
            item(key = "overtone_continue_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Pick up where you left off",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2f).sp
                        ),
                        color = primaryText,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = continueListeningSongs,
                            key = { "resume_${it.id}" }
                        ) { song ->
                            OvertoneRecommendedCard(
                                song = song,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                cardSurface = cardSurface,
                                hairlineColor = hairlineColor,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRecentClick(song)
                                },
                                onLongPress = { onSongLongPress(song) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OvertoneHeroPagerCard(
    slide: OvertoneHeroSlide,
    primaryText: Color,
    secondaryText: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "overtoneHeroScale"
    )

    Column(
        modifier = Modifier
            .width(312.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = slide.kicker,
            style = MaterialTheme.typography.labelMedium,
            color = secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = slide.heading,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3f).sp
            ),
            color = primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = slide.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        val coverSongs = remember(slide.queue) {
            slide.queue.filter { it.albumArtUri != null || !it.thumbnailUrl.isNullOrBlank() }.take(3)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(192.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(slide.startColor, slide.endColor)
                    )
                )
        ) {
            if (coverSongs.isNotEmpty()) {
                // Full-bleed blurred/tinted hero backdrop from top track
                val heroTrack = coverSongs[0]
                com.ivor.ivormusic.ui.components.VideoThumbnail(
                    thumbnailUrl = heroTrack.albumArtUri?.toString() ?: heroTrack.thumbnailUrl,
                    highResThumbnailUrl = heroTrack.albumArtUri?.toString() ?: heroTrack.highResThumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 0.42f }
                )

                // Stacked live album art collage on the right
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .size(width = 154.dp, height = 136.dp)
                ) {
                    coverSongs.getOrNull(2)?.let { s3 ->
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .align(Alignment.BottomStart)
                                .graphicsLayer { rotationZ = -11f }
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        ) {
                            com.ivor.ivormusic.ui.components.VideoThumbnail(
                                thumbnailUrl = s3.albumArtUri?.toString() ?: s3.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    coverSongs.getOrNull(1)?.let { s2 ->
                        Box(
                            modifier = Modifier
                                .size(94.dp)
                                .align(Alignment.TopCenter)
                                .graphicsLayer { rotationZ = 7f }
                                .clip(RoundedCornerShape(20.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                        ) {
                            com.ivor.ivormusic.ui.components.VideoThumbnail(
                                thumbnailUrl = s2.albumArtUri?.toString() ?: s2.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(106.dp)
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(22.dp))
                            .border(2.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                    ) {
                        com.ivor.ivormusic.ui.components.VideoThumbnail(
                            thumbnailUrl = heroTrack.albumArtUri?.toString() ?: heroTrack.thumbnailUrl,
                            highResThumbnailUrl = heroTrack.albumArtUri?.toString() ?: heroTrack.highResThumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Rich bottom gradient scrim for crisp white typography
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.12f),
                                0.55f to slide.endColor.copy(alpha = 0.45f),
                                1.0f to Color.Black.copy(alpha = 0.68f)
                            )
                        )
                )
            } else {
                Icon(
                    imageVector = slide.icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .size(92.dp)
                        .align(Alignment.Center)
                )
            }
            Text(
                text = slide.cardTitle,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2f).sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            )
        }
    }
}

@Composable
private fun OvertoneRecommendedCard(
    song: Song,
    primaryText: Color,
    secondaryText: Color,
    cardSurface: Color,
    hairlineColor: Color,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "overtoneRecommendedScale"
    )

    val title = song.title.takeIf { !isUnknownTitle(it) } ?: "Untitled"
    val artist = song.artist.takeIf { !isUnknownArtist(it) } ?: "Unknown Artist"

    Column(
        modifier = Modifier
            .width(150.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(cardSurface)
                .border(0.5.dp, hairlineColor, RoundedCornerShape(16.dp))
        ) {
            PlayerArtwork(
                song = song,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp
            ),
            color = primaryText,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = artist,
            style = MaterialTheme.typography.bodySmall,
            color = secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(onClick = onLongPress)
        )
    }
}

@Composable
private fun OvertoneRecommendedCard(
    title: String,
    subtitle: String,
    startColor: Color,
    endColor: Color,
    icon: ImageVector,
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "overtoneChartScale"
    )

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(startColor, endColor)
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.22f),
            modifier = Modifier
                .size(56.dp)
                .align(Alignment.TopEnd)
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OvertoneQuickPickRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    primaryText: Color,
    secondaryText: Color,
    rowSurface: Color,
    hairlineColor: Color,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "overtoneQuickPickScale"
    )

    val title = song.title.takeIf { !isUnknownTitle(it) } ?: "Untitled"
    val artist = song.artist.takeIf { !isUnknownArtist(it) } ?: "Unknown Artist"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCurrent) accentColor.copy(alpha = 0.12f) else rowSurface)
            .border(
                width = 0.5.dp,
                color = if (isCurrent) accentColor.copy(alpha = 0.35f) else hairlineColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
        ) {
            PlayerArtwork(
                song = song,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isCurrent) accentColor else primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = artist,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onLongPress,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = if (isCurrent) accentColor else secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun OvertoneRoundAction(
    onClick: () -> Unit,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    icon: ImageVector,
    contentDescription: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier
            .size(36.dp)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(0.5.dp, borderColor, CircleShape)
                } else {
                    Modifier
                }
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun rememberOvertoneShimmerBrush(base: Color): Brush {
    val transition = rememberInfiniteTransition(label = "overtoneShimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 700f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "overtoneShimmerShift"
    )
    val highlight = lerp(base, Color.White, 0.14f)
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 260f, 120f)
    )
}

@Composable
private fun OvertoneRecommendedShimmer(cardSurface: Color) {
    val brush = rememberOvertoneShimmerBrush(cardSurface)
    Column(modifier = Modifier.width(150.dp)) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(brush)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(14.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(brush)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.60f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(brush)
        )
    }
}

@Composable
private fun OvertoneQuickPickShimmer(cardSurface: Color, hairlineColor: Color) {
    val brush = rememberOvertoneShimmerBrush(cardSurface)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardSurface)
            .border(0.5.dp, hairlineColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(brush)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
        }
    }
}