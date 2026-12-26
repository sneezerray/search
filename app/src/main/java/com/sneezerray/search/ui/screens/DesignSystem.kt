package com.sneezerray.search.ui.screens

import android.view.HapticFeedbackConstants

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sneezerray.search.R
import com.sneezerray.search.ui.theme.SearchBrandColors

object BrandMotion {
    val PressSpring = spring<Float>(dampingRatio = 0.58f, stiffness = 420f)
    val EnterSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 300f)
    const val AMBIENT_DURATION_MS = 14000
    const val SHIMMER_DURATION_MS = 1400
}

object BrandShape {
    val Card = RoundedCornerShape(28.dp)
    val Tile = RoundedCornerShape(22.dp)
    val Pill = RoundedCornerShape(50)
    val Sheet = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
}

object BrandTokens {
    val AccentStripeHeight = 3.dp
    val CardElevation = 1.dp
    val FloatingElevation = 8.dp
    val SheetElevation = 6.dp
    val FloatingBarClearance = 96.dp
}

/**
 * Liquid-glass surface without real-time blur: a translucent vertical gradient, a light rim and one
 * soft shadow. Cheap enough for low-memory devices.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    elevation: Dp = 8.dp,
    tint: Color = MaterialTheme.colorScheme.surface
): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) {
        // No shadow here: Android draws shadows through translucent fills as dark patches.
        this
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.075f))))
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
    } else {
        this
            .shadow(elevation, shape, clip = false, ambientColor = GlassShadow, spotColor = GlassShadow)
            .clip(shape)
            .background(tint)
            .border(1.dp, Color.White, shape)
    }
}

private val GlassShadow = Color(0xFF4A6690)

/** Soft 3D pebble used behind icons: off-centre highlight fading into a pastel body. */
@Composable
fun SoftOrb(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    content: @Composable () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surface = MaterialTheme.colorScheme.surface
    val body = lerp(surface, tint, if (dark) 0.34f else 0.26f)
    val shine = lerp(surface, Color.White, if (dark) 0.22f else 1f)
    val shape = RoundedCornerShape(size * 0.36f)
    Box(
        modifier = modifier
            .size(size)
            .shadow(5.dp, shape, ambientColor = GlassShadow, spotColor = GlassShadow)
            .clip(shape)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(shine, body),
                        center = Offset(this.size.width * 0.3f, this.size.height * 0.22f),
                        radius = this.size.maxDimension
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.955f else 1f,
        animationSpec = BrandMotion.PressSpring,
        label = "press_scale"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
        )
}

@Composable
fun Modifier.conditionalBrushBackground(
    useBrush: Boolean,
    brush: Brush,
    color: Color
): Modifier = if (useBrush) background(brush) else background(color)

@Composable
fun AnimatedBrandBackdrop(
    modifier: Modifier = Modifier,
    alpha: Float = 0.55f,
    incognito: Boolean = false
) {
    val base = MaterialTheme.colorScheme.background
    val dark = base.luminance() < 0.5f
    val drift = rememberInfiniteTransition(label = "bubble_drift")
    val phase = drift.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bubble_phase"
    )
    val strength = (if (dark) 1f else 0.45f) * (alpha + 0.3f).coerceAtMost(1f)
    val violet = if (incognito) Color(0xFF8E6BD8) else Color(0xFF7A4FA8)
    val teal = if (incognito) Color(0xFF5662B8) else Color(0xFF2E8F9C)
    Box(modifier = modifier.drawBehind { drawRect(base) }) {
        // Each layer is drawn once and then only translated on the GPU, so the motion stays cheap.
        BubbleLayer(Modifier.matchParentSize().graphicsLayer { translationY = phase.value * 14.dp.toPx() }) {
            bubble(0.02f, 0.03f, 0.34f, violet, strength)
            bubble(1.02f, 0.14f, 0.30f, teal, strength)
            bubble(0.03f, 0.40f, 0.13f, violet, strength)
        }
        BubbleLayer(Modifier.matchParentSize().graphicsLayer { translationY = -phase.value * 18.dp.toPx() }) {
            bubble(0.0f, 0.86f, 0.36f, teal, strength)
            bubble(1.04f, 0.80f, 0.33f, violet, strength)
            bubble(0.94f, 0.54f, 0.08f, teal, strength)
        }
    }
}

