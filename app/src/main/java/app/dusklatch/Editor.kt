package app.dusklatch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Editor(name: String, initial: Plan?, compatible: Boolean, cancel: () -> Unit, submit: (Plan) -> Unit) {
    BackHandler(onBack = cancel)
    var slots by remember { mutableStateOf(initial?.slots ?: listOf(Slot(1380, 420))) }
    var selection by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }

    Column(Modifier.safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = cancel) { Text("取消") }
            Spacer(Modifier.weight(1f))
            Text("每天重复", color = Iris)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(name, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold)
            Text("点时间进行修改。结束早于开始时，锁定会持续到次日。重叠时段连续生效。", color = Mist)
            slots.forEachIndexed { index, slot ->
                Surface(shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("时段 ${index + 1}", color = Iris, modifier = Modifier.weight(1f))
                            if (slots.size > 1) TextButton(onClick = {
                                slots = slots.filterIndexed { i, _ -> i != index }
                            }) { Text("删除", color = Peach) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (start in listOf(true, false)) {
                                Surface(onClick = { selection = index to start }, modifier = Modifier.weight(1f),
                                    color = Ink, shape = RoundedCornerShape(12.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(if (start) "开始" else if (slot.end < slot.start) "次日结束" else "结束",
                                            fontSize = 13.sp, color = Mist)
                                        Text(clock(if (start) slot.start else slot.end),
                                            fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = { slots = slots + Slot(720, 780) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("添加时段") }
            Spacer(Modifier.height(4.dp))
        }
        Text(if (compatible) "保存后自动启用。兼容模式仅在选定时段遮挡应用。" else "保存后自动启用。锁定期间无法修改计划或退出管理。", color = Mist, fontSize = 13.sp,
            lineHeight = 20.sp, modifier = Modifier.padding(vertical = 12.dp))
        Button(onClick = { submit(Plan(true, slots.distinct())) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("保存计划") }
    }
    selection?.let { (index, start) ->
        val slot = slots[index]
        val value = if (start) slot.start else slot.end
        val picker = rememberTimePickerState(value / 60, value % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { selection = null },
            title = { Text(if (start) "开始时间" else "结束时间") },
            text = { TimeInput(picker) },
            confirmButton = { TextButton(onClick = {
                val time = picker.hour * 60 + picker.minute
                slots = slots.toMutableList().apply {
                    this[index] = if (start) slot.copy(start = time) else slot.copy(end = time)
                }
                selection = null
            }) { Text("确定") } },
            dismissButton = { TextButton(onClick = { selection = null }) { Text("取消") } })
    }
}
