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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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

/**
 * 底部浮动液态玻璃胶囊导航（参考 AndroidLiquidGlass LiquidBottomTabs）：
 * 整条胶囊与选中项滑块都是 backdrop 玻璃；选中滑块随点击 / 拖动弹性滑动，保留 4 个 tab 与传输角标。
 */
@Composable
fun FloatingBottomNav(
    current: NativeTab,
    onSelect: (NativeTab) -> Unit,
    activeTransfers: Int,
    modifier: Modifier = Modifier,
) {
    val colors = AsterTheme.colors
    val tabs = NativeTab.entries
    val selectedIndex = tabs.indexOf(current).coerceAtLeast(0)
    val density = LocalDensity.current
    val host = LocalGlassBackdrop.current
    val scope = rememberCoroutineScope()
    val thumbIndex = remember { Animatable(selectedIndex.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    val latestOnSelect by rememberUpdatedState(onSelect)
    val pressScale by animateFloatAsState(
        targetValue = if (dragging) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "navPressScale",
    )
    LaunchedEffect(selectedIndex, dragging) {
        if (!dragging) {
            thumbIndex.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
            )
        }
    }
    val navBackdrop = rememberLayerBackdrop()
    val thumbBackdrop = if (host != null) rememberCombinedBackdrop(host, navBackdrop) else null
    BoxWithConstraints(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(66.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .pointerInput(tabs.size) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pad = 5.dp.toPx()
                    val tabWidth = (size.width - pad * 2f) / tabs.size
                    if (tabWidth <= 0f) return@awaitEachGesture
                    var moved = false
                    drag(down.id) { change ->
                        if (!moved) {
                            moved = true
                            dragging = true
                            dragValue = thumbIndex.value.coerceIn(0f, (tabs.size - 1).toFloat())
                        }
                        dragValue = ((change.position.x - pad) / tabWidth - 0.5f)
                            .coerceIn(0f, (tabs.size - 1).toFloat())
                        change.consume()
                    }
                    if (moved) {
                        val target = dragValue.roundToInt().coerceIn(0, tabs.size - 1)
                        scope.launch { thumbIndex.snapTo(target.toFloat()) }
                        dragging = false
                        latestOnSelect(tabs[target])
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val padPx = with(density) { 5.dp.toPx() }
        val tabWidthPx = (constraints.maxWidth - padPx * 2f) / tabs.size
        // 1. 玻璃胶囊条：采样页面背景（vibrancy + blur + lens 折射 + 高光 / 投影）
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(navBackdrop)
                .liquidGlass(
                    shape = GlassCapsule,
                    surface = if (colors.isDark) {
                        Color(0xFF0F1613).copy(alpha = 0.64f)
                    } else {
                        Color(0xFFFBFDFB).copy(alpha = 0.58f)
                    },
                    blur = 10.dp,
                    refractionHeight = 26.dp,
                    refractionAmount = 18.dp,
                    chromaticAberration = true,
                    highlight = { Highlight.Default.copy(alpha = if (colors.isDark) 0.75f else 0.9f) },
                    shadow = {
                        Shadow(
                            radius = 22.dp,
                            offset = DpOffset(0.dp, 8.dp),
                            color = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.16f),
                        )
                    },
                ),
        )
        // 2. 选中项滑块：液态玻璃胶囊，拖动 / 切换时弹性移动
        Box(
            Modifier
                .padding(horizontal = 5.dp, vertical = 6.dp)
                .graphicsLayer {
                    translationX = (if (dragging) dragValue else thumbIndex.value) * tabWidthPx
                }
                .width(with(density) { tabWidthPx.coerceAtLeast(1f).toDp() })
                .fillMaxHeight()
                .liquidGlass(
                    backdrop = thumbBackdrop,
                    shape = GlassCapsule,
                    surface = colors.jade.copy(alpha = if (colors.isDark) 0.34f else 0.26f),
                    blur = 2.dp,
                    refractionHeight = 14.dp,
                    refractionAmount = 22.dp,
                    chromaticAberration = true,
                    highlight = { Highlight.Default },
                    shadow = {
                        Shadow(
                            radius = 6.dp,
                            offset = DpOffset(0.dp, 2.dp),
                            color = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.14f),
                        )
                    },
                    innerShadow = {
                        InnerShadow(radius = 4.dp, color = Color.White.copy(alpha = 0.5f), alpha = 0.3f)
                    },
                ),
        )
        // 3. 图标与文案
        Row(
            Modifier
                .fillMaxSize()
                .padding(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == current
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(GlassCapsule)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                        ) { latestOnSelect(tab) }
                        .semantics { selected = isSelected },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            modifier = Modifier.size(20.dp),
                            tint = if (isSelected) colors.textPrimary else colors.textSecondary,
                        )
                        if (tab == NativeTab.Receive && activeTransfers > 0) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(if (isSelected) colors.jade else colors.amber),
                            )
                        }
                    }
                    if (isSelected) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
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
