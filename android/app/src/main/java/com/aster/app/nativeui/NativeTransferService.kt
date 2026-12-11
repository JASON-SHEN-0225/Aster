package com.aster.app.nativeui

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.aster.app.Prefs
import com.aster.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max

/**
 * 前台传输服务：发送上传、接收下载都在这里跑。
 * 通知展示文件名 / 百分比 / 速度；取消按钮会立刻断开当前 HTTP 连接。
 */
class NativeTransferService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val runningJobs = AtomicInteger(0)
    private lateinit var prefs: Prefs
    private var api: NativeApi? = null
    private var isForeground = false

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(applicationContext)
        api = NativeApi(applicationContext, prefs)
        createChannel()
        NativeTransferHub.listener = { tasks -> refreshNotification(tasks) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_UPLOAD -> {
                val job = readJob(intent, ::decodeUpload)
                if (job == null) {
                    stopIfIdle()
                    return START_NOT_STICKY
                }
                enterForeground()
                runningJobs.incrementAndGet()
                scope.launch {
                    try {
                        runUpload(job)
                    } finally {
                        jobFinished()
                    }
                }
            }
            ACTION_DOWNLOAD -> {
                val job = readJob(intent, ::decodeDownload)
                if (job == null) {
                    stopIfIdle()
                    return START_NOT_STICKY
                }
                enterForeground()
                runningJobs.incrementAndGet()
                scope.launch {
                    try {
                        runDownload(job)
                    } finally {
                        jobFinished()
                    }
                }
            }
            ACTION_CANCEL -> {
                intent.getStringExtra(EXTRA_TASK_ID)?.let { taskId ->
                    NativeTransferHub.cancel(taskId)
                }
                stopIfIdle()
            }
            ACTION_CANCEL_ALL -> {
                NativeTransferHub.cancelAll()
                stopIfIdle()
            }
            ACTION_STOP -> {
                NativeTransferHub.cancelAll()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        NativeTransferHub.listener = null
        scope.cancel()
        super.onDestroy()
    }

    // ------------------------------------------------------------------ 上传

    private suspend fun runUpload(job: UploadJob) {
        val taskId = job.taskId
        val endpoint = prefs.endpoint()
        val webToken = prefs.webToken()
        val client = api
        if (endpoint == null || webToken.isNullOrBlank() || client == null) {
            NativeTransferHub.finish(taskId, TaskStatus.FAILED, "还没有连接电脑")
            return
        }
        if (job.files.isEmpty()) {
            NativeTransferHub.finish(taskId, TaskStatus.FAILED, "没有可发送的文件")
            return
        }
        val tracker = SpeedTracker()
        val totalBytes = job.files.sumOf { it.size.coerceAtLeast(0L) }
        try {
            val metas = job.files.map { file ->
                OutgoingMeta(
                    id = UUID.randomUUID().toString().replace("-", "").take(20),
                    name = file.name,
                    relPath = file.relPath.ifBlank { file.name },
                    size = file.size,
                )
            }
            NativeTransferHub.update(taskId) {
                it.copy(status = TaskStatus.RUNNING, totalBytes = max(totalBytes, it.totalBytes), startedAt = System.currentTimeMillis())
            }
            val session = client.createSession(endpoint, webToken, metas, "")
            NativeTransferHub.update(taskId) { it.copy(sessionId = session.sessionId) }
            var completedBytes = 0L
            for ((index, file) in job.files.withIndex()) {
                if (NativeTransferHub.isCancelled(taskId)) throw CancellationException()
                val meta = metas[index]
                val fileToken = session.fileTokens[meta.id] ?: session.sessionToken
                NativeTransferHub.setFile(taskId, index, job.files.size, file.name)
                var offset = session.resume[meta.id] ?: 0L
                var attempts = 0
                while (offset < file.size) {
                    if (NativeTransferHub.isCancelled(taskId)) throw CancellationException()
                    try {
                        val base = completedBytes
                        val outcome = client.upload(
                            endpoint = endpoint,
                            webToken = webToken,
                            sessionId = session.sessionId,
                            fileId = meta.id,
                            fileToken = fileToken,
                            offset = offset,
                            totalSize = file.size,
                            openStream = { start -> openSource(file, start) },
                            onProgress = { sent -> tracker.progress(taskId, base + sent) },
                            onConnection = { connection -> NativeTransferHub.registerConnection(taskId, connection) },
                            isCancelled = { NativeTransferHub.isCancelled(taskId) },
                        )
                        offset = outcome.received
                    } catch (error: Throwable) {
                        if (NativeTransferHub.isCancelled(taskId)) throw CancellationException()
                        if (error is ApiException && error.code == 410) {
                            throw IOException("电脑端已取消这次传输")
                        }
                        attempts += 1
                        if (attempts > MAX_RETRIES) throw error
                        var serverOffset = receivedFrom(error)
                        if (serverOffset <= offset) {
                            serverOffset = runCatching {
                                client.findUploadedBytes(endpoint, webToken, meta.id)
                            }.getOrDefault(offset)
                        }
                        if (serverOffset > offset) offset = serverOffset
                        tracker.progress(taskId, completedBytes + offset, force = true)
                        delay(500L * attempts)
                    }
                }
                client.complete(endpoint, webToken, session.sessionId, meta.id, fileToken)
                completedBytes += file.size
                tracker.progress(taskId, completedBytes, force = true)
            }
            NativeTransferHub.finish(taskId, TaskStatus.COMPLETED)
            NativeRepo.notifyTransferFinished()
        } catch (_: CancellationException) {
            NativeTransferHub.finish(taskId, TaskStatus.CANCELLED)
            NativeRepo.notifyTransferFinished()
        } catch (error: Throwable) {
            Log.w(TAG, "upload failed", error)
            NativeTransferHub.finish(taskId, TaskStatus.FAILED, NativeApi.friendlyError(error))
            NativeRepo.notifyTransferFinished()
        }
    }

    private fun openSource(file: JobFile, offset: Long): InputStream {
        file.uri?.takeIf { it.isNotBlank() }?.let { raw ->
            return NativeStorage.openUriInput(applicationContext, Uri.parse(raw), offset)
        }
        file.path?.takeIf { it.isNotBlank() }?.let { raw ->
            val input = FileInputStream(File(raw))
            input.channel.position(offset)
            return input
        }
        throw IOException("找不到文件：${file.name}")
    }

    private fun receivedFrom(error: Throwable): Long {
        if (error !is ApiException) return 0L
        return runCatching {
            JSONObject(error.body).optLong("received", 0L)
        }.getOrDefault(0L)
    }

    // ------------------------------------------------------------------ 下载

    private suspend fun runDownload(job: DownloadJob) {
        val taskId = job.taskId
        val endpoint = prefs.endpoint()
        val webToken = prefs.webToken()
        val client = api
        if (endpoint == null || webToken.isNullOrBlank() || client == null) {
            NativeTransferHub.finish(taskId, TaskStatus.FAILED, "还没有连接电脑")
            return
        }
        if (job.files.isEmpty()) {
            NativeTransferHub.finish(taskId, TaskStatus.FAILED, "这次没有文件")
            return
        }
        val tracker = SpeedTracker()
        val totalBytes = job.files.sumOf { it.size.coerceAtLeast(0L) }
        val savedNames = ArrayList<String>(job.files.size)
        try {
            NativeTransferHub.update(taskId) {
                it.copy(
                    status = TaskStatus.RUNNING,
                    totalBytes = max(totalBytes, it.totalBytes),
                    startedAt = System.currentTimeMillis(),
                )
            }
            var completedBytes = 0L
            for ((index, file) in job.files.withIndex()) {
                if (NativeTransferHub.isCancelled(taskId)) throw CancellationException()
                NativeTransferHub.setFile(taskId, index, job.files.size, file.name)
                val part = NativeStorage.partFile(applicationContext, job.offerId, file.id)
                var attempts = 0
                while (true) {
                    if (NativeTransferHub.isCancelled(taskId)) throw CancellationException()
                    try {
                        val base = completedBytes
                        val outcome = client.download(
                            endpoint = endpoint,
                            webToken = webToken,
                            offerId = job.offerId,
                            fileId = file.id,
                            fallbackName = file.name,
                            offset = part.length(),
                            openSink = { resumed ->
                                if (resumed) {
                                    FileOutputStream(part, true)
                                } else {
                                    part.parentFile?.mkdirs()
                                    FileOutputStream(part, false)
                                }
                            },
                            onProgress = { received -> tracker.progress(taskId, base + received) },
                            onConnection = { connection -> NativeTransferHub.registerConnection(taskId, connection) },
                            isCancelled = { NativeTransferHub.isCancelled(taskId) },
                        )
                        if (outcome.total > 0 && part.length() < outcome.total) {
                            throw IOException("下载不完整，请重试")
                        }
                        tracker.progress(taskId, completedBytes + part.length(), force = true)
                        val saved = NativeStorage.saveDownloads(
                            applicationContext,
                            outcome.fileName.ifBlank { file.name },
                            outcome.mime,
                            part,
                        )
                        part.delete()
                        savedNames += saved.displayName
                        completedBytes += max(file.size, part.length())
                        break
                    } catch (error: ApiException) {
                        if (NativeTransferHub.isCancelled(taskId)) throw CancellationException()
                        if (error.code == 416 && attempts < MAX_RETRIES) {
                            attempts += 1
                            part.delete()
                            continue
                        }
                        throw error
                    }
                }
            }
            NativeTransferHub.finish(taskId, TaskStatus.COMPLETED, savedNames = savedNames)
            postDownloadCompleteNotification(savedNames)
            NativeRepo.notifyTransferFinished()
        } catch (_: CancellationException) {
            NativeTransferHub.finish(taskId, TaskStatus.CANCELLED)
            NativeRepo.notifyTransferFinished()
        } catch (error: Throwable) {
            Log.w(TAG, "download failed", error)
            NativeTransferHub.finish(taskId, TaskStatus.FAILED, NativeApi.friendlyError(error))
            postFailureNotification(error)
            NativeRepo.notifyTransferFinished()
        }
    }

    // ------------------------------------------------------------------ 通知

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_TRANSFER,
            "文件传输",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "发送和接收文件时显示进度"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
        val done = NotificationChannel(
            CHANNEL_DONE,
            "传输结果",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "文件接收完成或传输失败时提醒"
        }
        manager.createNotificationChannel(done)
    }

    private fun enterForeground() {
        if (isForeground) return
        isForeground = true
        val notification = baseNotification()
            .setContentTitle("正在连接")
            .setContentText("准备文件传输…")
            .setProgress(0, 0, true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun refreshNotification(tasks: List<TransferTask>) {
        if (!isForeground) return
        val active = tasks.firstOrNull { it.status == TaskStatus.RUNNING }
            ?: tasks.firstOrNull { it.status == TaskStatus.QUEUED }
            ?: return
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, activeNotification(active))
    }

    private fun activeNotification(task: TransferTask): Notification {
        val builder = baseNotification()
            .setContentTitle(if (task.kind == TaskKind.UPLOAD) "正在发送到电脑" else "正在接收文件")
            .setContentText(activeText(task))
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .addAction(cancelAction(task.id))
            .setProgress(100, task.percent, task.totalBytes <= 0L)
        if (task.totalBytes <= 0L) {
            builder.setProgress(0, 0, true)
        }
        return builder.build()
    }

    private fun activeText(task: TransferTask): String {
        val name = task.subtitle.ifBlank { task.title }
        val progress = if (task.totalBytes > 0) "${task.percent}%" else formatBytes(task.doneBytes)
        val speed = formatSpeed(task.speed)
        val index = if (task.fileCount > 1) " · ${task.fileIndex + 1}/${task.fileCount}" else ""
        return buildString {
            append(name)
            append(" · ")
            append(progress)
            if (speed.isNotBlank()) {
                append(" · ")
                append(speed)
            }
            if (index.isNotBlank()) append(index)
            if (task.totalBytes > 0) {
                append(" · ")
                append(formatBytes(task.doneBytes))
                append("/")
                append(formatBytes(task.totalBytes))
            }
        }
    }

    private fun baseNotification(): NotificationCompat.Builder =
        NotificationCompat.Builder(this, CHANNEL_TRANSFER)
            .setSmallIcon(R.drawable.ic_stat_aster)
            .setColor(0xFF111114.toInt())
            .setContentIntent(openAppIntent())
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

    private fun cancelAction(taskId: String): NotificationCompat.Action {
        val intent = Intent(this, NativeTransferService::class.java).apply {
            action = ACTION_CANCEL
            putExtra(EXTRA_TASK_ID, taskId)
            data = Uri.parse("aster://cancel/$taskId")
        }
        val pending = PendingIntent.getService(
            this,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Action.Builder(
            R.drawable.ic_cancel,
            "取消",
            pending,
        ).build()
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(this, NativeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun postDownloadCompleteNotification(savedNames: List<String>) {
        val text = when {
            savedNames.isEmpty() -> "文件已保存到「下载/Aster」"
            savedNames.size == 1 -> "${savedNames[0]} 已保存到「下载/Aster」"
            else -> "${savedNames.size} 个文件已保存到「下载/Aster」"
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_stat_aster)
            .setContentTitle("接收完成")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        getSystemService(NotificationManager::class.java).notify(DONE_NOTIFICATION_ID, notification)
    }

    private fun postFailureNotification(error: Throwable) {
        val message = NativeApi.friendlyError(error)
        val notification = NotificationCompat.Builder(this, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_stat_aster)
            .setContentTitle("传输没有完成")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        getSystemService(NotificationManager::class.java).notify(FAIL_NOTIFICATION_ID, notification)
    }

    private fun jobFinished() {
        if (runningJobs.decrementAndGet() <= 0) {
            if (isForeground) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                isForeground = false
            }
            stopSelf()
        } else {
            refreshNotification(NativeTransferHub.tasks.value)
        }
    }

    private fun stopIfIdle() {
        if (runningJobs.get() <= 0) {
            if (isForeground) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                isForeground = false
            }
            stopSelf()
        }
    }

    private fun <T> readJob(intent: Intent, decode: (String) -> T): T? {
        val path = intent.getStringExtra(EXTRA_JOB_FILE) ?: return null
        return try {
            val file = File(path)
            val raw = file.readText()
            file.delete()
            decode(raw)
        } catch (error: Exception) {
            Log.w(TAG, "read job failed", error)
            null
        }
    }

    private fun decodeUpload(raw: String): UploadJob = JobCodec.decodeUpload(raw)

    private fun decodeDownload(raw: String): DownloadJob = JobCodec.decodeDownload(raw)

    private class SpeedTracker {
        private val lastBytes = HashMap<String, Long>()
        private val lastTime = HashMap<String, Long>()
        private val lastSpeed = HashMap<String, Long>()

        fun progress(taskId: String, done: Long, force: Boolean = false) {
            val now = System.currentTimeMillis()
            val previousTime = lastTime[taskId] ?: 0L
            if (!force && previousTime > 0 && now - previousTime < 280L) return
            val previousBytes = lastBytes[taskId] ?: 0L
            val elapsed = if (previousTime <= 0L) 0L else (now - previousTime).coerceAtLeast(1L)
            val speed = if (elapsed > 0L) {
                ((done - previousBytes).coerceAtLeast(0L) * 1000L) / elapsed
            } else {
                lastSpeed[taskId] ?: 0L
            }
            lastBytes[taskId] = done
            lastTime[taskId] = now
            lastSpeed[taskId] = speed
            NativeTransferHub.progress(taskId, done, speed)
        }
    }

    companion object {
        private const val TAG = "AsterNativeTransfer"
        private const val CHANNEL_TRANSFER = "aster_native_transfer"
        private const val CHANNEL_DONE = "aster_native_done"
        private const val NOTIFICATION_ID = 4201
        private const val DONE_NOTIFICATION_ID = 4202
        private const val FAIL_NOTIFICATION_ID = 4203
        private const val MAX_RETRIES = 4

        const val ACTION_UPLOAD = "com.aster.app.native.UPLOAD"
        const val ACTION_DOWNLOAD = "com.aster.app.native.DOWNLOAD"
        const val ACTION_CANCEL = "com.aster.app.native.CANCEL"
        const val ACTION_CANCEL_ALL = "com.aster.app.native.CANCEL_ALL"
        const val ACTION_STOP = "com.aster.app.native.STOP"
        private const val EXTRA_JOB_FILE = "job_file"
        private const val EXTRA_TASK_ID = "task_id"

        fun startUpload(context: Context, job: UploadJob) {
            start(context, ACTION_UPLOAD, job.taskId, JobCodec.encodeUpload(job))
        }

        fun startDownload(context: Context, job: DownloadJob) {
            start(context, ACTION_DOWNLOAD, job.taskId, JobCodec.encodeDownload(job))
        }

        fun cancelTask(context: Context, taskId: String) {
            val intent = Intent(context, NativeTransferService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_TASK_ID, taskId)
                data = Uri.parse("aster://cancel/$taskId")
            }
            runCatching { context.startService(intent) }
        }

        fun cancelAll(context: Context) {
            val intent = Intent(context, NativeTransferService::class.java).apply { action = ACTION_CANCEL_ALL }
            runCatching { context.startService(intent) }
        }

        private fun start(context: Context, action: String, taskId: String, json: String) {
            val directory = File(context.cacheDir, "jobs").apply { mkdirs() }
            val file = File(directory, "$taskId.json")
            file.writeText(json)
            val intent = Intent(context, NativeTransferService::class.java).apply {
                this.action = action
                putExtra(EXTRA_JOB_FILE, file.absolutePath)
                data = Uri.parse("aster://job/$taskId")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
