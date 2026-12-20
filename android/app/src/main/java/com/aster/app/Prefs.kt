package com.aster.app

import android.content.Context

/**
 * 连接页与证书信任状态。只保存电脑地址、协议和已确认过的证书，不写死任何 IP。
 */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("aster_shell", Context.MODE_PRIVATE)

    fun endpoint(): Endpoint? {
        val host = sp.getString(KEY_HOST, null)?.takeIf { it.isNotBlank() } ?: return null
        val port = sp.getInt(KEY_PORT, 0).takeIf { it in 1..65535 } ?: return null
        val https = sp.getBoolean(KEY_HTTPS, false)
        return Endpoint(if (https) "https" else "http", host, port, null)
    }

    fun saveEndpoint(endpoint: Endpoint) {
        sp.edit()
            .putString(KEY_HOST, endpoint.host)
            .putInt(KEY_PORT, endpoint.port)
            .putBoolean(KEY_HTTPS, endpoint.isHttps)
            .apply()
    }

    fun approvedCertificate(key: String): String? = sp.getString("cert:$key", null)

    fun approvedFingerprint(key: String): String? = sp.getString("fingerprint:$key", null)

    fun approveCertificate(key: String, derBase64: String, fingerprintSha256: String) {
        sp.edit()
            .putString("cert:$key", derBase64)
            .putString("fingerprint:$key", fingerprintSha256)
            .apply()
    }

    fun forgetCertificate(key: String) {
        sp.edit()
            .remove("cert:$key")
            .remove("fingerprint:$key")
            .apply()
    }

    // ---------------------------------------------------------------- 设备名

    fun customDeviceName(): String? = sp.getString(KEY_DEVICE_NAME, null)

    fun saveCustomDeviceName(name: String) {
        sp.edit().putString(KEY_DEVICE_NAME, name).apply()
    }

    fun clearCustomDeviceName() {
        sp.edit().remove(KEY_DEVICE_NAME).apply()
    }

    fun fallbackDeviceName(): String? = sp.getString(KEY_DEVICE_FALLBACK, null)

    fun saveFallbackDeviceName(name: String) {
        sp.edit().putString(KEY_DEVICE_FALLBACK, name).apply()
    }

    // ---------------------------------------------------------------- 配对会话

    fun webToken(): String? = sp.getString(KEY_WEB_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun webId(): String? = sp.getString(KEY_WEB_ID, null)?.takeIf { it.isNotBlank() }

    fun webName(): String? = sp.getString(KEY_WEB_NAME, null)?.takeIf { it.isNotBlank() }

    fun saveWebSession(token: String, webId: String, name: String?) {
        sp.edit()
            .putString(KEY_WEB_TOKEN, token)
            .putString(KEY_WEB_ID, webId)
            .putString(KEY_WEB_NAME, name)
            .apply()
    }

    fun saveWebName(name: String) {
        sp.edit().putString(KEY_WEB_NAME, name).apply()
    }

    fun clearWebSession() {
        sp.edit()
            .remove(KEY_WEB_TOKEN)
            .remove(KEY_WEB_ID)
            .remove(KEY_WEB_NAME)
            .apply()
    }

    // ---------------------------------------------------------------- 原生界面

    fun themeMode(): String = sp.getString(KEY_THEME, "system") ?: "system"

    fun saveThemeMode(mode: String) {
        sp.edit().putString(KEY_THEME, mode).apply()
    }

    fun glassStrength(): Float = sp.getFloat(KEY_GLASS, 0.75f).coerceIn(0f, 1f)

    fun saveGlassStrength(value: Float) {
        sp.edit().putFloat(KEY_GLASS, value.coerceIn(0f, 1f)).apply()
    }

    fun pendingUpdateApk(): String? = sp.getString(KEY_PENDING_UPDATE, null)

    fun savePendingUpdateApk(path: String?) {
        sp.edit().putString(KEY_PENDING_UPDATE, path).apply()
    }

    fun pendingQueue(): String? = sp.getString(KEY_PENDING_QUEUE, null)

    fun savePendingQueue(json: String?) {
        sp.edit().putString(KEY_PENDING_QUEUE, json).apply()
    }

    fun inboxPromptPending(): Boolean = sp.getBoolean(KEY_INBOX_PROMPT, false)

    fun setInboxPromptPending(value: Boolean) {
        sp.edit().putBoolean(KEY_INBOX_PROMPT, value).apply()
    }

    companion object {
        private const val KEY_HOST = "last_host"
        private const val KEY_PORT = "last_port"
        private const val KEY_HTTPS = "last_https"
        private const val KEY_DEVICE_NAME = "device_name"
        private const val KEY_DEVICE_FALLBACK = "device_name_fallback"
        private const val KEY_WEB_TOKEN = "web_token"
        private const val KEY_WEB_ID = "web_id"
        private const val KEY_WEB_NAME = "web_name"
        private const val KEY_THEME = "native_theme"
        private const val KEY_GLASS = "glass_strength"
        private const val KEY_PENDING_UPDATE = "native_pending_apk"
        private const val KEY_PENDING_QUEUE = "native_pending_queue"
        private const val KEY_INBOX_PROMPT = "native_inbox_prompt"
    }
}
