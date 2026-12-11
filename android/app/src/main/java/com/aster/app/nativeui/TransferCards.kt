package com.aster.app.nativeui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun TaskCard(task: TransferTask, onCancel: () -> Unit, showProgress: Boolean = true) {
    val colors = AsterTheme.colors
    GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val accent = if (task.kind == TaskKind.UPLOAD) colors.ink else colors.jade
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (task.kind == TaskKind.UPLOAD) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = accent,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        when (task.status) {
                            TaskStatus.QUEUED -> "排队中"
                            TaskStatus.RUNNING -> buildString {
                                append("${task.fileIndex.coerceAtLeast(1)}/${task.fileCount} · ")
                                append(formatBytes(task.doneBytes))
                                append(" / ")
                                append(formatBytes(task.totalBytes))
                                if (task.speed > 0) append(" · ${formatSpeed(task.speed)}")
                            }
                            TaskStatus.COMPLETED -> if (task.kind == TaskKind.DOWNLOAD && task.savedNames.isNotEmpty()) {
                                "已保存 · ${task.savedNames.last()}"
                            } else {
                                "已完成"
                            }
                            TaskStatus.FAILED -> task.error?.ifBlank { "传输失败" } ?: "传输失败"
                            TaskStatus.CANCELLED -> "已取消"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (task.status == TaskStatus.FAILED) colors.danger else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (task.status == TaskStatus.RUNNING || task.status == TaskStatus.QUEUED) {
                    Text(
                        if (task.percent >= 0) "${task.percent}%" else "…",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "取消",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.danger,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onCancel() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                } else if (task.status == TaskStatus.COMPLETED) {
                    Pill("完成", tone = PillTone.Positive)
                }
            }
            if (showProgress && (task.status == TaskStatus.RUNNING || task.status == TaskStatus.QUEUED)) {
                Spacer(Modifier.height(12.dp))
                ThinProgress(
                    progress = task.progress ?: 0f,
                    color = if (task.kind == TaskKind.UPLOAD) colors.ink else colors.jade,
                )
            }
        }
    }
}

@Composable
fun ServerTransferCard(item: NativeTransferItem, onCancel: () -> Unit) {
    val colors = AsterTheme.colors
    GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        buildString {
                            append(if (item.isOutgoing) "发送到 ${item.peerAlias.ifBlank { "电脑" }}" else "${item.peerAlias.ifBlank { "电脑" }} 发来")
                            if (item.totalBytes > 0) append(" · ${formatBytes(item.doneBytes)} / ${formatBytes(item.totalBytes)}")
                            if (item.speed > 0) append(" · ${formatSpeed(item.speed)}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Pill(
                    when (item.status) {
                        "active", "transferring" -> "${((item.progress ?: 0f) * 100).toInt()}%"
                        "completed" -> "完成"
                        "waiting" -> "等待"
                        else -> item.status
                    },
                    tone = when (item.status) {
                        "completed" -> PillTone.Positive
                        "active", "transferring" -> PillTone.Warning
                        else -> PillTone.Neutral
                    },
                )
            }
            if (item.isActive) {
                Spacer(Modifier.height(10.dp))
                ThinProgress(item.progress ?: 0f, color = if (item.isOutgoing) colors.ink else colors.jade)
                Spacer(Modifier.height(8.dp))
                Text(
                    "取消这次传输",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.danger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onCancel)
                        .padding(vertical = 2.dp),
                )
            }
        }
    }
}

internal val TransferTask.percent: Int
    get() = if (totalBytes > 0) ((doneBytes * 100) / totalBytes).toInt().coerceIn(0, 100) else -1
