package com.aster.app.nativeui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.aster.app.AddressParser
import com.aster.app.AddressResult
import com.aster.app.DeviceName
import com.aster.app.Endpoint
import com.aster.app.Prefs
import com.aster.app.SharedInbox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

enum class ConnectionPhase { DISCONNECTED, CONNECTING, CONNECTED, DEGRADED }

data class UiNotice(val id: Long, val text: String)

data class SharedDrafts(
    val attachments: List<SendAttachment>,
    val texts: List<String>,
)

data class NativeUiState(
    val endpoint: Endpoint? = null,
    val paired: Boolean = false,
    val phase: ConnectionPhase = ConnectionPhase.DISCONNECTED,
    val server: NativeServerState? = null,
    val webName: String = "",
    val deviceName: String = "",
    val error: String? = null,
    val notice: UiNotice? = null,
    val inboxFiles: Int = 0,
    val inboxTexts: Int = 0,
    val lastSyncAt: Long = 0L,
)

sealed interface PairOutcome {
    data class Success(val webName: String, val inboxCount: Int) : PairOutcome
    data class TrustRequired(val endpoint: Endpoint, val certificate: CertInfo) : PairOutcome
    data class Error(val message: String) : PairOutcome
}

data class SendAttachment(
    val key: String,
    val name: String,
    val relPath: String,
    val size: Long,
    val mime: String,
    val uri: String? = null,
    val path: String? = null,
)

/**
 * 原生界面的唯一数据源：配对、轮询、发送 / 接收、设置与系统分享都从这里走。
 * 网络与磁盘操作是 suspend，状态只在主线程更新。
 */
class NativeRepo private constructor(private val appContext: Context) {

    private val prefs = Prefs(appContext)
    private val inbox = SharedInbox(appContext)
    private val api = NativeApi(appContext, prefs)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val fetchLock = Mutex()
    private val noticeIds = AtomicLong(0L)

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<NativeUiState> = _state.asStateFlow()

    val updates = NativeUpdates(appContext, prefs)

    private var pollJob: Job? = null
    @Volatile
    private var uiVisible = false

    private fun initialState(): NativeUiState {
        val endpoint = prefs.endpoint()
        val token = prefs.webToken()
        val paired = !token.isNullOrBlank()
        return NativeUiState(
            endpoint = endpoint,
            paired = paired,
            phase = if (paired) ConnectionPhase.CONNECTING else ConnectionPhase.DISCONNECTED,
            webName = prefs.webName().orEmpty(),
            deviceName = DeviceName.current(appContext, prefs),
            inboxFiles = inbox.pendingFiles(),
            inboxTexts = inbox.pendingTexts(),
        )
    }

    // ------------------------------------------------------------ 配对与连接

    suspend fun pair(endpoint: Endpoint, rawCode: String): PairOutcome {
        val code = rawCode.filter { it.isDigit() }.take(8)
        if (code.length != 6) return PairOutcome.Error("配对码是电脑上显示的 6 位数字")
        _state.update { it.copy(phase = ConnectionPhase.CONNECTING, error = null) }

        val certKey = endpoint.origin()
        if (endpoint.scheme == "https" && prefs.approvedCertificate(certKey) == null) {
            return try {
                PairOutcome.TrustRequired(endpoint, api.probeCertificate(endpoint))
            } catch (error: Throwable) {
                markPairFailed(NativeApi.friendlyError(error))
                PairOutcome.Error(NativeApi.friendlyError(error))
            }
        }

        return try {
            val name = DeviceName.current(appContext, prefs)
            val session = api.pair(endpoint, code, name)
            prefs.saveEndpoint(endpoint)
            prefs.saveWebSession(session.token, session.webId, session.webName)
            val inboxCount = inbox.pendingFiles() + inbox.pendingTexts()
            _state.update {
                it.copy(
                    endpoint = endpoint,
                    paired = true,
                    phase = ConnectionPhase.CONNECTED,
                    server = session.state,
                    webName = session.webName,
                    deviceName = DeviceName.current(appContext, prefs),
                    error = null,
                    inboxFiles = inbox.pendingFiles(),
                    inboxTexts = inbox.pendingTexts(),
                    lastSyncAt = System.currentTimeMillis(),
                )
            }
            startPolling()
            refreshNow()
            PairOutcome.Success(session.webName, inboxCount)
        } catch (error: CertTrustRequired) {
            try {
                PairOutcome.TrustRequired(endpoint, api.probeCertificate(endpoint))
            } catch (probeError: Throwable) {
                val message = NativeApi.friendlyError(probeError)
                markPairFailed(message)
                PairOutcome.Error(message)
            }
        } catch (error: Throwable) {
            val message = NativeApi.friendlyError(error)
            markPairFailed(message)
            PairOutcome.Error(message)
        }
    }

