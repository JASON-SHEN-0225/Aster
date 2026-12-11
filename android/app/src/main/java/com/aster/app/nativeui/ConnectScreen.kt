package com.aster.app.nativeui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aster.app.AddressParser
import com.aster.app.AddressResult
import com.aster.app.Endpoint
import kotlinx.coroutines.launch

@Composable
fun ConnectScreen(
    repo: NativeRepo,
    state: NativeUiState,
    scanPayload: ScanPayload?,
    onScanConsumed: () -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AsterTheme.colors
    var address by rememberSaveable { mutableStateOf(state.endpoint?.display().orEmpty()) }
    var code by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var trustPending by remember { mutableStateOf<Pair<Endpoint, CertInfo>?>(null) }
    val scope = rememberCoroutineScope()

    fun attempt(endpoint: Endpoint, pairCode: String) {
        if (busy) return
        scope.launch {
            busy = true
            localError = null
            when (val outcome = repo.pair(endpoint, pairCode)) {
                is PairOutcome.Success -> {
                    localError = null
                }
                is PairOutcome.TrustRequired -> {
                    trustPending = outcome.endpoint to outcome.certificate
                }
                is PairOutcome.Error -> {
                    localError = outcome.message
                }
            }
            busy = false
        }
    }

    fun connect() {
        val result = AddressParser.parse(address, preferHttps = false)
        val endpoint = when (result) {
            is AddressResult.Success -> result.endpoint
            is AddressResult.Error -> {
                localError = result.message
                return
            }
        }
        val effectiveCode = code.ifBlank { endpoint.pair.orEmpty() }
        if (effectiveCode.length != 6) {
            localError = "请输入电脑上显示的 6 位配对码"
            return
        }
        attempt(endpoint.copy(pair = null), effectiveCode)
    }

    LaunchedEffect(scanPayload) {
        val payload = scanPayload ?: return@LaunchedEffect
        address = payload.endpoint.display()
        if (!payload.code.isNullOrBlank()) code = payload.code
        localError = null
        onScanConsumed()
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(26.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StarStream(Modifier.size(58.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    "Aster",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                )
                Text(
                    "空气感 · 本地直连",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "把文件，轻轻\n放到电脑上。",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 40.sp),
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "同一局域网内直连，不经过云端。先连接你的电脑。",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(26.dp))

        GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
            Column {
                Text("连接电脑", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(18.dp))
                SectionLabel("电脑地址")
                Spacer(Modifier.height(8.dp))
                GlassTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        localError = null
                    },
                    placeholder = "192.168.1.8:47820",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                )
                Spacer(Modifier.height(16.dp))
                SectionLabel("配对码")
                Spacer(Modifier.height(8.dp))
                GlassTextField(
                    value = code,
                    onValueChange = { raw ->
                        code = raw.filter { it.isDigit() }.take(6)
                        localError = null
                    },
                    placeholder = "电脑上显示的 6 位数字",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { connect() }),
                )
                if (!localError.isNullOrBlank() || (!state.error.isNullOrBlank() && !busy)) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        localError ?: state.error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.danger,
                    )
                }
                Spacer(Modifier.height(18.dp))
                InkButton(
                    text = "连接电脑",
                    modifier = Modifier.fillMaxWidth(),
                    enabled = address.isNotBlank() && code.length == 6,
                    loading = busy,
                    onClick = { connect() },
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(1.dp)
                            .padding(end = 12.dp)
                            .then(
                                Modifier.androidxBackground(colors.hairline),
                            ),
                    )
                    Text("或", style = MaterialTheme.typography.labelSmall, color = colors.textFaint)
                    Spacer(Modifier.width(12.dp))
                    SoftButton(
                        text = "扫描二维码",
                        modifier = Modifier.weight(1.4f),
                        enabled = !busy,
                        onClick = onScan,
                    )
                }
            }
        }

        val inboxCount = state.inboxFiles + state.inboxTexts
        if (inboxCount > 0) {
            Spacer(Modifier.height(16.dp))
            GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill("待发送", tone = PillTone.Warning)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "有 $inboxCount 项系统分享暂存中，连接后会自动加入发送列表。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
            Column {
                Text("怎么连接", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                StepRow(1, "在电脑上打开 Aster，点「连接手机」")
                StepRow(2, "把电脑显示的地址和配对码填进来")
                StepRow(3, "也可以直接扫描电脑端的二维码")
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "文件不经过云端 · HTTPS 证书需你亲自确认",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textFaint,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
    }

    trustPending?.let { (endpoint, certificate) ->
        AlertDialog(
            onDismissRequest = { trustPending = null },
            containerColor = colors.cardStrong,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text("确认这台电脑", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            },
            text = {
                Column {
                    Text(
                        "这是第一次通过 HTTPS 连接 ${endpoint.display()}。请核对电脑上显示的证书指纹是否一致。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(14.dp))
                    SectionLabel("SHA-256 指纹")
                    Text(
                        certificate.fingerprint.chunked(2).joinToString(":").uppercase(),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                        ),
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "颁发给：${certificate.subject.ifBlank { "未知" }}\n签发者：${certificate.issuer.ifBlank { "未知" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        repo.approveCertificate(endpoint, certificate)
                        trustPending = null
                        attempt(endpoint, code.ifBlank { endpoint.pair.orEmpty() })
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.ink),
                ) {
                    Text("指纹一致，信任并连接", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { trustPending = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.textSecondary),
                ) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun StepRow(index: Int, text: String) {
    val colors = AsterTheme.colors
    Row(
        Modifier.padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .androidxBackground(colors.ink, 50),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                index.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onInk,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
    }
}

private fun Modifier.androidxBackground(color: androidx.compose.ui.graphics.Color, corner: Int = 0): Modifier {
    val shape = if (corner == 50) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(corner.dp)
    return this.background(color, shape)
}
