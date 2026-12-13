package com.wusool.alhay

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class TabDef(val title: String, val icon: ImageVector)

private val TABS = listOf(
    TabDef("الرئيسية", Icons.Filled.Home),
    TabDef("الأسر", Icons.Filled.People),
    TabDef("المساعدات", Icons.Filled.Favorite),
    TabDef("التقارير", Icons.Filled.BarChart),
    TabDef("الإعدادات", Icons.Filled.Settings)
)

@Composable
fun MainScaffold(vm: AppViewModel, activity: Activity) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var formOpen by rememberSaveable { mutableStateOf(false) }
    var formId by rememberSaveable { mutableStateOf<String?>(null) }
    val toast by vm.toast.collectAsState()

    fun openForm(id: String?) {
        formId = id
        formOpen = true
    }

    if (formOpen) {
        FamilyForm(vm, formId) { formOpen = false }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(tonalElevation = 2.dp) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (tab == 0) "وصول الحي" else TABS[tab].title, fontSize = 18.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { vm.lock() }) { Icon(Icons.Filled.Lock, contentDescription = "قفل التطبيق") }
                    }
                }
            },
            bottomBar = {
                NavigationBar(windowInsets = WindowInsets(0, 0, 0, 0)) {
                    TABS.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.title, fontSize = 11.sp, maxLines = 1) }
                        )
                    }
                }
            }
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        0 -> HomeTab(vm, goTab = { tab = it }, addFamily = { openForm(null) })
                        1 -> FamiliesTab(vm, openForm = { openForm(it) })
                        2 -> AidTab(vm, activity)
                        3 -> ReportsTab(vm, activity)
                        else -> SettingsTab(vm)
                    }
                    toast?.let {
                        Surface(
                            color = MaterialTheme.colorScheme.inverseSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                        ) {
                            Text(it, color = MaterialTheme.colorScheme.inverseOnSurface, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                        }
                    }
                }
            }
        }
    }
}

// ============================ الرئيسية ============================

@Composable
fun HomeTab(vm: AppViewModel, goTab: (Int) -> Unit, addFamily: () -> Unit) {
    val hs by vm.households.collectAsState()
    val ps by vm.persons.collectAsState()
    val aids by vm.aids.collectAsState()

    val total = hs.sumOf { it.familySize }
    val needy = hs.filter { it.needsAid }
    val noAid = needy.count { h -> aids.none { it.householdId == h.id } }
    val incomplete = hs.count { h -> !isComplete(h, ps.filter { it.householdId == h.id }) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("مرحبًا بك", fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("لجنة الحي", fontSize = 22.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("الأسر", hs.size.toString(), Modifier.weight(1f))
            Metric("الأفراد", total.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("أسر محتاجة", needy.size.toString(), Modifier.weight(1f))
            Metric("بلا مساعدة", noAid.toString(), Modifier.weight(1f))
        }

        if (noAid > 0 || incomplete > 0) SectionTitle("يحتاج انتباهك")
        if (noAid > 0) Alert("$noAid أسر محتاجة لم تتلقَّ مساعدة") { goTab(2) }
        if (incomplete > 0) Alert("$incomplete أسر ببيانات ناقصة") { goTab(1) }

        SectionTitle("وصول سريع")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickAction("إضافة أسرة", Icons.Filled.Add, Modifier.weight(1f), addFamily)
            QuickAction("قائمة الأسر", Icons.Filled.People, Modifier.weight(1f)) { goTab(1) }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickAction("المساعدات", Icons.Filled.Favorite, Modifier.weight(1f)) { goTab(2) }
            QuickAction("تقارير وطباعة", Icons.Filled.BarChart, Modifier.weight(1f)) { goTab(3) }
        }
    }
}

@Composable
private fun Alert(text: String, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = AmberBg), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, color = AmberFg, fontSize = 13.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onClick) { Text("عرض") }
        }
    }
}

@Composable
private fun QuickAction(text: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.height(64.dp), shape = RoundedCornerShape(14.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null)
            Text(text, fontSize = 12.sp)
        }
    }
}

// ============================ الأسر ============================

@Composable
fun FamiliesTab(vm: AppViewModel, openForm: (String?) -> Unit) {
    val hs by vm.households.collectAsState()
    val ps by vm.persons.collectAsState()
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<Household?>(null) }
    var filter by remember { mutableStateOf(Filter()) }
    val shown = applyFilter(hs, filter)

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = { filter = filter.copy(query = it) },
                    label = { Text("ابحث باسم رب الأسرة أو رقم المنزل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item { FilterBar(filter) { filter = it } }
            item { Text("النتيجة: ${shown.size} أسرة", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (shown.isEmpty()) item {
                Text("لا توجد أسر مطابقة", modifier = Modifier.fillMaxWidth().padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(shown, key = { it.id }) { h ->
                FamilyCard(
                    h, complete = isComplete(h, ps.filter { it.householdId == h.id }),
                    onEdit = { openForm(h.id) }, onDelete = { toDelete = h }
                )
            }
        }
        Button(onClick = { openForm(null) }, modifier = Modifier.fillMaxWidth().padding(16.dp).height(48.dp)) {
            Icon(Icons.Filled.Add, null)
            Spacer(Modifier.width(6.dp))
            Text("إضافة أسرة")
        }
    }

    toDelete?.let { h ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("حذف الأسرة؟") },
            text = { Text("سيُحذف منزل ${h.houseNo} (${h.headName}) مع بيانات أفراده وسجل مساعداته نهائيًا.") },
            confirmButton = {
                TextButton(onClick = {
                    toDelete = null
                    scope.launch { vm.deleteHousehold(h.id); vm.say("حُذفت الأسرة") }
                }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun FamilyCard(h: Household, complete: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    val (bg, fg) = povertyColors(h.poverty)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("منزل ${h.houseNo} · ${h.headName}", fontSize = 15.sp)
                    Text("${statusLabel(h.status)} · ${h.familySize} أفراد", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Pill("فقر ${h.poverty}%", bg, fg)
            }
            CatChips(h)
            if (!complete) Pill("بيانات ناقصة", AmberBg, AmberFg)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تعديل")
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(6.dp))
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
