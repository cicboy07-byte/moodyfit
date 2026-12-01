package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CompanionPet
import com.example.data.model.PetSpecies
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay

@Composable
fun LiquidGlassPetCard(
    pet: CompanionPet,
    onPetBuddy: () -> Unit,
    onFeedBuddy: () -> Unit,
    onPlayWithBuddy: () -> Unit,
    onCustomizePet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    var bounceTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(bounceTrigger) {
        if (bounceTrigger) {
            delay(320L)
            bounceTrigger = false
        }
    }

    val speciesTint = when (pet.speciesEnum) {
        PetSpecies.MOCHI_CAT -> glass.accentRose
        PetSpecies.LUMI_FOX -> glass.accentAmber
        PetSpecies.DEW_BUNNY -> glass.accentViolet
        PetSpecies.AQUA_SEAL -> glass.accentAqua
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_pet_card"),
        accentTint = speciesTint
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        tint = speciesTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "COMPANION • LV ${pet.level}",
                        style = MaterialTheme.typography.labelMedium,
                        color = speciesTint
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiquidGlassPill(
                        selected = true,
                        accentColor = speciesTint,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = pet.moodStatus,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = speciesTint
                        )
                    }
                    IconButton(
                        onClick = onCustomizePet,
                        modifier = Modifier.testTag("customize_pet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Customize pet",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive Animated Liquid Glass Pet Canvas
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            bounceTrigger = true
                            onPetBuddy()
                        }
                        .testTag("pet_avatar_canvas"),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidPetAvatar(
                        species = pet.speciesEnum,
                        tint = speciesTint,
                        isBouncing = bounceTrigger
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pet.petName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pet.speciesEnum.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PetStatRow("Energy", pet.energy, glass.accentAqua)
                    Spacer(modifier = Modifier.height(5.dp))
                    PetStatRow("Hunger", pet.hunger, glass.accentMint)
                    Spacer(modifier = Modifier.height(5.dp))
                    PetStatRow("Joy", pet.happiness, speciesTint)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // XP Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "XP ${pet.xp % 100}/100",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LiquidMacroBar(
                    progress = pet.xpInCurrentLevel,
                    color = speciesTint,
                    height = 6.dp,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPill(
                    selected = true,
                    accentColor = glass.accentRose,
                    onClick = {
                        bounceTrigger = true
                        onPetBuddy()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pet_love_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = glass.accentRose, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pet", style = MaterialTheme.typography.labelLarge)
                    }
                }
                LiquidGlassPill(
                    selected = true,
                    accentColor = glass.accentMint,
                    onClick = {
                        bounceTrigger = true
                        onFeedBuddy()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pet_feed_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = glass.accentMint, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Feed", style = MaterialTheme.typography.labelLarge)
                    }
                }
                LiquidGlassPill(
                    selected = true,
                    accentColor = glass.accentAqua,
                    onClick = {
                        bounceTrigger = true
                        onPlayWithBuddy()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pet_play_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = glass.accentAqua, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PetStatRow(label: String, value: Long, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(46.dp)
        )
        LiquidMacroBar(
            progress = (value.toFloat() / 100f).coerceIn(0f, 1f),
            color = color,
            height = 6.dp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LiquidPetAvatar(
    species: PetSpecies,
    tint: Color,
    isBouncing: Boolean
) {
    val infinite = rememberInfiniteTransition(label = "petBreath")
    val breathOffset by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathOffset"
    )
    val blinkProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )
    val bounceScale by animateFloatAsState(
        targetValue = if (isBouncing) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 360f),
        label = "bounceScale"
    )

    val eyeClosed = blinkProgress > 0.94f
    val glass = LocalGlassTokens.current

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = (size.height / 2f) + breathOffset
        val r = (size.minDimension * 0.34f) * bounceScale

        // Soft glowing liquid aura behind pet
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = 0.38f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.48f
            ),
            radius = r * 1.48f,
            center = Offset(cx, cy)
        )

        // Ears / flippers by species
        when (species) {
            PetSpecies.MOCHI_CAT -> {
                val leftEar = Path().apply {
                    moveTo(cx - r * 0.78f, cy - r * 0.32f)
                    lineTo(cx - r * 0.65f, cy - r * 1.05f)
                    lineTo(cx - r * 0.15f, cy - r * 0.72f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + r * 0.78f, cy - r * 0.32f)
                    lineTo(cx + r * 0.65f, cy - r * 1.05f)
                    lineTo(cx + r * 0.15f, cy - r * 0.72f)
                    close()
                }
                drawPath(leftEar, color = tint.copy(alpha = 0.78f))
                drawPath(rightEar, color = tint.copy(alpha = 0.78f))
            }
            PetSpecies.LUMI_FOX -> {
                val leftEar = Path().apply {
                    moveTo(cx - r * 0.85f, cy - r * 0.22f)
                    lineTo(cx - r * 0.75f, cy - r * 1.22f)
                    lineTo(cx - r * 0.12f, cy - r * 0.72f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + r * 0.85f, cy - r * 0.22f)
                    lineTo(cx + r * 0.75f, cy - r * 1.22f)
                    lineTo(cx + r * 0.12f, cy - r * 0.72f)
                    close()
                }
                drawPath(leftEar, color = tint.copy(alpha = 0.85f))
                drawPath(rightEar, color = tint.copy(alpha = 0.85f))
            }
            PetSpecies.DEW_BUNNY -> {
                drawRoundRect(
                    color = tint.copy(alpha = 0.75f),
                    topLeft = Offset(cx - r * 0.62f, cy - r * 1.48f),
                    size = Size(r * 0.42f, r * 0.92f),
                    cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.75f),
                    topLeft = Offset(cx + r * 0.20f, cy - r * 1.48f),
                    size = Size(r * 0.42f, r * 0.92f),
                    cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
                )
            }
            PetSpecies.AQUA_SEAL -> {
                drawOval(
                    color = tint.copy(alpha = 0.72f),
                    topLeft = Offset(cx - r * 1.18f, cy + r * 0.12f),
                    size = Size(r * 0.52f, r * 0.34f)
                )
                drawOval(
                    color = tint.copy(alpha = 0.72f),
                    topLeft = Offset(cx + r * 0.66f, cy + r * 0.12f),
                    size = Size(r * 0.52f, r * 0.34f)
                )
            }
        }

        // Main frosted glass body
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (glass.isDark) 0.38f else 0.92f),
                    tint.copy(alpha = 0.62f)
                ),
                startY = cy - r,
                endY = cy + r
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // Specular rim border
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.9f), tint.copy(alpha = 0.35f))
            ),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f)
        )

        // Top glass specular shine droplet
        drawOval(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(cx - r * 0.48f, cy - r * 0.70f),
            size = Size(r * 0.52f, r * 0.22f)
        )

        // Cheeks
        drawCircle(
            color = Color(0xFFFF8AA8).copy(alpha = 0.55f),
            radius = r * 0.16f,
            center = Offset(cx - r * 0.46f, cy + r * 0.16f)
        )
        drawCircle(
            color = Color(0xFFFF8AA8).copy(alpha = 0.55f),
            radius = r * 0.16f,
            center = Offset(cx + r * 0.46f, cy + r * 0.16f)
        )

        // Eyes
        val eyeColor = Color(0xFF1A2533)
        if (eyeClosed) {
            drawLine(
                color = eyeColor,
                start = Offset(cx - r * 0.42f, cy - r * 0.04f),
                end = Offset(cx - r * 0.20f, cy - r * 0.04f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = eyeColor,
                start = Offset(cx + r * 0.20f, cy - r * 0.04f),
                end = Offset(cx + r * 0.42f, cy - r * 0.04f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        } else {
            drawCircle(eyeColor, radius = r * 0.11f, center = Offset(cx - r * 0.31f, cy - r * 0.05f))
            drawCircle(eyeColor, radius = r * 0.11f, center = Offset(cx + r * 0.31f, cy - r * 0.05f))
            drawCircle(Color.White, radius = r * 0.04f, center = Offset(cx - r * 0.34f, cy - r * 0.09f))
            drawCircle(Color.White, radius = r * 0.04f, center = Offset(cx + r * 0.28f, cy - r * 0.09f))
        }

        // Cute smile arc
        drawArc(
            color = eyeColor,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.18f, cy + r * 0.04f),
            size = Size(r * 0.36f, r * 0.22f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
    }
}
