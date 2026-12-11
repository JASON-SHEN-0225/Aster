package com.aster.app.nativeui

import com.aster.app.ByteFormat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 电脑端返回的一台文件/文本。 */
data class NativeFile(
    val id: String,
    val name: String,
    val relPath: String,
    val size: Long,
    val sent: Long,
    val status: String,
    val url: String,
)

data class NativeOffer(
    val id: String,
    val kind: String,
    val status: String,
    val text: String,
    val files: List<NativeFile>,
    val created: Long,
    val updated: Long,
    val totalBytes: Long,
    val doneBytes: Long,
    val transferStatus: String,
    val speed: Long,
    val eta: Double?,
) {
    val isText: Boolean get() = kind == "text"
    val canAccept: Boolean get() = status == "pending"
    val isActive: Boolean
        get() = status == "accepted" || status == "downloading" || transferStatus == "active"
    val isDone: Boolean get() = status == "completed"
    val isRejected: Boolean get() = status == "rejected" || status == "cancelled" || status == "expired"
}

data class NativeTransferItem(
    val id: String,
    val direction: String,
    val via: String,
    val peerAlias: String,
    val peerDevice: String,
    val status: String,
    val files: List<NativeFile>,
    val text: String,
    val created: Long,
    val startedAt: Long,
    val updatedAt: Long,
    val totalBytes: Long,
    val doneBytes: Long,
    val speed: Long,
    val eta: Double?,
    val error: String,
) {
    val isOutgoing: Boolean get() = direction == "out"
    val isActive: Boolean get() = status in setOf("waiting", "active", "verifying", "pending")
    val title: String
        get() = when {
            files.isNotEmpty() -> if (files.size == 1) files[0].name else "${files.size} 个文件"
            text.isNotBlank() -> "文本"
            else -> "传输"
        }
    val progress: Float?
        get() = if (totalBytes > 0) (doneBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
}

data class NativeHistoryItem(
    val id: String,
    val kind: String,
    val direction: String,
    val peerAlias: String,
    val status: String,
    val files: List<NativeFile>,
    val text: String,
    val via: String,
    val startedAt: Long,
    val finishedAt: Long,
    val totalBytes: Long,
    val error: String,
) {
    val isOutgoing: Boolean get() = direction == "out"
    val title: String
        get() = when {
            files.isNotEmpty() -> if (files.size == 1) files[0].name else "${files.size} 个文件"
            text.isNotBlank() -> text.lineSequence().firstOrNull().orEmpty().take(60)
            else -> "记录"
        }
}

data class NativeTextItem(
    val id: String,
    val text: String,
    val created: Long,
    val source: String,
    val via: String,
)

data class NativeWebSession(
    val id: String,
    val name: String,
    val client: String,
    val online: Boolean,
    val paired: Boolean,
)

data class NativeDeviceInfo(
    val alias: String,
    val version: String,
    val platform: String,
    val hostname: String,
)

data class NativePeer(
    val id: String,
    val alias: String,
    val device: String,
    val client: String,
    val version: String,
    val ip: String,
    val online: Boolean,
)

data class NativeServerState(
    val version: String,
    val protocol: String,
    val serverTime: Long,
    val device: NativeDeviceInfo,
    val web: NativeWebSession?,
    val offers: List<NativeOffer>,
    val transfers: List<NativeTransferItem>,
    val history: List<NativeHistoryItem>,
    val texts: List<NativeTextItem>,
    val httpUrl: String,
    val httpsUrl: String,
    val pairingEnabled: Boolean,
    val downloadDir: String,
    val autoAccept: Boolean,
    val activeCount: Int,
    val updatedAt: Long = System.currentTimeMillis(),
)

// --------------------------------------------------------------------- JSON

internal fun JSONObject.optStringOrNull(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val value = optString(key, "")
    return value.takeIf { it.isNotBlank() }
}

private fun JSONObject.optBooleanDefault(key: String, fallback: Boolean): Boolean {
    if (!has(key) || isNull(key)) return fallback
    return optBoolean(key, fallback)
}

internal fun JSONObject.optTimestamp(key: String): Long {
    if (!has(key) || isNull(key)) return 0L
    val raw = opt(key)
    return when (raw) {
        is Number -> normalizeEpoch(raw.toDouble())
        is String -> {
            val numeric = raw.toDoubleOrNull()
            if (numeric != null) normalizeEpoch(numeric) else parseIsoTime(raw)
        }
        else -> 0L
    }
}

private fun normalizeEpoch(value: Double): Long {
    if (value <= 0.0) return 0L
    return if (value > 10_000_000_000.0) value.toLong() else (value * 1000.0).toLong()
}

private fun parseIsoTime(raw: String): Long {
    val formats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd HH:mm:ss",
    )
    for (pattern in formats) {
        try {
            return SimpleDateFormat(pattern, Locale.US).parse(raw)?.time ?: 0L
        } catch (_: Exception) {
            // try next
        }
    }
    return 0L
}

