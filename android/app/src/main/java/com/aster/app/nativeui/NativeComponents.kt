package com.aster.app.nativeui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

enum class NativeTab(val label: String, val icon: ImageVector) {
    Send("发送", Icons.Rounded.Send),
    Receive("接收", Icons.Rounded.Download),
    History("历史", Icons.Rounded.History),
    Settings("设置", Icons.Rounded.Settings),
}

@Composable
fun ScreenHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = AsterTheme.colors.textFaint,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = AsterTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AsterTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun BackHeader(title: String, subtitle: String? = null, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val colors = AsterTheme.colors
        Box(
            Modifier
                .size(42.dp)
                .liquidGlass(
                    shape = CircleShape,
                    surface = if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f),
                    blur = 6.dp,
                    refractionHeight = 10.dp,
                    refractionAmount = 16.dp,
                    shadow = {
                        Shadow(
                            radius = 8.dp,
                            offset = DpOffset(0.dp, 2.dp),
                            color = Color.Black.copy(alpha = if (colors.isDark) 0.30f else 0.10f),
                        )
                    },
                )
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Text("‹", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        }
    }
}

private val NavBarHeight = 68.dp
private val NavBarInset = 4.dp
private val NavSlotTab = arrayOf<NativeTab?>(
    NativeTab.Send,
    NativeTab.Receive,
    null,
    NativeTab.History,
    NativeTab.Settings,
)
private val NavTabSlots = listOf(0, 1, 3, 4)

/**
 * 底部悬浮液态玻璃胶囊导航（参考 AndroidLiquidGlass 与酷安底部栏）：
 * - 整条胶囊实时采样并折射从下面滚过的页面内容；
 * - 选中/拖动时出现 1.5~2 个槽宽的放大镜，内部图标和文字放大、并带色散和亮边；
 * - 左下角跟着一颗玻璃水滴把手，松手吸附到最近 tab；
 * - 中间“+”是青绿玻璃按钮，用来快捷选择文件并跳到发送页。
 */