@Composable
private fun BubbleLayer(modifier: Modifier, draw: DrawScope.() -> Unit) {
    Box(modifier = modifier.drawBehind(draw))
}

/** One iridescent glass bubble: tinted body, rainbow rim and a small specular highlight. */
private fun DrawScope.bubble(x: Float, y: Float, r: Float, tint: Color, strength: Float) {
    val radius = size.width * r
    val center = Offset(size.width * x, size.height * y)
    drawCircle(
        Brush.radialGradient(
            0f to tint.copy(alpha = 0.04f * strength),
            0.72f to tint.copy(alpha = 0.16f * strength),
            1f to tint.copy(alpha = 0.50f * strength),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        Brush.sweepGradient(
            listOf(
                Color(0xFF7FE7E0), Color(0xFF8FA8FF), Color(0xFFD58CFF),
                Color(0xFFFFA8B8), Color(0xFFFFD59A), Color(0xFF7FE7E0)
            ).map { it.copy(alpha = 0.55f * strength) },
            center = center
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )
    drawCircle(
        Color.White.copy(alpha = 0.30f * strength),
        radius = radius * 0.09f,
        center = center + Offset(-radius * 0.45f, -radius * 0.55f)
    )
}

/** Full-screen ground for pages that sit outside the browser scaffold. */
@Composable
fun BrandScreen(content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box {
            AnimatedBrandBackdrop(modifier = Modifier.fillMaxSize(), alpha = 0.6f)
            Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) { content() }
        }
    }
}

/** iOS-style switch: green track with a sliding white knob. */
@Composable
fun IOSSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val position by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
        label = "switch_knob"
    )
    val off = MaterialTheme.colorScheme.outline
    Box(
        modifier = modifier
            .size(width = 51.dp, height = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(width = 51.dp, height = 31.dp)
                .clip(BrandShape.Pill)
                .background(lerp(off, Color(0xFF34C759), position.coerceIn(0f, 1f)))
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = position * 20.dp.toPx() }
                    .padding(2.dp)
                    .size(27.dp)
                    .shadow(3.dp, CircleShape)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

@Composable
fun SpringIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.88f else 1f,
        animationSpec = BrandMotion.PressSpring,
        label = "icon_press"
    )
    IconButton(
        onClick = onClick,
        modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale },
        enabled = enabled,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun AmbientGlow(
    modifier: Modifier = Modifier,
    color: Color,
    alpha: Float = 0.16f
) {
    Box(
        modifier = modifier.drawBehind {
            val radius = maxOf(size.width, size.height)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    radius = radius
                ),
                radius = radius
            )
        }
    )
}

@Composable
fun GradientSurface(
    modifier: Modifier = Modifier,
    brush: Brush = SearchBrandColors.SignatureBrush,
    shape: Shape = BrandShape.Tile,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.background(brush)) { content() }
    }
}

@Composable
fun BrandMark(
    size: Dp = 40.dp,
    rounded: Dp = 24.dp,
    showGlow: Boolean = false
) {
    Box(modifier = Modifier.size(size)) {
        if (showGlow) {
            AmbientGlow(
                modifier = Modifier.matchParentSize(),
                color = SearchBrandColors.AuroraPurple,
                alpha = 0.24f
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(rounded))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_search_brand),
                contentDescription = "Search",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.86f)
            )
        }
    }
}

