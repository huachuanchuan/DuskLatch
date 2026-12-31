package app.dusklatch

import android.content.Intent
import android.net.nsd.NsdManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private fun Outcome.explanation() = when (this) {
    Outcome.PAIR_FAILED -> "配对失败。请确认弹窗仍打开，重新获取配对码和配对端口。"
    Outcome.CONNECT_FAILED -> "配对后未能连接本机。请核对无线调试主页的连接端口，重新配对。"
    Outcome.ACCOUNTS -> "系统检测到已有账号，无法授予设备所有者。请换用未登录账号的备用机。"
    Outcome.MANAGED -> "设备已有管理者，无法重复授权。请勿更改单位或学校的设备管理。"
    Outcome.TIMEOUT -> "操作超时，已断开。请检查无线调试和两个端口，重新获取配对码。"
    Outcome.UNAVAILABLE -> "此设备无法完成本机配对，请检查系统兼容性或使用电脑方式。"
    else -> "系统未授予设备所有者。请检查账号、工作资料、多用户或厂商限制。"
}

@Composable
internal fun PairingScreen(onBack: () -> Unit, onSuccess: () -> Unit) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var pair by remember { mutableStateOf<Int?>(null) }
    var connect by remember { mutableStateOf<Int?>(null) }
    var manualPair by rememberSaveable { mutableStateOf<String?>(null) }
    var manualConnect by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val p = manualPair ?: pair?.toString().orEmpty()
    val c = manualConnect ?: connect?.toString().orEmpty()
    BackHandler(onBack = onBack)
    DisposableEffect(busy) {
        val discovery = if (busy) null else PortDiscovery(context.getSystemService(NsdManager::class.java)) { kind, port ->
            if (kind == PortKind.PAIR) pair = port else connect = port
        }
        onDispose { discovery?.stop() }
    }

    Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text(if (busy) "取消配对" else "‹  返回") }
            TextButton(enabled = !busy, onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                    .onFailure { error = "请先在系统设置中开启开发者选项" }
            }) { Text("开发者选项  ›") }
        }
        Text("本机无线配对", fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text("保持系统配对弹窗打开。仅在本人设备上操作，确认后将授予 DuskLatch 设备所有者权限。", color = Mist,
            fontSize = 14.sp, lineHeight = 20.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberBox("配对端口", p, !busy, Modifier.weight(1f)) { manualPair = it; error = null }
            NumberBox("连接端口", c, !busy, Modifier.weight(1f)) { manualConnect = it; error = null }
        }
        NumberBox("6 位配对码", code, !busy, Modifier.fillMaxWidth(), true) { code = it; error = null }
        error?.let { Text(it, color = Peach) }
        Button(onClick = {
            keyboard?.hide()
            val problem = pairingError(code, p, c)
            if (problem != null) {
                error = problem
                return@Button
            }
            busy = true
            val once = code
            code = ""
            error = null
            scope.launch {
                val outcome = pairOnPhone(context, once, p.toInt(), c.toInt())
                busy = false
                if (Device(context).owner) onSuccess() else {
                    pair = null
                    manualPair = null
                    error = outcome.explanation()
                }
            }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(if (busy) "正在配对并核验权限…" else "确认配对并授权")
        }
        if (manualPair != null || manualConnect != null) {
            TextButton(onClick = { manualPair = null; manualConnect = null }, enabled = !busy) { Text("恢复自动填写") }
        }
        HorizontalDivider(color = Night.outline.copy(alpha = .35f))
        Text("如何获取配对码", color = Iris, fontWeight = FontWeight.Medium)
        Text("1. 连接可信 Wi-Fi，在开发者选项中开启无线调试。把系统设置与 DuskLatch 分屏显示。")
        Text("2. 进入无线调试，点「使用配对码配对设备」。保持弹窗可见，输入 6 位数字。")
        Text("3. 端口会自动填写。若未识别，配对端口取自弹窗，连接端口取自无线调试主页。两者都只填冒号后的数字。")
        Text("仅连接本机，不保存配对码。完成后请忘记本次配对并关闭无线调试。退出设备管理可能需要恢复出厂设置。", color = Peach)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun NumberBox(label: String, value: String, enabled: Boolean, modifier: Modifier,
                      secret: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(value, { input ->
        if (input.length <= (if (secret) 6 else 5) && input.all { it in '0'..'9' }) change(input)
    }, enabled = enabled, modifier = modifier, singleLine = true, label = { Text(label) },
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.NumberPassword else KeyboardType.Number))
}