@Composable
fun FloatingBottomNav(
    current: NativeTab,
    onSelect: (NativeTab) -> Unit,
    activeTransfers: Int,
    modifier: Modifier = Modifier,
    onQuickSend: () -> Unit = {},
    pageBackdrop: LayerBackdrop? = null,
) {
    val colors = AsterTheme.colors
    val host = LocalGlassBackdrop.current
    val backdrop: Backdrop? = when {
        host != null && pageBackdrop != null -> rememberCombinedBackdrop(host, pageBackdrop)
        pageBackdrop != null -> pageBackdrop
        else -> host
    }
    val selectedSlot = NavSlotTab.indexOf(current).takeIf { it >= 0 } ?: 0
    val latestOnSelect by rememberUpdatedState(onSelect)
    val scope = rememberCoroutineScope()
    val lensPos = remember { Animatable(selectedSlot.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(selectedSlot.toFloat()) }
    var velocity by remember { mutableFloatStateOf(0f) }
    val press by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "navLensPress",
    )
    val stretch by animateFloatAsState(
        targetValue = if (dragging) (abs(velocity) / 2800f).coerceIn(0f, 0.22f) else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
        label = "navLensStretch",
    )
    LaunchedEffect(selectedSlot, dragging) {
        if (!dragging) {
            lensPos.animateTo(
                targetValue = selectedSlot.toFloat(),
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
            )
        }
    }

    val barSurface = if (colors.isDark) {
        Color(0xFF0D1110).copy(alpha = 0.46f)
    } else {
        Color(0xFFFCFDFC).copy(alpha = 0.44f)
    }
    val lensSurface = if (colors.isDark) {
        Color(0xFF0C100F).copy(alpha = 0.62f)
    } else {
        Color(0xFFFEFEFE).copy(alpha = 0.60f)
    }

    BoxWithConstraints(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(NavBarHeight)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val insetPx = NavBarInset.toPx()
                    val slotPx = (size.width - insetPx * 2f) / NavSlotTab.size
                    if (slotPx <= 0f) return@awaitEachGesture
                    var moved = false
                    var lastX = down.position.x
                    var lastTime = down.uptimeMillis
                    drag(down.id) { change ->
                        if (!moved) {
                            moved = true
                            dragging = true
                            dragPos = lensPos.value.coerceIn(0f, (NavSlotTab.size - 1).toFloat())
                            velocity = 0f
                        }
                        val now = change.uptimeMillis
                        val dx = change.position.x - lastX
                        val dt = (now - lastTime).coerceAtLeast(1L)
                        lastX = change.position.x
                        lastTime = now
                        val instant = dx / dt * 1000f
                        velocity = velocity * 0.55f + instant * 0.45f
                        dragPos = ((change.position.x - insetPx) / slotPx - 0.5f)
                            .coerceIn(0f, (NavSlotTab.size - 1).toFloat())
                        change.consume()
                    }
                    if (moved) {
                        val targetSlot = NavTabSlots.minByOrNull { abs(it - dragPos) } ?: 0
                        val settled = dragPos
                        scope.launch {
                            lensPos.snapTo(settled)
                            velocity = 0f
                            dragging = false
                            NavSlotTab[targetSlot]?.let(latestOnSelect)
                        }
                    }
                }
            },
        contentAlignment = Alignment.TopStart,
    ) {
        val widthDp = maxWidth
        val slotWidth = (widthDp - NavBarInset * 2f) / NavSlotTab.size
        val activeSlot = if (dragging) dragPos else lensPos.value
        val lensWidth = slotWidth * (1.50f + 0.16f * press + 0.34f * stretch)
        val lensHeight = NavBarHeight + 8.dp - 3.dp * stretch
        val lensCenterX = NavBarInset + slotWidth * (activeSlot + 0.5f)
        val lensLeft = lensCenterX - lensWidth / 2f
        val lensTop = (NavBarHeight - lensHeight) / 2f
        val handleSize = 32.dp
        val handleLeft = lensCenterX - lensWidth * 0.30f - handleSize / 2f
        val handleTop = (NavBarHeight + lensHeight) / 2f - 5.dp - handleSize
        val magnify = 1.34f + 0.05f * press

        // 1. 玻璃胶囊条：中性磨砂 + 折射下方真实页面内容。
        val barModifier = if (backdrop != null) {
            Modifier
                .fillMaxSize()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { GlassCapsule },
                    effects = {
                        vibrancy()
                        blur(10.dp.toPx())
                        lens(
                            refractionHeight = 24.dp.toPx(),
                            refractionAmount = 22.dp.toPx(),
                            chromaticAberration = true,
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = if (colors.isDark) 0.78f else 0.9f) },
                    shadow = {
                        Shadow(
                            radius = 22.dp,
                            offset = DpOffset(0.dp, 8.dp),
                            color = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.16f),
                        )
                    },
                    onDrawSurface = { drawRect(barSurface) },
                )
        } else {
            Modifier
                .fillMaxSize()
                .clip(GlassCapsule)
                .background(barSurface)
        }
        Box(barModifier)

        // 2. 常规导航行：4 个 tab + 中间快捷发送按钮。
        NavSlotsRow(
            colors = colors,
            current = current,
            activeTransfers = activeTransfers,
            interactive = true,
            onSelect = latestOnSelect,
            onQuickSend = onQuickSend,
            backdrop = backdrop,
            modifier = Modifier.fillMaxSize(),
        )

        // 3. 放大镜：外层是带色散/亮边/内阴影的玻璃，内部再叠一份放大的导航行。
        val lensModifier = if (backdrop != null) {
            Modifier
                .offset { IntOffset(lensLeft.roundToPx(), lensTop.roundToPx()) }
                .width(lensWidth)
                .height(lensHeight)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { GlassCapsule },
                    effects = {
                        vibrancy()
                        blur(2.dp.toPx())
                        lens(
                            refractionHeight = (18.dp + 6.dp * press).toPx(),
                            refractionAmount = (20.dp + 8.dp * press).toPx(),
                            chromaticAberration = true,
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = if (colors.isDark) 0.92f else 0.98f) },
                    shadow = {
                        Shadow(
                            radius = 14.dp,
                            offset = DpOffset(0.dp, 5.dp),
                            color = Color.Black.copy(alpha = if (colors.isDark) 0.46f else 0.18f),
                        )
                    },
                    innerShadow = {
                        InnerShadow(
                            radius = 8.dp,
                            color = Color.White.copy(alpha = if (colors.isDark) 0.32f else 0.65f),
                            alpha = 0.32f,
                        )
                    },
                    onDrawSurface = { drawRect(lensSurface) },
                )
                .clip(GlassCapsule)
        } else {
            Modifier
                .offset { IntOffset(lensLeft.roundToPx(), lensTop.roundToPx()) }
                .width(lensWidth)
                .height(lensHeight)
                .clip(GlassCapsule)
                .background(lensSurface)
        }
        Box(lensModifier) {
            // 用和导航条完全相同的宽度/内边距排一份内容，再围绕放大镜中心缩放，
            // 这样选中图标/文字会像真的被镜片放大，而不是只做边缘折射。
            Box(
                Modifier
                    .requiredWidth(widthDp)
                    .requiredHeight(NavBarHeight)
                    .graphicsLayer {
                        scaleX = magnify
                        scaleY = magnify
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationX = lensWidth.toPx() / 2f - lensCenterX.toPx() * magnify
                        translationY = lensHeight.toPx() / 2f - (NavBarHeight.toPx() / 2f) * magnify
                    },
            ) {
                NavSlotsRow(
                    colors = colors,
                    current = current,
                    activeTransfers = activeTransfers,
                    interactive = false,
                    onSelect = {},
                    onQuickSend = null,
                    backdrop = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // 4. 玻璃水滴把手：跟着放大镜左下角，带折射、亮边和高光。
        val handleSurface = if (colors.isDark) {
            Color.White.copy(alpha = 0.18f)
        } else {
            Color.White.copy(alpha = 0.50f)
        }
        val handleModifier = if (backdrop != null) {
            Modifier
                .offset { IntOffset(handleLeft.roundToPx(), handleTop.roundToPx()) }
                .size(handleSize)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        vibrancy()
                        blur(2.dp.toPx())
                        lens(
                            refractionHeight = 10.dp.toPx(),
                            refractionAmount = 16.dp.toPx(),
                            chromaticAberration = true,
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = if (colors.isDark) 0.95f else 0.85f) },
                    shadow = {
                        Shadow(
                            radius = 6.dp,
                            offset = DpOffset(0.dp, 2.dp),
                            color = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.16f),
                        )
                    },
                    innerShadow = {
                        InnerShadow(
                            radius = 4.dp,
                            color = Color.White.copy(alpha = if (colors.isDark) 0.42f else 0.55f),
                            alpha = 0.35f,
                        )
                    },
                    onDrawSurface = { drawRect(handleSurface) },
                )
        } else {
            Modifier
                .offset { IntOffset(handleLeft.roundToPx(), handleTop.roundToPx()) }
                .size(handleSize)
                .clip(CircleShape)
                .background(handleSurface)
        }
        Box(handleModifier)
    }
}

