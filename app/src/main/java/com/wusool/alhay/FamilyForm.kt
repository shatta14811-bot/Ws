package com.wusool.alhay

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

/** نموذج إضافة/تعديل أسرة، مع نافذة تفاصيل لكل فئة (بطاقة لكل شخص). */
@Composable
fun FamilyForm(vm: AppViewModel, existingId: String?, onClose: () -> Unit) {
    BackHandler { onClose() }
    val scope = rememberCoroutineScope()
    val existing = remember(existingId) { existingId?.let { id -> vm.households.value.firstOrNull { it.id == id } } }

    var houseNo by remember { mutableStateOf(existing?.houseNo ?: "") }
    var headName by remember { mutableStateOf(existing?.headName ?: "") }
    var status by remember { mutableStateOf(existing?.status ?: "displaced") }
    var sizeText by remember { mutableStateOf((existing?.familySize ?: 1).toString()) }
    var povText by remember { mutableStateOf((existing?.poverty ?: 50).toString()) }

    val countText = remember {
        mutableStateMapOf<String, String>().apply {
            existing?.let { h -> CATS.forEach { c -> put(c.key, h.count(c.key).toString()) } }
        }
    }
    val persons = remember {
        mutableStateMapOf<String, SnapshotStateList<PersonDraft>>().apply {
            existing?.let { h ->
                vm.persons.value.filter { it.householdId == h.id }.groupBy { it.cat }.forEach { (k, v) ->
                    put(k, v.map { PersonDraft(it.name, it.age?.toString() ?: "", it.note, it.extra1, it.extra2) }.toMutableStateList())
                }
            }
        }
    }
    var error by remember { mutableStateOf<String?>(null) }
    var detailCat by remember { mutableStateOf<Cat?>(null) }
    var personToDelete by remember { mutableStateOf<Int?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun cnt(k: String): Int = countText[k]?.toIntOrNull() ?: 0

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
            Text(if (existing == null) "إضافة أسرة" else "تعديل بيانات الأسرة", fontSize = 18.sp)
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextBox("رقم المنزل", houseNo, { houseNo = it })
            TextBox("اسم رب المنزل", headName, { headName = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice(
                    "الحالة", listOf("displaced" to "نازح", "resident" to "مقيم"), status,
                    { status = it }, Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextBox("عدد الأفراد", sizeText, { sizeText = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), KeyboardType.Number)
                TextBox("نسبة الفقر (0–100)", povText, { povText = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), KeyboardType.Number)
            }
        }

        SectionTitle("الفئات: أدخل العدد ثم افتح التفاصيل")
        CATS.forEach { c ->
            val n = cnt(c.key)
            val done = persons[c.key]?.count { it.name.isNotBlank() } ?: 0
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(c.label, fontSize = 14.sp, modifier = Modifier.weight(1.2f))
                TextBox(
                    "العدد", countText[c.key] ?: "0",
                    { s ->
                        val t = s.filter(Char::isDigit).take(2)
                        countText[c.key] = t
                        val m = t.toIntOrNull() ?: 0
                        persons[c.key]?.let { l -> while (l.size > m) l.removeAt(l.size - 1) }
                    },
                    Modifier.weight(0.8f), KeyboardType.Number
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        if (n == 0) {
                            error = "أدخل العدد أولًا"
                        } else {
                            error = null
                            val l = persons.getOrPut(c.key) { mutableStateListOf() }
                            while (l.size < n) l.add(PersonDraft())
                            detailCat = c
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("تفاصيل ($done/$n)" + if (n > 0 && done >= n) " ✓" else "", fontSize = 12.sp, maxLines = 1) }
            }
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = !saving,
                modifier = Modifier.weight(1f).height(48.dp),
                onClick = {
                    saving = true
                    scope.launch {
                        val d = HouseholdDraft(
                            houseNo, headName, status, sizeText.toIntOrNull() ?: 0, povText.toIntOrNull(),
                            CATS.associate { it.key to cnt(it.key) },
                            persons.mapValues { it.value.toList() }
                        )
                        val err = vm.saveHousehold(existingId, d)
                        saving = false
                        if (err == null) {
                            vm.say("تم حفظ الأسرة")
                            onClose()
                        } else {
                            error = err
                        }
                    }
                }
            ) {
                Icon(Icons.Filled.Check, null)
                Spacer(Modifier.width(6.dp))
                Text("حفظ الأسرة")
            }
            OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f).height(48.dp)) { Text("إلغاء") }
        }
        Spacer(Modifier.height(24.dp))
    }

    detailCat?.let { c ->
        val list = persons[c.key] ?: return@let
        Dialog(onDismissRequest = { detailCat = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                Column(
                    Modifier.systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${c.label} · العدد ${list.size}", fontSize = 18.sp)
                    list.forEachIndexed { i, p ->
                        Card {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("البطاقة ${i + 1} من ${list.size}", fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { personToDelete = i }) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                        Text("حذف", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                TextBox("الاسم", p.name, { list[i] = list[i].copy(name = it) })
                                TextBox("العمر", p.age, { list[i] = list[i].copy(age = it.filter(Char::isDigit).take(3)) }, keyboard = KeyboardType.Number)
                                c.f1?.let { f -> ExtraField(f, p.extra1) { list[i] = list[i].copy(extra1 = it) } }
                                c.f2?.let { f -> ExtraField(f, p.extra2) { list[i] = list[i].copy(extra2 = it) } }
                                TextBox("ملاحظات", p.note, { list[i] = list[i].copy(note = it) })
                            }
                        }

                    }
                    Button(onClick = { detailCat = null }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("حفظ ورجوع") }
                }
            }
        }
    }

    personToDelete?.let { index ->
        val cat = detailCat
        val list = cat?.let { persons[it.key] }
        if (cat != null && list != null && index in list.indices) {
            AlertDialog(
                onDismissRequest = { personToDelete = null },
                title = { Text("حذف الفرد؟") },
                text = {
                    val name = list[index].name.ifBlank { "هذا الفرد" }
                    Text("سيُحذف سجل $name من الأسرة نهائيًا.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        list.removeAt(index)
                        countText[cat.key] = list.size.toString()
                        personToDelete = null
                    }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { personToDelete = null }) { Text("إلغاء") }
                }
            )
        }
    }
}

@Composable
private fun ExtraField(f: Field, value: String, onChange: (String) -> Unit) {
    val opts = f.options
    if (opts != null) Choice(f.label, opts.map { it to it }, value, onChange)
    else TextBox(f.label, value, onChange)
}
