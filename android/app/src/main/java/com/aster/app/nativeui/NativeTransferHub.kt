package com.aster.app.nativeui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.util.concurrent.ConcurrentHashMap

enum class TaskKind { UPLOAD, DOWNLOAD }

enum class TaskStatus { QUEUED, RUNNING, COMPLETED, FAILED, CANCELLED }

data class TransferTask(
    val id: String,
    val kind: TaskKind,
    val title: String,
    val subtitle: String = "",
    val offerId: String? = null,
    val sessionId: String? = null,
    val totalBytes: Long = 0L,
    val doneBytes: Long = 0L,
    val fileIndex: Int = 0,
    val fileCount: Int = 0,
    val speed: Long = 0L,
    val status: TaskStatus = TaskStatus.QUEUED,
    val error: String? = null,
    val savedNames: List<String> = emptyList(),
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null,
) {
    val progress: Float
        get() = if (totalBytes > 0) (doneBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val percent: Int get() = (progress * 100).toInt()
    val isActive: Boolean get() = status == TaskStatus.QUEUED || status == TaskStatus.RUNNING
}

/** 前台传输服务与 Compose 界面共享的任务表。 */
object NativeTransferHub {

    private val _tasks = MutableStateFlow<List<TransferTask>>(emptyList())
    val tasks: StateFlow<List<TransferTask>> = _tasks.asStateFlow()

    val activeTasks: List<TransferTask>
        get() = _tasks.value.filter { it.isActive }

    private val cancelFlags = ConcurrentHashMap<String, Boolean>()
    private val connections = ConcurrentHashMap<String, HttpURLConnection>()

    @Volatile
    var listener: ((List<TransferTask>) -> Unit)? = null

    fun add(task: TransferTask) {
        _tasks.update { current -> (current.filterNot { it.id == task.id } + task).takeLast(MAX_TASKS) }
        emit()
    }

    fun update(id: String, transform: (TransferTask) -> TransferTask) {
        _tasks.update { current -> current.map { if (it.id == id) transform(it) else it } }
        emit()
    }

    fun progress(id: String, doneBytes: Long, speed: Long, subtitle: String? = null) {
        _tasks.update { current ->
            current.map { task ->
                if (task.id != id) task else task.copy(
                    doneBytes = doneBytes.coerceIn(0L, task.totalBytes),
                    speed = speed,
                    subtitle = subtitle ?: task.subtitle,
                )
            }
        }
        emit()
    }

    fun setFile(id: String, index: Int, count: Int, name: String) {
        _tasks.update { current ->
            current.map { task ->
                if (task.id != id) task else task.copy(fileIndex = index, fileCount = count, subtitle = name)
            }
        }
        emit()
    }

    fun finish(id: String, status: TaskStatus, error: String? = null, savedNames: List<String>? = null) {
        _tasks.update { current ->
            current.map { task ->
                if (task.id != id) task else task.copy(
                    status = status,
                    error = error,
                    finishedAt = System.currentTimeMillis(),
                    savedNames = savedNames ?: task.savedNames,
                    speed = 0L,
                )
            }
        }
        cancelFlags.remove(id)
        connections.remove(id)
        emit()
    }

    fun cancel(id: String) {
        cancelFlags[id] = true
        connections.remove(id)?.let { connection ->
            runCatching { connection.disconnect() }
        }
        update(id) { it.copy(status = TaskStatus.CANCELLED, finishedAt = System.currentTimeMillis(), speed = 0L) }
    }

    fun cancelAll() {
        _tasks.value.filter { it.isActive }.forEach { cancel(it.id) }
    }

    fun isCancelled(id: String): Boolean = cancelFlags[id] == true || _tasks.value.firstOrNull { it.id == id }?.status == TaskStatus.CANCELLED

    fun registerConnection(id: String, connection: HttpURLConnection?) {
        if (connection == null) connections.remove(id) else connections[id] = connection
    }

    fun remove(id: String) {
        _tasks.update { current -> current.filterNot { it.id == id } }
        emit()
    }

    fun clearFinished() {
        _tasks.update { current -> current.filter { it.isActive } }
        emit()
    }

    private fun emit() {
        listener?.invoke(_tasks.value)
    }

    private const val MAX_TASKS = 24
}

// ------------------------------------------------------------------ 任务载荷

data class JobFile(
    val uri: String?,
    val path: String?,
    val name: String,
    val relPath: String,
    val size: Long,
    val mime: String,
)

data class UploadJob(
    val taskId: String,
    val files: List<JobFile>,
)

data class DownloadJob(
    val taskId: String,
    val offerId: String,
    val files: List<NativeFile>,
)

object JobCodec {

    fun encodeUpload(job: UploadJob): String = JSONObject().apply {
        put("task_id", job.taskId)
        put("files", JSONArray().apply {
            job.files.forEach { file ->
                put(JSONObject().apply {
                    put("uri", file.uri ?: JSONObject.NULL)
                    put("path", file.path ?: JSONObject.NULL)
                    put("name", file.name)
                    put("rel_path", file.relPath)
                    put("size", file.size)
                    put("mime", file.mime)
                })
            }
        })
    }.toString()

    fun decodeUpload(raw: String): UploadJob {
        val root = JSONObject(raw)
        val array = root.optJSONArray("files") ?: JSONArray()
        val files = ArrayList<JobFile>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            files += JobFile(
                uri = item.optString("uri", "").takeIf { it.isNotBlank() },
                path = item.optString("path", "").takeIf { it.isNotBlank() },
                name = item.optString("name", "未命名"),
                relPath = item.optString("rel_path", item.optString("name", "未命名")),
                size = item.optLong("size", 0L),
                mime = item.optString("mime", "application/octet-stream"),
            )
        }
        return UploadJob(root.optString("task_id", ""), files)
    }

    fun encodeDownload(job: DownloadJob): String = JSONObject().apply {
        put("task_id", job.taskId)
        put("offer_id", job.offerId)
        put("files", JSONArray().apply {
            job.files.forEach { file ->
                put(JSONObject().apply {
                    put("id", file.id)
                    put("name", file.name)
                    put("rel_path", file.relPath)
                    put("size", file.size)
                    put("sent", file.sent)
                    put("status", file.status)
                    put("url", file.url)
                })
            }
        })
    }.toString()

    fun decodeDownload(raw: String): DownloadJob {
        val root = JSONObject(raw)
        val array = root.optJSONArray("files") ?: JSONArray()
        val files = ArrayList<NativeFile>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            files += NativeFile(
                id = item.optString("id", ""),
                name = item.optString("name", "未命名"),
                relPath = item.optString("rel_path", ""),
                size = item.optLong("size", 0L),
                sent = item.optLong("sent", 0L),
                status = item.optString("status", "pending"),
                url = item.optString("url", ""),
            )
        }
        return DownloadJob(
            taskId = root.optString("task_id", ""),
            offerId = root.optString("offer_id", ""),
            files = files,
        )
    }
}
