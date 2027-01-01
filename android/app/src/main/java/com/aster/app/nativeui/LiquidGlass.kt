package com.aster.app.nativeui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.progressSemantics
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.semantics.setProgress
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.drawscope.scale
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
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
import kotlin.math.abs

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
            val k = 0.42f + 0.85f * tuning.strength
            if (vibrancy) vibrancy()
            if (blur > 0.dp) blur(blur.toPx() * k)
            if (refractionHeight > 0.dp && refractionAmount > 0.dp) {
                lens(
                    refractionHeight = refractionHeight.toPx() * k,
                    refractionAmount = refractionAmount.toPx() * k,
                    chromaticAberration = chromaticAberration && tuning.strength > 0.02f,
                )
            }
        },
        highlight = highlight,
        shadow = shadow,
        innerShadow = innerShadow,
        layerBlock = layerBlock,
    )
        // backdrop 1.0.1 disables automatic draw invalidation on modifier updates.
        // Paint the current tint with the content, so text and fill change in one draw.
        .background(surface, shape)
        .then(if (overlay != null) Modifier.clip(shape).drawBehind(overlay) else Modifier)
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
    flightKey: Long = 0L,
) {
    val colors = AsterTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = enabled && !loading
    val scale by animateFloatAsState(
        targetValue = if (pressed && active) 0.957f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 720f),
        label = "glassButtonScale",
    )
    // 参考 ui-moments Ink Switch / Leaf Tabs 的果冻挤压：按下瞬间横向略撑、纵向略压，松手过冲回弹。
    val stretch by animateFloatAsState(
        targetValue = if (pressed && active) 1.023f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 640f),
        label = "glassButtonStretch",
    )
    // 参考 ui-moments Paper Plane：发送按钮点击时图标先飞出，再从左侧回弹入位。
    val plane = remember { Animatable(1f) }
    var flying by remember { mutableStateOf(false) }
    LaunchedEffect(flightKey) {
        if (flightKey > 0L) {
            flying = true
            plane.snapTo(0f)
            plane.animateTo(1f, tween(durationMillis = 760, easing = FastOutSlowInEasing))
            flying = false
        }
    }
    val planeT = plane.value
    val planePhase = when {
        !flying -> 2
        planeT < 0.5f -> 0
        planeT > 0.68f -> 1
        else -> 2
    }
    val planeK = when (planePhase) {
        0 -> planeT / 0.5f
        1 -> ((planeT - 0.68f) / 0.32f).coerceIn(0f, 1f)
        else -> 1f
    }
    val surface = when (style) {
        GlassButtonStyle.Primary -> colors.primaryButton.copy(
            alpha = when {
                !enabled -> 0.36f
                colors.isDark -> 0.96f
                else -> 0.98f
            },
        )
        GlassButtonStyle.Secondary ->
            colors.primaryButton.copy(alpha = 0.11f)
    }
    val contentColor = when (style) {
        GlassButtonStyle.Primary -> colors.onPrimaryButton.copy(alpha = if (enabled) 1f else 0.55f)
        GlassButtonStyle.Secondary -> if (enabled) colors.primaryButton else colors.textFaint
    }
    Box(
        modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale * stretch
                scaleY = scale / stretch
            }
            .liquidGlass(
                shape = GlassCapsule,
                surface = surface,
                blur = if (style == GlassButtonStyle.Primary) 3.dp else 5.dp,
                refractionHeight = 16.dp,
                refractionAmount = 26.dp,
                highlight = { Highlight.Default.copy(alpha = if (colors.isDark) 0.55f else 0.64f) },
                shadow = {
                    Shadow(
                        radius = if (style == GlassButtonStyle.Primary) 16.dp else 12.dp,
                        color = Color.Black.copy(alpha = if (colors.isDark) 0.2f else 0.065f),
                    )
                },
            )
            .clip(GlassCapsule)
            .pressLight(interaction, if (style == GlassButtonStyle.Primary) Color.White else colors.primaryButton)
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
                    Icon(
                        leadingIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer {
                                if (planePhase == 0) {
                                    translationX = 46.dp.toPx() * planeK
                                    translationY = -30.dp.toPx() * planeK
                                    rotationZ = -18f * planeK
                                    scaleX = 1f - 0.35f * planeK
                                    scaleY = 1f - 0.35f * planeK
                                    alpha = 1f - planeK
                                } else if (planePhase == 1) {
                                    translationX = -26.dp.toPx() * (1f - planeK)
                                    translationY = 10.dp.toPx() * (1f - planeK)
                                    rotationZ = 12f * (1f - planeK)
                                    alpha = planeK
                                    scaleX = 0.8f + 0.2f * planeK
                                    scaleY = 0.8f + 0.2f * planeK
                                }
                            },
                        tint = contentColor,
                    )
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
        animationSpec = spring(dampingRatio = 0.46f, stiffness = 640f),
        label = "glassIconScale",
    )
    val stretch by animateFloatAsState(
        targetValue = if (pressed && enabled) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 600f),
        label = "glassIconStretch",
    )
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale * stretch
                scaleY = scale / stretch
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
            .pressLight(interaction, colors.primaryButton)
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
    if (options.isEmpty()) return
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val selectedNow by rememberUpdatedState(selectedIndex)
    val thumbIndex = remember { Animatable(selectedIndex.toFloat()) }
    val motion = rememberControlMotion()
    var settlingFrom by remember { mutableStateOf<Float?>(null) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    val thumbStretch by animateFloatAsState(
        targetValue = if (dragging) 1.04f + .075f * lensStretch(motion.speed) else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 520f),
        label = "segThumbStretch",
    )
    val latestOnSelect by rememberUpdatedState(onSelect)
    LaunchedEffect(selectedIndex, dragging) {
        if (!dragging) {
            settlingFrom?.let {
                thumbIndex.snapTo(it)
                settlingFrom = null
            }
            thumbIndex.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.58f, stiffness = 430f),
            )
        }
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(options) {
                if (options.size < 2) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pad = 4.dp.toPx()
                    val segment = (size.width - pad * 2f) / options.size
                    if (segment <= 0f) return@awaitEachGesture
                    // The tab buttons handle taps. Only intercept an actual horizontal drag.
                    val first = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        change.consume()
                    } ?: return@awaitEachGesture
                    val last = options.lastIndex.toFloat()
                    motion.begin(down.position.x / segment, down.uptimeMillis)
                    dragging = true
                    fun update(x: Float, time: Long) {
                        dragValue = ((x - pad) / segment - .5f).coerceIn(0f, last)
                        motion.move(x / segment, time)
                    }
                    var completed = false
                    try {
                        update(first.position.x, first.uptimeMillis)
                        completed = horizontalDrag(first.id) { change ->
                            update(change.position.x, change.uptimeMillis)
                            change.consume()
                        }
                        if (completed) {
                            val up = currentEvent.changes.firstOrNull { it.id == first.id } ?: currentEvent.changes.first()
                            motion.release(up.uptimeMillis)
                            val target = dragValue.roundToInt()
                            if (target != selectedNow) latestOnSelect(options[target])
                        }
                    } finally {
                        if (!completed) motion.cancel()
                        settlingFrom = dragValue
                        dragging = false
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
                    blur = 10.dp,
                    refractionHeight = 20.dp,
                    refractionAmount = 30.dp,
                    shadow = null,
                    highlight = { Highlight.Ambient },
                ),
        )
        // Sliding glass thumb
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    val x = (if (dragging) dragValue else settlingFrom ?: thumbIndex.value) * segmentPx
                    val drift = motion.displacement
                    translationX = (x + 12.dp.toPx() * drift)
                        .coerceIn(0f, segmentPx * options.lastIndex)
                    scaleX = thumbStretch + abs(drift) * .065f
                    scaleY = 1f + (thumbStretch - 1f) * .7f - abs(drift) * .10f
                }
                .width(with(density) { (segmentPx - 0f).coerceAtLeast(1f).toDp() })
                .fillMaxHeight()
                .padding(vertical = 4.dp)
                .liquidGlass(
                    shape = GlassCapsule,
                    surface = if (colors.isDark) Color.White.copy(alpha = 0.18f) else colors.primaryButton.copy(alpha = 0.14f),
                    blur = 3.dp,
                    refractionHeight = 16.dp,
                    refractionAmount = 28.dp,
                    chromaticAberration = true,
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
            val highlightIndex = if (dragging) {
                dragValue.roundToInt().coerceIn(0, options.size - 1)
            } else {
                selectedIndex
            }
            options.forEachIndexed { index, option ->
                val isSelected = index == highlightIndex
                val labelScale by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0.94f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 560f),
                    label = "segLabelScale",
                )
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
                        modifier = Modifier.graphicsLayer {
                            scaleX = labelScale
                            scaleY = labelScale
                        },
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
                        refractionHeight = 16.dp,
                        refractionAmount = 26.dp,
                        chromaticAberration = true,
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
                    refractionHeight = 12.dp,
                    refractionAmount = 22.dp,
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
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 520f),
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
    val colors = AsterTheme.colors
    val host = LocalGlassBackdrop.current
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val motion = rememberControlMotion()
    val tuning = LocalGlassTuning.current
    var pressed by remember { mutableStateOf(false) }
    val shown = fraction
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 900f, visibilityThreshold = 0.001f),
        label = "glassSliderPress",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (pressed) 1.24f + .18f * lensStretch(motion.speed) else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 700f),
        label = "glassSliderThumb",
    )
    val latest by rememberUpdatedState(onValueChange)
    val trackBackdrop = rememberLayerBackdrop()
    // 与官方 LiquidSlider 一致：按下时把滑轨层纵向展开并合入 backdrop，玻璃滑块采样到轨道和页面，
    // 再由 lens(chromaticAberration = true) 在四周折射出 iOS 同款色散光边。
    val trackSample = rememberBackdrop(trackBackdrop) { drawBackdrop ->
        scale(
            scaleX = 0.68f + 0.32f * press,
            scaleY = 0.74f + 0.26f * press,
        ) { drawBackdrop() }
    }
    val sliderBackdrop: Backdrop? = if (host != null) {
        rememberCombinedBackdrop(host, trackSample)
    } else {
        trackSample
    }
    val touchModifier = Modifier
        .height(48.dp)
        .semantics {
            setProgress { requested ->
                latest(requested.coerceIn(valueRange))
                true
            }
        }
        .progressSemantics(value, valueRange)
        .pointerInput(valueRange) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val unit = 72.dp.toPx()
                val usable = (size.width - 40.dp.toPx()).coerceAtLeast(1f)
                fun update(x: Float) {
                    val f = ((x - 20.dp.toPx()) / usable).coerceIn(0f, 1f)
                    latest(valueRange.start + span * f)
                }
                motion.begin(down.position.x / unit, down.uptimeMillis)
                pressed = true
                var finished = false
                try {
                    val first = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        change.consume()
                    }
                    if (first == null) {
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && up.changedToUpIgnoreConsumed() && !up.isConsumed) {
                            update(up.position.x)
                            up.consume()
                        }
                        return@awaitEachGesture
                    }
                    motion.move(first.position.x / unit, first.uptimeMillis)
                    update(first.position.x)
                    finished = horizontalDrag(first.id) { change ->
                        motion.move(change.position.x / unit, change.uptimeMillis)
                        update(change.position.x)
                        change.consume()
                    }
                    if (finished) {
                        val up = currentEvent.changes.firstOrNull { it.id == first.id } ?: currentEvent.changes.first()
                        update(up.position.x)
                        motion.release(up.uptimeMillis)
                    }
                } finally {
                    if (!finished) motion.cancel()
                    pressed = false
                }
            }
        }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(touchModifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        val thumbWidth = 40.dp
        val thumbHeight = 24.dp
        val travel = (maxWidth - thumbWidth).coerceAtLeast(0.dp)
        val trackColor = if (colors.isDark) {
            Color(0xFF787880).copy(alpha = 0.34f)
        } else {
            Color(0xFF787878).copy(alpha = 0.20f)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(GlassCapsule)
                .layerBackdrop(trackBackdrop)
                .background(trackColor),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(shown.coerceIn(0.0001f, 1f))
                    .clip(GlassCapsule)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(colors.primaryButton.copy(alpha = 0.82f), colors.primaryButton),
                        ),
                    ),
            )
        }
        val thumbGlass = if (sliderBackdrop != null) {
            Modifier.drawBackdrop(
                backdrop = sliderBackdrop,
                shape = { GlassCapsule },
                effects = {
                    blur(8.dp.toPx() * (1f - 0.85f * press))
                    lens(
                        // 静止时也保留一圈可见的折射 / 色散光边，触摸后迅速增强并随滑块移动。
                        refractionHeight = (12.dp.toPx() + 10.dp.toPx() * press),
                        refractionAmount = (11.dp.toPx() + 14.dp.toPx() * press + 5.dp.toPx() * abs(motion.displacement)) * (.30f + tuning.strength),
                        chromaticAberration = true,
                    )
                },
                highlight = {
                    Highlight.Ambient.copy(
                        width = Highlight.Ambient.width / 1.55f,
                        blurRadius = Highlight.Ambient.blurRadius / 1.55f,
                        alpha = 0.5f + 0.5f * press,
                    )
                },
                shadow = {
                    Shadow(
                        radius = 5.dp,
                        color = Color.Black.copy(alpha = 0.10f),
                    )
                },
                innerShadow = {
                    InnerShadow(
                        radius = 2.dp + 3.5.dp * press,
                        alpha = 0.35f + 0.5f * press,
                    )
                },
                layerBlock = {
                    // 参考 Notch Slider：按下时中间凸起、滑钮横向变宽并略微压扁，松手弹回。
                    scaleX = thumbScale * (1f + .12f * press + .10f * abs(motion.displacement))
                    scaleY = thumbScale * (1f - .075f * press - .15f * abs(motion.displacement))
                },
            ).background(
                (if (colors.isDark) Color(0xFFC9DEFF) else Color.White)
                    .copy(alpha = .89f - .72f * press),
                GlassCapsule,
            )
        } else {
            Modifier
                .clip(GlassCapsule)
                .background(Color.White.copy(alpha = 0.90f))
        }
        Box(
            Modifier
                .offset {
                    val spanPx = travel.toPx()
                    val position = spanPx * shown + 18.dp.toPx() * motion.displacement
                    IntOffset(position.coerceIn(0f, spanPx).roundToInt(), 0)
                }
                .size(thumbWidth, thumbHeight)
                .then(thumbGlass),
        )
    }
}