@Composable
private fun NavSlotsRow(
    colors: AsterColors,
    current: NativeTab,
    activeTransfers: Int,
    interactive: Boolean,
    onSelect: (NativeTab) -> Unit,
    onQuickSend: (() -> Unit)?,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = NavBarInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavSlotTab.forEach { tab ->
            if (tab == null) {
                QuickSendSlot(
                    interactive = interactive,
                    onClick = onQuickSend,
                    backdrop = backdrop,
                    colors = colors,
                )
            } else {
                NavTabSlot(
                    tab = tab,
                    selected = tab == current,
                    showBadge = tab == NativeTab.Receive && activeTransfers > 0,
                    interactive = interactive,
                    onSelect = onSelect,
                    colors = colors,
                )
            }
        }
    }
}

@Composable
private fun RowScope.NavTabSlot(
    tab: NativeTab,
    selected: Boolean,
    showBadge: Boolean,
    interactive: Boolean,
    onSelect: (NativeTab) -> Unit,
    colors: AsterColors,
) {
    val tint = if (selected) {
        colors.jade
    } else if (colors.isDark) {
        Color.White.copy(alpha = 0.90f)
    } else {
        colors.textSecondary
    }
    val clickableModifier = if (interactive) {
        Modifier
            .clip(GlassCapsule)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Tab,
            ) { onSelect(tab) }
            .semantics { this.selected = selected }
    } else {
        Modifier
    }
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .then(clickableModifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            Icon(
                imageVector = tab.icon,
                contentDescription = if (interactive) tab.label else null,
                modifier = Modifier.size(21.dp),
                tint = tint,
            )
            if (showBadge) {
                Box(
                    Modifier
                        .size(6.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(if (selected) colors.jade else colors.amber),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                letterSpacing = 0.2.sp,
            ),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
private fun RowScope.QuickSendSlot(
    interactive: Boolean,
    onClick: (() -> Unit)?,
    backdrop: Backdrop?,
    colors: AsterColors,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (interactive && pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "quickSendScale",
    )
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFF5EDFC4), Color(0xFF28A98D)),
        start = Offset.Zero,
        end = Offset(48f, 40f),
    )
    val glassModifier = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { GlassCapsule },
            effects = {
                vibrancy()
                blur(4.dp.toPx())
                lens(
                    refractionHeight = 12.dp.toPx(),
                    refractionAmount = 16.dp.toPx(),
                    chromaticAberration = true,
                )
            },
            highlight = { Highlight.Default.copy(alpha = 0.65f) },
            shadow = {
                Shadow(
                    radius = 10.dp,
                    offset = DpOffset(0.dp, 3.dp),
                    color = Color.Black.copy(alpha = if (colors.isDark) 0.36f else 0.16f),
                )
            },
            innerShadow = {
                InnerShadow(
                    radius = 3.dp,
                    color = Color.White.copy(alpha = 0.35f),
                    alpha = 0.25f,
                )
            },
            onDrawSurface = { drawRect(brush = gradient) },
        )
    } else {
        Modifier
            .clip(GlassCapsule)
            .background(gradient)
    }
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 40.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .then(glassModifier)
                .clip(GlassCapsule)
                .then(
                    if (interactive && onClick != null) {
                        Modifier.clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = if (interactive) "快捷发送文件" else null,
                modifier = Modifier.size(24.dp),
                tint = Color.White,
            )
        }
    }
}