internal fun parseFiles(array: JSONArray?): List<NativeFile> {
    if (array == null) return emptyList()
    val result = ArrayList<NativeFile>(array.length())
    for (index in 0 until array.length()) {
        val item = array.optJSONObject(index) ?: continue
        val name = item.optString("name", "未命名")
        result += NativeFile(
            id = item.optString("id", ""),
            name = name,
            relPath = item.optString("rel_path", name),
            size = item.optLong("size", 0L),
            sent = item.optLong("sent", 0L),
            status = item.optString("status", "pending"),
            url = item.optString("url", ""),
        )
    }
    return result
}

internal fun parseOffer(item: JSONObject): NativeOffer {
    val files = parseFiles(item.optJSONArray("files"))
    return NativeOffer(
        id = item.optString("id", ""),
        kind = item.optString("kind", if (files.isEmpty()) "text" else "files"),
        status = item.optString("status", "pending"),
        text = item.optString("text", ""),
        files = files,
        created = item.optTimestamp("created"),
        updated = item.optTimestamp("updated"),
        totalBytes = item.optLong("total_bytes", files.sumOf { it.size }),
        doneBytes = item.optLong("done_bytes", files.sumOf { it.sent }),
        transferStatus = item.optString("transfer_status", ""),
        speed = item.optLong("speed", 0L),
        eta = item.optDouble("eta", -1.0).takeIf { it >= 0.0 },
    )
}

internal fun parseTransfer(item: JSONObject): NativeTransferItem {
    val files = parseFiles(item.optJSONArray("files"))
    val total = item.optLong("total", files.sumOf { it.size })
    val done = item.optLong("done", files.sumOf { it.sent })
    val peer = item.optJSONObject("peer")
    return NativeTransferItem(
        id = item.optString("id", ""),
        direction = item.optString("direction", ""),
        via = item.optString("via", ""),
        peerAlias = peer?.optString("alias", "") ?: "",
        peerDevice = peer?.optString("device", "") ?: "",
        status = item.optString("status", ""),
        files = files,
        text = item.optString("text", ""),
        created = item.optTimestamp("created"),
        startedAt = item.optTimestamp("started_at"),
        updatedAt = item.optTimestamp("updated"),
        totalBytes = total,
        doneBytes = done,
        speed = item.optLong("speed", 0L),
        eta = item.optDouble("eta", -1.0).takeIf { it >= 0.0 },
        error = item.optString("error", ""),
    )
}

internal fun parseHistory(item: JSONObject): NativeHistoryItem {
    val peer = item.optJSONObject("peer")
    return NativeHistoryItem(
        id = item.optString("id", ""),
        kind = item.optString("kind", ""),
        direction = item.optString("direction", ""),
        peerAlias = peer?.optString("alias", "") ?: "",
        status = item.optString("status", ""),
        files = parseFiles(item.optJSONArray("files")),
        text = item.optString("text", ""),
        via = item.optString("via", ""),
        startedAt = item.optTimestamp("started_at"),
        finishedAt = item.optTimestamp("finished_at"),
        totalBytes = item.optLong("total_bytes", 0L),
        error = item.optString("error", ""),
    )
}

