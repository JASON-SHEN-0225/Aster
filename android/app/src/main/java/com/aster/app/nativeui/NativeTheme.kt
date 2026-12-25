package com.aster.app.nativeui

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

@Immutable
data class AsterColors(
    val isDark: Boolean,
    val ink: Color,
    val onInk: Color,
    val jade: Color,
    val amber: Color,
    val danger: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textFaint: Color,
    val card: Color,
    val cardStrong: Color,
    val hairline: Color,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val meshGreen: Color,
    val meshIce: Color,
    val meshWarm: Color,
    val primaryButton: Color,
    val onPrimaryButton: Color,
)

private fun lightColors() = AsterColors(
    isDark = false,
    ink = Color(0xFF141917),
    onInk = Color(0xFFF7FAF8),
    jade = Color(0xFF2F8F6F),
    amber = Color(0xFFB0813C),
    danger = Color(0xFFB64B36),
    textPrimary = Color(0xFF161D1A),
    textSecondary = Color(0xFF68766F),
    textFaint = Color(0xFF97A49D),
    card = Color(0xCCFFFFFF),
    cardStrong = Color(0xF2FFFFFF),
    hairline = Color(0x99FFFFFF),
    backgroundTop = Color(0xFFF5F8F4),
    backgroundBottom = Color(0xFFEFF4F1),
    meshGreen = Color(0xB8DDF1E5),
    meshIce = Color(0xA8E2EEF2),
    meshWarm = Color(0x88FBEDE4),
    primaryButton = Color(0xFF161B19),
    onPrimaryButton = Color(0xFFF8FBF9),
)

private fun darkColors() = AsterColors(
    isDark = true,
    ink = Color(0xFFE9F1EC),
    onInk = Color(0xFF101513),
    jade = Color(0xFF63C6A1),
    amber = Color(0xFFD9AA65),
    danger = Color(0xFFE08A75),
    textPrimary = Color(0xFFEAF2ED),
    textSecondary = Color(0xFF9DACA4),
    textFaint = Color(0xFF6C7A73),
    card = Color(0x14FFFFFF),
    cardStrong = Color(0x1FFFFFFF),
    hairline = Color(0x1FFFFFFF),
    backgroundTop = Color(0xFF0B100E),
    backgroundBottom = Color(0xFF0E1512),
    meshGreen = Color(0x33478E72),
    meshIce = Color(0x2E3D6570),
    meshWarm = Color(0x224F3B30),
    primaryButton = Color(0xFFEAF2ED),
    onPrimaryButton = Color(0xFF111614),
)

val LocalAsterColors = staticCompositionLocalOf { lightColors() }

object AsterTheme {
    val colors: AsterColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAsterColors.current
}

private val asterTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
)

private val asterShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun AsterTheme(themeMode: String, glassStrength: Float = 0.75f, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val colors = remember(dark) { if (dark) darkColors() else lightColors() }
    val scheme = androidx.compose.material3.lightColorScheme(
        primary = if (dark) colors.ink else colors.ink,
        onPrimary = colors.onInk,
        secondary = colors.jade,
        onSecondary = Color.White,
        background = colors.backgroundTop,
        onBackground = colors.textPrimary,
        surface = colors.cardStrong,
        onSurface = colors.textPrimary,
        surfaceVariant = if (dark) Color(0xFF1C2521) else Color(0xFFEDF3EF),
        onSurfaceVariant = colors.textSecondary,
        outline = if (dark) Color(0xFF33413B) else Color(0xFFD9E3DD),
        error = colors.danger,
        onError = Color.White,
    )
    val materialScheme = if (dark) {
        androidx.compose.material3.darkColorScheme(
            primary = colors.ink,
            onPrimary = colors.onInk,
            secondary = colors.jade,
            onSecondary = Color(0xFF07110C),
            background = colors.backgroundTop,
            onBackground = colors.textPrimary,
            surface = Color(0xFF141C18),
            onSurface = colors.textPrimary,
            surfaceVariant = Color(0xFF1F2924),
            onSurfaceVariant = colors.textSecondary,
            outline = Color(0xFF35433C),
            error = colors.danger,
            onError = Color(0xFF1A0904),
        )
    } else {
        scheme
    }
    // 页面背景层只记录一次，所有液态玻璃控件通过 drawBackdrop 采样它做折射 / 模糊。
    val backdrop = rememberLayerBackdrop()
    val tuning = remember { GlassTuning(glassStrength) }
    SideEffect { tuning.strength = glassStrength.coerceIn(0f, 1f) }
    CompositionLocalProvider(
        LocalAsterColors provides colors,
        LocalGlassBackdrop provides backdrop,
        LocalGlassTuning provides tuning,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = asterTypography,
            shapes = asterShapes,
        ) {
            ApplySystemBars(dark)
            content()
        }
    }
}

