package com.aster.app.nativeui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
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
import androidx.compose.ui.unit.dp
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
                Crossfade(targetState = tab, label = "tab") { current ->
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
        StatusDot(active = state.phase == ConnectionPhase.CONNECTING, color = if (state.phase == ConnectionPhase.DEGRADED) colors.amber else colors.jade)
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
