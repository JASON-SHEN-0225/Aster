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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.text.style.TextAlign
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
        Box(
            Modifier.fillMaxWidth().height(52.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Aster",
                style = MaterialTheme.typography.displaySmall,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            StarStream(
                Modifier
                    .size(42.dp)
                    .align(Alignment.Center)
                    .offset(x = (-112).dp),
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "把文件，交给星流。",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 42.sp),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(26.dp))

        GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
            Column {
                Text(
                    "连接电脑",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                GlassTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        localError = null
                    },
                    placeholder = "电脑地址",
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                    textAlign = TextAlign.Center,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                GlassTextField(
                    value = code,
                    onValueChange = { raw ->
                        code = raw.filter { it.isDigit() }.take(6)
                        localError = null
                    },
                    placeholder = "6 位配对码",
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                    textAlign = TextAlign.Center,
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
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.danger,
                        textAlign = TextAlign.Center,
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
                Spacer(Modifier.height(10.dp))
                SoftButton(
                    text = "扫描二维码",
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    onClick = onScan,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        GlassCard {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "怎么连接",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "1  电脑打开 Aster，点「连接手机」",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "2  输入电脑显示的地址和配对码",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "3  也可以直接扫描电脑端二维码",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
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
