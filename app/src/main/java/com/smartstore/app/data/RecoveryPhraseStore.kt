package com.smartstore.app.data

import android.content.Context

/**
 * كلمة التذكر لاسترجاع كلمة مرور المدير. تُخزَّن بصيغة PBKDF2 مشفرة (وليس نصاً صريحاً)
 * في تفضيلات التطبيق الخاصة، حتى لا تُفقد عند تغيير قاعدة البيانات.
 */
object RecoveryPhraseStore {
    private const val PREFS = "smartstore_recovery"
    private const val KEY = "phrase_hash"
    const val MIN_LENGTH = 8

    fun normalize(phrase: String): String = phrase.trim().lowercase()

    fun hasPhrase(context: Context): Boolean =
        prefs(context).getString(KEY, "").orEmpty().isNotBlank()

    fun save(context: Context, phrase: String) {
        prefs(context).edit().putString(KEY, FinancialYearSecurity.hash(normalize(phrase))).apply()
    }

    fun verify(context: Context, phrase: String): Boolean {
        val stored = prefs(context).getString(KEY, "").orEmpty()
        return stored.isNotBlank() && FinancialYearSecurity.verify(normalize(phrase), stored)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
