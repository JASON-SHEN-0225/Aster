package com.aster.app.nativeui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * AndroidLiquidGlass (io.github.kyant0:backdrop) integration.
 *
 * The page background is recorded once with [Modifier.layerBackdrop] and every glass control samples
 * it with [Modifier.drawBackdrop] (vibrancy + blur + lens refraction + highlight/shadow), so the
 * controls really refract the content behind them instead of painting a fake gradient.
 */
val LocalGlassBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/** User adjustable refraction strength (settings slider), 0f..1f. */
@Stable
class GlassTuning(initialStrength: Float = 0.75f) {
    var strength by mutableFloatStateOf(initialStrength.coerceIn(0f, 1f))
}

val LocalGlassTuning = staticCompositionLocalOf { GlassTuning() }

internal val GlassCapsule: Shape = RoundedCornerShape(percent = 50)

/**
 * Core liquid glass surface modifier.
 *
 * @param backdrop optional backdrop chain; defaults to the page background in [LocalGlassBackdrop].
 * @param effects local rendering: element size is measured in this module, so geometry is
 * independent of the caller's composable tree until it is drawn.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    surface: Color,
    backdrop: Backdrop? = null,
    blur: Dp = 6.dp,
    refractionHeight: Dp = 20.dp,
    refractionAmount: Dp = 28.dp,
    vibrancy: Boolean = true,
    chromaticAberration: Boolean = true,
    highlight: (() -> Highlight?)? = { Highlight.Default },
    shadow: (() -> Shadow?)? = { Shadow.Default },
    innerShadow: (() -> InnerShadow?)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    overlay: (DrawScope.() -> Unit)? = null,
): Modifier {
    val host = LocalGlassBackdrop.current
    val colors = AsterTheme.colors
    if (host == null) {
        // Preview / no-host fallback: still a translucent surface, no refraction.
        return this
            .clip(shape)
            .background(surface)
            .border(
                width = 1.dp,
                color = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.75f),
                shape = shape,
            )
            .then(if (overlay != null) Modifier.drawBehind(overlay) else Modifier)
    }
    val tuning = LocalGlassTuning.current
    return this.drawBackdrop(
        backdrop = backdrop ?: host,
        shape = { shape },
        effects = {
            val k = 0.45f + 1.1f * tuning.strength
            if (vibrancy) vibrancy()
            if (blur > 0.dp) blur(blur.toPx() * k)
            if (refractionHeight > 0.dp && refractionAmount > 0.dp) {
                lens(
                    refractionHeight = refractionHeight.toPx() * k,
                    refractionAmount = refractionAmount.toPx() * k,
                    chromaticAberration = chromaticAberration,
                )
            }
        },
        highlight = highlight,
        shadow = shadow,
        innerShadow = innerShadow,
        layerBlock = layerBlock,
        onDrawSurface = {
            drawRect(surface)
            overlay?.invoke(this)
        },
    )
}

enum class GlassButtonStyle { Primary, Secondary }

/** Capsule liquid glass button with spring press-scale feedback. */
@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassButtonStyle = GlassButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 52.dp,
    horizontalPadding: Dp = 26.dp,
    leadingIcon: ImageVector? = null,
) {
    val colors = AsterTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = enabled && !loading
    val scale by animateFloatAsState(
        targetValue = if (pressed && active) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 620f),
        label = "glassButtonScale",
    )
    val surface = when (style) {
        GlassButtonStyle.Primary -> colors.primaryButton.copy(
            alpha = when {
                !enabled -> 0.36f
                colors.isDark -> 0.74f
                else -> 0.86f
            },
        )
        GlassButtonStyle.Secondary ->
            if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.56f)
    }
    val contentColor = when (style) {
        GlassButtonStyle.Primary -> colors.onPrimaryButton.copy(alpha = if (enabled) 1f else 0.55f)
        GlassButtonStyle.Secondary -> if (enabled) colors.textPrimary else colors.textFaint
    }
    Box(
        modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                shape = GlassCapsule,
                surface = surface,
                blur = if (style == GlassButtonStyle.Primary) 3.dp else 5.dp,
                refractionHeight = 16.dp,
                refractionAmount = 26.dp,
                highlight = { Highlight.Default.copy(alpha = if (colors.isDark) 0.7f else 0.9f) },
                shadow = {
                    Shadow(
                        radius = if (style == GlassButtonStyle.Primary) 16.dp else 12.dp,
                        color = Color.Black.copy(alpha = if (colors.isDark) 0.32f else 0.12f),
                    )
                },
            )
            .clip(GlassCapsule)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = active,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp), tint = contentColor)
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Circular liquid glass icon button with optional count badge. */
@Composable
fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    badgeCount: Int = 0,
    badgeColor: Color = AsterTheme.colors.jade,
    iconTint: Color = AsterTheme.colors.textPrimary,
) {
    val colors = AsterTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "glassIconScale",
    )
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                shape = CircleShape,
                surface = if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f),
                blur = 6.dp,
                refractionHeight = 10.dp,
                refractionAmount = 18.dp,
                shadow = {
                    Shadow(
                        radius = 10.dp,
                        offset = DpOffset(0.dp, 3.dp),
                        color = Color.Black.copy(alpha = if (colors.isDark) 0.30f else 0.10f),
                    )
                },
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(size * 0.46f),
            tint = iconTint.copy(alpha = if (enabled) 1f else 0.4f),
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Liquid glass capsule segmented control with a sliding glass thumb. */
@Composable
fun <T> LiquidGlassSegmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
) {
    val colors = AsterTheme.colors
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val thumbIndex = remember { androidx.compose.animation.core.Animatable(selectedIndex.toFloat()) }
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    val latestOnSelect by rememberUpdatedState(onSelect)
    LaunchedEffect(selectedIndex, dragging) {
        if (!dragging) {
            thumbIndex.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
            )
        }
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(options.size) {
                if (options.size < 2) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pad = 4.dp.toPx()
                    val segment = (size.width - pad * 2f) / options.size
                    if (segment <= 0f) return@awaitEachGesture
                    val start = ((down.position.x - pad) / segment).toInt().coerceIn(0, options.size - 1)
                    var moved = false
                    drag(down.id) { change ->
                        if (!moved) {
                            moved = true
                            dragging = true
                            dragValue = thumbIndex.value.coerceIn(0f, (options.size - 1).toFloat())
                        }
                        dragValue = ((change.position.x - pad) / segment - 0.5f)
                            .coerceIn(0f, (options.size - 1).toFloat())
                        change.consume()
                    }
                    if (moved) {
                        val target = dragValue.roundToInt().coerceIn(0, options.size - 1)
                        scope.launch { thumbIndex.snapTo(target.toFloat()) }
                        dragging = false
                        if (target != selectedIndex) latestOnSelect(options[target])
                    } else {
                        if (start != selectedIndex) latestOnSelect(options[start])
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val padPx = with(density) { 4.dp.toPx() }
        val segmentPx = (constraints.maxWidth - padPx * 2f) / options.size.coerceAtLeast(1)
        // Track
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlass(
                    shape = GlassCapsule,
                    surface = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.42f),
                    blur = 8.dp,
                    refractionHeight = 16.dp,
                    refractionAmount = 24.dp,
                    shadow = null,
                    highlight = { Highlight.Ambient },
                ),
        )
        // Sliding glass thumb
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX = (if (dragging) dragValue else thumbIndex.value) * segmentPx
                }
                .width(with(density) { (segmentPx - 0f).coerceAtLeast(1f).toDp() })
                .fillMaxHeight()
                .padding(vertical = 4.dp)
                .liquidGlass(
                    shape = GlassCapsule,
                    surface = if (colors.isDark) Color.White.copy(alpha = 0.18f) else colors.jade.copy(alpha = 0.20f),
                    blur = 2.dp,
                    refractionHeight = 12.dp,
                    refractionAmount = 20.dp,
                    highlight = { Highlight.Default },
                    shadow = {
                        Shadow(
                            radius = 4.dp,
                            offset = DpOffset(0.dp, 1.dp),
                            color = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.14f),
                        )
                    },
                    innerShadow = { InnerShadow(radius = 3.dp, alpha = 0.22f) },
                ),
        )
        // Labels
        Row(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(GlassCapsule)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                        ) { latestOnSelect(option) }
                        .semantics { this.selected = isSelected },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassTrack(
    fraction: Float,
    modifier: Modifier = Modifier,
    trackHeight: Dp = 10.dp,
    thumbSize: Dp = 18.dp,
    thumbScale: Float = 1f,
    accent: Color = AsterTheme.colors.jade,
    trackTint: Color? = null,
) {
    val colors = AsterTheme.colors
    val trackBackdrop = rememberLayerBackdrop()
    val host = LocalGlassBackdrop.current
    val thumbBackdrop = if (host != null) rememberCombinedBackdrop(host, trackBackdrop) else null
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(thumbSize + 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val travel = with(density) { (maxWidth - thumbSize).coerceAtLeast(0.dp).toPx() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .layerBackdrop(trackBackdrop),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlass(
                        shape = GlassCapsule,
                        surface = if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.46f),
                        blur = 8.dp,
                        refractionHeight = 12.dp,
                        refractionAmount = 18.dp,
                        highlight = { Highlight.Default },
                        shadow = {
                            Shadow(
                                radius = 6.dp,
                                offset = DpOffset(0.dp, 2.dp),
                                color = Color.Black.copy(alpha = if (colors.isDark) 0.30f else 0.10f),
                            )
                        },
                        overlay = {
                            val radius = CornerRadius(size.height / 2f, size.height / 2f)
                            if (trackTint != null) {
                                drawRoundRect(color = trackTint, size = size, cornerRadius = radius)
                            }
                            val fillWidth = (size.width * fraction).coerceIn(0f, size.width)
                            if (fillWidth > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(accent.copy(alpha = 0.72f), accent),
                                        startX = 0f,
                                        endX = size.width.coerceAtLeast(1f),
                                    ),
                                    size = Size(fillWidth.coerceAtLeast(size.height * 0.6f).coerceAtMost(size.width), size.height),
                                    cornerRadius = radius,
                                )
                            }
                        },
                    ),
            )
        }
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = travel * fraction
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .size(thumbSize)
                .liquidGlass(
                    backdrop = thumbBackdrop,
                    shape = CircleShape,
                    surface = if (colors.isDark) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.88f),
                    blur = 1.dp,
                    refractionHeight = 9.dp,
                    refractionAmount = 15.dp,
                    chromaticAberration = true,
                    highlight = { Highlight.Default },
                    shadow = {
                        Shadow(
                            radius = 8.dp,
                            offset = DpOffset(0.dp, 3.dp),
                            color = Color.Black.copy(alpha = if (colors.isDark) 0.40f else 0.18f),
                        )
                    },
                    innerShadow = { InnerShadow(radius = 2.dp, alpha = 0.25f) },
                ),
        )
    }
}