@Composable
private fun ApplySystemBars(dark: Boolean) {
    val view = LocalView.current
    val color = AsterTheme.colors.backgroundTop.toArgb()
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = color
        window.navigationBarColor = color
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}

/** 空气感背景：柔和径向网格 + 缓慢漂移的光斑。 */
@Composable
fun AirBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = AsterTheme.colors
    val backdrop = LocalGlassBackdrop.current
    val transition = rememberInfiniteTransition(label = "air")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift",
    )
    Box(modifier.fillMaxSize()) {
        // 背景层（渐变 + 光斑）被 layerBackdrop 录制为玻璃控件的采样源；内容层与它同级，避免自引用。
        Box(
            Modifier
                .matchParentSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(
                    Brush.verticalGradient(
                        listOf(colors.backgroundTop, colors.backgroundBottom),
                    ),
                ),
        ) {
            Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shift = drift * 0.06f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.meshGreen, Color.Transparent),
                    center = Offset(w * (0.12f + shift), h * 0.06f),
                    radius = w * 0.85f,
                ),
                radius = w * 0.85f,
                center = Offset(w * (0.12f + shift), h * 0.06f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.meshIce, Color.Transparent),
                    center = Offset(w * (0.92f - shift), h * 0.32f),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * (0.92f - shift), h * 0.32f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.meshWarm, Color.Transparent),
                    center = Offset(w * (0.25f - shift), h * 0.9f),
                    radius = w * 0.7f,
                ),
                radius = w * 0.7f,
                center = Offset(w * (0.25f - shift), h * 0.9f),
            )
            // 为液态玻璃折射增加两块更饱和的色斑（深浅主题都可见）。
            val accentAlpha = if (colors.isDark) 0.30f else 0.26f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.jade.copy(alpha = accentAlpha), Color.Transparent),
                    center = Offset(w * (0.78f + shift), h * 0.62f),
                    radius = w * 0.48f,
                ),
                radius = w * 0.48f,
                center = Offset(w * (0.78f + shift), h * 0.62f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.amber.copy(alpha = accentAlpha * 0.8f), Color.Transparent),
                    center = Offset(w * (0.08f - shift), h * 0.52f),
                    radius = w * 0.42f,
                ),
                radius = w * 0.42f,
                center = Offset(w * (0.08f - shift), h * 0.52f),
            )
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Int = 26,
    strong: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = AsterTheme.colors
    val shape = RoundedCornerShape(corner.dp)
    val base = modifier
        .liquidGlass(
            shape = shape,
            surface = if (strong) colors.cardStrong else colors.card,
            blur = 10.dp,
            refractionHeight = 16.dp,
            refractionAmount = 24.dp,
            highlight = { Highlight.Ambient },
            shadow = {
                Shadow(
                    radius = 18.dp,
                    offset = DpOffset(0.dp, 6.dp),
                    color = Color.Black.copy(alpha = if (colors.isDark) 0.30f else 0.08f),
                )
            },
        )
        .clip(shape)
        .border(BorderStroke(1.dp, colors.hairline), shape)
    Box(
        modifier = if (onClick != null) base.clickable(onClick = onClick) else base,
    ) {
        Box(Modifier.padding(contentPadding)) { content() }
    }
}