internal fun parseText(item: JSONObject): NativeTextItem = NativeTextItem(
    id = item.optString("id", ""),
    text = item.optString("text", ""),
    created = item.optTimestamp("created"),
    source = item.optString("source", ""),
    via = item.optString("via", ""),
)

internal fun parseServerState(root: JSONObject): NativeServerState {
    val device = root.optJSONObject("device")
    val web = root.optJSONObject("web")
    val settings = root.optJSONObject("settings")
    val pairing = root.optJSONObject("pairing")
    val offers = ArrayList<NativeOffer>()
    root.optJSONArray("offers")?.let { array ->
        for (index in 0 until array.length()) array.optJSONObject(index)?.let { offers += parseOffer(it) }
    }
    val transfers = ArrayList<NativeTransferItem>()
    root.optJSONArray("transfers")?.let { array ->
        for (index in 0 until array.length()) array.optJSONObject(index)?.let { transfers += parseTransfer(it) }
    }
    val history = ArrayList<NativeHistoryItem>()
    root.optJSONArray("history")?.let { array ->
        for (index in 0 until array.length()) array.optJSONObject(index)?.let { history += parseHistory(it) }
    }
    val texts = ArrayList<NativeTextItem>()
    root.optJSONArray("texts")?.let { array ->
        for (index in 0 until array.length()) array.optJSONObject(index)?.let { texts += parseText(it) }
    }
    return NativeServerState(
        version = root.optString("version", ""),
        protocol = root.optString("protocol", ""),
        serverTime = root.optTimestamp("server_time"),
        device = NativeDeviceInfo(
            alias = device?.optString("alias", "") ?: "",
            version = device?.optString("version", "") ?: "",
            platform = device?.optString("platform", "") ?: "",
            hostname = device?.optString("hostname", "") ?: "",
        ),
        web = web?.let {
            NativeWebSession(
                id = it.optString("id", ""),
                name = it.optString("name", ""),
                client = it.optString("client", ""),
                online = it.optBoolean("online", true),
                paired = it.optBoolean("paired", true),
            )
        },
        offers = offers,
        transfers = transfers,
        history = history,
        texts = texts,
        httpUrl = root.optString("http_url", ""),
        httpsUrl = root.optString("https_url", ""),
        pairingEnabled = pairing?.optBoolean("enabled", false)
            ?: settings?.optBoolean("web_pairing", false) ?: false,
        downloadDir = settings?.optString("download_dir", "") ?: "",
        autoAccept = settings?.optBoolean("auto_accept", false) ?: false,
        activeCount = transfers.count { it.isActive } + offers.count { it.isActive },
    )
}

// ------------------------------------------------------------------ display

internal fun formatBytes(value: Long): String = ByteFormat.bytes(value)

internal fun formatSpeed(value: Long): String = if (value > 0) ByteFormat.speed(value) else ""

internal fun formatClock(millis: Long): String {
    if (millis <= 0L) return ""
    return try {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
    } catch (_: Exception) {
        ""
    }
}

internal fun formatRelative(millis: Long): String {
    if (millis <= 0L) return ""
    val diff = System.currentTimeMillis() - millis
    return when {
        diff < 60_000 -> "刚刚"
        diff < 3_600_000 -> "${diff / 60_000} 分钟前"
        diff < 86_400_000 -> "${diff / 3_600_000} 小时前"
        else -> formatClock(millis)
    }
}

internal fun inferMime(name: String): String {
    val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return when (extension) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "heic" -> "image/heic"
        "mp4" -> "video/mp4"
        "mov" -> "video/quicktime"
        "mkv" -> "video/x-matroska"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "wav" -> "audio/wav"
        "flac" -> "audio/flac"
        "pdf" -> "application/pdf"
        "zip" -> "application/zip"
        "apk" -> "application/vnd.android.package-archive"
        "txt", "md", "log" -> "text/plain"
        "json" -> "application/json"
        else -> "application/octet-stream"
    }
}
