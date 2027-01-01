package com.aster.app.nativeui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import com.aster.app.nativeui.NativeTab
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.highlight.Highlight

@Composable
fun MainScaffold(
    repo: NativeRepo,
    state: NativeUiState,
    tasks: List<TransferTask>,
    tab: NativeTab,
    onTab: (NativeTab) -> Unit,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    glassStrength: Float,
    onGlassStrengthChange: (Float) -> Unit,
    onGoSend: () -> Unit,
    shareTick: Int,
) {
    LaunchedEffect(state.server?.offers?.size, state.phase) {
        if (state.phase == ConnectionPhase.CONNECTED && state.server?.offers?.isNotEmpty() == true && tab != NativeTab.Receive) {
            onTab(NativeTab.Receive)
        }
    }
    val pageBackdrop = rememberLayerBackdrop()
    var quickUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var quickTick by remember { mutableIntStateOf(0) }
    val quickPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            quickUris = uris
            quickTick += 1
            onTab(NativeTab.Send)
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        // 页面内容整层录制成 backdrop，底部悬浮导航直接采样并折射滚动到它下面的卡片、文字和封面。
        Column(
            Modifier
                .fillMaxSize()
                .layerBackdrop(pageBackdrop),
        ) {
            if (state.phase != ConnectionPhase.CONNECTED) {
                ConnectionStrip(state = state, onRetry = { repo.retryConnection() })
            }
            Box(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                        val pageOrigin = TransformOrigin(0.5f, 0.62f)
                        (
                            slideInHorizontally(
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
                                initialOffsetX = { fullWidth -> direction * fullWidth / 12 },
                            ) + fadeIn(tween(durationMillis = 180)) +
                                scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                                    transformOrigin = pageOrigin,
                                )
                        ) togetherWith (
                            slideOutHorizontally(
                                animationSpec = tween(durationMillis = 165),
                                targetOffsetX = { fullWidth -> -direction * fullWidth / 16 },
                            ) + fadeOut(tween(durationMillis = 110)) +
                                scaleOut(
                                    targetScale = 0.975f,
                                    animationSpec = tween(durationMillis = 165),
                                    transformOrigin = pageOrigin,
                                )
                        )
                    },
                    label = "tab",
                ) { current ->
                    when (current) {
                        NativeTab.Send -> SendScreen(
                            repo = repo,
                            state = state,
                            tasks = tasks,
                            shareTick = shareTick,
                            quickUris = quickUris,
                            quickTick = quickTick,
                            onQuickConsumed = { quickUris = emptyList() },
                        )
                        NativeTab.Receive -> ReceiveScreen(repo = repo, state = state, tasks = tasks)
                        NativeTab.History -> HistoryScreen(
                            state = state,
                            onDelete = repo::deleteHistory,
                            onClear = repo::clearHistory,
                        )
                        NativeTab.Settings -> SettingsScreen(
                            repo = repo,
                            state = state,
                            themeMode = themeMode,
                            onThemeChange = onThemeChange,
                            glassStrength = glassStrength,
                            onGlassStrengthChange = onGlassStrengthChange,
                            onGoSend = onGoSend,
                        )
                    }
                }
            }
        }
        FloatingBottomNav(
            modifier = Modifier.align(Alignment.BottomCenter),
            current = tab,
            onSelect = onTab,
            activeTransfers = tasks.count { it.isActive } +
                (state.server?.transfers?.count { it.isActive } ?: 0),
            onQuickSend = { quickPicker.launch(arrayOf("*/*")) },
            pageBackdrop = pageBackdrop,
        )
    }
}

@Composable
private fun ConnectionStrip(state: NativeUiState, onRetry: () -> Unit) {
    val colors = AsterTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .liquidGlass(
                shape = shape,
                surface = colors.cardStrong,
                blur = 8.dp,
                refractionHeight = 8.dp,
                refractionAmount = 12.dp,
                highlight = { Highlight.Ambient },
                shadow = null,
            )
            .clip(shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(active = state.phase == ConnectionPhase.CONNECTING, color = if (state.phase == ConnectionPhase.DISCONNECTED) colors.danger else colors.amber)
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                when (state.phase) {
                    ConnectionPhase.CONNECTING -> "正在连接电脑…"
                    ConnectionPhase.DEGRADED -> "连接不稳定"
                    else -> "连接已断开"
                },
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
            )
            if (!state.error.isNullOrBlank()) {
                Text(
                    state.error,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
        }
        Text(
            "重试",
            style = MaterialTheme.typography.labelMedium,
            color = colors.ink,
            modifier = Modifier
                .clickable(onClick = onRetry)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