@Composable
fun TransientBanner(
    text: String?,
    onShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "banner",
    ) { value ->
        if (value == null) {
            Spacer(Modifier.height(0.dp))
        } else {
            val colors = AsterTheme.colors
            Box(
                modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.ink)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onInk,
                )
            }
            androidx.compose.runtime.LaunchedEffect(value) {
                kotlinx.coroutines.delay(3_200L)
                onShown()
            }
        }
    }
}

@Composable
fun CounterIcon(
    icon: ImageVector,
    count: Int,
    onClick: () -> Unit,
) {
    LiquidGlassIconButton(
        icon = icon,
        contentDescription = null,
        onClick = onClick,
        size = 44.dp,
        badgeCount = count,
        iconTint = AsterTheme.colors.textSecondary,
    )
}

/** 玻璃输入框：地址、配对码、发送文字都用它，保持统一的空气感。 */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    minHeight: Int = 56,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    textAlign: TextAlign = TextAlign.Start,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = AsterTheme.colors
    val shape = RoundedCornerShape(20.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        textStyle = textStyle.copy(color = colors.textPrimary, textAlign = textAlign),
        cursorBrush = SolidColor(colors.jade),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = minHeight.dp)
                    .liquidGlass(
                        shape = shape,
                        surface = colors.cardStrong,
                        blur = 8.dp,
                        refractionHeight = 10.dp,
                        refractionAmount = 14.dp,
                        highlight = { Highlight.Ambient },
                        shadow = {
                            Shadow(
                                radius = 10.dp,
                                offset = DpOffset(0.dp, 3.dp),
                                color = Color.Black.copy(alpha = if (colors.isDark) 0.22f else 0.06f),
                            )
                        },
                    )
                    .clip(shape)
                    .border(BorderStroke(1.dp, colors.hairline), shape)
                    .padding(horizontal = 16.dp, vertical = if (singleLine) 0.dp else 14.dp),
                contentAlignment = if (singleLine) Alignment.Center else Alignment.TopStart,
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                ) {
                    Box(
                        Modifier.weight(1f),
                        contentAlignment = if (singleLine) Alignment.Center else Alignment.TopStart,
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                placeholder,
                                modifier = Modifier.fillMaxWidth(),
                                style = textStyle.copy(textAlign = textAlign),
                                color = colors.textFaint,
                                maxLines = if (singleLine) 1 else 4,
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = if (singleLine) 0.dp else 0.dp),
                            contentAlignment = if (singleLine) Alignment.Center else Alignment.TopStart,
                        ) { inner() }
                    }
                    if (trailing != null) {
                        Spacer(Modifier.width(8.dp))
                        trailing()
                    }
                }
            }
        },
    )
}
