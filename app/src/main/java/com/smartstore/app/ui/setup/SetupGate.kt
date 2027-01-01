package com.smartstore.app.ui.setup

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.smartstore.app.AppLanguage
import com.smartstore.app.data.ActivityRegistry
import com.smartstore.app.ui.StoreProfile
import com.smartstore.app.ui.StoreProfilePrefs
import com.smartstore.app.util.findActivity
import com.smartstore.app.util.findFragmentActivity

/** رمز العملة المعروض في التطبيق والفواتير لكل رمز اختاره المستخدم. */
fun currencySymbolOf(code: String): String = when (code) {
    "DZD" -> "د.ج"
    "MAD" -> "د.م"
    "TND" -> "د.ت"
    "EUR" -> "€"
    "USD" -> "$"
    else -> "د.ج"
}

/** بيانات حساب المدير المنتظرة لنشاط جديد، تُنفَّذ عند أول فتح لذلك النشاط. */
object PendingAdmin {
    @Volatile var username: String? = null
    @Volatile var password: String? = null
    fun set(user: String, pass: String) { username = user; password = pass }
    fun take(): Pair<String, String>? {
        val u = username ?: return null
        val p = password ?: return null
        username = null; password = null
        return u to p
    }
}

/** حالة الإعداد الأولي لكل نشاط (علامة الانتهاء وإحداثيات الموقع). */
object SetupPrefs {
    private const val P = "smartstore_setup"
    private fun doneKey() = "done_v10_5" + ActivityRegistry.prefSuffix()

    fun isDone(ctx: Context): Boolean =
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).getBoolean(doneKey(), false)

    /** يحفظ بيانات المتجر في تفضيلات النشاط الحالي ويطبّق اللغة المختارة. */
    fun applyStore(ctx: Context, s: StoreSetup) {
        StoreProfilePrefs.save(
            ctx,
            StoreProfile(
                storeName = s.storeName,
                phone = s.phone,
                address = s.address,
                currency = currencySymbolOf(s.currencyCode),
                showCurrency = true
            )
        )
        AppLanguage.set(ctx, s.languageTag)
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit()
            .putFloat("lat" + ActivityRegistry.prefSuffix(), (s.latitude ?: 0.0).toFloat())
            .putFloat("lng" + ActivityRegistry.prefSuffix(), (s.longitude ?: 0.0).toFloat())
            .apply()
    }

    fun markDone(ctx: Context) {
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit().putBoolean(doneKey(), true).apply()
    }
}

/**
 * تدفق أول تشغيل لكل نشاط: المتجر ثم حساب المدير، ثم إعادة تشغيل النشاط لتطبيق اللغة.
 * إذا كان هناك حساب مدير منتظر (نشاط جديد) يُنفَّذ تلقائياً ثم يُفتح التطبيق.
 */
@Composable
fun SetupGate(
    onCreateAdmin: (username: String, password: String) -> Unit,
    content: @Composable () -> Unit
) {
    val ctx = LocalContext.current
    var done by remember { mutableStateOf(SetupPrefs.isDone(ctx)) }
    var step by rememberSaveable { mutableStateOf(1) }
    var store by remember { mutableStateOf<StoreSetup?>(null) }

    // نشاط جديد: حساب المدير أُدخل سابقاً، ينفَّذ الآن على قاعدة النشاط الجديد
    LaunchedEffect(Unit) {
        if (!done) {
            PendingAdmin.take()?.let { (u, p) ->
                onCreateAdmin(u, p)
                SetupPrefs.markDone(ctx)
                done = true
            }
        }
    }

    if (done) {
        content()
        return
    }
    if (PendingAdmin.username != null) {
        // انتظار تنفيذ حساب المدير للنشاط الجديد دون وميض لشاشة الإعداد
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize())
        return
    }
    when (step) {
        1 -> SetupStoreScreen(onNext = { s ->
            store = s
            step = 2
        })
        else -> AccountSetupScreen(
            onBack = { step = 1 },
            onFinish = { user, pass ->
                store?.let { SetupPrefs.applyStore(ctx, it) }
                onCreateAdmin(user, pass)
                SetupPrefs.markDone(ctx)
                done = true
                val act = ctx.findFragmentActivity()
                val finish: () -> Unit = { ctx.findActivity()?.recreate() }
                if (act != null) {
                    com.smartstore.app.data.ActivityVault.storePassword(
                        act, com.smartstore.app.data.ActivityRegistry.activeId(), user, pass, finish
                    )
                } else finish()
            }
        )
    }
}
