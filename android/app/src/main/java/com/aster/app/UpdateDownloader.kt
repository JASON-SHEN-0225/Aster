package com.aster.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.max

/**
 * 本地下载 APK 更新包：写入 cacheDir/updates、边下边算 SHA-256、校验通过后才交给安装器。
 * 不依赖系统 DownloadManager，避免 Android 10+ 分区存储和 Content-URI 兼容问题。
 */
data class UpdateDownloadProgress(
    val done: Long,
    val total: Long,
    val speed: Long,
) {
    val percent: Int
        get() = if (total > 0) {
            ((done * 100) / total).toInt().coerceIn(0, 100)
        } else {
            0
        }
}

sealed interface UpdateDownloadResult {
    data class Success(val file: File) : UpdateDownloadResult
    data class Failed(val message: String) : UpdateDownloadResult
    data object Cancelled : UpdateDownloadResult
}

object UpdateDownloader {

    private const val TAG = "AsterUpdate"
    private const val CHUNK_SIZE = 256 * 1024
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "aster-apk-update").also { it.isDaemon = true }
    }
    private val main = Handler(Looper.getMainLooper())

    @Volatile
    private var cancelled = false

    fun cancel() {
        cancelled = true
    }

    fun download(
        context: Context,
        info: UpdateInfo,
        onProgress: (UpdateDownloadProgress) -> Unit,
        onResult: (UpdateDownloadResult) -> Unit,
    ) {
        val url = info.downloadUrl.trim()
        if (url.isEmpty()) {
            main.post { onResult(UpdateDownloadResult.Failed("更新源没有提供安装包地址")) }
            return
        }
        cancelled = false
        val appContext = context.applicationContext
        executor.execute {
            val directory = File(appContext.cacheDir, "updates").apply { mkdirs() }
            val target = File(directory, safeFileName(info))
            val part = File(directory, target.name + ".part")
            var connection: HttpURLConnection? = null
            var success = false
            try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Aster-Android/${info.version}")
                    setRequestProperty("Accept", "application/vnd.android.package-archive,application/octet-stream,*/*")
                }
                val code = connection.responseCode
                if (code !in 200..299) {
                    throw IOException("下载失败（HTTP $code）")
                }
                val total = connection.getHeaderField("Content-Length")?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                val digest = MessageDigest.getInstance("SHA-256")
                var done = 0L
                val started = System.currentTimeMillis()
                var lastReport = 0L
                part.outputStream().use { output ->
                    connection.inputStream.use { input ->
                        val buffer = ByteArray(CHUNK_SIZE)
                        while (true) {
                            if (cancelled) throw CancelledException()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            done += read
                            val now = System.currentTimeMillis()
                            if (now - lastReport >= 220L) {
                                lastReport = now
                                val speed = if (now > started) done * 1000L / max(1L, now - started) else 0L
                                val progress = UpdateDownloadProgress(done, total, speed)
                                main.post { onProgress(progress) }
                            }
                        }
                    }
                }
                if (cancelled) throw CancelledException()
                val actualSha = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
                val expected = info.sha256.trim().lowercase(Locale.ROOT)
                if (expected.isNotEmpty() && expected != actualSha) {
                    throw IOException("更新包校验失败，请重试")
                }
                if (done <= 0L) {
                    throw IOException("更新包为空")
                }
                if (target.exists() && !target.delete()) {
                    throw IOException("无法清理旧更新包")
                }
                if (!part.renameTo(target)) {
                    part.copyTo(target, overwrite = true)
                    part.delete()
                }
                success = true
                main.post { onResult(UpdateDownloadResult.Success(target)) }
            } catch (_: CancelledException) {
                main.post { onResult(UpdateDownloadResult.Cancelled) }
            } catch (error: Exception) {
                Log.w(TAG, "update download failed", error)
                main.post {
                    onResult(UpdateDownloadResult.Failed(error.message ?: "下载更新失败"))
                }
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Exception) {
                    // ignore
                }
                if (!success) {
                    try {
                        part.delete()
                    } catch (_: Exception) {
                        // ignore
                    }
                }
            }
        }
    }

    private fun safeFileName(info: UpdateInfo): String {
        val raw = info.assetName.ifBlank { "Aster-${info.version}.apk" }
        val cleaned = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_', '.')
        val name = cleaned.ifBlank { "Aster-${info.version.replace(Regex("[^0-9A-Za-z._-]"), "_")}.apk" }
        return if (name.lowercase(Locale.ROOT).endsWith(".apk")) name else "$name.apk"
    }

    private class CancelledException : IOException("已取消更新下载")
}
