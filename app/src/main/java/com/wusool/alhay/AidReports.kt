package com.wusool.alhay

import android.app.Activity
import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private fun todayStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

// ============================ المساعدات ============================

@Composable
fun AidTab(vm: AppViewModel, activity: Activity) {
    val hs by vm.households.collectAsState()
    val aids by vm.aids.collectAsState()
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("all") }
    var dialogFor by remember { mutableStateOf<Household?>(null) }
    var pickId by remember { mutableStateOf("") }

    val needy = hs.filter { it.needsAid }
    val noAid = needy.count { h -> aids.none { it.householdId == h.id } }
    val shown = needy.filter { h ->
        val has = aids.any { it.householdId == h.id }
        when (mode) {
            "none" -> !has
            "got" -> has
            else -> true
        }
    }
    val rest = hs.filter { !it.needsAid }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric("أسر محتاجة", needy.size.toString(), Modifier.weight(1f))
                Metric("لم تتلقَّ مساعدة", noAid.toString(), Modifier.weight(1f))
            }
        }
        item {
            Choice(
                "عرض",
                listOf("all" to "كل الأسر المحتاجة", "none" to "لم تتلقَّ مساعدة", "got" to "تلقّت مساعدة"),
                mode, { mode = it }
            )
        }
        if (shown.isEmpty()) item {
            Text("لا توجد أسر مطابقة", modifier = Modifier.fillMaxWidth().padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(shown, key = { it.id }) { h ->
            AidCard(
                h, aids.filter { it.householdId == h.id }.sortedByDescending { it.date },
                onAdd = { dialogFor = h },
                onDelete = { a -> scope.launch { vm.deleteAid(a) } },
                onRemove = { scope.launch { vm.setNeedy(h.id, false); vm.say("أُزيلت الأسرة من القائمة") } }
            )
        }
        item {
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إضافة أسرة محتاجة للقائمة", fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Choice(
                            if (rest.isEmpty()) "كل الأسر مضافة" else "اختر المنزل",
                            rest.map { it.id to "${it.houseNo} · ${it.headName}" },
                            pickId, { pickId = it }, Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (pickId.isNotEmpty()) {
                                val id = pickId
                                pickId = ""
                                scope.launch { vm.setNeedy(id, true); vm.say("أُضيفت الأسرة للقائمة") }
                            }
                        }) { Text("إضافة") }
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = { Printer.aid(activity, shown, aids, if (mode == "all") "كل الأسر المحتاجة" else if (mode == "none") "لم تتلقَّ مساعدة" else "تلقّت مساعدة") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Print, null)
                Spacer(Modifier.width(6.dp))
                Text("طباعة هذه القائمة")
            }
        }
    }

    dialogFor?.let { h -> AidDialog(h, vm) { dialogFor = null } }
}

@Composable
private fun AidCard(
    h: Household, mine: List<Aid>,
    onAdd: () -> Unit, onDelete: (Aid) -> Unit, onRemove: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${h.headName} · منزل ${h.houseNo}", fontSize = 15.sp)
            Text(statusLabel(h.status), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CatChips(h)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (mine.isEmpty()) Pill("لم تتلقَّ مساعدة", RedBg, RedFg)
                else {
                    Pill("قُدمت ${mine.size} مساعدة", GreenBg, GreenFg)
                    Pill("آخر مساعدة: ${mine.first().date}")
                }
            }
            mine.forEach { a ->
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Pill(a.type)
                            Text(a.description, fontSize = 13.sp)
                        }
                        Text(
                            "${a.date} · الجهة: ${a.entity} · ${a.entityType}",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDelete(a) }) { Icon(Icons.Filled.Delete, contentDescription = "حذف") }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAdd) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تسجيل مساعدة")
                }
                TextButton(onClick = onRemove) { Text("إزالة من القائمة", fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun AidDialog(h: Household, vm: AppViewModel, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(AID_TYPES[0]) }
    var desc by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayStr()) }
    var entity by remember { mutableStateOf("") }
    var entityType by remember { mutableStateOf(ENTITY_TYPES[0]) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل مساعدة · ${h.headName}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("نوع المساعدة", AID_TYPES.map { it to it }, type, { type = it })
                TextBox("وصف المساعدة (مثال: سلة غذائية)", desc, { desc = it })
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance()
                        DatePickerDialog(
                            ctx,
                            { _, y, m, d -> date = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d) },
                            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
                        ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("تاريخ المساعدة: $date") }
                TextBox("اسم الجهة المقدمة", entity, { entity = it })
                Choice("نوع الجهة", ENTITY_TYPES.map { it to it }, entityType, { entityType = it })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    val e = vm.saveAid(h.id, AidDraft(type, desc, date, entity, entityType))
                    if (e == null) {
                        vm.say("سُجلت المساعدة")
                        onDismiss()
                    } else {
                        error = e
                    }
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

// ============================ التقارير ============================

@Composable
fun ReportsTab(vm: AppViewModel, activity: Activity) {
    var mode by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (mode == 0) Button(onClick = { mode = 0 }, modifier = Modifier.weight(1f)) { Text("إحصائيات") }
            else OutlinedButton(onClick = { mode = 0 }, modifier = Modifier.weight(1f)) { Text("إحصائيات") }
            if (mode == 1) Button(onClick = { mode = 1 }, modifier = Modifier.weight(1f)) { Text("طباعة كشف") }
            else OutlinedButton(onClick = { mode = 1 }, modifier = Modifier.weight(1f)) { Text("طباعة كشف") }
        }
        if (mode == 0) StatsView(vm) else PrintView(vm, activity)
    }
}

@Composable
private fun StatsView(vm: AppViewModel) {
    val hs by vm.households.collectAsState()
    val total = hs.sumOf { it.familySize }
    val max = total.coerceAtLeast(1)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("الأسر", hs.size.toString(), Modifier.weight(1f))
            Metric("الأفراد", total.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("أسر نازحة", hs.count { it.status == "displaced" }.toString(), Modifier.weight(1f))
            Metric("أسر مقيمة", hs.count { it.status == "resident" }.toString(), Modifier.weight(1f))
        }
        SectionTitle("عدد الأفراد في كل فئة")
        CATS.forEach { c ->
            val s = hs.sumOf { it.count(c.key) }
            Column(Modifier.padding(bottom = 10.dp)) {
                Row {
                    Text(c.label, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(s.toString(), fontSize = 13.sp)
                }
                LinearProgressIndicator(progress = { (s.toFloat() / max).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PrintView(vm: AppViewModel, activity: Activity) {
    val hs by vm.households.collectAsState()
    var filter by remember { mutableStateOf(Filter()) }
    val shown = applyFilter(hs, filter)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = filter.query, onValueChange = { filter = filter.copy(query = it) },
            label = { Text("بحث باسم رب الأسرة أو رقم المنزل") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        FilterBar(filter) { filter = it }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("نتيجة الفلترة: ${shown.size} أسرة", fontSize = 15.sp)
                Text(filterDescription(filter), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Button(
            onClick = { Printer.households(activity, shown, filterDescription(filter)) },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Filled.Print, null)
            Spacer(Modifier.width(6.dp))
            Text("طباعة A4 / حفظ PDF")
        }
        Text(
            "تُطبع النتيجة الحالية بمقاس A4 عبر خدمة الطباعة في هاتفك، ويمكنك اختيار «حفظ كملف PDF».",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
    }
}
