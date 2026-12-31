package app.dusklatch

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontFamily
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.ZonedDateTime
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var refresh by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        refresh++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        val device = Device(this)
        setContent {
            MaterialTheme(colorScheme = Night) {
                Surface(Modifier.fillMaxSize(), color = Ink) {
                    Home(device, refresh) { refresh++ }
                }
            }
        }
    }
}

fun clock(minute: Int) = String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)
fun Slot.label() = clock(start) + " - " + (if (end < start) "次日 " else "") + clock(end)

internal fun remaining(now: ZonedDateTime, end: ZonedDateTime): String {
    val s = (Duration.between(now, end).toMillis().coerceAtLeast(0) + 999) / 1000
    return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
}

@Composable
private fun Home(device: Device, refresh: Int, reload: () -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    var now by remember { mutableStateOf(device.time()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = device.time()
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }
    val minute = now.withSecond(0).withNano(0)
    val owner = remember(refresh) { device.owner }
    val compatible = !owner && device.compatibility
    val access = remember(refresh, minute) { device.access() }
    val exact = remember(refresh) { device.exact }
    val report = remember(refresh, minute) { device.sync() }
    val plans = remember(refresh) { device.plans() }
    val next = remember(plans, minute) { plans.mapValues { it.value.nextChange(now) } }
    val apps by produceState<Map<String, String>?>(null, refresh) {
        value = withContext(Dispatchers.IO) {
            device.apps().associate { it.packageName to it.loadLabel(pm).toString() }
        }
    }
    var search by remember { mutableStateOf("") }
    val ordered = remember(apps, search, plans) {
        (apps.orEmpty().keys + plans.keys)
            .filter { apps?.get(it).orEmpty().contains(search, true) || it.contains(search, true) }
            .sortedWith(compareByDescending<String> { plans[it]?.enabled == true }.thenBy { apps?.get(it) })
    }
    val ready = if (owner) exact else compatible && access.ready
    val interrupted = compatible && report.due.isNotEmpty() && !FocusService.running
    val active = if (interrupted) emptySet() else report.due - report.failed
    val changes = if (active.isEmpty()) next else next.filterKeys { it in active }
    val first = changes.values.filterNotNull().minOrNull()
    val canEdit = ready && report.editable
    val count = plans.count { it.value.enabled }
    var managing by rememberSaveable { mutableStateOf(false) }
    var editing by remember(canEdit) { mutableStateOf<String?>(null) }
    var pending by remember(canEdit) { mutableStateOf<Pair<String, Plan>?>(null) }
    fun save(pkg: String, plan: Plan) {
        val error = device.save(pkg, plan)
        if (error != null) Toast.makeText(context, error, Toast.LENGTH_LONG).show()
        else editing = null
        reload()
    }
    fun submit(pkg: String, plan: Plan) {
        if (plan.locks(device.time().minuteOfDay)) pending = pkg to plan
        else save(pkg, plan)
    }
    pending?.let { (pkg, plan) ->
        AlertDialog(onDismissRequest = { pending = null },
            title = { Text("现在开始锁定？") },
            text = { Text(if (compatible) "${apps?.get(pkg) ?: pkg} 将立即进入限制时段。兼容模式会在应用上方显示遮挡页，可在设备管理中停止。"
                else "${apps?.get(pkg) ?: pkg} 将立即暂停。所有应用解锁前不能更改计划或退出管理。") },
            confirmButton = { TextButton(onClick = { pending = null; save(pkg, plan) }) { Text("确认锁定") } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("取消") } })
    }
    editing?.let { pkg ->
        Editor(apps?.get(pkg) ?: pkg, plans[pkg], compatible, { editing = null }) { submit(pkg, it) }
        return
    }
    val manage = { managing = true }
    if (managing) {
        Management(device, refresh, owner, exact, report.editable, reload, {
            val error = device.leave()
            reload()
            error
        }) { managing = false }
        return
    }

    LazyColumn(Modifier.safeDrawingPadding().imePadding().fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_launcher), null, Modifier.size(36.dp))
                Spacer(Modifier.width(12.dp))
                Text("DuskLatch", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = manage) { Text("设备管理") }
            }
            Spacer(Modifier.height(20.dp))
            when {
                !owner && !compatible -> Sky("无需电脑或无线调试", "开启兼容模式", "查看权限与使用说明  ›", manage)
                compatible && !ready -> Sky("兼容模式未运行", "补齐必要权限", "点击检查授权  ›", manage)
                interrupted -> Sky("兼容模式未运行", "检查后台服务", "点击检查权限与运行状态  ›", manage)
                active.isNotEmpty() && first != null -> Sky("${active.size} 个应用锁定中", remaining(now, first),
                    "距下一次解锁  /  ${clock(first.minuteOfDay)}", manage)
                !exact -> Sky("定时权限未开启", "允许精准定时", "点击前往设置  ›", manage)
                first != null -> Sky("下一次锁定", clock(first.minuteOfDay), "已启用 $count 个应用的计划", manage)
                else -> Sky(if (compatible) "兼容模式已就绪" else "强制模式已就绪", "安排休息时间", "点选下方应用，设置每天的锁定时段", manage)
            }
            if (compatible && ready && !interrupted && first != null)
                Text(if (active.isEmpty()) "兼容模式  /  等待计划开始" else "兼容模式  /  前台服务运行中",
                    color = Mist, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
            if (!exact && owner && !report.editable)
                Text("精准定时已关闭，解锁可能延迟。请打开设备管理。", color = Peach, modifier = Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("应用计划", fontWeight = FontWeight.SemiBold, fontSize = 20.sp, modifier = Modifier.weight(1f))
                Text(if (!report.editable) "锁定期间不可修改" else "已启用 $count", color = Mist, fontSize = 13.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(20.dp)) {
                    drawCircle(Mist, size.width * .32f, center * .84f, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                    drawLine(Mist, center * 1.32f, center * 1.86f, 2.dp.toPx())
                }
                BasicTextField(search, { search = it }, Modifier.weight(1f).padding(12.dp)
                    .semantics { contentDescription = "搜索应用" }, singleLine = true,
                    textStyle = LocalTextStyle.current.copy(color = Night.onSurface), cursorBrush = SolidColor(Iris),
                    decorationBox = { field -> if (search.isEmpty()) Text("搜索应用", color = Mist); field() })
                if (search.isNotEmpty()) TextButton(onClick = { search = "" }) { Text("清除") }
            }
            Spacer(Modifier.height(12.dp))
        }
        items(ordered, key = { it }) { pkg ->
            val icon = remember(pkg, apps) {
                runCatching { pm.getApplicationIcon(pkg).toBitmap(120, 120).asImageBitmap() }.getOrNull()
            }
            val plan = plans[pkg]
            val enabled = plan?.enabled == true
            val status = when {
                compatible && pkg in report.due && interrupted -> "后台服务未运行"
                pkg in report.failed -> "系统未执行成功，将自动重试"
                pkg in active -> "锁定中，${next[pkg]?.let { clock(it.minuteOfDay) }} 解锁"
                apps?.containsKey(pkg) != true -> "未安装或不可选"
                plan == null -> "设置锁定时段"
                else -> plan.slots.joinToString("\n") { it.label() }
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 80.dp).clickable(enabled = canEdit) { editing = pkg }
                .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                val end = next[pkg]
                if (pkg in active && end != null) {
                    Column(Modifier.widthIn(min = 64.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val label = apps?.get(pkg) ?: pkg
                        AndroidView(factory = { LockedIcon(it, pkg, label) }, modifier = Modifier.size(52.dp),
                            update = { it.contentDescription = "$label 已锁定，交叉锁链" })
                        Text(remaining(now, end), color = Peach, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                } else if (icon != null) {
                    Box(Modifier.width(if (active.isEmpty()) 44.dp else 64.dp), contentAlignment = Alignment.Center) {
                        Image(icon, null, Modifier.size(44.dp))
                    }
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(apps?.get(pkg) ?: pkg, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 16.sp)
                    Text(status, color = if (pkg in report.failed) Peach else if (enabled) Iris else Mist,
                        fontSize = 13.sp, lineHeight = 20.sp)
                }
                Switch(enabled, { on ->
                    if (plan == null) editing = pkg else submit(pkg, plan.copy(enabled = on))
                }, enabled = canEdit, modifier = Modifier.semantics {
                    contentDescription = "${apps?.get(pkg) ?: pkg} 的计划"
                })
            }
            HorizontalDivider(color = Panel)
        }
        if (ordered.isEmpty()) item {
            Text(when {
                apps == null -> "正在读取应用…"
                search.isNotEmpty() -> "没有匹配的应用"
                else -> "暂无可选的第三方应用"
            }, Modifier.padding(vertical = 20.dp), color = Mist)
        }
    }
}
