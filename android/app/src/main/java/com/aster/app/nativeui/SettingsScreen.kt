package com.aster.app.nativeui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.highlight.Highlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    repo: NativeRepo,
    state: NativeUiState,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    glassStrength: Float,
    onGlassStrengthChange: (Float) -> Unit,
    onGoSend: () -> Unit,
) {
    val colors = AsterTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updateState by repo.updates.state.collectAsStateWithLifecycle()

    var showRename by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf(state.deviceName) }
    var renameError by remember { mutableStateOf<String?>(null) }
    var savingName by remember { mutableStateOf(false) }
    var showForget by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        delay(3_600L)
        message = null
    }
    LaunchedEffect(state.deviceName) {
        if (!showRename) nameInput = state.deviceName
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        ScreenHeader(
            eyebrow = "设置",
            title = "调成你的样子",
            subtitle = "连接、外观与更新都在这里。",
        )
        Spacer(Modifier.height(18.dp))

        // 本机身份
        GlassCard(contentPadding = PaddingValues(18.dp), strong = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StarStream(Modifier.size(48.dp))
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        state.deviceName.ifBlank { "这台手机" },
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        "本机名称 · 电脑上显示的名字",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
                Box(
                    Modifier
                        .size(34.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            surface = colors.card,
                            blur = 4.dp,
                            refractionHeight = 6.dp,
                            refractionAmount = 10.dp,
                            highlight = { Highlight.Ambient },
                            shadow = null,
                        )
                        .clip(CircleShape)
                        .clickable {
                            nameInput = state.deviceName
                            renameError = null
                            showRename = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "修改名称",
                        modifier = Modifier.size(15.dp),
                        tint = colors.textSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 连接
        SettingsCard(icon = Icons.Rounded.Devices, title = "连接的电脑") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        state.server?.device?.alias?.ifBlank { null }
                            ?: state.webName.ifBlank { "Aster 电脑" },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        state.endpoint?.display().orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Pill(
                        when (state.phase) {
                            ConnectionPhase.CONNECTED -> "在线"
                            ConnectionPhase.CONNECTING -> "连接中"
                            ConnectionPhase.DEGRADED -> "不稳定"
                            ConnectionPhase.DISCONNECTED -> "已断开"
                        },
                        tone = when (state.phase) {
                            ConnectionPhase.CONNECTED -> PillTone.Positive
                            ConnectionPhase.CONNECTING -> PillTone.Warning
                            ConnectionPhase.DEGRADED -> PillTone.Warning
                            else -> PillTone.Danger
                        },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftButton(
                    text = "重新连接",
                    modifier = Modifier.weight(1f),
                    onClick = { repo.retryConnection() },
                )
                SoftButton(
                    text = "断开这台电脑",
                    modifier = Modifier.weight(1f),
                    onClick = { showForget = true },
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 外观
        SettingsCard(icon = Icons.Rounded.Palette, title = "外观") {
            // 液态玻璃分段滑块（LiquidSlider 风格）：选中项是滑动的玻璃胶囊
            LiquidGlassSegmented(
                options = listOf("light", "dark", "system"),
                selected = themeMode,
                onSelect = onThemeChange,
                label = { mode ->
                    when (mode) {
                        "light" -> "浅色"
                        "dark" -> "深色"
                        else -> "跟随系统"
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "空气感米白 / 夜间墨绿，玻璃指示器会滑到选中项。",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "液态玻璃折射强度",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${(glassStrength.coerceIn(0f, 1f) * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                )
            }
            Spacer(Modifier.height(4.dp))
            LiquidGlassSlider(
                value = glassStrength.coerceIn(0f, 1f),
                onValueChange = onGlassStrengthChange,
            )
            Text(
                "拖动调节按钮、卡片与导航的模糊 / 折射强度，0% 为近纯色。",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
        }

        val inbox = state.inboxFiles + state.inboxTexts
        if (inbox > 0) {
            Spacer(Modifier.height(14.dp))
            SettingsCard(icon = Icons.Rounded.Share, title = "系统分享暂存") {
                Text(
                    "有 $inbox 项分享在等待发送，进入发送页会自动加入待发队列。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(10.dp))
                SoftButton(text = "去发送", modifier = Modifier.fillMaxWidth(), onClick = onGoSend)
            }
        }

        Spacer(Modifier.height(14.dp))

        // 下载位置
        SettingsCard(icon = Icons.Rounded.CloudDownload, title = "接收位置") {
            Text(
                state.server?.downloadDir?.ifBlank { "下载/Aster" } ?: "下载/Aster",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "电脑端保存目录；手机接收的文件保存到公共下载/Aster，可在文件管理里找到。",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
        }

        Spacer(Modifier.height(14.dp))

        // 更新
        SettingsCard(icon = Icons.Rounded.Info, title = "关于与更新") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Aster ${repo.updates.currentVersion()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        "协议 ${state.server?.protocol?.ifBlank { "v1" } ?: "v1"} · Android 原生",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
                if (updateState.readyFile != null) {
                    Pill("待安装", tone = PillTone.Warning)
                } else if (updateState.upToDate) {
                    Pill("最新", tone = PillTone.Positive)
                }
            }

            if (updateState.info != null) {
                val info = updateState.info!!
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.card)
                        .padding(14.dp),
                ) {
                    Column {
                        Text(
                            "发现新版本 v${info.version}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        if (info.notes.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                info.notes.take(260),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (info.size > 0) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "安装包 ${formatBytes(info.size)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textFaint,
                            )
                        }
                    }
                }
            }

            if (updateState.downloading) {
                val progress = updateState.progress
                Spacer(Modifier.height(12.dp))
                ThinProgress(progress = (progress?.percent ?: 0) / 100f, color = colors.ink)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        buildString {
                            append("${progress?.percent ?: 0}%")
                            if (progress != null && progress.total > 0) {
                                append(" · ${formatBytes(progress.done)} / ${formatBytes(progress.total)}")
                            }
                            if (progress != null && progress.speed > 0) {
                                append(" · ${formatSpeed(progress.speed)}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "取消下载",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.danger,
                        modifier = Modifier
                            .clickable { repo.updates.cancelDownload() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (updateState.readyFile != null) {
                    InkButton(
                        text = "安装更新",
                        modifier = Modifier.weight(1f),
                        onClick = { message = repo.updates.install(context) },
                    )
                } else if (updateState.info != null) {
                    InkButton(
                        text = if (updateState.downloading) "下载中…" else "下载更新",
                        modifier = Modifier.weight(1f),
                        enabled = !updateState.downloading,
                        onClick = { repo.updates.download() },
                    )
                } else {
                    InkButton(
                        text = if (updateState.checking) "检查中…" else "检查更新",
                        modifier = Modifier.weight(1f),
                        loading = updateState.checking,
                        onClick = { repo.updates.check() },
                    )
                }
                SoftButton(
                    text = "重新检查",
                    modifier = Modifier.weight(1f),
                    enabled = !updateState.checking && !updateState.downloading,
                    onClick = { repo.updates.check() },
                )
            }
            val updateMessage = updateState.error ?: updateState.message ?: message
            if (!updateMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    updateMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (updateState.error != null) colors.danger else colors.textSecondary,
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Aster · 局域网直传",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textFaint,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(130.dp))
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { if (!savingName) showRename = false },
            containerColor = colors.cardStrong,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text("本机名称", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            },
            text = {
                Column {
                    Text(
                        "电脑端会显示这个名字，也用于识别这次配对。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it.take(24)
                            renameError = null
                        },
                        placeholder = "例如 小 Aster 的手机",
                    )
                    if (renameError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            renameError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.danger,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nameInput.isNotBlank() && !savingName,
                    onClick = {
                        scope.launch {
                            savingName = true
                            val error = repo.rename(nameInput.trim())
                            if (error == null) {
                                showRename = false
                                message = "本机名称已更新"
                            } else {
                                renameError = error
                            }
                            savingName = false
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.ink),
                ) {
                    Text(if (savingName) "保存中…" else "保存")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRename = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.textSecondary),
                ) {
                    Text("取消")
                }
            },
        )
    }

    if (showForget) {
        AlertDialog(
            onDismissRequest = { showForget = false },
            containerColor = colors.cardStrong,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text("断开这台电脑？", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            },
            text = {
                Text(
                    "只会清空本机保存的配对令牌，不删除手机或电脑上的任何文件。再次连接需要重新输入配对码。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showForget = false
                        repo.forgetComputer()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.danger),
                ) {
                    Text("断开")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForget = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.textSecondary),
                ) {
                    Text("保留连接")
                }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = AsterTheme.colors
    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = colors.textFaint,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