@Composable
fun GradientText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    brush: Brush = SearchBrandColors.SignatureBrush,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip
) {
    Text(
        text = text,
        modifier = modifier,
        style = style.copy(brush = brush),
        maxLines = maxLines,
        overflow = overflow
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            SoftOrb(tint = SearchBrandColors.GoogleBlue, size = 32.dp) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    accent: Brush? = null,
    shape: Shape = BrandShape.Card,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.bouncyClickable { onClick() } else Modifier)
            .liquidGlass(shape, elevation = 6.dp)
    ) {
        if (accent != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(BrandShape.Pill)
                    .background(accent)
            )
        }
        Column(modifier = Modifier.padding(18.dp)) { content() }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SoftOrb(tint = SearchBrandColors.GoogleBlue, size = 72.dp) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(onClick = onAction, shape = BrandShape.Pill) { Text(actionLabel) }
        }
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(BrandMotion.SHIMMER_DURATION_MS, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val tint = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f)
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(tint, highlight, tint),
                        start = Offset(shift * size.width, 0f),
                        end = Offset((shift + 1f) * size.width, size.height)
                    )
                )
            }
    )
}

@Composable
fun SkeletonDiscoverCard() {
    PremiumCard {
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.4f).height(10.dp))
        Spacer(modifier = Modifier.height(12.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(16.dp))
        Spacer(modifier = Modifier.height(8.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.82f).height(12.dp))
    }
}

@Composable
fun GradientProgressIndicator(
    progress: Int,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp,
    brush: Brush = SearchBrandColors.SignatureBrush
) {
    val animated by animateFloatAsState(
        targetValue = (progress.coerceIn(0, 100) / 100f),
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 160f),
        label = "loading_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(BrandShape.Pill)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(height)
                .clip(BrandShape.Pill)
                .background(brush)
        )
    }
}

@Composable
fun AnimatedNavIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val width by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = BrandMotion.EnterSpring,
        label = "nav_indicator"
    )
    Box(
        modifier = modifier
            .fillMaxWidth(width)
            .height(3.dp)
            .clip(BrandShape.Pill)
            .background(SearchBrandColors.SignatureBrush)
    )
}

@Composable
fun SheetHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onBack != null || icon != null) Modifier.padding(bottom = 12.dp) else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    modifier = Modifier.size(24.dp)
                )
            }
        } else if (icon != null) {
            SoftOrb(tint = SearchBrandColors.ExtensionPurple, size = 44.dp) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
        }
        if (onBack != null || icon != null) {
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onClose != null) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
        }
    }
}

@Composable
fun SettingSwitchRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IOSSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun ChoiceRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = {})
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    brush: Brush = SearchBrandColors.AuroraBrush,
    contentColor: Color = Color.White
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = BrandShape.Pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(BrandShape.Pill)
                    .conditionalBrushBackground(enabled, brush, Color.Transparent)
            )
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(text, color = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun BrandConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String = "Cancel",
    warning: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .conditionalBrushBackground(
                        useBrush = !warning,
                        brush = SearchBrandColors.SoftSignatureBrush,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = if (warning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                shape = BrandShape.Pill
            ) {
                Text(confirmLabel, color = if (warning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = BrandShape.Pill) { Text(dismissLabel) }
        }
    )
}

@Composable
fun SiteFavicon(
    url: String,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val host = remember(url) {
        com.sneezerray.search.engine.UrlUtils.extractHost(url)
            .removePrefix("www.")
            .ifBlank { null }
    }
    val fallback: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.28f))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label.trim().firstOrNull()?.uppercase() ?: "W",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
    if (host == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { fallback() }
        return
    }
    coil.compose.SubcomposeAsyncImage(
        model = "https://www.google.com/s2/favicons?domain=$host&sz=128",
        contentDescription = null,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f)),
        loading = { fallback() },
        error = { fallback() }
    )
}

@Composable
fun EnterAnimation(
    delay: Int = 0,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delay > 0) kotlinx.coroutines.delay(delay.toLong())
        visible = true
    }
    val value by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = BrandMotion.EnterSpring,
        label = "enter_animation"
    )
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = value
            translationY = (1f - value) * 24.dp.toPx()
            val scale = 0.96f + 0.04f * value
            scaleX = scale
            scaleY = scale
        }
    ) { content() }
}
