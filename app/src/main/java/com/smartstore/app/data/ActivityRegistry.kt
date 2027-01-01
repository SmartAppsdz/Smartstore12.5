package com.smartstore.app.data

import android.content.Context
import com.smartstore.app.ui.StoreProfilePrefs

/**
 * سجل الأنشطة: كل نشاط له قاعدة بيانات مستقلة عبر بادئة لاسم الملفات.
 * النشاط الأول (id = 1) يستعمل الأسماء القديمة دون بادئة، فلا تُفقد بيانات المستخدمين الحاليين.
 */
data class BusinessActivity(val id: Long, val name: String, val type: String)

object ActivityRegistry {
    private const val PREFS = "smartstore_activities"
    private const val KEY_LIST = "list"
    private const val KEY_ACTIVE = "active"
    const val LEGACY_ID = 1L

    @Volatile private var activeId: Long = LEGACY_ID
    @Volatile private var initialized = false

    /** يُستدعى مرة عند بدء النشاط قبل أي وصول إلى قاعدة البيانات. */
    fun init(context: Context) {
        if (initialized) return
        activeId = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_ACTIVE, LEGACY_ID)
        initialized = true
    }

    fun activeId(): Long = activeId

    /** يعيد نوع النشاط الحالي (مثلاً electronics أو clothing أو general). */
    fun activeType(context: Context): String =
        list(context).firstOrNull { it.id == activeId }?.type ?: "general"

    /** لاحقة لمفاتيح التفضيلات (SharedPreferences) لكل نشاط. */
    fun prefSuffix(): String = if (activeId == LEGACY_ID) "" else "_act${activeId}"

    /** بادئة أسماء الملفات للنشاط الحالي. */
    fun dbPrefix(): String = if (activeId == LEGACY_ID) "" else "act${activeId}_"

    fun list(context: Context): List<BusinessActivity> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LIST, null)
        val stored = raw?.lines()?.filter { it.isNotBlank() }?.mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 3) null else p[0].toLongOrNull()?.let { BusinessActivity(it, p[1], p[2]) }
        } ?: emptyList()
        // النشاط الأول يُضاف تلقائياً إذا كان التطبيق مُثبَّتاً قبل هذا الإصدار
        return if (stored.none { it.id == LEGACY_ID }) {
            listOf(BusinessActivity(LEGACY_ID, StoreProfilePrefs.load(context).storeName, "general")) + stored
        } else stored
    }

    /** ينشئ نشاطاً جديداً ويرجع رقمه. نوع النشاط يُقفل بعد الإنشاء. */
    fun create(context: Context, name: String, type: String): Long {
        val all = list(context)
        val newId = (all.maxOfOrNull { it.id } ?: LEGACY_ID) + 1
        val updated = all + BusinessActivity(newId, name.trim(), type)
        save(context, updated)
        return newId
    }

    /** يحذف السجل فقط (يستعمله ActivityVault.deleteActivity). */
    fun removeEntry(context: Context, id: Long) {
        save(context, list(context).filter { it.id != id })
    }

    private fun save(context: Context, items: List<BusinessActivity>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_LIST, items.joinToString("\n") { "${it.id}|${it.name}|${it.type}" })
            .apply()
    }

    /**
     * يبدّل النشاط النشط: يغلق كل قواعد النشاط السابق ثم يحفظ الاختيار.
     * بعدها يجب إعادة إنشاء النشاط (recreate) لبناء الواجهة على القواعد الجديدة.
     */
    fun switchTo(context: Context, id: Long) {
        require(list(context).any { it.id == id }) { "النشاط غير موجود" }
        AppRuntime.reset()
        AppDatabase.reset()
        MasterDatabase.reset()
        activeId = id
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_ACTIVE, id).apply()
    }
}

/** أسماء ملفات قواعد البيانات مع البادئة الخاصة بالنشاط الحالي. */
object DbNames {
    fun resolve(name: String): String = ActivityRegistry.dbPrefix() + name
}
