package com.smartstore.app.data

import android.content.Context
import androidx.fragment.app.FragmentActivity
import com.smartstore.app.security.SecretVault
import com.smartstore.app.data.PinSecurity

/**
 * رموز الحذف لكل نشاط، ومخزن كلمات السر المشفّرة لكل حساب، وعملية الحذف.
 * كل ذلك في SharedPreferences منفصلة عن قواعد البيانات.
 */
object ActivityVault {
    private const val CODES = "smartstore_activity_codes"
    private const val VAULT = "smartstore_vault"

    // ---------- رموز الحذف ----------

    fun setCodes(context: Context, id: Long, revealCode: String, confirmCode: String) {
        context.getSharedPreferences(CODES, Context.MODE_PRIVATE).edit()
            .putString("reveal_$id", PinSecurity.hash(revealCode))
            .putString("confirm_$id", PinSecurity.hash(confirmCode))
            .apply()
    }

    fun hasCodes(context: Context, id: Long): Boolean =
        context.getSharedPreferences(CODES, Context.MODE_PRIVATE).contains("reveal_$id")

    fun checkReveal(context: Context, id: Long, code: String): Boolean {
        val stored = context.getSharedPreferences(CODES, Context.MODE_PRIVATE).getString("reveal_$id", null) ?: return false
        return PinSecurity.verify(code, stored)
    }

    fun checkConfirm(context: Context, id: Long, code: String): Boolean {
        val stored = context.getSharedPreferences(CODES, Context.MODE_PRIVATE).getString("confirm_$id", null) ?: return false
        return PinSecurity.verify(code, stored)
    }

    // ---------- كلمات السر المشفّرة ----------

    data class VaultRow(val activityId: Long, val username: String, val encrypted: String)

    /** يشفّر كلمة السر بعد تأكيد البصمة ثم يحفظها. إن تعذّرت البصمة لا تُحفظ. */
    fun storePassword(
        activity: FragmentActivity,
        activityId: Long,
        username: String,
        password: String,
        onDone: () -> Unit
    ) {
        val cipher = SecretVault.newEncryptCipher()
        if (cipher == null) { onDone(); return }
        SecretVault.authenticate(
            activity, cipher, "حفظ كلمة السر",
            onSuccess = { c ->
                add(activity, activityId, username, SecretVault.encrypt(c, password))
                onDone()
            },
            onError = { onDone() }
        )
    }

    private fun add(context: Context, id: Long, username: String, encrypted: String) {
        val sp = context.getSharedPreferences(VAULT, Context.MODE_PRIVATE)
        val current = sp.getString("a_$id", "") ?: ""
        val rows = current.lines().filter { it.isNotBlank() && !it.startsWith("$username\t") } + "$username\t$encrypted"
        sp.edit().putString("a_$id", rows.joinToString("\n")).apply()
    }

    fun rows(context: Context): List<VaultRow> {
        val sp = context.getSharedPreferences(VAULT, Context.MODE_PRIVATE)
        return sp.all.keys.filter { it.startsWith("a_") }.flatMap { key ->
            val id = key.removePrefix("a_").toLongOrNull() ?: return@flatMap emptyList()
            (sp.getString(key, "") ?: "").lines().filter { it.contains('\t') }.map { line ->
                val (u, e) = line.split('\t', limit = 2)
                VaultRow(id, u, e)
            }
        }
    }

    // ---------- الحذف ----------

    /**
     * يحذف نشاطاً غير نشط: قواعده وتفضيلاته وسجله ورموزه وكلمات سره.
     * لا يحذف النشاط الحالي ولا النشاط الأول (القديم).
     */
    fun deleteActivity(context: Context, id: Long): Boolean {
        if (id == ActivityRegistry.LEGACY_ID || id == ActivityRegistry.activeId()) return false
        context.databaseList().filter { it.startsWith("act${id}_") }.forEach { context.deleteDatabase(it) }
        val suffix = "_act$id"
        listOf("smartstore", "smartstore_store_profile", "smartstore_setup").forEach { name ->
            context.getSharedPreferences(name + suffix, Context.MODE_PRIVATE).edit().clear().apply()
        }
        context.getSharedPreferences("smartstore_setup", Context.MODE_PRIVATE).edit()
            .remove("done_v10_5$suffix").remove("lat$suffix").remove("lng$suffix").apply()
        context.getSharedPreferences(CODES, Context.MODE_PRIVATE).edit()
            .remove("reveal_$id").remove("confirm_$id").apply()
        context.getSharedPreferences(VAULT, Context.MODE_PRIVATE).edit().remove("a_$id").apply()
        ActivityRegistry.removeEntry(context, id)
        return true
    }
}
