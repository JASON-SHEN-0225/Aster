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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ReceiveScreen(
    repo: NativeRepo,
    state: NativeUiState,
    tasks: List<TransferTask>,
) {
    val colors = AsterTheme.colors
    val scope = rememberCoroutineScope()
    var busyOffer by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        delay(3_600L)
        message = null
    }

    val server = state.server
    val offers = server?.offers.orEmpty()
        .filter { it.canAccept || it.isActive }
        .sortedByDescending { it.created }
    val downloads = tasks.filter { it.kind == TaskKind.DOWNLOAD }
    val activeDownloads = downloads.filter { it.isActive }
    val incomingTransfers = server?.transfers.orEmpty()
        .filter { !it.isOutgoing && it.isActive }
    val incomingHistory = server?.history.orEmpty()
        .filter { !it.isOutgoing }
        .take(6)
    val texts = server?.texts.orEmpty().take(5)

    fun accept(offer: NativeOffer) {
        if (busyOffer != null) return
        scope.launch {
            busyOffer = offer.id
            val error = repo.receiveOffer(offer)
            if (error == null) {
                if (offer.isText) {
                    repo.copyToClipboard(offer.text)
                    message = "文本已复制到剪贴板"
                } else {
                    message = "已开始接收，可在通知栏查看进度"
                }
            } else {
                message = error
            }
            busyOffer = null
        }
    }

    fun decline(offer: NativeOffer) {
        scope.launch { repo.declineOffer(offer) }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 130.dp),
    ) {
        item {
            ScreenHeader(
                eyebrow = "接收",
                title = "从电脑收下",
                subtitle = "文件保存到手机 Download/Aster；文本自动复制",
            )
            Spacer(Modifier.height(4.dp))
        }

        if (!message.isNullOrBlank()) {
            item {
                Spacer(Modifier.height(10.dp))
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        message.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        if (offers.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                SectionLabel("待接收")
                Spacer(Modifier.height(8.dp))
            }
            items(offers, key = { "offer-${it.id}" }) { offer ->
                OfferCard(
                    offer = offer,
                    busy = busyOffer == offer.id,
                    onAccept = { accept(offer) },
                    onDecline = { decline(offer) },
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        if (activeDownloads.isNotEmpty() || incomingTransfers.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                SectionLabel("进行中")
                Spacer(Modifier.height(8.dp))
            }
            items(activeDownloads, key = { "task-${it.id}" }) { task ->
                TaskCard(task = task, onCancel = { repo.cancelTask(task) })
                Spacer(Modifier.height(10.dp))
            }
            items(incomingTransfers, key = { "transfer-${it.id}" }) { item ->
                ServerTransferCard(item = item, onCancel = { repo.cancelServerTransfer(item.id) })
                Spacer(Modifier.height(10.dp))
            }
            if (activeDownloads.isNotEmpty() || incomingTransfers.isNotEmpty()) {
                item {
                    Text(
                        "全部取消",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.danger,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { repo.cancelAllTasks() }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        if (texts.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                SectionLabel("电脑发来的文本")
                Spacer(Modifier.height(8.dp))
            }
            items(texts, key = { "text-${it.id}" }) { textItem ->
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.TextSnippet,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = colors.textSecondary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                textItem.text.lineSequence().firstOrNull().orEmpty().take(70),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.card)
                                    .clickable { repo.copyToClipboard(textItem.text) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "复制",
                                    modifier = Modifier.size(14.dp),
                                    tint = colors.textSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            formatRelative(textItem.created),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textFaint,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        if (incomingHistory.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                SectionLabel("最近接收")
                Spacer(Modifier.height(8.dp))
            }
            items(incomingHistory, key = { "history-${it.id}" }) { entry ->
                HistoryRow(entry)
                Spacer(Modifier.height(8.dp))
            }
        }

        if (offers.isEmpty() && activeDownloads.isEmpty() && incomingTransfers.isEmpty() &&
            incomingHistory.isEmpty() && texts.isEmpty()
        ) {
            item {
                Spacer(Modifier.height(22.dp))
                EmptyState(
                    title = "还没有待接收的内容",
                    subtitle = "电脑端发来文件或文字时会出现在这里；保持连接即可自动刷新。",
                    icon = {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = colors.jade,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun OfferCard(
    offer: NativeOffer,
    busy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val colors = AsterTheme.colors
    GlassCard(contentPadding = PaddingValues(18.dp), strong = offer.canAccept) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.jade.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (offer.isText) Icons.Rounded.TextSnippet else Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = colors.jade,
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (offer.isText) "一段文字" else if (offer.files.size == 1) {
                            offer.files[0].name
                        } else {
                            "${offer.files.size} 个文件"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        buildString {
                            append(if (offer.isText) "文本" else formatBytes(offer.totalBytes))
                            append(" · ")
                            append(formatRelative(offer.created))
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
                Pill(
                    when {
                        offer.isActive -> "接收中"
                        else -> "等待"
                    },
                    tone = if (offer.isActive) PillTone.Warning else PillTone.Neutral,
                )
            }
            if (offer.isText && offer.text.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    offer.text.take(180),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!offer.isText && offer.files.size > 1) {
                Spacer(Modifier.height(8.dp))
                offer.files.take(3).forEach { file ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.InsertDriveFile,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = colors.textFaint,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            file.relPath.ifBlank { file.name },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (offer.isActive) {
                Spacer(Modifier.height(12.dp))
                ThinProgress(
                    progress = if (offer.totalBytes > 0) {
                        (offer.doneBytes.toFloat() / offer.totalBytes).coerceIn(0f, 1f)
                    } else {
                        0f
                    },
                    color = colors.jade,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    buildString {
                        append(formatBytes(offer.doneBytes))
                        append(" / ")
                        append(formatBytes(offer.totalBytes))
                        if (offer.speed > 0) append(" · ${formatSpeed(offer.speed)}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            } else {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InkButton(
                        text = if (offer.isText) "接收并复制" else "接收",
                        modifier = Modifier.weight(1.4f),
                        loading = busy,
                        onClick = onAccept,
                    )
                    SoftButton(
                        text = "忽略",
                        modifier = Modifier.weight(1f),
                        enabled = !busy,
                        onClick = onDecline,
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryRow(entry: NativeHistoryItem, onDelete: (() -> Unit)? = null) {
    val colors = AsterTheme.colors
    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.card),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (entry.isOutgoing) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = colors.textSecondary,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(if (entry.isOutgoing) "已发送" else "已接收")
                        if (entry.totalBytes > 0) append(" · ${formatBytes(entry.totalBytes)}")
                        append(" · ")
                        append(formatRelative(entry.finishedAt.takeIf { it > 0 } ?: entry.startedAt))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textFaint,
                )
            }
            if (entry.status == "completed" || entry.status == "done") {
                Pill("完成", tone = PillTone.Positive)
            } else if (entry.status == "failed" || entry.status == "cancelled") {
                Pill(if (entry.status == "failed") "失败" else "已取消", tone = PillTone.Danger)
            }
            if (onDelete != null && entry.id.isNotBlank()) {
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "删除记录",
                        modifier = Modifier.size(15.dp),
                        tint = colors.textFaint,
                    )
                }
            }
        }
    }
}