    fun approveCertificate(endpoint: Endpoint, certificate: CertInfo) {
        prefs.approveCertificate(endpoint.origin(), certificate.derBase64, certificate.fingerprint)
    }

    private fun markPairFailed(message: String) {
        _state.update {
            it.copy(
                phase = if (it.paired) ConnectionPhase.DEGRADED else ConnectionPhase.DISCONNECTED,
                error = message,
            )
        }
    }

    fun retryConnection() {
        if (!state.value.paired) return
        _state.update { it.copy(phase = ConnectionPhase.CONNECTING, error = null) }
        refreshNow()
        startPolling()
    }

    fun forgetComputer() {
        scope.launch {
            val endpoint = prefs.endpoint()
            val token = prefs.webToken()
            NativeTransferHub.cancelAll()
            if (endpoint != null && !token.isNullOrBlank()) {
                runCatching { api.cancelAll(endpoint, token) }
            }
            prefs.clearWebSession()
            stopPolling()
            _state.update {
                it.copy(
                    paired = false,
                    phase = ConnectionPhase.DISCONNECTED,
                    server = null,
                    webName = "",
                    error = null,
                )
            }
            setNotice("已断开这台电脑")
        }
    }

    fun onUiVisible() {
        uiVisible = true
        refreshInbox()
        updates.refreshReadyFile()
        if (state.value.paired) {
            _state.update { if (it.phase == ConnectionPhase.DISCONNECTED) it.copy(phase = ConnectionPhase.CONNECTING) else it }
            startPolling()
        }
    }

    fun onUiHidden() {
        uiVisible = false
        pollJob?.cancel()
        pollJob = null
    }

    fun deleteHistory(entryId: String) {
        val endpoint = prefs.endpoint() ?: return
        val token = prefs.webToken() ?: return
        scope.launch {
            val result = runCatching { api.deleteHistory(endpoint, token, entryId) }
            val error = result.exceptionOrNull()
            val ok = result.getOrNull()?.optBoolean("ok", false) == true
            if (error != null || !ok) {
                setNotice("删除失败：${error?.message ?: "电脑端未更新，请重启桌面端"}")
            }
            fetchState()
        }
    }

    fun clearHistory() {
        val endpoint = prefs.endpoint() ?: return
        val token = prefs.webToken() ?: return
        scope.launch {
            val result = runCatching { api.clearHistory(endpoint, token) }
            val error = result.exceptionOrNull()
            val ok = result.getOrNull()?.optBoolean("ok", false) == true
            if (error != null || !ok) {
                setNotice("清空失败：${error?.message ?: "电脑端未更新，请重启桌面端"}")
            }
            fetchState()
        }
    }

    fun refreshNow() {
        if (!state.value.paired) return
        scope.launch { fetchState() }
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (isActive) {
                if (uiVisible) fetchState()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private suspend fun fetchState() {
        if (!fetchLock.tryLock()) return
        try {
            val endpoint = prefs.endpoint() ?: return
            val token = prefs.webToken() ?: return
            try {
                val server = api.state(endpoint, token)
                val name = server.web?.name?.takeIf { it.isNotBlank() } ?: prefs.webName().orEmpty()
                if (name.isNotBlank()) prefs.saveWebName(name)
                _state.update {
                    it.copy(
                        endpoint = endpoint,
                        paired = true,
                        phase = ConnectionPhase.CONNECTED,
                        server = server,
                        webName = name,
                        error = null,
                        lastSyncAt = System.currentTimeMillis(),
                        inboxFiles = inbox.pendingFiles(),
                        inboxTexts = inbox.pendingTexts(),
                    )
                }
            } catch (error: CertTrustRequired) {
                _state.update {
                    it.copy(
                        phase = ConnectionPhase.DEGRADED,
                        error = "这台电脑的 HTTPS 证书需要重新确认，请重新配对",
                    )
                }
            } catch (error: ApiException) {
                if (error.code == 401 || error.code == 403) {
                    prefs.clearWebSession()
                    stopPolling()
                    _state.update {
                        it.copy(
                            paired = false,
                            phase = ConnectionPhase.DISCONNECTED,
                            server = null,
                            error = "电脑已取消这台手机的配对，请重新连接",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            phase = if (it.server != null) ConnectionPhase.DEGRADED else ConnectionPhase.CONNECTING,
                            error = NativeApi.friendlyError(error),
                        )
                    }
                }
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        phase = if (it.server != null) ConnectionPhase.DEGRADED else ConnectionPhase.CONNECTING,
                        error = NativeApi.friendlyError(error),
                    )
                }
            }
        } finally {
            fetchLock.unlock()
        }
    }

