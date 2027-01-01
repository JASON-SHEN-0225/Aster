package com.aster.app.nativeui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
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
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import com.kyant.backdrop.backdrops.rememberBackdrop
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class NativeTab(val label: String, val icon: ImageVector) {
    Send("发送", Icons.Rounded.Send),
    Receive("接收", Icons.Rounded.Download),
    History("历史", Icons.Rounded.History),
    Settings("设置", Icons.Rounded.Settings),
}

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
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

private val NavBarHeight = 64.dp
private val NavBarInset = 4.dp
private val NavSlotTab = arrayOf<NativeTab?>(
    NativeTab.Send,
    NativeTab.Receive,
    null,
    NativeTab.History,
    NativeTab.Settings,
)


/**
 * 底部悬浮液态玻璃胶囊导航（按 AndroidLiquidGlass 官方 LiquidBottomTabs 方案实现）：
 * - 整条胶囊采样页面内容；选中指示器采样「页面 + 图标层」两个 backdrop，所以选中图标是蓝色玻璃折射后的放大量，不会再出现重影；
 * - 指示器按在胶囊上时出现 iOS 同款边缘色散（chromaticAberration）、高光、阴影与内阴影，松手回弹；
 * - 可左右拖动选择 tab，自动吸附最近的 tab；点击 tab 也有弹簧放大动画；
 * - 中间“+”是蓝色玻璃按钮，用来快捷选择文件并跳到发送页。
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
    val railBackdrop = rememberLayerBackdrop()
    val tabsBackdrop = rememberLayerBackdrop()
    val tuning = LocalGlassTuning.current
    val plusBackdrop = rememberLayerBackdrop()
    val selectedSlot = NavSlotTab.indexOf(current).takeIf { it >= 0 } ?: 0
    val latestSelectedSlot by rememberUpdatedState(selectedSlot)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnQuickSend by rememberUpdatedState(onQuickSend)
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(selectedSlot.toFloat()) }
    val press = remember { Animatable(0f) }
    val scaleAnimX = remember { Animatable(1f) }
    val scaleAnimY = remember { Animatable(1f) }
    // 指针在 Tab 间拖动时，速度驱动指示器横向拉伸/纵向压扁；松手后速度弹簧回落。
    val motion = rememberControlMotion()
    var tracking by remember { mutableStateOf(false) }
    var quickPressed by remember { mutableStateOf(false) }
    // 拖动时胶囊底栏跟随方向最多让位 5dp（官方 LiquidBottomTabs 的 panelOffset 逻辑）。
    val panelOffset = remember { Animatable(0f) }
    var gestureActive by remember { mutableStateOf(false) }
    var flying by remember { mutableStateOf(false) }
    var sequenceJob by remember { mutableStateOf<Job?>(null) }
    val growSpec = spring<Float>(dampingRatio = 0.60f, stiffness = 1250f, visibilityThreshold = 0.001f)
    val pressGrowSpec = spring<Float>(dampingRatio = 1f, stiffness = 1400f, visibilityThreshold = 0.001f)
    val pressReleaseSpec = spring<Float>(dampingRatio = 0.9f, stiffness = 620f, visibilityThreshold = 0.001f)
    val scaleXSpec = spring<Float>(dampingRatio = 0.62f, stiffness = 520f, visibilityThreshold = 0.001f)
    val scaleYSpec = spring<Float>(dampingRatio = 0.70f, stiffness = 520f, visibilityThreshold = 0.001f)
    // 松手/点按的滑行弹簧：略微过冲后尽快落定，避免约 1 秒才提交页面切换。
    val flingSpec = spring<Float>(dampingRatio = 0.66f, stiffness = 560f, visibilityThreshold = 0.025f)
    val returnSpec = spring<Float>(dampingRatio = 0.74f, stiffness = 520f, visibilityThreshold = 0.01f)
    val panelReturnSpec = spring<Float>(dampingRatio = 0.86f, stiffness = 300f, visibilityThreshold = 0.5f)
    val pressedScale = 1.34f

    // 触摸瞬间就弹开：高刚度弹簧在约 60~90ms 内把指示器放大到透镜形态，不等待长按。
    fun growLens() {
        scope.launch { press.animateTo(1f, pressGrowSpec) }
        scope.launch { scaleAnimX.animateTo(pressedScale, growSpec) }
        scope.launch { scaleAnimY.animateTo(1.31f, growSpec) }
    }

    fun shrinkLens() {
        scope.launch { press.animateTo(0f, pressReleaseSpec) }
        scope.launch { scaleAnimX.animateTo(1f, scaleXSpec) }
        scope.launch { scaleAnimY.animateTo(1f, scaleYSpec) }
        tracking = false
    }

    fun beginGesture() {
        sequenceJob?.cancel()
        sequenceJob = null
        flying = false
        gestureActive = true
        motion.cancel()
        tracking = false
        growLens()
    }

    fun cancelGesture() {
        sequenceJob?.cancel()
        gestureActive = false
        flying = false
        motion.cancel()
        scope.launch { panelOffset.animateTo(0f, panelReturnSpec) }
        scope.launch {
            offset.animateTo(
                latestSelectedSlot.toFloat(),
                returnSpec,
                initialVelocity = 0f,
            )
        }
        shrinkLens()
    }

    // 直接点按：先完成放大（等缩放达到 94%，最多等 115ms），再带惯性丝滑飞到目标，
    // 到达后才提交选中并缩小；中途再次按下会取消旧序列并从当前位置继续。
    fun finishTap(slot: Int) {
        val tab = NavSlotTab.getOrNull(slot)
        if (tab == null) {
            cancelGesture()
            latestOnQuickSend()
            return
        }
        val currentNow = latestSelectedSlot
        if (slot == currentNow) {
            gestureActive = false
            if (abs(offset.value - currentNow.toFloat()) > 0.01f) {
                sequenceJob = scope.launch {
                    offset.animateTo(
                        currentNow.toFloat(),
                        returnSpec,
                        initialVelocity = 0f,
                    )
                    shrinkLens()
                }
            } else {
                shrinkLens()
            }
            return
        }
        sequenceJob = scope.launch {
            withTimeoutOrNull(115) {
                snapshotFlow { minOf(scaleAnimX.value, scaleAnimY.value) }
                    .first { it >= pressedScale * 0.94f }
            }
            flying = true
            var arrived = false
            offset.animateTo(slot.toFloat(), flingSpec) {
                if (!arrived && abs(value - slot) < .085f) {
                    arrived = true
                    if (slot != latestSelectedSlot) latestOnSelect(tab)
                    shrinkLens()
                }
            }
            if (!arrived) {
                latestOnSelect(tab)
                shrinkLens()
            }
            flying = false
            gestureActive = false
        }
    }

    // 松手：立即提交新页面并开始缩小，同时把拖动速度注入弹簧做惯性吸附，
    // 视觉上不再等待弹簧完全停稳才切换页面（避免松手后约 1 秒的迟滞感）。
    fun finishDrag(follow: Float, fingerSpeed: Float) {
        val currentNow = latestSelectedSlot
        val flingVelocity = (fingerSpeed * .46f).coerceIn(-7f, 7f)
        val targetSlot = landingSlot(follow, fingerSpeed)
        val tab = NavSlotTab[targetSlot]
        if (tab != null && targetSlot != currentNow) latestOnSelect(tab)
        sequenceJob = scope.launch {
            launch { panelOffset.animateTo(0f, panelReturnSpec) }
            launch {
                offset.animateTo(targetSlot.toFloat(), flingSpec, initialVelocity = flingVelocity)
            }
            shrinkLens()
            snapshotFlow { abs(offset.value - targetSlot.toFloat()) }
                .first { it < 0.02f }
            gestureActive = false
        }
    }

    // 外部切换（快捷发送跳转等）时，指示器也平滑滑到新页面；自身的点按/拖动已经同步好 offset。
    LaunchedEffect(selectedSlot, gestureActive) {
        if (!gestureActive && !flying) {
            val target = selectedSlot.toFloat()
            if (abs(offset.value - target) > 0.01f) {
                sequenceJob?.cancel()
                sequenceJob = scope.launch {
                    offset.animateTo(target, flingSpec)
                    shrinkLens()
                }
            }
        }
    }

    // Pointer speed decays while stationary. Spring speed drives the tap and release phases.
    val stretch by animateFloatAsState(
        targetValue = lensStretch(if (tracking) motion.speed else offset.velocity),
        animationSpec = spring(dampingRatio = .78f, stiffness = 940f),
        label = "lens stretch",
    )
    val barSurface = if (colors.isDark) {
        Color(0xFF191A1E).copy(alpha = 0.72f)
    } else {
        Color.White.copy(alpha = 0.74f)
    }
    val tabTint = if (colors.isDark) Color.White.copy(alpha = 0.92f) else colors.textSecondary

    BoxWithConstraints(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(NavBarHeight)
            .pointerInput(NavSlotTab.size) {
                awaitEachGesture {
                    val insetPx = NavBarInset.toPx()
                    val slotWidthPx = ((size.width - insetPx * 2f) / NavSlotTab.size).coerceAtLeast(1f)
                    fun slotAt(x: Float): Int =
                        ((x - insetPx) / slotWidthPx).toInt().coerceIn(0, NavSlotTab.size - 1)
                    fun valueAt(x: Float): Float = ((x - insetPx) / slotWidthPx - 0.5f)
                        .coerceIn(0f, (NavSlotTab.size - 1).toFloat())
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downSlot = slotAt(down.position.x)
                    quickPressed = NavSlotTab[downSlot] == null
                    beginGesture()
                    var completed = false
                    try {
                        val slopChange = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                            change.consume()
                        }
                        if (slopChange == null) {
                            val up = currentEvent.changes.any { it.id == down.id && it.changedToUp() }
                            if (up) finishTap(downSlot) else cancelGesture()
                            completed = true
                            return@awaitEachGesture
                        }
                        quickPressed = false
                        motion.begin(down.position.x / slotWidthPx, down.uptimeMillis)
                        var follow = valueAt(slopChange.position.x)
                        tracking = true
                        fun move(time: Long, position: Offset, dx: Float) {
                            motion.move(position.x / slotWidthPx, time)
                            follow = valueAt(position.x)
                            val target = follow
                            scope.launch {
                                offset.snapTo(target)
                                panelOffset.snapTo((panelOffset.value + dx).coerceIn(-slotWidthPx, slotWidthPx))
                            }
                        }
                        move(slopChange.uptimeMillis, slopChange.position, slopChange.position.x - down.position.x)
                        val dragged = drag(slopChange.id) { change ->
                            move(change.uptimeMillis, change.position, change.positionChange().x)
                            change.consume()
                        }
                        if (dragged) {
                            val up = currentEvent.changes.firstOrNull { it.id == slopChange.id }
                            val velocity = motion.release(up?.uptimeMillis ?: currentEvent.changes.first().uptimeMillis)
                            finishDrag(up?.let { valueAt(it.position.x) } ?: follow, velocity)
                        } else {
                            cancelGesture()
                        }
                        completed = true
                    } finally {
                        quickPressed = false
                        if (!completed) {
                            motion.cancel()
                            gestureActive = false
                            flying = false
                            scope.launch { panelOffset.animateTo(0f, panelReturnSpec) }
                            shrinkLens()
                        }
                    }
                }
            },
        contentAlignment = Alignment.TopStart,
    ) {
        val tabWidth = (maxWidth - NavBarInset * 2f) / NavSlotTab.size
        val drift = motion.displacement
        val activeSlot = (offset.value + .19f * drift).coerceIn(-.04f, 4.04f)
        val p = press.value.coerceIn(0f, 1f)
        val widthPx = constraints.maxWidth.coerceAtLeast(1).toFloat()
        val fraction = (panelOffset.value * 5f / widthPx).coerceIn(-1f, 1f)
        // 官方 LiquidBottomTabs 的 panelOffset：Tab 栏随拖动方向让位，最大 5dp，松手回弹。
        val panelShift = with(LocalDensity.current) { 5.dp.toPx() } * fraction.sign * EaseOut.transform(abs(fraction))

        val barGlass = if (backdrop != null) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { GlassCapsule },
                effects = {
                    vibrancy()
                    blur(10.dp.toPx())
                    if (tuning.strength > .01f) {
                        lens(12.dp.toPx(), 14.dp.toPx() * tuning.strength, chromaticAberration = tuning.strength > .05f)
                    }
                },
                highlight = { Highlight.Default.copy(alpha = if (colors.isDark) 0.82f else 0.95f) },
                shadow = {
                    Shadow(
                        radius = 22.dp,
                        offset = DpOffset(0.dp, 8.dp),
                        color = Color.Black.copy(alpha = if (colors.isDark) 0.44f else 0.16f),
                    )
                },
            ).background(barSurface, GlassCapsule)
        } else {
            Modifier
                .clip(GlassCapsule)
                .background(barSurface)
        }

        // Keep the frosted rail separate from its glyphs. A lens crossing a scrolling
        // paragraph must sample the blurred rail, not the sharp text under the controls.
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { translationX = panelShift }
                .layerBackdrop(railBackdrop)
                .then(barGlass),
        )
        NavSlotsRow(
            colors = colors,
            current = current,
            activeTransfers = activeTransfers,
            interactive = true,
            onSelect = onSelect,
            onQuickSend = onQuickSend,
            quickPressed = quickPressed,
            backdrop = backdrop,
            plusBackdrop = plusBackdrop,
            tint = tabTint,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = panelShift }
                .padding(NavBarInset),
        )

        // 2. 隐藏的蓝色图标层：只用于给选中指示器提供“放大并染色”的图标/文字源，不直接显示。
        Row(
            modifier = Modifier
                .clearAndSetSemantics {}
                .alpha(0f)
                .layerBackdrop(tabsBackdrop)
                .fillMaxSize()
                .padding(NavBarInset)
                .graphicsLayer {
                    translationX = panelShift
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavSlotTab.forEach { tab ->
                if (tab == null) {
                    Box(Modifier.weight(1f).fillMaxHeight())
                } else {
                    NavTabSlot(
                        tab = tab,
                        selected = false,
                        showBadge = tab == NativeTab.Receive && activeTransfers > 0,
                        interactive = false,
                        onSelect = {},
                        colors = colors,
                        tint = colors.primaryButton,
                    )
                }
            }
        }

        // 3. 选中/拖动指示器：采样页面 + 图标层，按下时透镜 + 色散 + 高光/内阴影，就是 iOS 那种四周带折射光的水滴。
        val iconPlusBackdrop = rememberCombinedBackdrop(tabsBackdrop, plusBackdrop)
        // Enlarge around the moving lens center, including neighboring glyphs and the + slot.
        val magnified = rememberBackdrop(iconPlusBackdrop) { draw ->
            val zoom = 1.02f + .10f * press.value * tuning.strength
            scale(scaleX = zoom, scaleY = zoom) { draw() }
        }
        val frosted = if (backdrop != null) rememberCombinedBackdrop(backdrop, railBackdrop) else railBackdrop
        val indicatorBackdrop = rememberCombinedBackdrop(frosted, magnified)
        val indicatorModifier = Modifier
            .offset {
                IntOffset(
                    (NavBarInset + tabWidth * activeSlot).roundToPx() + panelShift.roundToInt(),
                    NavBarInset.roundToPx(),
                )
            }
            .width(tabWidth)
            .height(NavBarHeight - NavBarInset * 2f)
        val indicatorGlass = if (backdrop != null) {
            Modifier.drawBackdrop(
                backdrop = indicatorBackdrop,
                shape = { GlassCapsule },
                effects = {
                    lens(
                        refractionHeight = (6.dp.toPx() + 4.dp.toPx() * p),
                        refractionAmount = (8.dp.toPx() + 12.dp.toPx() * p) * (.12f + 1.38f * tuning.strength),
                        chromaticAberration = tuning.strength > .05f,
                    )
                },
                highlight = { Highlight.Default.copy(alpha = .38f + .60f * p) },
                shadow = {
                    Shadow(
                        radius = 10.dp,
                        offset = DpOffset(0.dp, 3.dp),
                        color = Color.Black.copy(alpha = 0.26f * p),
                    )
                },
                innerShadow = { InnerShadow(radius = 2.dp + 4.dp * p, alpha = .1f + .30f * p) },
                layerBlock = {
                    // 参考官方 DampedDragAnimation：按指示器真实移动速度横向拉伸、纵向压扁，停下后回弹。
                    val edge = minOf(activeSlot, 4f - activeSlot).coerceIn(0f, 1f)
                    scaleX = (scaleAnimX.value + .32f * stretch + .14f * abs(drift)).coerceAtMost(1.29f + .45f * edge)
                    scaleY = scaleAnimY.value * (1f - .10f * stretch - .065f * abs(drift))
                },
            )
                .background(colors.primaryButton.copy(alpha = .105f - .078f * p), GlassCapsule)
                .background(Color.White.copy(alpha = if (colors.isDark) .052f else .055f), GlassCapsule)
        } else {
            Modifier
                .clip(GlassCapsule)
                .background(if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f))
        }
        Box(indicatorModifier.then(indicatorGlass))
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
    quickPressed: Boolean,
    backdrop: Backdrop?,
    plusBackdrop: LayerBackdrop? = null,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavSlotTab.forEach { tab ->
            if (tab == null) {
                QuickSendSlot(
                    interactive = interactive,
                    onClick = onQuickSend,
                    pressed = quickPressed,
                    backdrop = backdrop,
                    plusBackdrop = plusBackdrop,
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
                    tint = tint,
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
    tint: Color,
) {
    val clickableModifier = if (interactive) {
        Modifier.semantics(mergeDescendants = true) {
            role = Role.Tab
            this.selected = selected
            onClick { onSelect(tab); true }
        }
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
                contentDescription = null,
                modifier = Modifier.size(23.dp),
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
                fontSize = 11.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.2.sp,
            ),
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
private fun RowScope.QuickSendSlot(
    pressed: Boolean,
    interactive: Boolean,
    onClick: (() -> Unit)?,
    backdrop: Backdrop?,
    plusBackdrop: LayerBackdrop?,
    colors: AsterColors,
) {
    val squeeze by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = if (pressed) .84f else .48f, stiffness = 760f),
        label = "quickSendPress",
    )
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFF52B9FF), Color(0xFF086BE5)),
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
        ).background(gradient, GlassCapsule)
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
                    scaleX = 1f - squeeze * .08f
                    scaleY = 1f - squeeze * .16f
                }
                .then(if (interactive) Modifier.semantics {
                    role = Role.Button
                    contentDescription = "快捷发送文件"
                    onClick { onClick?.invoke(); true }
                } else Modifier)
                .then(if (plusBackdrop != null) Modifier.layerBackdrop(plusBackdrop) else Modifier)
                .then(glassModifier)
                .clip(GlassCapsule),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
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
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        textStyle = textStyle.copy(color = colors.textPrimary, textAlign = textAlign),
        cursorBrush = SolidColor(colors.primaryButton),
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