@Composable
fun InkButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    flightKey: Long = 0L,
    onClick: () -> Unit,
) {
    LiquidGlassButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        style = GlassButtonStyle.Primary,
        enabled = enabled,
        loading = loading,
        height = 54.dp,
        horizontalPadding = 26.dp,
        leadingIcon = leadingIcon,
        flightKey = flightKey,
    )
}

@Composable
fun SoftButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    LiquidGlassButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        style = GlassButtonStyle.Secondary,
        enabled = enabled,
        height = 50.dp,
        horizontalPadding = 22.dp,
    )
}

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.Neutral,
) {
    val colors = AsterTheme.colors
    val (background, foreground) = when (tone) {
        PillTone.Neutral -> colors.cardStrong to colors.textSecondary
        PillTone.Positive -> colors.jade.copy(alpha = 0.13f) to colors.jade
        PillTone.Warning -> colors.amber.copy(alpha = 0.14f) to colors.amber
        PillTone.Danger -> colors.danger.copy(alpha = 0.13f) to colors.danger
        PillTone.Ink -> colors.ink to colors.onInk
    }
    Box(
        modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = foreground)
    }
}

enum class PillTone { Neutral, Positive, Warning, Danger, Ink }

@Composable
fun ThinProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = AsterTheme.colors.jade,
    track: Color = AsterTheme.colors.textFaint.copy(alpha = 0.2f),
    height: Int = 6,
) {
    LiquidGlassProgress(
        progress = progress,
        modifier = modifier,
        color = color,
        track = track,
        height = height,
    )
}

@Composable
fun StatusDot(active: Boolean, color: Color = AsterTheme.colors.jade) {
    val alpha = if (active) 1f else 0.35f
    Canvas(Modifier.size(8.dp)) {
        drawCircle(color.copy(alpha = alpha), radius = size.minDimension / 2f)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = AsterTheme.colors.textFaint,
        letterSpacing = 1.2.sp,
    )
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = { StarStream(modifier = Modifier.size(46.dp)) },
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon()
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = AsterTheme.colors.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = AsterTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** 动态星流图标：缓慢旋转的轨道与星点，呼应 3.1.1 的 StarOrbitView。 */
@Composable
fun StarStream(modifier: Modifier = Modifier, animated: Boolean = true) {
    val colors = AsterTheme.colors
    val transition = rememberInfiniteTransition(label = "star")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "angle",
    )
    val progress = if (animated) angle else 42f
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(colors.jade.copy(alpha = 0.22f), Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        val ringRadius = radius * 0.62f
        drawCircle(
            color = colors.textFaint.copy(alpha = 0.28f),
            radius = ringRadius,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
        drawCircle(
            color = colors.ink.copy(alpha = 0.85f),
            radius = radius * 0.16f,
            center = center,
        )
        val radians = Math.toRadians((progress - 90f).toDouble())
        val dot = Offset(
            center.x + (ringRadius * kotlin.math.cos(radians)).toFloat(),
            center.y + (ringRadius * kotlin.math.sin(radians)).toFloat(),
        )
        drawCircle(colors.jade, radius = radius * 0.09f, center = dot)
        val second = Math.toRadians((progress * 1.6 + 120).toDouble())
        drawCircle(
            colors.amber.copy(alpha = 0.9f),
            radius = radius * 0.055f,
            center = Offset(
                center.x + (radius * 0.78f * kotlin.math.cos(second)).toFloat(),
                center.y + (radius * 0.78f * kotlin.math.sin(second)).toFloat(),
            ),
        )
        val third = Math.toRadians((progress * 1.2 + 250).toDouble())
        drawCircle(
            colors.textSecondary.copy(alpha = 0.55f),
            radius = radius * 0.04f,
            center = Offset(
                center.x + (radius * 0.4f * kotlin.math.cos(third)).toFloat(),
                center.y + (radius * 0.4f * kotlin.math.sin(third)).toFloat(),
            ),
        )
    }
}