    // ------------------------------------------------------------ 发送

    suspend fun queueUpload(attachments: List<SendAttachment>, text: String): String? {
        val state = state.value
        if (!state.paired) return "先连接电脑再发送"
        val endpoint = state.endpoint ?: prefs.endpoint() ?: return "先连接电脑再发送"
        val token = prefs.webToken() ?: return "先连接电脑再发送"
        val trimmedText = text.trim().take(MAX_TEXT_CHARS)
        if (attachments.isEmpty() && trimmedText.isEmpty()) return "选择文件或输入文字"

        if (attachments.isEmpty()) {
            return sendText(endpoint, token, trimmedText)
        }

        val resolved = withContext(Dispatchers.IO) {
            attachments.map { attachment -> resolveAttachment(attachment) }
        }
        if (resolved.isEmpty()) return "这些文件无法读取"

        val taskId = newTaskId()
        val totalBytes = resolved.sumOf { it.size.coerceAtLeast(0L) }
        val title = if (resolved.size == 1) resolved[0].name else "${resolved.size} 个文件"
        NativeTransferHub.add(
            TransferTask(
                id = taskId,
                kind = TaskKind.UPLOAD,
                title = title,
                subtitle = resolved.first().name,
                totalBytes = totalBytes,
                fileCount = resolved.size,
            ),
        )
        NativeTransferService.startUpload(
            appContext,
            UploadJob(
                taskId = taskId,
                files = resolved.map { file ->
                    JobFile(
                        uri = file.uri,
                        path = file.path,
                        name = file.name,
                        relPath = file.relPath.ifBlank { file.name },
                        size = file.size,
                        mime = file.mime,
                    )
                },
            ),
        )
        if (trimmedText.isNotEmpty()) {
            scope.launch {
                val error = sendTextQuietly(endpoint, token, trimmedText)
                if (error != null) setNotice("文件已开始发送，但文本没有发出去：$error")
            }
        }
        return null
    }

    private suspend fun sendText(endpoint: Endpoint, token: String, text: String): String? {
        if (text.isEmpty()) return "写点什么再发送"
        return try {
            withContext(Dispatchers.IO) { api.sendText(endpoint, token, text) }
            setNotice("文本已发送到电脑")
            refreshNow()
            null
        } catch (error: Throwable) {
            NativeApi.friendlyError(error)
        }
    }

    private suspend fun sendTextQuietly(endpoint: Endpoint, token: String, text: String): String? = try {
        withContext(Dispatchers.IO) { api.sendText(endpoint, token, text) }
        null
    } catch (error: Throwable) {
        NativeApi.friendlyError(error)
    }

    private fun resolveAttachment(attachment: SendAttachment): SendAttachment {
        var name = attachment.name
        var size = attachment.size
        var mime = attachment.mime
        val path = attachment.path
        val uri = attachment.uri
        if (path != null) {
            val file = File(path)
            if (name.isBlank()) name = file.name
            if (size <= 0) size = file.length()
        } else if (uri != null) {
            val parsed = android.net.Uri.parse(uri)
            if (name.isBlank()) name = NativeShare.displayName(appContext, parsed)
            if (size <= 0) size = NativeShare.size(appContext, parsed)
            if (mime.isBlank()) mime = NativeShare.mime(appContext, parsed)
        }
        return attachment.copy(
            name = name.ifBlank { "未命名文件" },
            relPath = attachment.relPath.ifBlank { name.ifBlank { "未命名文件" } },
            size = size,
            mime = mime.ifBlank { "application/octet-stream" },
        )
    }

    // ------------------------------------------------------------ 接收

