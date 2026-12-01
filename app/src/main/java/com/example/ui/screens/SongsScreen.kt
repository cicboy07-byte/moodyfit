package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MoodSong
import com.example.data.model.SongMood
import com.example.data.model.UiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalGlassTokens

@Composable
fun SongsScreen(
    songsState: UiState<List<MoodSong>>,
    activeSong: MoodSong?,
    isPlaying: Boolean,
    progress: Float,
    onPlayOrToggle: (MoodSong) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleFavorite: (MoodSong) -> Unit,
    onDeleteSong: (String) -> Unit,
    onOpenAddSong: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 112.dp)
) {
    val glass = LocalGlassTokens.current
    var selectedFilter by remember { mutableStateOf<SongMood?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Mood Songs", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Soundscapes tuned to your workout & cycle mood",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(
                        selected = true,
                        accentColor = glass.accentAqua,
                        onClick = onOpenAddSong,
                        modifier = Modifier.testTag("add_song_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add song", tint = glass.accentAqua, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Song", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Now Playing Glass Card
            item {
                val songsList = (songsState as? UiState.Success)?.data.orEmpty()
                val displaySong = activeSong ?: songsList.firstOrNull()
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("now_playing_glass_card"),
                    accentTint = glass.accentViolet
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                EqualizerGlassBadge(isPlaying = isPlaying)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (isPlaying) "NOW PLAYING" else "READY TO PLAY",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accentViolet
                                    )
                                    Text(
                                        text = displaySong?.title ?: "Select a soundscape",
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (displaySong != null) {
                                        Text(
                                            text = "${displaySong.artist} • ${displaySong.bpm} BPM • ${displaySong.moodEnum.label}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Slider(
                            value = progress,
                            onValueChange = onSeek,
                            enabled = activeSong != null,
                            colors = SliderDefaults.colors(
                                thumbColor = glass.accentViolet,
                                activeTrackColor = glass.accentViolet
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPrevious,
                                enabled = songsList.isNotEmpty()
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous song")
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            LiquidGlassPill(
                                selected = true,
                                accentColor = glass.accentViolet,
                                onClick = { if (displaySong != null) onPlayOrToggle(displaySong) },
                                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("main_play_pause_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = glass.accentViolet,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isPlaying) "Pause" else "Play",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            IconButton(
                                onClick = onNext,
                                enabled = songsList.isNotEmpty()
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next song")
                            }
                        }
                    }
                }
            }

            // Filter Pills
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        LiquidGlassPill(
                            selected = selectedFilter == null && !favoritesOnly,
                            accentColor = glass.accentAqua,
                            onClick = {
                                selectedFilter = null
                                favoritesOnly = false
                            }
                        ) { Text("All", style = MaterialTheme.typography.labelLarge) }
                    }
                    item {
                        LiquidGlassPill(
                            selected = favoritesOnly,
                            accentColor = glass.accentRose,
                            onClick = { favoritesOnly = !favoritesOnly }
                        ) { Text("Favorites", style = MaterialTheme.typography.labelLarge) }
                    }
                    items(SongMood.entries) { mood ->
                        LiquidGlassPill(
                            selected = selectedFilter == mood,
                            accentColor = glass.accentViolet,
                            onClick = { selectedFilter = if (selectedFilter == mood) null else mood }
                        ) { Text(mood.label, style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }

            when (songsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    }
                }
                is UiState.Error -> {
                    item {
                        LiquidGlassCard(accentTint = MaterialTheme.colorScheme.error) {
                            Text(songsState.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                is UiState.Success -> {
                    val filtered = songsState.data.filter { song ->
                        (selectedFilter == null || song.moodEnum == selectedFilter) &&
                            (!favoritesOnly || song.favorite)
                    }
                    if (filtered.isEmpty()) {
                        item {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = glass.accentViolet, modifier = Modifier.size(34.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No songs match this filter", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { song ->
                            val isCurrent = activeSong?.id == song.id
                            val moodColor = when (song.moodEnum) {
                                SongMood.CALM -> glass.accentAqua
                                SongMood.ENERGETIC -> glass.accentAmber
                                SongMood.COZY -> glass.accentRose
                                SongMood.FOCUS -> glass.accentMint
                            }

                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("song_card_${song.id}"),
                                accentTint = if (isCurrent) moodColor else null,
                                onClick = { onPlayOrToggle(song) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        LiquidGlassPill(
                                            selected = isCurrent && isPlaying,
                                            accentColor = moodColor,
                                            onClick = { onPlayOrToggle(song) },
                                            contentPadding = PaddingValues(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = "Play ${song.title}",
                                                tint = moodColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${song.artist} • ${song.moodEnum.label} • ${song.bpm} BPM",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row {
                                        IconButton(onClick = { onToggleFavorite(song) }) {
                                            Icon(
                                                imageVector = if (song.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "Favorite song",
                                                tint = if (song.favorite) glass.accentRose else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSong(song.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete song",
                                                tint = MaterialTheme.colorScheme.error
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
    }
}

@Composable
private fun EqualizerGlassBadge(isPlaying: Boolean) {
    val glass = LocalGlassTokens.current
    val infinite = rememberInfiniteTransition(label = "eq")
    val bar1 by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "eq3"
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(glass.accentViolet.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isPlaying) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(20.dp)
            ) {
                listOf(bar1, bar2, bar3).forEach { frac ->
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height((20.dp * frac).coerceAtLeast(5.dp))
                            .clip(CircleShape)
                            .background(glass.accentViolet)
                    )
                }
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = glass.accentViolet,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
