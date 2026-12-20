package com.ivor.ivormusic.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivor.ivormusic.data.PlaylistDisplayItem
import com.ivor.ivormusic.data.Song
import com.ivor.ivormusic.data.isUnknownArtist
import com.ivor.ivormusic.data.isUnknownTitle
import com.ivor.ivormusic.ui.player.rememberBlossomPalette
import com.ivor.ivormusic.ui.theme.liquidGlassBackdrop
import com.ivor.ivormusic.ui.components.VideoThumbnail

object OvertoneDetailChromeState {
    var isPlaylistDetailOpen by androidx.compose.runtime.mutableStateOf(false)
}

@Composable
fun OvertonePlaylistDetailContent(
    playlist: PlaylistDisplayItem,
    heroArt: String?,
    songs: List<Song>,
    filteredSongs: List<Song>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isAlbum: Boolean,
    isSavedPlaylist: Boolean,
    canSavePlaylist: Boolean,
    canAddSongs: Boolean,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onMoreClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onAddOrSaveClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMoreClick: ((Song) -> Unit)?,
    listBottomPadding: Dp,
    overflowDropdown: @Composable () -> Unit = {}
) {
    DisposableEffect(Unit) {
        OvertoneDetailChromeState.isPlaylistDetailOpen = true
        onDispose {
            OvertoneDetailChromeState.isPlaylistDetailOpen = false
        }
    }

    val haptics = LocalHapticFeedback.current
    val baseBg = MaterialTheme.colorScheme.background
    val isDark = baseBg.luminance() < 0.45f
    val isAmoledPureBlack = isDark && baseBg.luminance() < 0.015f

    val palette = rememberBlossomPalette(heroArt)
    val dominantTint = palette.dominant
    val vibrantTint = palette.vibrant

    val topGradientColor = when {
        isAmoledPureBlack -> lerp(Color.Black, dominantTint, 0.34f)
        isDark -> lerp(Color(0xFF0E1117), dominantTint, 0.42f)
        else -> lerp(Color(0xFFF6F7FA), vibrantTint, 0.24f)
    }
    val midGradientColor = when {
        isAmoledPureBlack -> lerp(Color.Black, dominantTint, 0.14f)
        isDark -> lerp(Color(0xFF0E1117), dominantTint, 0.18f)
        else -> lerp(Color(0xFFF6F7FA), dominantTint, 0.10f)
    }
    val bottomGroundColor = when {
        isAmoledPureBlack -> Color.Black
        isDark -> Color(0xFF0B0D12)
        else -> Color(0xFFF7F8FB)
    }

    val primaryText = if (isDark) Color.White else Color(0xFF111318)
    val secondaryText = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF5A6070)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f)
    val glassFill = if (isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.72f)
    val glassBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f)

    // Edge-swipe back support
    var edgeDragPx by remember { mutableFloatStateOf(0f) }
    val swipeOffsetX by animateFloatAsState(
        targetValue = edgeDragPx.coerceIn(0f, 180f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "overtoneEdgeSwipe"
    )

    BackHandler(onBack = onBack)

    val listState = rememberLazyListState()
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val resolvedBottomPadding = maxOf(listBottomPadding, 152.dp + navBarInset)

    val creatorName = playlist.uploaderName.takeIf { it.isNotBlank() && it != "null" }
        ?: if (isAlbum) "Album" else "Curated Playlist"
    val totalMinutes = remember(songs) { (songs.sumOf { it.duration } / 60000L).coerceAtLeast(1L) }
    val metaLine = remember(songs.size, totalMinutes) {
        val countLabel = if (songs.size == 1) "1 song" else "${songs.size} songs"
        "$countLabel · ${totalMinutes}m plays"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    0.0f to topGradientColor,
                    0.42f to midGradientColor,
                    0.85f to bottomGroundColor,
                    1.0f to bottomGroundColor
                )
            )
            .graphicsLayer {
                translationX = swipeOffsetX
            }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 0.dp,
                bottom = resolvedBottomPadding
            )
        ) {
            // 1. Top glass bar: round back button + glass pill (share + more)
            item(key = "overtone_detail_topbar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OvertoneGlassCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        glassFill = glassFill,
                        glassBorder = glassBorder,
                        tint = primaryText,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBack()
                        }
                    )

                    Box {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .liquidGlassBackdrop(cornerRadius = 24.dp)
                                .background(glassFill)
                                .border(0.75.dp, glassBorder, CircleShape)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onShare()
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share",
                                        tint = primaryText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoreClick()
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "More options",
                                        tint = primaryText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        overflowDropdown()
                    }
                }
            }

            // 2. Full-width glass search field "Search in playlist"
            item(key = "overtone_detail_search") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .liquidGlassBackdrop(cornerRadius = 14.dp)
                        .background(glassFill)
                        .border(0.75.dp, glassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search in playlist",
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryText,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = primaryText),
                            cursorBrush = SolidColor(primaryText),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Surface(
                            onClick = { onSearchQueryChange("") },
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = secondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Centered rounded square cover + bold title + creator + "N songs · plays"
            item(key = "overtone_detail_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(216.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = dominantTint.copy(alpha = 0.35f),
                                spotColor = Color.Black.copy(alpha = 0.38f)
                            )
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        if (heroArt != null) {
                            VideoThumbnail(
                                thumbnailUrl = heroArt,
                                contentDescription = playlist.name,
                                modifier = Modifier.fillMaxSize(),
                                showProgress = false,
                                placeholderColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3f).sp
                        ),
                        color = primaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = creatorName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // 4. Action row: round shuffle button, large dark Play pill, round "+" button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OvertoneGlassCircleButton(
                            icon = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            glassFill = glassFill,
                            glassBorder = glassBorder,
                            tint = primaryText,
                            size = 48.dp,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onShuffleAll()
                            }
                        )

                        val playInteraction = remember { MutableInteractionSource() }
                        val playPressed by playInteraction.collectIsPressedAsState()
                        val playScale by animateFloatAsState(
                            targetValue = if (playPressed) 0.96f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "overtonePlayPillScale"
                        )
                        val pillBg = if (isDark) Color(0xFF1C2029) else Color(0xFF14171F)

                        Row(
                            modifier = Modifier
                                .height(50.dp)
                                .width(168.dp)
                                .graphicsLayer {
                                    scaleX = playScale
                                    scaleY = playScale
                                }
                                .clip(CircleShape)
                                .background(pillBg)
                                .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable(
                                    interactionSource = playInteraction,
                                    indication = null,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPlayAll()
                                    }
                                ),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Play",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }

                        if (canAddSongs || canSavePlaylist) {
                            OvertoneGlassCircleButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = if (isSavedPlaylist) "Saved" else "Add",
                                glassFill = glassFill,
                                glassBorder = glassBorder,
                                tint = primaryText,
                                size = 48.dp,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddOrSaveClick()
                                }
                            )
                        }
                    }
                }
            }

            // 5. Track list: index number, title/artist, trailing "...", thin dividers, no cover art
            itemsIndexed(
                items = filteredSongs,
                key = { index, song -> "overtone_track_${index}_${song.id}" }
            ) { index, song ->
                val title = song.title.takeIf { !isUnknownTitle(it) } ?: "Untitled"
                val artist = song.artist.takeIf { !isUnknownArtist(it) } ?: "Unknown Artist"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSongClick(song)
                        }
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = secondaryText,
                            modifier = Modifier.width(30.dp)
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (onSongMoreClick != null) {
                            Surface(
                                onClick = { onSongMoreClick(song) },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Track options",
                                        tint = secondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (index < filteredSongs.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = dividerColor,
                            modifier = Modifier.padding(start = 30.dp)
                        )
                    }
                }
            }
        }

        // Left-edge swipe back gesture strip
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(24.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            if (dragAmount > 0f || edgeDragPx > 0f) {
                                change.consume()
                                edgeDragPx = (edgeDragPx + dragAmount).coerceAtLeast(0f)
                            }
                        },
                        onDragEnd = {
                            if (edgeDragPx > 96f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBack()
                            }
                            edgeDragPx = 0f
                        },
                        onDragCancel = { edgeDragPx = 0f }
                    )
                }
        )
    }
}

@Composable
private fun OvertoneGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    glassFill: Color,
    glassBorder: Color,
    tint: Color,
    size: Dp = 42.dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "overtoneGlassBtnScale"
    )

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .liquidGlassBackdrop(cornerRadius = size / 2)
            .background(glassFill)
            .border(0.75.dp, glassBorder, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}