    suspend fun receiveOffer(offer: NativeOffer): String? {
        val state = state.value
        if (!state.paired) return "先连接电脑再接收"
        val endpoint = state.endpoint ?: prefs.endpoint() ?: return "先连接电脑再接收"
        val token = prefs.webToken() ?: return "先连接电脑再接收"
        if (offer.isText) {
            return try {
                withContext(Dispatchers.IO) { api.respondOffer(endpoint, token, offer.id, true) }
                copyToClipboard(offer.text)
                setNotice("文本已复制到剪贴板")
                refreshNow()
                null
            } catch (error: Throwable) {
                NativeApi.friendlyError(error)
            }
        }
        val files = offer.files
        if (files.isEmpty()) return "这次没有文件"
        try {
            withContext(Dispatchers.IO) { api.respondOffer(endpoint, token, offer.id, true) }
        } catch (error: Throwable) {
            return NativeApi.friendlyError(error)
        }
        val taskId = newTaskId()
        val totalBytes = files.sumOf { it.size.coerceAtLeast(0L) }
        NativeTransferHub.add(
            TransferTask(
                id = taskId,
                kind = TaskKind.DOWNLOAD,
                title = if (files.size == 1) files[0].name else "${files.size} 个文件",
                subtitle = files.first().name,
                offerId = offer.id,
                totalBytes = totalBytes,
                fileCount = files.size,
            ),
        )
        NativeTransferService.startDownload(
            appContext,
            DownloadJob(taskId = taskId, offerId = offer.id, files = files),
        )
        refreshNow()
        return null
    }

    suspend fun declineOffer(offer: NativeOffer): String? {
        val state = state.value
        val endpoint = state.endpoint ?: prefs.endpoint() ?: return "先连接电脑"
        val token = prefs.webToken() ?: return "先连接电脑"
        return try {
            withContext(Dispatchers.IO) { api.respondOffer(endpoint, token, offer.id, false) }
            refreshNow()
            null
        } catch (error: Throwable) {
            NativeApi.friendlyError(error)
        }
    }

    fun copyToClipboard(text: String) {
        if (text.isBlank()) return
        val clipboard = appContext.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Aster", text))
    }

    // ------------------------------------------------------------ 取消

    fun cancelTask(task: TransferTask) {
        NativeTransferHub.cancel(task.id)
        scope.launch {
            val endpoint = prefs.endpoint()
            val token = prefs.webToken()
            if (endpoint != null && !token.isNullOrBlank()) {
                runCatching {
                    withContext(Dispatchers.IO) {
                        when (task.kind) {
                            TaskKind.UPLOAD -> api.cancelTransfer(endpoint, token, task.sessionId ?: task.id)
                            TaskKind.DOWNLOAD -> task.offerId?.let { api.cancelOfferDownload(endpoint, token, it) }
                        }
                    }
                }
            }
            refreshNow()
        }
    }

    fun cancelAllTasks() {
        NativeTransferHub.cancelAll()
        scope.launch {
            val endpoint = prefs.endpoint()
            val token = prefs.webToken()
            if (endpoint != null && !token.isNullOrBlank()) {
                runCatching { withContext(Dispatchers.IO) { api.cancelAll(endpoint, token) } }
            }
            refreshNow()
        }
    }

    fun cancelServerTransfer(id: String) {
        val task = NativeTransferHub.tasks.value.firstOrNull { it.sessionId == id || it.id == id }
        if (task != null) {
            cancelTask(task)
            return
        }
        scope.launch {
            val endpoint = prefs.endpoint()
            val token = prefs.webToken()
            if (endpoint != null && !token.isNullOrBlank()) {
                runCatching { withContext(Dispatchers.IO) { api.cancelTransfer(endpoint, token, id) } }
                refreshNow()
            }
        }
    }

    fun clearFinishedTasks() {
        NativeTransferHub.clearFinished()
    }

    // ------------------------------------------------------------ 设置

    suspend fun rename(newName: String): String? {
        val name = DeviceName.saveCustom(appContext, prefs, newName)
        _state.update { it.copy(deviceName = name) }
        val state = state.value
        val endpoint = state.endpoint
        val token = prefs.webToken()
        if (!state.paired || endpoint == null || token.isNullOrBlank()) return null
        return try {
            val remote = withContext(Dispatchers.IO) { api.rename(endpoint, token, name) }
            prefs.saveWebName(remote)
            _state.update { it.copy(webName = remote, deviceName = name) }
            refreshNow()
            null
        } catch (error: Throwable) {
            NativeApi.friendlyError(error)
        }
    }

    fun themeMode(): String = prefs.themeMode()