/** Liquid glass progress track with a glass thumb; used for transfers and update progress. */
@Composable
fun LiquidGlassProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = AsterTheme.colors.jade,
    track: Color = AsterTheme.colors.textFaint.copy(alpha = 0.2f),
    height: Int = 6,
) {
    val target = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "glassProgress",
    )
    GlassTrack(
        fraction = animated,
        modifier = modifier,
        trackHeight = (height + 4).coerceAtLeast(8).dp,
        thumbSize = (height + 12).dp,
        accent = color,
        trackTint = track,
    )
}

/** Interactive liquid glass slider (drag / tap to change), value mapped to valueRange. */
@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 600f),
        label = "glassSlider",
    )
    var pressed by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (pressed) 1.22f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 700f),
        label = "glassSliderThumb",
    )
    val latest by rememberUpdatedState(onValueChange)
    val touchModifier = Modifier
        .height(44.dp)
        .pointerInput(valueRange) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pressed = true
                try {
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val thumbPx = 26.dp.toPx()
                    fun update(x: Float) {
                        val usable = (width - thumbPx).coerceAtLeast(1f)
                        val f = ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
                        latest(valueRange.start + span * f)
                    }
                    update(down.position.x)
                    drag(down.id) { change ->
                        update(change.position.x)
                        change.consume()
                    }
                } finally {
                    pressed = false
                }
            }
        }
    GlassTrack(
        fraction = animated,
        modifier = modifier.then(touchModifier),
        trackHeight = 14.dp,
        thumbSize = 26.dp,
        thumbScale = thumbScale,
    )
}
