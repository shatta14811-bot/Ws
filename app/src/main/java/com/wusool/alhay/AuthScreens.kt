package com.wusool.alhay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PasswordField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { show = !show }) {
                Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "إظهار/إخفاء")
            }
        },
        modifier = modifier
    )
}

@Composable
private fun Logo(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(20.dp), modifier = Modifier.size(64.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(34.dp))
        }
    }
    Spacer(Modifier.height(12.dp))
    Text(title, fontSize = 24.sp)
    Text(sub, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    Spacer(Modifier.height(24.dp))
}

// ============================ الإعداد الأول ============================

@Composable
fun SetupScreen(vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    var pw by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Logo(Icons.Filled.Home, "وصول الحي", "أنشئ كلمة سر تفتح بها التطبيق. البيانات تبقى على هاتفك فقط ولا تحتاج إنترنت")
        PasswordField("كلمة السر (4 أحرف على الأقل)", pw, { pw = it; error = null })
        Spacer(Modifier.height(10.dp))
        PasswordField("أعد كتابة كلمة السر", confirm, { confirm = it; error = null })
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { scope.launch { error = vm.setup(pw, confirm) } },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("متابعة") }
        Spacer(Modifier.height(16.dp))
        Text(
            "لا يوجد بريد إلكتروني ولا خادم. إن نسيت كلمة السر فرمز الاسترداد الذي سيظهر لك بعد هذه الخطوة هو الوسيلة الوحيدة للدخول.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
    }
}

// ============================ عرض رمز الاسترداد ============================

@Composable
fun ShowCodeScreen(vm: AppViewModel) {
    val code by vm.shownCode.collectAsState()
    var saved by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Logo(Icons.Filled.Lock, "رمز الاسترداد", "اكتبه على ورقة واحفظها في مكان آمن. لن يظهر مرة أخرى")
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                code,
                fontSize = 30.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "إن نسيت كلمة السر أدخل هذا الرمز لتعيينها من جديد. من يملك الرمز يستطيع فتح التطبيق، فلا تشاركه مع أحد.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Checkbox(checked = saved, onCheckedChange = { saved = it })
            Text("كتبتُ الرمز وحفظته", fontSize = 14.sp)
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { vm.codeSaved() },
            enabled = saved,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("ابدأ استخدام التطبيق") }
    }
}

// ============================ القفل ============================

@Composable
fun LockScreen(vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    var pw by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var remaining by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            remaining = ((vm.lockUntil() - System.currentTimeMillis() + 999) / 1000).coerceAtLeast(0)
            delay(500)
        }
    }

    fun submit() {
        scope.launch {
            error = vm.unlock(pw)
            if (error == null) pw = ""
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Logo(Icons.Filled.Lock, "وصول الحي", "التطبيق مقفل لحماية بيانات الأهالي")
        PasswordField("كلمة السر", pw, { pw = it; error = null })
        if (remaining > 0) {
            Text("حاول بعد $remaining ثانية", color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        } else {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { submit() },
            enabled = pw.isNotEmpty() && remaining == 0L,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("فتح") }
        TextButton(onClick = { vm.goForgot() }, modifier = Modifier.padding(top = 8.dp)) { Text("نسيت كلمة السر؟") }
    }
}

// ============================ نسيت كلمة السر ============================

@Composable
fun ForgotScreen(vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var wipeAsk by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Logo(Icons.Filled.Lock, "استعادة الدخول", "أدخل رمز الاسترداد ثم اختر كلمة سر جديدة")
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.uppercase().filter { c -> c.isLetterOrDigit() || c == '-' }.take(11); error = null },
            label = { Text("رمز الاسترداد (XXXXX-XXXXX)") },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 18.sp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        PasswordField("كلمة السر الجديدة", pw, { pw = it; error = null })
        Spacer(Modifier.height(10.dp))
        PasswordField("أعد كتابة كلمة السر", confirm, { confirm = it; error = null })
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { scope.launch { error = vm.recover(code, pw, confirm) } },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("تعيين كلمة سر جديدة") }
        TextButton(onClick = { vm.backToLock() }) { Text("رجوع") }

        Spacer(Modifier.height(20.dp))
        Text(
            "فقدت الرمز أيضًا؟ لا توجد وسيلة أخرى لاستعادة الدخول. يمكنك فقط مسح كل البيانات والبدء من جديد.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        TextButton(onClick = { wipeAsk = true }) {
            Text("مسح كل البيانات والبدء من جديد", color = MaterialTheme.colorScheme.error)
        }
    }

    if (wipeAsk) {
        AlertDialog(
            onDismissRequest = { wipeAsk = false },
            title = { Text("مسح كل البيانات؟") },
            text = { Text("ستُحذف كل الأسر والمساعدات وكلمة السر نهائيًا ولا يمكن التراجع.") },
            confirmButton = {
                TextButton(onClick = {
                    wipeAsk = false
                    scope.launch { vm.wipeNow() }
                }) { Text("نعم، امسح كل شيء", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { wipeAsk = false }) { Text("إلغاء") } }
        )
    }
}
