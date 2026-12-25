package com.aster.app.nativeui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.aster.app.ByteFormat
import androidx.documentfile.provider.DocumentFile
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun SendScreen(
    repo: NativeRepo,
    state: NativeUiState,
    tasks: List<TransferTask>,
    shareTick: Int,
    quickUris: List<Uri> = emptyList(),
    quickTick: Int = 0,
    onQuickConsumed: () -> Unit = {},
) {
    val colors = AsterTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val attachments = remember { androidx.compose.runtime.mutableStateListOf<SendAttachment>() }
    var text by remember { androidx.compose.runtime.mutableStateOf("") }
    var sending by remember { androidx.compose.runtime.mutableStateOf(false) }
    var folderLoading by remember { androidx.compose.runtime.mutableStateOf(false) }
    var message by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var flight by remember { androidx.compose.runtime.mutableStateOf<SuckFlight?>(null) }
    var sendPulse by remember { androidx.compose.runtime.mutableStateOf(0L) }

    fun addAttachments(incoming: List<SendAttachment>) {
        val existing = attachments.map { it.key }.toSet()
        incoming.filterNot { it.key in existing }.forEach { attachments.add(it) }
    }

    fun addUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val meta = queryUri(context, uri)
            val key = uri.toString()
            if (attachments.none { it.key == key }) {
                attachments.add(
                    SendAttachment(
                        key = key,
                        name = meta.name,
                        relPath = meta.name,
                        size = meta.size,
                        mime = meta.mime,
                        uri = key,
                    ),
                )
            }
        }
        message = null
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> addUris(uris) }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            folderLoading = true
            message = null
            val added = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                    collectFolder(context, uri)
                }.getOrDefault(emptyList())
            }
            addAttachments(added)
            folderLoading = false
            message = if (added.isEmpty()) "这个文件夹里没有可发送的文件" else "已加入 ${added.size} 个文件"
        }
    }

    LaunchedEffect(shareTick, state.paired) {
        if (!state.paired) return@LaunchedEffect
        val drafts = repo.claimSharedDrafts()
        android.util.Log.d("AsterShare", "send claim files=${drafts.attachments.size} texts=${drafts.texts.size} tick=$shareTick")
        if (drafts.attachments.isNotEmpty() || drafts.texts.isNotEmpty()) {
            addAttachments(drafts.attachments)
            if (drafts.texts.isNotEmpty()) {
                text = (text + "\n" + drafts.texts.joinToString("\n")).trim()
            }
            message = "已加入 ${drafts.attachments.size + drafts.texts.size} 项系统分享"
        }
    }

    LaunchedEffect(quickTick) {
        if (quickUris.isNotEmpty()) {
            addUris(quickUris)
            if (attachments.isNotEmpty()) {
                message = "已加入 ${attachments.size} 个文件，确认后点发送"
            }
            onQuickConsumed()
        }
    }

    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        delay(3_600L)
        message = null
    }

    fun startSend() {
        if (sending) return
        if (attachments.isEmpty() && text.isBlank()) return
        sendPulse += 1L
        val selected = attachments.toList()
        if (selected.isNotEmpty()) {
            flight = SuckFlight(
                label = if (selected.size == 1) selected[0].name else "把 ${selected.size} 个文件",
                key = System.currentTimeMillis(),
            )
        }
        scope.launch {
            sending = true
            val error = repo.queueUpload(selected, text.trim())
            if (error == null) {
                attachments.clear()
                text = ""
                message = "已加入发送队列"
            } else {
                message = error
            }
            sending = false
        }
    }

    val uploads = tasks.filter { it.kind == TaskKind.UPLOAD }
    val activeUploads = uploads.filter { it.isActive }
    val finishedUploads = uploads.filterNot { it.isActive }
    val totalBytes = attachments.sumOf { it.size }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        val orbTask = activeUploads.firstOrNull()
        ScreenHeader(
            eyebrow = "发送",
            title = "传到电脑",
            subtitle = if (state.phase == ConnectionPhase.CONNECTED) {
                "已连接 · ${state.server?.device?.alias?.takeIf { it.isNotBlank() } ?: "电脑"}"
            } else {
                "连接中，发送会在重新连接后继续"
            },
            trailing = orbTask?.let { task -> { TransferOrb(task) } },
        )
        Spacer(Modifier.height(18.dp))

        SectionLabel("文件")
        Spacer(Modifier.height(8.dp))
        GlassCard(contentPadding = PaddingValues(16.dp), strong = true) {
            Column {
                if (attachments.isEmpty()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(154.dp)
                            .liquidGlass(
                                shape = RoundedCornerShape(20.dp),
                                surface = colors.cardStrong.copy(alpha = 0.55f),
                                blur = 8.dp,
                                refractionHeight = 12.dp,
                                refractionAmount = 18.dp,
                                highlight = { Highlight.Ambient },
                                shadow = null,
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !folderLoading) {
                                filePicker.launch(arrayOf("*/*"))
                            }
                            .drawBehind {
                                drawRoundRect(
                                    color = colors.hairline,
                                    cornerRadius = CornerRadius(20.dp.toPx()),
                                    style = Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(
                                            floatArrayOf(10.dp.toPx(), 8.dp.toPx()),
                                        ),
                                    ),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp),
                                tint = colors.textSecondary,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "选择一个或多个文件",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                "也可以选整个文件夹，保留目录结构",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textFaint,
                            )
                        }
                    }
                } else {
                    attachments.forEachIndexed { index, attachment ->
                        if (index >= 60) return@forEachIndexed
                        AttachmentRow(
                            attachment = attachment,
                            onRemove = { attachments.remove(attachment) },
                        )
                    }
                    if (attachments.size > 60) {
                        Text(
                            "仅显示前 60 个，其余 ${attachments.size - 60} 个仍会发送",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textFaint,
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoftButton(
                        text = "选择文件",
                        modifier = Modifier.weight(1f),
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                    )
                    SoftButton(
                        text = if (folderLoading) "读取文件夹…" else "选择文件夹",
                        modifier = Modifier.weight(1f),
                        enabled = !folderLoading,
                        onClick = { folderPicker.launch(null) },
                    )
                }
                if (attachments.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${attachments.size} 项 · ${formatBytes(totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textFaint,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel("文字")
        Spacer(Modifier.height(8.dp))
        GlassTextField(
            value = text,
            onValueChange = { text = it.take(200_000) },
            placeholder = "粘贴文字或链接，会复制到电脑剪贴板…",
            singleLine = false,
            minHeight = 120,
        )
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                message.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (sending) colors.textSecondary else colors.jade,
            )
        }
        Spacer(Modifier.height(16.dp))
        InkButton(
            text = when {
                attachments.isNotEmpty() -> "发送 ${attachments.size} 个文件"
                text.isNotBlank() -> "发送文字"
                else -> "发送"
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = attachments.isNotEmpty() || text.isNotBlank(),
            loading = sending,
            leadingIcon = Icons.Rounded.Send,
            flightKey = sendPulse,
            onClick = { startSend() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "支持断点续传；退到后台后传输继续，通知里可以取消。",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textFaint,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        if (activeUploads.isNotEmpty() || finishedUploads.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("传输")
                Spacer(Modifier.weight(1f))
                if (finishedUploads.isNotEmpty()) {
                    Text(
                        "清除已完成",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { repo.clearFinishedTasks() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val visible = (activeUploads + finishedUploads).take(6)
            visible.forEach { task ->
                TaskCard(task = task, onCancel = { repo.cancelTask(task) }, showProgress = false)
                Spacer(Modifier.height(10.dp))
            }
            if (activeUploads.size > 1) {
                Text(
                    "全部取消",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.danger,
                    modifier = Modifier
                        .clickable { repo.cancelAllTasks() }
                        .padding(vertical = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(120.dp))
    }
        flight?.let { active -> SuckFlightOverlay(active) { flight = null } }
    }
}

private data class SuckFlight(val label: String, val key: Long)

@Composable
private fun SuckFlightOverlay(flight: SuckFlight, onDone: () -> Unit) {
    val colors = AsterTheme.colors
    val progress = remember(flight.key) { Animatable(0f) }
    LaunchedEffect(flight.key) {
        progress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
        onDone()
    }
    BoxWithConstraints(Modifier.fillMaxSize().zIndex(8f)) {
        val startX = maxWidth * 0.5f - 110.dp
        val startY = maxHeight - 250.dp
        val endX = maxWidth - 92.dp
        val endY = 34.dp
        val x = startX + (endX - startX) * progress.value
        val y = startY + (endY - startY) * progress.value
        Row(
            Modifier
                .offset(x = x, y = y)
                .graphicsLayer {
                    scaleX = 1f - progress.value * 0.74f
                    scaleY = 1f - progress.value * 0.74f
                    alpha = 1f - progress.value * 0.25f
                }
                .clip(RoundedCornerShape(18.dp))
                .background(colors.cardStrong)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.InsertDriveFile,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = colors.ink,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                flight.label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TransferOrb(task: TransferTask) {
    val colors = AsterTheme.colors
    Box(
        Modifier
            .size(88.dp)
            .liquidGlass(
                shape = CircleShape,
                surface = colors.cardStrong.copy(alpha = 0.82f),
                blur = 8.dp,
                refractionHeight = 14.dp,
                refractionAmount = 22.dp,
                highlight = { Highlight.Default },
                shadow = {
                    Shadow(
                        radius = 14.dp,
                        offset = DpOffset(0.dp, 5.dp),
                        color = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.12f),
                    )
                },
            )
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(7.dp)) {
            drawArc(
                color = colors.hairline,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = colors.ink,
                startAngle = -90f,
                sweepAngle = 360f * task.progress,
                useCenter = false,
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${task.percent}%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                ),
                color = colors.textPrimary,
            )
            if (task.speed > 0) {
                Text(
                    ByteFormat.speed(task.speed),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 7.5.sp,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = colors.textFaint,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun AttachmentRow(attachment: SendAttachment, onRemove: () -> Unit) {
    val colors = AsterTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.card),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (attachment.mime.startsWith("image/")) Icons.Rounded.Description else Icons.Rounded.InsertDriveFile,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = colors.textSecondary,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                attachment.relPath.ifBlank { attachment.name },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                formatBytes(attachment.size),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
        }
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "移除",
                modifier = Modifier.size(15.dp),
                tint = colors.textSecondary,
            )
        }
    }
}

private data class UriMeta(val name: String, val size: Long, val mime: String)

private fun queryUri(context: Context, uri: Uri): UriMeta {
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "未命名文件"
    var size = 0L
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
    }
    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
    return UriMeta(name, size, mime)
}

private fun collectFolder(context: Context, treeUri: Uri): List<SendAttachment> {
    val root = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
    val rootName = root.name?.takeIf { it.isNotBlank() } ?: "文件夹"
    val result = ArrayList<SendAttachment>()
    val seen = HashSet<String>()

    fun walk(directory: DocumentFile, prefix: String, depth: Int) {
        if (depth > 12 || result.size >= 3_000) return
        val children = runCatching { directory.listFiles() }.getOrDefault(emptyArray())
        for (child in children) {
            if (!child.isDirectory) {
                val name = child.name ?: continue
                val rel = if (prefix.isEmpty()) name else "$prefix/$name"
                val uri = child.uri.toString()
                if (!seen.add(uri)) continue
                result += SendAttachment(
                    key = uri,
                    name = name,
                    relPath = "$rootName/$rel",
                    size = child.length(),
                    mime = child.type ?: "application/octet-stream",
                    uri = uri,
                )
                if (result.size >= 3_000) return
            } else {
                val name = child.name ?: continue
                walk(child, if (prefix.isEmpty()) name else "$prefix/$name", depth + 1)
            }
        }
    }

    walk(root, "", 0)
    return result
}
