package com.wusool.alhay

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { SETUP, SHOW_CODE, LOCK, FORGOT, APP }

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as App
    private val store get() = app.store
    private val repo get() = app.repo
    private val dao get() = app.db.dao()

    // ---------------- بيانات ----------------
    val households = dao.households().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val persons = dao.persons().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val aids = dao.aids().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---------------- الشاشات ----------------
    val screen = MutableStateFlow(if (app.store.hasPassword()) Screen.LOCK else Screen.SETUP)
    val shownCode = MutableStateFlow("")
    val toast = MutableStateFlow<String?>(null)

    private var bgAt = 0L

    fun say(msg: String) {
        toast.value = msg
        viewModelScope.launch {
            delay(2200)
            if (toast.value == msg) toast.value = null
        }
    }

    // ---------------- الإعداد الأول ----------------
    private fun passwordError(pw: String, confirm: String): String? = when {
        pw.length < 4 -> "كلمة السر 4 أحرف أو أرقام على الأقل"
        pw != confirm -> "كلمتا السر غير متطابقتين"
        else -> null
    }

    /** يعيد رسالة خطأ أو null. */
    suspend fun setup(pw: String, confirm: String): String? {
        passwordError(pw, confirm)?.let { return it }
        withContext(Dispatchers.Default) {
            store.setPassword(pw)
            shownCode.value = store.newRecoveryCode()
        }
        store.resetFails()
        screen.value = Screen.SHOW_CODE
        return null
    }

    fun codeSaved() {
        shownCode.value = ""
        screen.value = Screen.APP
    }

    // ---------------- القفل والدخول ----------------
    fun lockUntil(): Long = store.lockUntil

    fun lock() {
        if (store.hasPassword()) screen.value = Screen.LOCK
    }

    fun onBackground() {
        bgAt = SystemClock.elapsedRealtime()
    }

    fun onForeground() {
        if (screen.value == Screen.APP && bgAt > 0 && SystemClock.elapsedRealtime() - bgAt > 60_000L) lock()
        bgAt = 0
    }

    private fun registerFail() {
        val f = store.failCount + 1
        store.failCount = f
        if (f >= 5) {
            val secs = (30L shl (f - 5).coerceAtMost(5)).coerceAtMost(900L)
            store.lockUntil = System.currentTimeMillis() + secs * 1000
        }
    }

    /** يعيد رسالة خطأ أو null عند النجاح. */
    suspend fun unlock(pw: String): String? {
        val wait = store.lockUntil - System.currentTimeMillis()
        if (wait > 0) return "انتظر ${(wait + 999) / 1000} ثانية قبل المحاولة"
        val ok = withContext(Dispatchers.Default) { store.checkPassword(pw) }
        return if (ok) {
            store.resetFails()
            screen.value = Screen.APP
            null
        } else {
            registerFail()
            val left = 5 - store.failCount
            if (store.lockUntil > System.currentTimeMillis()) "كلمة السر خاطئة. حاول لاحقًا"
            else "كلمة السر خاطئة" + if (left in 1..4) " (تبقّى $left محاولات قبل التأخير)" else ""
        }
    }

    fun goForgot() {
        screen.value = Screen.FORGOT
    }

    fun backToLock() {
        screen.value = Screen.LOCK
    }

    /** استعادة الدخول برمز الاسترداد. يُنشئ رمزًا جديدًا ويعرضه. */
    suspend fun recover(code: String, pw: String, confirm: String): String? {
        val wait = store.lockUntil - System.currentTimeMillis()
        if (wait > 0) return "انتظر ${(wait + 999) / 1000} ثانية قبل المحاولة"
        passwordError(pw, confirm)?.let { return it }
        val ok = withContext(Dispatchers.Default) { store.checkRecovery(code) }
        if (!ok) {
            registerFail()
            return "رمز الاسترداد غير صحيح"
        }
        withContext(Dispatchers.Default) {
            store.setPassword(pw)
            shownCode.value = store.newRecoveryCode()
        }
        store.resetFails()
        screen.value = Screen.SHOW_CODE
        return null
    }

    // ---------------- الإعدادات ----------------
    suspend fun changePassword(old: String, new: String, confirm: String): String? {
        val ok = withContext(Dispatchers.Default) { store.checkPassword(old) }
        if (!ok) return "كلمة السر الحالية غير صحيحة"
        passwordError(new, confirm)?.let { return it }
        withContext(Dispatchers.Default) { store.setPassword(new) }
        return null
    }

    /** يعيد (الرمز الجديد، رسالة الخطأ). */
    suspend fun regenCode(pw: String): Pair<String?, String?> {
        val ok = withContext(Dispatchers.Default) { store.checkPassword(pw) }
        if (!ok) return null to "كلمة السر غير صحيحة"
        val code = withContext(Dispatchers.Default) { store.newRecoveryCode() }
        return code to null
    }

    /** يمسح كل البيانات وكلمة السر ويعود لشاشة الإعداد. يعيد رسالة خطأ أو null. */
    suspend fun wipeAll(pw: String): String? {
        val ok = withContext(Dispatchers.Default) { store.checkPassword(pw) }
        if (!ok) return "كلمة السر غير صحيحة"
        wipeNow()
        return null
    }

    /** يمسح سجلات الأسر والأفراد والمساعدات مع إبقاء كلمة السر ورمز الاسترداد. */
    suspend fun wipeRecords(pw: String): String? {
        val ok = withContext(Dispatchers.Default) { store.checkPassword(pw) }
        if (!ok) return "كلمة السر غير صحيحة"
        withContext(Dispatchers.IO) {
            app.db.clearAllTables()
        }
        return null
    }

    /** مسح بلا كلمة سر (من شاشة «نسيت كلمة السر» بعد تأكيد صريح). */
    suspend fun wipeNow() {
        withContext(Dispatchers.IO) {
            app.db.clearAllTables()
            store.clearAll()
        }
        screen.value = Screen.SETUP
    }

    // ---------------- عمليات البيانات ----------------
    suspend fun saveHousehold(id: String?, d: HouseholdDraft) = repo.saveHousehold(id, d)
    suspend fun deleteHousehold(id: String) = repo.deleteHousehold(id)
    suspend fun setNeedy(id: String, needy: Boolean) = repo.setNeedy(id, needy)
    suspend fun saveAid(hid: String, d: AidDraft) = repo.saveAid(hid, d)
    suspend fun deleteAid(a: Aid) = repo.deleteAid(a)
}
