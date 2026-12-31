package app.dusklatch

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri

@Composable
internal fun CompatibilityPanel(device: Device, refresh: Int, reload: () -> Unit, back: () -> Unit,
                                strong: () -> Unit) {
    val context = LocalContext.current
    val access = remember(refresh) { device.access() }
    val enabled = device.compatibility
    val notifications = remember(refresh) {
        context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { reload() }
    val uri = "package:${context.packageName}".toUri()
    fun open(intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching { context.startActivity(Intent(intent.action)) }.onFailure {
                Toast.makeText(context, "请在系统设置中搜索对应权限，选择 DuskLatch", Toast.LENGTH_LONG).show()
            }
        }
    }
    fun change(enable: Boolean) {
        if (device.setCompatibility(enable)) back()
        else Toast.makeText(context, "请检查三项必要权限", Toast.LENGTH_LONG).show()
        reload()
    }

    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = back) { Text("‹  返回") }
        Text("兼容模式", fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Text("无需设备所有者权限，可保留微信双开。仅在计划时段识别当前应用并遮挡。不保存使用历史，不上传数据。", color = Mist)
        Surface(shape = MaterialTheme.shapes.large, color = Panel) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                PermissionRow("使用情况访问", "判断当前打开的应用", access.usage) {
                    open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, uri))
                }
                PermissionRow("显示悬浮窗", "在指定应用上显示倒计时", access.overlay) {
                    open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, uri))
                }
                PermissionRow("精准定时", "按计划开始和结束", access.exact) {
                    if (Build.VERSION.SDK_INT >= 31) open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, uri))
                }
                PermissionRow("运行通知", "建议开启，便于查看服务状态", notifications) {
                    if (Build.VERSION.SDK_INT >= 33 && !notifications) request.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }
            }
        }
        if (!access.ready) Text("请开启前三项权限，在系统列表中选择 DuskLatch。", color = Peach, fontSize = 14.sp)
        if (enabled) {
            Text(when {
                !access.ready -> "权限不全，拦截已暂停"
                FocusService.running -> "前台服务运行中"
                device.plans().values.any { it.locks(device.time().minuteOfDay) } -> "服务未运行，请检查后台限制"
                else -> "已启用，等待计划开始"
            }, color = Iris)
            OutlinedButton(onClick = { change(false) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("停止兼容模式并保留计划")
            }
        } else {
            Button(onClick = { change(true) }, enabled = access.ready,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("启用兼容模式") }
        }
        Text("小米澎湃 OS", color = Iris, fontWeight = FontWeight.SemiBold)
        Text("若后台拦截中断，请在应用信息检查自启动、省电策略和悬浮窗权限。可允许后台自启动并将省电策略设为无限制。", fontSize = 14.sp)
        Text("兼容模式允许撤权和卸载。应用分身、分屏及禁止悬浮窗的页面可能无法遮挡。", color = Peach, fontSize = 14.sp)
        OutlinedButton(onClick = { open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)) }) {
            Text("打开应用信息")
        }
        if (!enabled) TextButton(onClick = strong) { Text("配置强制模式  ›") }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PermissionRow(label: String, note: String, granted: Boolean, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, fontWeight = FontWeight.Medium)
            Text(note, color = Mist, fontSize = 13.sp, lineHeight = 18.sp)
        }
        TextButton(onClick = action, enabled = !granted, modifier = Modifier.widthIn(min = 72.dp)) {
            Text(if (granted) "已开启" else "去设置", color = if (granted) Peach else Iris)
        }
    }
}
