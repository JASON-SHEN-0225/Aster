package com.aster.app.nativeui

import android.content.Context
import android.util.Base64
import android.util.Log
import com.aster.app.AddressParser
import com.aster.app.Endpoint
import com.aster.app.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager

/** 服务器返回的错误。code 为 HTTP 状态码，body 保留原始 JSON 以便读取 received 之类字段。 */
class ApiException(
    val code: Int,
    val body: String,
    override val message: String,
) : IOException(message)

/** 用户在原生界面里还没信任这台电脑的 HTTPS 证书。 */
class CertTrustRequired(
    val info: CertInfo,
) : IOException("需要先确认电脑的 HTTPS 证书")

data class CertInfo(
    val derBase64: String,
    val fingerprint: String,
    val subject: String,
    val issuer: String,
    val notAfter: String,
)

data class PairSession(
    val token: String,
    val webId: String,
    val webName: String,
    val state: NativeServerState,
)

data class CreateSessionResult(
    val sessionId: String,
    val sessionToken: String,
    val fileTokens: Map<String, String>,
    val resume: Map<String, Long>,
    val offerId: String,
)

data class UploadOutcome(val received: Long, val total: Long)

data class DownloadOutcome(
    val bytes: Long,
    val total: Long,
    val fileName: String,
    val mime: String,
    val resumed: Boolean,
)

/**
 * 原生端网络层：HttpURLConnection + org.json，不引入额外网络库。
 * HTTPS 只信任用户确认过 SHA-256 指纹的证书（证书固定），不做无条件放行。
 */
class NativeApi(private val context: Context, private val prefs: Prefs) {

    private val userAgent: String by lazy {
        val versionName = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (_: Exception) {
            "3.1.1"
        }
        "Aster-Android/$versionName (Android ${android.os.Build.VERSION.RELEASE})"
    }

    // ------------------------------------------------------------------ 配对

