package com.aster.app.nativeui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aster.app.AddressParser
import com.aster.app.AddressResult
import com.aster.app.Endpoint
import com.aster.app.QrScanActivity
import com.google.zxing.integration.android.IntentIntegrator
import kotlinx.coroutines.delay

data class ScanPayload(val endpoint: Endpoint, val code: String?)

class NativeActivity : ComponentActivity() {

    private lateinit var repo: NativeRepo
    private var shareTick by mutableIntStateOf(0)
    private var scanPayload by mutableStateOf<ScanPayload?>(null)
    private var noticeText by mutableStateOf<String?>(null)

    private val scanLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val parsed = IntentIntegrator.parseActivityResult(result.resultCode, result.data)
        val content = parsed?.contents?.trim().orEmpty()
        if (content.isEmpty()) return@registerForActivityResult
        when (val address = AddressParser.parse(content, preferHttps = false)) {
            is AddressResult.Success -> {
                scanPayload = ScanPayload(address.endpoint, address.endpoint.pair)
                noticeText = "已读取电脑地址，确认后连接"
            }
            is AddressResult.Error -> noticeText = "二维码不是 Aster 电脑地址：${address.message}"
        }
    }

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repo = NativeRepo.install(this)
        consumeShareIntent(intent)
        setContent {
            var themeMode by remember { mutableStateOf(repo.themeMode()) }
            var glassStrength by remember { mutableFloatStateOf(repo.glassStrength()) }
            AsterTheme(themeMode = themeMode, glassStrength = glassStrength) {
                NativeRoot(
                    repo = repo,
                    themeMode = themeMode,
                    onThemeChange = {
                        themeMode = it
                        repo.setThemeMode(it)
                    },
                    glassStrength = glassStrength,
                    onGlassStrengthChange = {
                        glassStrength = it
                        repo.setGlassStrength(it)
                    },
                    scanPayload = scanPayload,
                    onScanConsumed = { scanPayload = null },
                    onScan = { launchScanner() },
                    shareTick = shareTick,
                    noticeText = noticeText,
                    onNoticeConsumed = { noticeText = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeShareIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (::repo.isInitialized) {
            repo.onUiVisible()
            maybeAskNotifications()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::repo.isInitialized) repo.onUiHidden()
    }

    private fun consumeShareIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (action != Intent.ACTION_SEND &&
            action != Intent.ACTION_SEND_MULTIPLE &&
            action != Intent.ACTION_VIEW
        ) {
            return
        }
        val ingested = repo.handleIncomingShare(intent)
        if (ingested.total > 0) shareTick += 1
    }

    private fun launchScanner() {
        val intent = IntentIntegrator(this)
            .setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
            .setPrompt("对准电脑上的 Aster 二维码")
            .setBeepEnabled(false)
            .setOrientationLocked(true)
            .setCaptureActivity(QrScanActivity::class.java)
            .createScanIntent()
        scanLauncher.launch(intent)
    }

    private fun maybeAskNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }
}

@Composable
private fun NativeRoot(
    repo: NativeRepo,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    glassStrength: Float,
    onGlassStrengthChange: (Float) -> Unit,
    scanPayload: ScanPayload?,
    onScanConsumed: () -> Unit,
    onScan: () -> Unit,
    shareTick: Int,
    noticeText: String?,
    onNoticeConsumed: () -> Unit,
) {
    val state by repo.state.collectAsStateWithLifecycle()
    val tasks by NativeTransferHub.tasks.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(NativeTab.Send) }

    LaunchedEffect(shareTick) {
        if (shareTick > 0 && state.paired) tab = NativeTab.Send
    }
    LaunchedEffect(state.paired) {
        if (state.paired) repo.refreshInbox()
    }

    val notice = when {
        noticeText != null -> noticeText
        state.notice != null -> state.notice?.text
        else -> null
    }
    LaunchedEffect(notice, state.notice?.id) {
        if (notice == null) return@LaunchedEffect
        delay(3_400L)
        onNoticeConsumed()
        repo.consumeNotice()
    }

    Box(Modifier.fillMaxSize()) {
        AirBackground {
            if (!state.paired) {
                ConnectScreen(
                    repo = repo,
                    state = state,
                    scanPayload = scanPayload,
                    onScanConsumed = onScanConsumed,
                    onScan = onScan,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                MainScaffold(
                    repo = repo,
                    state = state,
                    tasks = tasks,
                    tab = tab,
                    onTab = { tab = it },
                    themeMode = themeMode,
                    onThemeChange = onThemeChange,
                    glassStrength = glassStrength,
                    onGlassStrengthChange = onGlassStrengthChange,
                    onGoSend = { tab = NativeTab.Send },
                    shareTick = shareTick,
                )
            }
        }
        if (notice != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 22.dp, vertical = 104.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                color = AsterTheme.colors.ink,
            ) {
                androidx.compose.material3.Text(
                    notice,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = AsterTheme.colors.onInk,
                )
            }
        }
    }
}
