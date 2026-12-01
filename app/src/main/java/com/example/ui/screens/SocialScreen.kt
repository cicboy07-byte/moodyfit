package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PostVisibility
import com.example.data.model.SharedPost
import com.example.data.model.SharedPostType
import com.example.data.model.UiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalGlassTokens

@Composable
fun SocialScreen(
    currentUserId: String,
    publicPostsState: UiState<List<SharedPost>>,
    myPostsState: UiState<List<SharedPost>>,
    cheeredPostIds: Set<String>,
    onOpenShareComposer: () -> Unit,
    onToggleCheer: (SharedPost) -> Unit,
    onDeletePost: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 112.dp)
) {
    val glass = LocalGlassTokens.current
    val context = LocalContext.current
    var feedTab by remember { mutableIntStateOf(0) } // 0 = Community, 1 = My Shared
    val activeState = if (feedTab == 0) publicPostsState else myPostsState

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
                        Text("Social Circle", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Share fitness & meal plan milestones",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(
                        selected = true,
                        accentColor = glass.accentViolet,
                        onClick = onOpenShareComposer,
                        modifier = Modifier.testTag("open_share_composer_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = "Share milestone", tint = glass.accentViolet, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassPill(
                        selected = feedTab == 0,
                        accentColor = glass.accentAqua,
                        onClick = { feedTab = 0 },
                        modifier = Modifier.testTag("community_tab_pill")
                    ) {
                        Text("Community Feed", style = MaterialTheme.typography.labelLarge)
                    }
                    LiquidGlassPill(
                        selected = feedTab == 1,
                        accentColor = glass.accentViolet,
                        onClick = { feedTab = 1 },
                        modifier = Modifier.testTag("my_shared_tab_pill")
                    ) {
                        Text("My Shared", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            when (activeState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        LiquidGlassCard(accentTint = MaterialTheme.colorScheme.error) {
                            Text(activeState.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                is UiState.Success -> {
                    val posts = activeState.data
                    if (posts.isEmpty()) {
                        item {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = glass.accentViolet,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (feedTab == 0) "No community updates yet" else "You haven't shared a milestone yet",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Tap Share to celebrate a workout streak, balanced meal plan, or daily check-in.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(posts, key = { it.id }) { post ->
                            val isMine = post.authorId == currentUserId
                            val isCheered = cheeredPostIds.contains(post.id)
                            val typeAccent = when (post.postTypeEnum) {
                                SharedPostType.FITNESS -> glass.accentAqua
                                SharedPostType.MEAL -> glass.accentMint
                                SharedPostType.WELLNESS -> glass.accentViolet
                            }

                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shared_post_card_${post.id}"),
                                accentTint = typeAccent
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
                                            UserAvatar(
                                                name = post.authorName,
                                                photoUrl = post.authorPhotoUrl,
                                                modifier = Modifier.size(38.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = post.authorName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = post.postTypeEnum.label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = typeAccent
                                                    )
                                                    if (post.visibilityEnum == PostVisibility.PRIVATE) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Icon(
                                                            imageVector = Icons.Rounded.Lock,
                                                            contentDescription = "Only me",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        LiquidGlassPill(
                                            selected = true,
                                            accentColor = typeAccent,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = post.summaryMetric,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = typeAccent
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = post.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = post.caption,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        if (post.visibilityEnum == PostVisibility.PUBLIC) {
                                            LiquidGlassPill(
                                                selected = isCheered,
                                                accentColor = glass.accentRose,
                                                onClick = { onToggleCheer(post) },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                                modifier = Modifier.testTag("cheer_post_button_${post.id}")
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = if (isCheered) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                        contentDescription = "Cheer post",
                                                        tint = if (isCheered) glass.accentRose else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "${post.cheersCount} Cheers",
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "Private milestone",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Row {
                                            IconButton(onClick = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "${post.title} (${post.summaryMetric}) — ${post.caption} #LuminaWellness"
                                                    )
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Share milestone"))
                                            }) {
                                                Icon(
                                                    Icons.Rounded.IosShare,
                                                    contentDescription = "Export milestone",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isMine) {
                                                IconButton(onClick = { onDeletePost(post.id) }) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete shared post",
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
    }
}
