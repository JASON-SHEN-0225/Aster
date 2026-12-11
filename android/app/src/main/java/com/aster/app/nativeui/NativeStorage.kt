package com.aster.app.nativeui

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.aster.app.DownloadNames
import java.io.File

data class SavedFile(
    val uri: Uri?,
    val displayName: String,
    val location: String,
    val mime: String,
    val isPublic: Boolean,
)

/**
 * 接收文件落盘：优先公共 Downloads/Aster（Android 10+ 走 MediaStore），
 * 旧系统没有存储权限时退回应用专属外部下载目录，界面会显示完整位置。
 */
object NativeStorage {

    fun saveDownloads(context: Context, name: String, mime: String, source: File): SavedFile {
        val safeMime = mime.ifBlank { inferMime(name) }
        return if (Build.VERSION.SDK_INT >= 29) {
            saveToMediaStore(context, name, safeMime, source)
        } else {
            saveLegacy(context, name, safeMime, source)
        }
    }

    private fun saveToMediaStore(context: Context, name: String, mime: String, source: File): SavedFile {
        val resolver = context.contentResolver
        val unique = DownloadNames.uniqueName(context, name)
        val uri = DownloadNames.newMediaStoreEntry(resolver, unique, mime)
            ?: return saveLegacy(context, name, mime, source)
        try {
            resolver.openOutputStream(uri)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output, 256 * 1024) }
            } ?: throw IllegalStateException("无法写入下载目录")
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, values, null, null)
            return SavedFile(uri, unique, "下载/Aster/$unique", mime, isPublic = true)
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            return saveLegacy(context, name, mime, source)
        }
    }

    @Suppress("DEPRECATION")
    private fun saveLegacy(context: Context, name: String, mime: String, source: File): SavedFile {
        val safeName = DownloadNames.sanitize(name).ifBlank { "aster-file" }
        val publicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val canWritePublic = Build.VERSION.SDK_INT < 29 &&
            context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        val directory = if (canWritePublic) {
            File(publicDir, "Aster")
        } else {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        }
        directory.mkdirs()
        val target = DownloadNames.uniqueFile(directory, safeName)
        source.inputStream().use { input -> target.outputStream().use { output -> input.copyTo(output, 256 * 1024) } }
        if (canWritePublic) {
            android.media.MediaScannerConnection.scanFile(
                context,
                arrayOf(target.absolutePath),
                arrayOf(mime),
                null,
            )
        }
        val label = if (canWritePublic) "下载/Aster/${target.name}" else "应用下载目录/${target.name}"
        val uri = runCatching {
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                target,
            )
        }.getOrNull()
        return SavedFile(uri, target.name, label, mime, isPublic = canWritePublic)
    }

    fun partFile(context: Context, offerId: String, fileId: String): File {
        val directory = File(context.cacheDir, "receives").apply { mkdirs() }
        val safeOffer = offerId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val safeFile = fileId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(directory, "$safeOffer-$safeFile.part")
    }

    fun openUriInput(context: Context, uri: Uri, offset: Long): java.io.InputStream {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw java.io.IOException("无法读取这个文件")
        var remaining = offset
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                if (input.read() < 0) throw java.io.IOException("文件长度比上报的更短")
                remaining -= 1
            }
        }
        return input
    }
}