    fun setThemeMode(mode: String) {
        prefs.saveThemeMode(mode)
    }

    fun glassStrength(): Float = prefs.glassStrength()

    fun setGlassStrength(value: Float) {
        prefs.saveGlassStrength(value)
    }

    fun deviceName(): String = DeviceName.current(appContext, prefs)

    // ------------------------------------------------------------ 系统分享

    fun ingestShareIntent(intent: Intent?): NativeShare.Ingested {
        val ingested = NativeShare.ingest(appContext, intent, inbox)
        refreshInbox()
        return ingested
    }

    fun handleIncomingShare(intent: Intent?): NativeShare.Ingested {
        val ingested = ingestShareIntent(intent)
        android.util.Log.d("AsterShare", "handle incoming files=${ingested.files} texts=${ingested.texts} inboxTexts=${inbox.pendingTexts()}")
        if (ingested.total > 0) {
            setNotice(
                if (state.value.paired) {
                    "已把 ${ingested.total} 项系统分享加入发送列表"
                } else {
                    "已暂存 ${ingested.total} 项分享，连接电脑后可直接发送"
                },
            )
        }
        return ingested
    }

    fun sharedSnapshot(): SharedInbox.Snapshot = inbox.snapshot()

    fun ackShared(fileIds: Set<String>) {
        if (fileIds.isNotEmpty()) inbox.ack(fileIds) else inbox.ack(emptySet())
        refreshInbox()
    }

    fun refreshInbox() {
        _state.update {
            it.copy(inboxFiles = inbox.pendingFiles(), inboxTexts = inbox.pendingTexts())
        }
    }

    fun draftFrom(entry: SharedInbox.Entry): SendAttachment = SendAttachment(
        key = "inbox-${entry.id}",
        name = entry.name,
        relPath = entry.name,
        size = entry.size,
        mime = entry.mime,
        path = entry.file.absolutePath,
    )

    /**
     * 把系统分享暂存区里的内容转成发送草稿：文件先复制到 cache 的 outbox，
     * 再清空 SharedInbox，避免发送过程中源文件被清掉。
     */
    suspend fun claimSharedDrafts(): SharedDrafts = withContext(Dispatchers.IO) {
        val snapshot = inbox.snapshot()
        val outbox = File(appContext.cacheDir, "outbox").apply { mkdirs() }
        val copiedIds = HashSet<String>()
        val drafts = ArrayList<SendAttachment>(snapshot.files.size)
        for (entry in snapshot.files) {
            val safeName = entry.name.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80)
            val destination = File(outbox, "${entry.id}-${safeName}")
            val copied = runCatching {
                entry.file.copyTo(destination, overwrite = true)
                copiedIds += entry.id
                SendAttachment(
                    key = "inbox-${entry.id}",
                    name = entry.name,
                    relPath = entry.name,
                    size = destination.length(),
                    mime = entry.mime,
                    path = destination.absolutePath,
                )
            }.getOrNull()
            if (copied != null) drafts += copied
        }
        if (drafts.isNotEmpty() || snapshot.texts.isNotEmpty()) {
            inbox.ack(copiedIds)
            refreshInbox()
        }
        SharedDrafts(drafts, snapshot.texts)
    }

    // ------------------------------------------------------------ 杂项

    fun consumeNotice() {
        _state.update { it.copy(notice = null) }
    }

    private fun setNotice(text: String) {
        _state.update { it.copy(notice = UiNotice(noticeIds.incrementAndGet(), text)) }
    }

    fun parseAddress(raw: String): AddressResult =
        AddressParser.parse(raw, preferHttps = false)

    fun serverOrigin(): String? = state.value.endpoint?.origin()

    fun onTransferFinished() {
        refreshNow()
        updates.refreshReadyFile()
    }

    private fun newTaskId(): String = UUID.randomUUID().toString().replace("-", "").take(16)

    companion object {
        private const val POLL_INTERVAL_MS = 1_800L
        private const val MAX_TEXT_CHARS = 19_000

        @Volatile
        private var instance: NativeRepo? = null

        fun install(context: Context): NativeRepo {
            val existing = instance
            if (existing != null) return existing
            return synchronized(this) {
                instance ?: NativeRepo(context.applicationContext).also { instance = it }
            }
        }

        fun peek(): NativeRepo? = instance

        fun notifyTransferFinished() {
            instance?.onTransferFinished()
        }
    }
}