    suspend fun pair(endpoint: Endpoint, code: String, name: String): PairSession = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("code", code.trim())
            put("name", name.trim())
            put("ua", userAgent)
            put("client", "apk")
        }
        val response = executeJson(endpoint, "/api/v1/web/pair", "POST", null, body, readTimeout = 20_000)
        val token = response.optString("token", "")
        val webId = response.optString("web_id", "")
        if (token.isBlank() || webId.isBlank()) {
            throw ApiException(500, response.toString(), "电脑没有返回配对凭证")
        }
        val web = response.optJSONObject("web")
        val state = response.optJSONObject("state")
        PairSession(
            token = token,
            webId = webId,
            webName = web?.optString("name", name).orEmpty().ifBlank { name },
            state = if (state != null) parseServerState(state) else NativeServerState(
                version = "", protocol = "", serverTime = 0,
                device = NativeDeviceInfo("", "", "", ""), web = null,
                offers = emptyList(), transfers = emptyList(), history = emptyList(),
                texts = emptyList(), httpUrl = "", httpsUrl = "",
                pairingEnabled = false, downloadDir = "", autoAccept = false, activeCount = 0,
            ),
        )
    }

    suspend fun state(endpoint: Endpoint, token: String): NativeServerState = withContext(Dispatchers.IO) {
        val response = executeJson(endpoint, "/api/v1/web/state", "GET", token, null, readTimeout = 12_000)
        parseServerState(response)
    }

    // ------------------------------------------------------------------ 发送

    suspend fun createSession(
        endpoint: Endpoint,
        token: String,
        files: List<OutgoingMeta>,
        text: String,
    ): CreateSessionResult = withContext(Dispatchers.IO) {
        val array = JSONArray()
        for (file in files) {
            array.put(
                JSONObject().apply {
                    put("id", file.id)
                    put("name", file.name)
                    put("rel_path", file.relPath.ifBlank { file.name })
                    put("size", file.size)
                },
            )
        }
        val body = JSONObject().apply {
            put("files", array)
            put("text", text)
            put("ua", userAgent)
        }
        val response = executeJson(endpoint, "/api/v1/web/request", "POST", token, body, readTimeout = 25_000)
        val sessionId = response.optString("session_id", "")
        val sessionToken = response.optString("session_token", "")
        if (sessionId.isBlank()) throw ApiException(500, response.toString(), "电脑没有创建传输会话")
        val tokens = HashMap<String, String>()
        response.optJSONObject("tokens")?.let { objectTokens ->
            val keys = objectTokens.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                tokens[key] = objectTokens.optString(key, "")
            }
        }
        val resume = HashMap<String, Long>()
        response.optJSONObject("resume")?.let { objectResume ->
            val keys = objectResume.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                resume[key] = objectResume.optLong(key, 0L)
            }
        }
        CreateSessionResult(
            sessionId = sessionId,
            sessionToken = sessionToken,
            fileTokens = tokens,
            resume = resume,
            offerId = response.optString("offer_id", ""),
        )
    }

    /**
     * 上传单个文件的某个区间。返回服务器累计已收字节。
     * [openStream] 必须把流定位到 [offset]；[onConnection] 用于取消时断开连接。
     */
    suspend fun upload(
        endpoint: Endpoint,
        webToken: String,
        sessionId: String,
        fileId: String,
        fileToken: String,
        offset: Long,
        totalSize: Long,
        openStream: (Long) -> InputStream,
        onProgress: (Long) -> Unit,
        onConnection: (HttpURLConnection?) -> Unit,
        isCancelled: () -> Boolean,
    ): UploadOutcome = withContext(Dispatchers.IO) {
        val length = (totalSize - offset).coerceAtLeast(0L)
        if (length <= 0L) return@withContext UploadOutcome(offset, totalSize)
        val path = "/api/v1/transfer/upload"
        val query = buildQuery(
            "session_id" to sessionId,
            "file_id" to fileId,
            "token" to fileToken,
            "offset" to offset.toString(),
        )
        val connection = open(endpoint, path + query, "POST", webToken, readTimeout = 60_000)
        onConnection(connection)
        try {
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(length)
            connection.setRequestProperty("Content-Type", "application/octet-stream")
            var written = 0L
            connection.outputStream.use { output ->
                openStream(offset).use { input ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (written < length) {
                        if (isCancelled()) throw IOException("已取消")
                        val wanted = minOf(buffer.size.toLong(), length - written).toInt()
                        val read = input.read(buffer, 0, wanted)
                        if (read < 0) throw IOException("文件在发送过程中变短了")
                        output.write(buffer, 0, read)
                        written += read
                        onProgress(offset + written)
                    }
                }
                output.flush()
            }
            val code = connection.responseCode
            val body = readBody(connection)
            if (code !in 200..299) {
                throw ApiException(code, body, errorMessage(body, "上传失败（HTTP $code）"))
            }
            val json = runCatching { JSONObject(body) }.getOrNull()
            UploadOutcome(json?.optLong("received", totalSize) ?: totalSize, totalSize)
        } finally {
            onConnection(null)
        }
    }

    suspend fun complete(
        endpoint: Endpoint,
        webToken: String,
        sessionId: String,
        fileId: String,
        fileToken: String,
    ) = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("session_id", sessionId)
            put("file_id", fileId)
            put("token", fileToken)
        }
        executeJson(endpoint, "/api/v1/transfer/complete", "POST", webToken, body, readTimeout = 60_000)
    }

    suspend fun sendText(endpoint: Endpoint, webToken: String, text: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().apply { put("text", text) }
        executeJson(endpoint, "/api/v1/web/text", "POST", webToken, body, readTimeout = 15_000)
    }

    suspend fun findUploadedBytes(endpoint: Endpoint, webToken: String, fileId: String): Long =
        withContext(Dispatchers.IO) {
            val state = parseServerState(executeJson(endpoint, "/api/v1/web/state", "GET", webToken, null))
            state.offers.asSequence().flatMap { it.files.asSequence() }
                .firstOrNull { it.id == fileId }?.sent ?: 0L
        }

    // ------------------------------------------------------------------ 接收

    suspend fun respondOffer(endpoint: Endpoint, webToken: String, offerId: String, accept: Boolean) =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply { put("accept", accept) }
            executeJson(
                endpoint,
                "/api/v1/web/offers/${enc(offerId)}/respond",
                "POST",
                webToken,
                body,
                readTimeout = 20_000,
            )
        }

    suspend fun download(
        endpoint: Endpoint,
        webToken: String,
        offerId: String,
        fileId: String,
        fallbackName: String,
        offset: Long,
        openSink: (Boolean) -> OutputStream,
        onProgress: (Long) -> Unit,
        onConnection: (HttpURLConnection?) -> Unit,
        isCancelled: () -> Boolean,
    ): DownloadOutcome = withContext(Dispatchers.IO) {
        val path = "/api/v1/web/offers/${enc(offerId)}/files/${enc(fileId)}/download"
        val query = buildQuery("token" to webToken)
        val connection = open(endpoint, path + query, "GET", webToken, readTimeout = 60_000)
        onConnection(connection)
        try {
            if (offset > 0L) connection.setRequestProperty("Range", "bytes=$offset-")
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_UNAUTHORIZED || code == HttpURLConnection.HTTP_FORBIDDEN) {
                val body = readBody(connection)
                throw ApiException(code, body, errorMessage(body, "没有权限下载这个文件"))
            }
            if (code == 416) {
                connection.disconnect()
                throw ApiException(code, "", "本地已有的片段无法续传，重新下载")
            }
            if (code !in 200..299) {
                val body = readBody(connection)
                throw ApiException(code, body, errorMessage(body, "下载失败（HTTP $code）"))
            }
            val resumed = code == HttpURLConnection.HTTP_PARTIAL
            val contentLength = connection.getHeaderField("Content-Length")?.toLongOrNull() ?: -1L
            val total = if (resumed) offset + contentLength.coerceAtLeast(0L) else contentLength.coerceAtLeast(0L)
            val disposition = connection.getHeaderField("Content-Disposition")
            val fileName = com.aster.app.DownloadNames.fromDisposition(disposition)
                ?.takeIf { it.isNotBlank() } ?: fallbackName
            val mime = connection.contentType?.substringBefore(';')?.trim().orEmpty()
                .ifBlank { inferMime(fileName) }
            var received = if (resumed) offset else 0L
            connection.inputStream.use { input ->
                openSink(resumed).use { sink ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        if (isCancelled()) throw IOException("已取消")
                        val read = input.read(buffer)
                        if (read < 0) break
                        sink.write(buffer, 0, read)
                        received += read
                        onProgress(received)
                    }
                }
            }
            DownloadOutcome(
                bytes = received,
                total = if (total > 0) total else received,
                fileName = fileName,
                mime = mime,
                resumed = resumed,
            )
        } finally {
            onConnection(null)
        }
    }

    suspend fun cancelOfferDownload(endpoint: Endpoint, webToken: String, offerId: String) =
        withContext(Dispatchers.IO) {
            executeJson(
                endpoint,
                "/api/v1/web/offers/${enc(offerId)}/cancel",
                "POST",
                webToken,
                JSONObject(),
                readTimeout = 8_000,
            )
        }

    // ------------------------------------------------------------------ 取消 / 改名

    suspend fun cancelTransfer(endpoint: Endpoint, webToken: String, transferId: String) =
        withContext(Dispatchers.IO) {
            executeJson(
                endpoint,
                "/api/v1/web/transfers/${enc(transferId)}/cancel",
                "POST",
                webToken,
                JSONObject(),
                readTimeout = 10_000,
            )
        }

    suspend fun cancelAll(endpoint: Endpoint, webToken: String) = withContext(Dispatchers.IO) {
        executeJson(endpoint, "/api/v1/web/transfers/cancel-all", "POST", webToken, JSONObject(), readTimeout = 10_000)
    }

    suspend fun deleteHistory(endpoint: Endpoint, webToken: String, entryId: String) =
        withContext(Dispatchers.IO) {
            executeJson(
                endpoint,
                "/api/v1/history/${enc(entryId)}",
                "DELETE",
                webToken,
                JSONObject(),
                readTimeout = 10_000,
            )
        }

    suspend fun clearHistory(endpoint: Endpoint, webToken: String) =
        withContext(Dispatchers.IO) {
            executeJson(
                endpoint,
                "/api/v1/history",
                "DELETE",
                webToken,
                JSONObject(),
                readTimeout = 10_000,
            )
        }

    suspend fun rename(endpoint: Endpoint, webToken: String, name: String): String =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply { put("name", name) }
            val response = executeJson(endpoint, "/api/v1/web/name", "POST", webToken, body, readTimeout = 10_000)
            response.optJSONObject("web")?.optString("name", name)?.ifBlank { name } ?: name
        }

    // ------------------------------------------------------------------ HTTPS

    suspend fun probeCertificate(endpoint: Endpoint): CertInfo = withContext(Dispatchers.IO) {
        var captured: X509Certificate? = null
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                captured = chain?.firstOrNull()
            }
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, arrayOf(trustAll), SecureRandom())
        val socket = sslContext.socketFactory.createSocket() as SSLSocket
        try {
            socket.connect(InetSocketAddress(endpoint.host, endpoint.port), 8_000)
            socket.soTimeout = 8_000
            try {
                val parameters = socket.sslParameters
                if (endpoint.host.isNotBlank()) {
                    runCatching { parameters.serverNames = listOf(SNIHostName(endpoint.host)) }
                }
                socket.sslParameters = parameters
            } catch (_: Exception) {
                // SNI 对 IP 字面量不适用，忽略。
            }
            socket.startHandshake()
            val certificate = captured ?: throw IOException("电脑没有返回 TLS 证书")
            val digest = MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
            val fingerprint = digest.joinToString(":") { String.format(Locale.US, "%02X", it) }
            CertInfo(
                derBase64 = Base64.encodeToString(certificate.encoded, Base64.NO_WRAP),
                fingerprint = fingerprint,
                subject = certificate.subjectDN.name,
                issuer = certificate.issuerDN.name,
                notAfter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    .format(Date(certificate.notAfter.time)),
            )
        } finally {
            runCatching { socket.close() }
        }
    }

    // ------------------------------------------------------------------ 底层

    private fun executeJson(
        endpoint: Endpoint,
        path: String,
        method: String,
        token: String?,
        body: JSONObject?,
        connectTimeout: Int = 10_000,
        readTimeout: Int = 20_000,
    ): JSONObject {
        val connection = open(endpoint, path, method, token, connectTimeout, readTimeout)
        try {
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                val bytes = body.toString().toByteArray(Charsets.UTF_8)
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            val code = connection.responseCode
            val text = readBody(connection)
            if (code !in 200..299) {
                throw ApiException(code, text, errorMessage(text, "电脑返回 HTTP $code"))
            }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun open(
        endpoint: Endpoint,
        path: String,
        method: String,
        token: String?,
        connectTimeout: Int = 8_000,
        readTimeout: Int = 20_000,
    ): HttpURLConnection {
        val url = URL(endpoint.origin() + path)
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = connectTimeout
        connection.readTimeout = readTimeout
        connection.requestMethod = method
        connection.instanceFollowRedirects = true
        connection.useCaches = false
        connection.setRequestProperty("User-Agent", userAgent)
        connection.setRequestProperty("Accept", "application/json, application/octet-stream, */*")
        if (!token.isNullOrBlank()) {
            connection.setRequestProperty("X-Aster-Web-Token", token)
            connection.setRequestProperty("X-Aster-Token", token)
        }
        if (connection is HttpsURLConnection) configurePinnedTls(connection, endpoint)
        return connection
    }

    private fun configurePinnedTls(connection: HttpsURLConnection, endpoint: Endpoint) {
        val key = endpoint.origin()
        val approved = prefs.approvedCertificate(key)
            ?: throw CertTrustRequired(probeCertificateBlocking(endpoint, key))
        val der = try {
            Base64.decode(approved, Base64.NO_WRAP)
        } catch (_: Exception) {
            throw IOException("已信任的 HTTPS 证书数据损坏，请重新连接")
        }
        val pin = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val leaf = chain?.firstOrNull() ?: throw CertificateException("电脑没有提供证书")
                if (!MessageDigest.isEqual(leaf.encoded, der)) {
                    throw CertificateException("HTTPS 证书与已信任的指纹不一致")
                }
            }
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val context = SSLContext.getInstance("TLS")
        context.init(null, arrayOf(pin), SecureRandom())
        connection.sslSocketFactory = context.socketFactory
        // 证书本身已经由上面的指纹固定校验；局域网自签证书通常没有 IP SAN。
        connection.hostnameVerifier = HostnameVerifier { _, _ -> true }
    }

    private fun probeCertificateBlocking(endpoint: Endpoint, key: String): CertInfo {
        throw CertTrustRequired(
            CertInfo(
                derBase64 = "",
                fingerprint = prefs.approvedFingerprint(key).orEmpty(),
                subject = "",
                issuer = "",
                notAfter = "",
            ),
        )
    }

    private fun readBody(connection: HttpURLConnection): String {
        val stream = try {
            connection.inputStream
        } catch (_: Exception) {
            connection.errorStream
        } ?: return ""
        return stream.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                output.write(buffer, 0, read)
                if (output.size() > MAX_RESPONSE) break
            }
            output.toString(Charsets.UTF_8.name())
        }
    }

    private fun errorMessage(body: String, fallback: String): String {
        if (body.isBlank()) return fallback
        return try {
            val json = JSONObject(body)
            json.optString("error", "").ifBlank {
                json.optString("message", "")
            }.ifBlank { fallback }
        } catch (_: Exception) {
            fallback
        }
    }

    companion object {
        private const val TAG = "AsterNativeApi"
        private const val BUFFER_SIZE = 128 * 1024
        private const val MAX_RESPONSE = 4 * 1024 * 1024

        fun friendlyError(error: Throwable): String = when (error) {
            is ApiException -> when (error.code) {
                403 -> error.message.ifBlank { "配对码不正确，或电脑上已关闭配对" }
                404 -> "电脑上的 Aster 版本不支持这个功能，请先更新电脑端"
                409 -> error.message.ifBlank { "传输状态已变化，请重试" }
                else -> error.message
            }
            is CertTrustRequired -> "需要确认电脑的 HTTPS 证书"
            is UnknownHostException -> "找不到这台电脑，确认手机和电脑在同一个 Wi-Fi"
            is ConnectException -> "电脑拒绝连接，Aster 可能没有启动"
            is SocketTimeoutException -> "电脑响应超时，请检查网络后重试"
            is SSLException -> "HTTPS 证书校验失败：${error.message ?: "证书不受信任"}"
            is IOException -> error.message ?: "网络连接中断"
            else -> error.message ?: "发生未知错误"
        }

        private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

        private fun buildQuery(vararg pairs: Pair<String, String>): String =
            pairs.joinToString("&") { (key, value) -> "$key=${enc(value)}" }.let { if (it.isBlank()) "" else "?$it" }

        fun defaultAddressHint(): String =
            "例如 ${"192.168.1.10"}:${AddressParser.DEFAULT_HTTP_PORT}"
    }
}

data class OutgoingMeta(val id: String, val name: String, val relPath: String, val size: Long)
