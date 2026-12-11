package com.aster.app.nativeui

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import com.aster.app.SharedInbox
import java.io.File

/** 系统分享入口：先把内容安全复制到 SharedInbox，再交给发送页或连接页。 */
object NativeShare {

    data class Ingested(val files: Int, val texts: Int) {
        val total: Int get() = files + texts
    }

    fun ingest(context: Context, intent: Intent?, inbox: SharedInbox = SharedInbox(context.applicationContext)): Ingested {
        if (intent == null) return Ingested(0, 0)
        val uris = collectUris(intent)
        val texts = collectTexts(intent)
        Log.d("AsterShare", "action=${intent.action} type=${intent.type} uris=${uris.size} texts=${texts.size} text=${intent.getCharSequenceExtra(Intent.EXTRA_TEXT)} clip=${intent.clipData?.itemCount}")
        if (uris.isEmpty() && texts.isEmpty()) return Ingested(0, 0)
        val files = inbox.ingestUris(uris, intent.type)
        val textCount = inbox.ingestTexts(texts)
        return Ingested(files, textCount)
    }

    fun collectUris(intent: Intent): List<Uri> {
        val result = LinkedHashSet<Uri>()
        when (intent.action) {
            Intent.ACTION_SEND -> {
                streamUri(intent)?.let(result::add)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                streamUris(intent).forEach(result::add)
            }
            Intent.ACTION_VIEW -> {
                intent.data?.let { data ->
                    if (data.scheme == "content" || data.scheme == "file") result.add(data)
                }
            }
        }
        intent.clipData?.let { clip ->
            for (index in 0 until clip.itemCount) {
                clip.getItemAt(index)?.uri?.let(result::add)
            }
        }
        return result.filter { it.scheme == "content" || it.scheme == "file" }
    }

    fun collectTexts(intent: Intent): List<String> {
        if (intent.action != Intent.ACTION_SEND) return emptyList()
        // 微信等分享常常同时带一张缩略图 URI 和正文，不能因为有 URI 就丢掉正文。
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        return if (text.isNotEmpty()) listOf(text) else emptyList()
    }

    private fun streamUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    private fun streamUris(intent: Intent): List<Uri> {
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
    }

    fun displayName(context: Context, uri: Uri): String {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).name.ifBlank { "文件" }
        val cursor: Cursor? = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        }.getOrNull()
        cursor?.use {
            val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (it.moveToFirst() && index >= 0) {
                return it.getString(index).orEmpty().ifBlank { "文件" }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "文件" } ?: "文件"
    }

    fun size(context: Context, uri: Uri): Long {
        if (uri.scheme == "file") {
            val file = File(uri.path.orEmpty())
            if (file.isFile) return file.length()
        }
        val cursor: Cursor? = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
        }.getOrNull()
        cursor?.use {
            val index = it.getColumnIndex(OpenableColumns.SIZE)
            if (it.moveToFirst() && index >= 0 && !it.isNull(index)) {
                return it.getLong(index)
            }
        }
        return 0L
    }

    fun mime(context: Context, uri: Uri): String =
        runCatching { context.contentResolver.getType(uri) }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "application/octet-stream"
}
