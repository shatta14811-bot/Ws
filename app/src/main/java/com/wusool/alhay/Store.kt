package com.wusool.alhay

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** تخزين مشفّر: كلمة السر ورمز الاسترداد (مجزّآن) ومفتاح القاعدة وعدّاد المحاولات. */
class Store(ctx: Context) {

    private val sp = EncryptedSharedPreferences.create(
        ctx,
        "wusool_secure",
        MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private fun get(k: String): String? = sp.getString(k, null)

    private fun put(k: String, v: String?) {
        val e = sp.edit()
        if (v == null) e.remove(k) else e.putString(k, v)
        e.apply()
    }

    // ---- مفتاح قاعدة البيانات ----
    fun dbKey(): ByteArray {
        var k = get("dbk")
        if (k == null) {
            val b = ByteArray(32)
            SecureRandom().nextBytes(b)
            k = Base64.encodeToString(b, Base64.NO_WRAP)
            put("dbk", k)
        }
        return k.toByteArray()
    }

    // ---- كلمة السر ----
    fun hasPassword(): Boolean = get("pw") != null

    fun setPassword(pw: String) = putHash("pw", "pws", pw)

    fun checkPassword(pw: String): Boolean = checkHash("pw", "pws", pw)

    // ---- رمز الاسترداد ----
    /** يولّد رمزًا جديدًا، يحفظ بصمته فقط، ويعيده بصيغة XXXXX-XXXXX لمرة واحدة. */
    fun newRecoveryCode(): String {
        val r = SecureRandom()
        val raw = (1..10).map { CODE_ALPHABET[r.nextInt(CODE_ALPHABET.length)] }.joinToString("")
        putHash("rc", "rcs", raw)
        return raw.substring(0, 5) + "-" + raw.substring(5)
    }

    fun checkRecovery(input: String): Boolean {
        val norm = input.uppercase().filter { it.isLetterOrDigit() }
        if (norm.length != 10) return false
        return checkHash("rc", "rcs", norm)
    }

    // ---- تهدئة المحاولات الخاطئة ----
    var failCount: Int
        get() = sp.getInt("fc", 0)
        set(v) {
            sp.edit().putInt("fc", v).apply()
        }

    var lockUntil: Long
        get() = sp.getLong("lu", 0L)
        set(v) {
            sp.edit().putLong("lu", v).apply()
        }

    fun resetFails() {
        failCount = 0
        lockUntil = 0L
    }

    /** مسح كلمة السر والرمز والعدّادات. مفتاح القاعدة يبقى لأن ملف القاعدة المفتوح مشفّر به. */
    fun clearAll() {
        sp.edit().remove("pw").remove("pws").remove("rc").remove("rcs").remove("fc").remove("lu").apply()
    }

    // ---- داخلي ----
    private fun putHash(kh: String, ks: String, secret: String) {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        put(ks, Base64.encodeToString(salt, Base64.NO_WRAP))
        put(kh, Base64.encodeToString(hash(secret, salt), Base64.NO_WRAP))
    }

    private fun checkHash(kh: String, ks: String, secret: String): Boolean {
        val s = get(ks) ?: return false
        val h = get(kh) ?: return false
        val calc = hash(secret, Base64.decode(s, Base64.NO_WRAP))
        return MessageDigest.isEqual(calc, Base64.decode(h, Base64.NO_WRAP))
    }

    private fun hash(secret: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(PBEKeySpec(secret.toCharArray(), salt, 120_000, 256))
            .encoded

    companion object {
        const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    }
}
