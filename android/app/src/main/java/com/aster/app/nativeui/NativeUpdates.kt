package com.aster.app.nativeui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.aster.app.Prefs
import com.aster.app.UpdateCheckResult
import com.aster.app.UpdateChecker
import com.aster.app.UpdateDownloadProgress
import com.aster.app.UpdateDownloadResult
import com.aster.app.UpdateDownloader
import com.aster.app.UpdateInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

data class UpdateUiState(
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val info: UpdateInfo? = null,
    val upToDate: Boolean = false,
    val progress: UpdateDownloadProgress? = null,
    val readyFile: File? = null,
    val error: String? = null,
    val message: String? = null,
)

/** 复用 3.1.1 的 UpdateChecker / UpdateDownloader，只把状态接到 Compose。 */
class NativeUpdates(private val appContext: Context, private val prefs: Prefs) {

    private val _state = MutableStateFlow(UpdateUiState(readyFile = pendingFile()))
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun currentVersion(): String = try {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName.orEmpty()
    } catch (_: Exception) {
        "3.1.1"
    }

    fun refreshReadyFile() {
        _state.update { it.copy(readyFile = pendingFile()) }
    }

    fun check() {
        if (_state.value.checking || _state.value.downloading) return
        _state.update { it.copy(checking = true, error = null, message = null, upToDate = false) }
        UpdateChecker.check(currentVersion()) { result ->
            when (result) {
                is UpdateCheckResult.Available -> _state.update {
                    it.copy(checking = false, info = result.info, upToDate = false)
                }
                UpdateCheckResult.UpToDate -> _state.update {
                    it.copy(checking = false, info = null, upToDate = true, message = "已经是最新版本")
                }
                is UpdateCheckResult.Failed -> _state.update {
                    it.copy(checking = false, error = result.message)
                }
            }
        }
    }

    fun download() {
        val info = _state.value.info ?: return
        if (_state.value.downloading) return
        _state.update {
            it.copy(downloading = true, error = null, message = null, progress = null)
        }
        UpdateDownloader.download(
            appContext,
            info,
            onProgress = { progress -> _state.update { it.copy(progress = progress) } },
            onResult = { result ->
                when (result) {
                    is UpdateDownloadResult.Success -> {
                        prefs.savePendingUpdateApk(result.file.absolutePath)
                        _state.update {
                            it.copy(downloading = false, progress = null, readyFile = result.file, message = "安装包已下载")
                        }
                    }
                    is UpdateDownloadResult.Failed -> _state.update {
                        it.copy(downloading = false, progress = null, error = result.message)
                    }
                    UpdateDownloadResult.Cancelled -> _state.update {
                        it.copy(downloading = false, progress = null, message = "已取消下载")
                    }
                }
            },
        )
    }

    fun cancelDownload() {
        UpdateDownloader.cancel()
    }

    /** 按 3.1.1 的方式：先申请“安装未知应用”，有权限后用 FileProvider 拉起安装器。 */
    fun install(context: Context): String? {
        val file = _state.value.readyFile ?: pendingFile() ?: return "还没有下载好的更新安装包"
        if (!file.isFile) {
            prefs.savePendingUpdateApk(null)
            _state.update { it.copy(readyFile = null) }
            return "安装包已不存在，请重新下载"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !appContext.packageManager.canRequestPackageInstalls()
        ) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try {
                context.startActivity(intent)
                "已打开安装权限设置，允许后回来再点一次安装"
            } catch (_: Exception) {
                "无法打开安装权限设置，请在系统设置中允许安装应用"
            }
        }
        return try {
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            null
        } catch (error: Exception) {
            "无法启动安装器：${error.message ?: "未知错误"}"
        }
    }

    fun dismissMessage() {
        _state.update { it.copy(message = null) }
    }

    private fun pendingFile(): File? {
        val path = prefs.pendingUpdateApk() ?: return null
        val file = File(path)
        return if (file.isFile) file else null
    }
}
