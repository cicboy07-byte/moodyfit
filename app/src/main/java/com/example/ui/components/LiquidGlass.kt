package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalGlassTokens

@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val baseBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        // Subtle bundled atmospheric silk backdrop
        Image(
            painter = painterResource(id = R.drawable.img_glass_aura_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (glass.isDark) 0.18f else 0.72f)
        )

        // Diffused floating aurora orbs behind the translucent surfaces
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(56.dp)
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.accentAqua.copy(alpha = if (glass.isDark) 0.24f else 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.16f, size.height * 0.12f),
                            radius = size.width * 0.65f
                        ),
                        radius = size.width * 0.65f,
                        center = Offset(size.width * 0.16f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.accentRose.copy(alpha = if (glass.isDark) 0.22f else 0.20f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.28f),
                            radius = size.width * 0.62f
                        ),
                        radius = size.width * 0.62f,
                        center = Offset(size.width * 0.88f, size.height * 0.28f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.accentMint.copy(alpha = if (glass.isDark) 0.16f else 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.35f, size.height * 0.82f),
                            radius = size.width * 0.7f
                        ),
                        radius = size.width * 0.7f,
                        center = Offset(size.width * 0.35f, size.height * 0.82f)
                    )
                }
        )

        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    accentTint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
        label = "glassCardScale"
    )

    val fillBrush = remember(glass, accentTint) {
        val top = if (accentTint != null) {
            Color(
                red = (glass.fillTop.red * 0.86f + accentTint.red * 0.14f),
                green = (glass.fillTop.green * 0.86f + accentTint.green * 0.14f),
                blue = (glass.fillTop.blue * 0.86f + accentTint.blue * 0.14f),
                alpha = glass.fillTop.alpha
            )
        } else {
            glass.fillTop
        }
        val bottom = if (accentTint != null) {
            Color(
                red = (glass.fillBottom.red * 0.88f + accentTint.red * 0.12f),
                green = (glass.fillBottom.green * 0.88f + accentTint.green * 0.12f),
                blue = (glass.fillBottom.blue * 0.88f + accentTint.blue * 0.12f),
                alpha = glass.fillBottom.alpha
            )
        } else {
            glass.fillBottom
        }
        Brush.verticalGradient(listOf(top, bottom))
    }

    val borderBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(glass.borderTop, glass.borderBottom),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )
    }

    val clickModifier = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(width = 1.2.dp, brush = borderBrush, shape = shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentColor: Color = LocalGlassTokens.current.accentAqua,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val fillBrush = if (selected) {
        Brush.horizontalGradient(
            listOf(
                accentColor.copy(alpha = if (glass.isDark) 0.36f else 0.22f),
                accentColor.copy(alpha = if (glass.isDark) 0.22f else 0.12f)
            )
        )
    } else {
        Brush.verticalGradient(listOf(glass.fillTop, glass.fillBottom))
    }
    val borderBrush = if (selected) {
        Brush.linearGradient(
            listOf(accentColor.copy(alpha = 0.75f), accentColor.copy(alpha = 0.25f))
        )
    } else {
        Brush.linearGradient(listOf(glass.borderTop, glass.borderBottom))
    }

    val clickModifier = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(fillBrush, CircleShape)
            .border(1.dp, borderBrush, CircleShape)
            .then(clickModifier)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun LiquidProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 11.dp,
    startColor: Color = LocalGlassTokens.current.accentAqua,
    endColor: Color = LocalGlassTokens.current.accentMint,
    centerContent: @Composable BoxScope.() -> Unit = {}
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "ringProgress"
    )
    val glass = LocalGlassTokens.current

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Translucent glass track
            drawArc(
                color = if (glass.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.55f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedProgress > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(startColor, endColor, startColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

@Composable
fun LiquidMacroBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "macroBarProgress"
    )
    val glass = LocalGlassTokens.current

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(CircleShape)
                .background(
                    if (glass.isDark) Color.White.copy(alpha = 0.10f)
                    else Color.White.copy(alpha = 0.55f)
                )
                .border(0.75.dp, glass.borderTop.copy(alpha = 0.5f), CircleShape)
        ) {
            if (animated > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animated)
                        .height(height)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(color.copy(alpha = 0.8f), color)
                            )
                        )
                )
            }
        }
    }
}
