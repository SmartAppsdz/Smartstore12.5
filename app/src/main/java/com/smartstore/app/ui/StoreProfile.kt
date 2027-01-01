package com.smartstore.app.ui

import android.content.Context
import java.util.Locale

/** بيانات المتجر والعملة. المصدر الوحيد: SharedPreferences (بدون تغيير مخطط Room). */
data class StoreProfile(
    val storeName: String = "SmartStore",
    val phone: String = "",
    val address: String = "",
    val currency: String = "د.ج",
    val showCurrency: Boolean = true,
    val tvaEnabled: Boolean = false,
    val tvaPercent: Double = 19.0
)

object StoreProfilePrefs {
    private fun prefName() = "smartstore_store_profile" + com.smartstore.app.data.ActivityRegistry.prefSuffix()
    private const val KEY_NAME = "store_name"
    private const val KEY_PHONE = "store_phone"
    private const val KEY_ADDRESS = "store_address"
    private const val KEY_CURRENCY = "currency"
    private const val KEY_SHOW_CURRENCY = "show_currency"
    private const val KEY_TVA_ENABLED = "tva_enabled"
    private const val KEY_TVA_PERCENT = "tva_percent"

    /** نسخة في الذاكرة: تستعملها الفواتير وعرض الأسعار دون تمرير Context. */
    @Volatile
    var current: StoreProfile = StoreProfile()
        private set

    fun load(context: Context): StoreProfile {
        val sp = context.getSharedPreferences(prefName(), Context.MODE_PRIVATE)
        val profile = StoreProfile(
            storeName = sp.getString(KEY_NAME, "SmartStore")?.ifBlank { "SmartStore" } ?: "SmartStore",
            phone = sp.getString(KEY_PHONE, "") ?: "",
            address = sp.getString(KEY_ADDRESS, "") ?: "",
            currency = sp.getString(KEY_CURRENCY, "د.ج")?.ifBlank { "د.ج" } ?: "د.ج",
            showCurrency = sp.getBoolean(KEY_SHOW_CURRENCY, true),
            tvaEnabled = sp.getBoolean(KEY_TVA_ENABLED, false),
            tvaPercent = sp.getFloat(KEY_TVA_PERCENT, 19f).toDouble().coerceIn(0.0, 100.0)
        )
        current = profile
        return profile
    }

    fun save(context: Context, profile: StoreProfile) {
        val sp = context.getSharedPreferences(prefName(), Context.MODE_PRIVATE)
        sp.edit()
            .putString(KEY_NAME, profile.storeName.trim().ifBlank { "SmartStore" })
            .putString(KEY_PHONE, profile.phone.trim())
            .putString(KEY_ADDRESS, profile.address.trim())
            .putString(KEY_CURRENCY, profile.currency.trim().ifBlank { "د.ج" })
            .putBoolean(KEY_SHOW_CURRENCY, profile.showCurrency)
            .putBoolean(KEY_TVA_ENABLED, profile.tvaEnabled)
            .putFloat(KEY_TVA_PERCENT, profile.tvaPercent.coerceIn(0.0, 100.0).toFloat())
            .apply()
        current = load(context)
    }
}

/** تنسيق المبالغ: الرمز قبل المبلغ للدولار واليورو والجنيه، وبعده لبقية العملات. */
object CurrencyFormat {
    private val prefixSymbols = setOf("$", "€", "£")

    fun format(
        value: Double,
        symbol: String = StoreProfilePrefs.current.currency,
        show: Boolean = StoreProfilePrefs.current.showCurrency
    ): String {
        val number = String.format(Locale.US, "%,.2f", value)
        if (!show || symbol.isBlank()) return number
        return if (symbol in prefixSymbols) "$symbol$number" else "$number $symbol"
    }
}

fun formatMoneyWithProfile(value: Double, profile: StoreProfile): String =
    CurrencyFormat.format(value, profile.currency, profile.showCurrency)
