package app.dusklatch

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri

@Composable
fun Management(device: Device, refresh: Int, owner: Boolean, exact: Boolean, editable: Boolean, reload: () -> Unit,
               leave: () -> String?, back: () -> Unit) {
    BackHandler(onBack = back)
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var pairing by rememberSaveable { mutableStateOf(false) }
    var strong by rememberSaveable { mutableStateOf(false) }
    if (!owner && !strong) {
        CompatibilityPanel(device, refresh, reload, back) { strong = true }
        return
    }
    val goBack = { if (!owner && strong) strong = false else back() }
    BackHandler(onBack = goBack)
    if (pairing && !owner && Build.VERSION.SDK_INT >= 30) {
        PairingScreen(onBack = { pairing = false }, onSuccess = {
            result = "授权成功。请在无线调试中忘记 DuskLatch 并关闭无线调试。"
            pairing = false
            reload()
        })
        return
    }
    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = goBack) { Text("‹  返回") }
        Text("设备管理", fontWeight = FontWeight.SemiBold, fontSize = 26.sp)
        Text(if (owner) "已授权设备所有者" else "未授权设备所有者", color = Iris, fontSize = 18.sp)
        Text("DuskLatch 通过系统暂停所选应用。管理期间无法直接卸载，所有时段结束后可在这里申请退出。计划仅保存在本机。", color = Mist)
        if (!owner) {
            Text("仅在你拥有的备用设备上配置。请先备份，确认设备没有已登录账号、其他管理者或额外用户。")
            Text("设备可能要求恢复出厂设置才能配置或解除管理。请先确认退出方式。DuskLatch 不会清除设备数据。", color = Peach)
            var computer by remember { mutableStateOf(false) }
            if (Build.VERSION.SDK_INT >= 30) {
                Button(onClick = { pairing = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("手机直接授权")
                }
                TextButton(onClick = { computer = !computer }) { Text(if (computer) "收起电脑方式" else "使用电脑授权") }
            }
            if (Build.VERSION.SDK_INT < 30 || computer) {
                Text("在已连接手机的电脑上用 ADB 执行以下命令。")
                SelectionContainer {
                    Text("adb shell dpm set-device-owner app.dusklatch/.AdminReceiver",
                        color = Peach, fontFamily = FontFamily.Monospace)
                }
            }
        }
        HorizontalDivider(color = Night.outline.copy(alpha = .35f))
        Text(if (exact) "精准定时已开启" else "需要精准定时权限", color = Iris, fontSize = 18.sp)
        if (!exact && Build.VERSION.SDK_INT >= 31) {
            Text("允许设置闹钟和提醒，以便按时锁定和恢复应用。", color = Mist)
            Button(onClick = {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    "package:${context.packageName}".toUri())
                runCatching { context.startActivity(intent) }.onFailure {
                    Toast.makeText(context, "请在系统特殊应用权限中开启闹钟和提醒", Toast.LENGTH_LONG).show()
                }
            }) { Text("前往授权") }
        }
        if (owner && !editable) Text("锁定期间不能退出管理", color = Peach)
        if (owner && editable) {
            OutlinedButton(onClick = { confirm = true }) { Text("退出设备管理") }
        }
        result?.let { Text(it, color = Peach) }
        if (!owner) {
            OutlinedButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    "package:${context.packageName}".toUri()))
            }) { Text("前往应用信息卸载") }
        }
    }
    if (confirm && owner && editable) {
        AlertDialog(onDismissRequest = { confirm = false },
            title = { Text("退出设备管理？") },
            text = { Text("成功退出将清除本机锁定计划，之后可在系统中卸载。再次启用需要重新配置设备所有者。") },
            confirmButton = { TextButton(onClick = {
                confirm = false
                result = leave() ?: "已退出管理，可在系统应用信息中卸载"
            }) { Text("确认退出") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("取消") } })
    }
}
