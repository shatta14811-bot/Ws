package com.wusool.alhay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun SettingsTab(vm: AppViewModel) {
    val scope = rememberCoroutineScope()

    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var pwMsg by remember { mutableStateOf<String?>(null) }
    var pwOk by remember { mutableStateOf(false) }

    var codePw by remember { mutableStateOf("") }
    var codeErr by remember { mutableStateOf<String?>(null) }
    var newCode by remember { mutableStateOf<String?>(null) }

    var wipeAsk by remember { mutableStateOf(false) }
    var wipePw by remember { mutableStateOf("") }
    var wipeErr by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تغيير كلمة السر", fontSize = 15.sp)
                PasswordField("كلمة السر الحالية", old, { old = it; pwMsg = null })
                PasswordField("كلمة السر الجديدة", new, { new = it; pwMsg = null })
                PasswordField("أعد كتابة الجديدة", confirm, { confirm = it; pwMsg = null })
                pwMsg?.let {
                    Text(it, fontSize = 13.sp, color = if (pwOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }
                Button(onClick = {
                    scope.launch {
                        val e = vm.changePassword(old, new, confirm)
                        pwOk = e == null
                        pwMsg = e ?: "تم تغيير كلمة السر"
                        if (e == null) {
                            old = ""; new = ""; confirm = ""
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("حفظ كلمة السر") }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("رمز الاسترداد", fontSize = 15.sp)
                Text(
                    "لا يمكن عرض الرمز القديم. إن ضاع منك فأنشئ رمزًا جديدًا (يبطل القديم).",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PasswordField("كلمة السر للتأكيد", codePw, { codePw = it; codeErr = null })
                codeErr?.let { Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.error) }
                OutlinedButton(onClick = {
                    scope.launch {
                        val (c, e) = vm.regenCode(codePw)
                        codeErr = e
                        if (c != null) {
                            newCode = c
                            codePw = ""
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("إنشاء رمز استرداد جديد") }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("الخصوصية والنسخ الاحتياطي", fontSize = 15.sp)
                Text(
                    "• التطبيق يعمل بلا إنترنت ولا يرسل أي شيء خارج هاتفك.\n" +
                        "• البيانات محفوظة في قاعدة مشفّرة على الجهاز.\n" +
                        "• لا توجد نسخة احتياطية تلقائية. إن فُقد الهاتف أو حُذف التطبيق ضاعت البيانات، فاطبع كشفًا (PDF) دوريًا من تبويب التقارير واحفظه.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedButton(onClick = { vm.lock() }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("قفل التطبيق الآن") }

        OutlinedButton(
            onClick = { wipeAsk = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("مسح كل السجلات") }
        Spacer(Modifier.height(16.dp))
    }

    newCode?.let { c ->
        AlertDialog(
            onDismissRequest = { },
            title = { Text("رمز الاسترداد الجديد") },
            text = {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Text(c, fontSize = 28.sp, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("اكتبه الآن واحفظه. لن يظهر مرة أخرى.", fontSize = 13.sp)
                }
            },
            confirmButton = { TextButton(onClick = { newCode = null }) { Text("كتبته") } }
        )
    }

    if (wipeAsk) {
        AlertDialog(
            onDismissRequest = { wipeAsk = false; wipePw = ""; wipeErr = null },
            title = { Text("مسح كل السجلات؟") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ستُحذف كل الأسر والأفراد وسجلات المساعدات نهائيًا. ستبقى كلمة السر ورمز الاسترداد. أدخل كلمة السر للتأكيد.", fontSize = 13.sp)
                    PasswordField("كلمة السر", wipePw, { wipePw = it; wipeErr = null })
                    wipeErr?.let { Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val e = vm.wipeRecords(wipePw)
                        if (e != null) wipeErr = e else {
                            wipeAsk = false
                            wipePw = ""
                            vm.say("تم مسح كل السجلات")
                        }
                    }
                }) { Text("امسح كل شيء", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { wipeAsk = false; wipePw = ""; wipeErr = null }) { Text("إلغاء") } }
        )
    }
}
