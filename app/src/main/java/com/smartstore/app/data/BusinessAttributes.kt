package com.smartstore.app.data

import org.json.JSONObject

/**
 * نوع حقل الخاصية الإضافية للمنتج حسب نوع النشاط.
 */
enum class AttributeType {
    TEXT, NUMBER, CHOICE, BOOLEAN, DATE
}

/**
 * تعريف خاصية واحدة مرتبطة بنوع نشاط تجاري.
 */
data class AttributeDef(
    val key: String,
    val labelAr: String,
    val labelFr: String = labelAr,
    val labelEn: String = labelAr,
    val type: AttributeType = AttributeType.TEXT,
    val options: List<String> = emptyList(),
    val showInPos: Boolean = false,
    val requiredOnSale: Boolean = false,
    val showInReport: Boolean = false
) {
    fun label(lang: String): String = when (lang) {
        "fr" -> labelFr
        "en" -> labelEn
        else -> labelAr
    }
}

/**
 * كتالوج الخصائص المسبقة لكل نوع نشاط تجاري.
 * ملاحظة: حقل الماركة (brand) والموقع (location) ورمز المحل (shopCode) موجودة أصلاً في Product
 * ولا يتم تكرارها هنا لتفادي الازدواجية.
 */
object BusinessAttributeCatalog {

    private val ELECTRONICS = listOf(
        AttributeDef("color", "اللون", "Couleur", "Color"),
        AttributeDef("storage", "السعة", "Stockage", "Storage", AttributeType.CHOICE, listOf("32GB", "64GB", "128GB", "256GB", "512GB", "1TB")),
        AttributeDef("condition", "الحالة", "État", "Condition", AttributeType.CHOICE, listOf("جديد", "مستعمل")),
        AttributeDef("imei", "IMEI / الرقم التسلسلي", "IMEI / N° série", "IMEI / Serial", AttributeType.TEXT, showInPos = true, showInReport = true),
        AttributeDef("warranty", "مدة الضمان", "Garantie", "Warranty", AttributeType.TEXT)
    )

    private val CLOTHING = listOf(
        AttributeDef("size", "المقاس", "Taille", "Size", AttributeType.CHOICE, listOf("XS", "S", "M", "L", "XL", "XXL", "XXXL"), showInPos = true, showInReport = true),
        AttributeDef("color", "اللون", "Couleur", "Color", showInPos = true),
        AttributeDef("gender", "الجنس", "Genre", "Gender", AttributeType.CHOICE, listOf("رجالي", "نسائي", "أطفال", "للجنسين")),
        AttributeDef("season", "الموسم", "Saison", "Season", AttributeType.CHOICE, listOf("صيفي", "شتوي", "خريفي", "ربيعي", "طوال العام"))
    )

    private val RESTAURANT = listOf(
        AttributeDef("portionSize", "الحجم", "Portion", "Size", AttributeType.CHOICE, listOf("صغير", "وسط", "كبير"), showInPos = true),
        AttributeDef("kitchenCategory", "فئة المطبخ", "Catégorie cuisine", "Kitchen Category", AttributeType.TEXT, showInReport = true),
        AttributeDef("prepTime", "وقت التحضير (دقيقة)", "Temps prép. (min)", "Prep time (min)", AttributeType.NUMBER),
        AttributeDef("modifiers", "الإضافات / التعديلات", "Suppléments", "Modifiers", AttributeType.TEXT, showInPos = true)
    )

    private val PHARMACY = listOf(
        AttributeDef("expiryDate", "تاريخ الصلاحية", "Date d'expiration", "Expiry Date", AttributeType.DATE, showInPos = true, showInReport = true),
        AttributeDef("batchNo", "رقم الدفعة", "N° lot", "Batch No", AttributeType.TEXT, showInReport = true),
        AttributeDef("requiresRx", "يتطلب وصفة طبية", "Sur ordonnance", "Requires Rx", AttributeType.BOOLEAN, showInPos = true)
    )

    private val GROCERY = listOf(
        AttributeDef("expiryDate", "تاريخ الصلاحية", "Date d'expiration", "Expiry Date", AttributeType.DATE, showInReport = true),
        AttributeDef("saleUnit", "وحدة البيع", "Unité de vente", "Sale Unit", AttributeType.CHOICE, listOf("قطعة", "كيلو", "علبة", "كرتون"), showInPos = true)
    )

    private val RETAIL = listOf(
        AttributeDef("expiryDate", "تاريخ الصلاحية", "Date d'expiration", "Expiry Date", AttributeType.DATE, showInReport = true),
        AttributeDef("saleUnit", "وحدة البيع", "Unité de vente", "Sale Unit", AttributeType.CHOICE, listOf("قطعة", "كيلو", "علبة", "كرتون"))
    )

    private val SERVICES = listOf(
        AttributeDef("workOrderNo", "رقم أمر العمل", "N° ordre travail", "Work Order No", AttributeType.TEXT, showInPos = true, showInReport = true),
        AttributeDef("technician", "الفني المسؤول", "Technicien", "Technician", AttributeType.TEXT, showInReport = true),
        AttributeDef("serviceStatus", "حالة الخدمة", "Statut service", "Service Status", AttributeType.CHOICE, listOf("قيد الانتظار", "قيد التنفيذ", "جاهز", "مُسلَّم"), showInPos = true, showInReport = true)
    )

    private val WHOLESALE = listOf(
        AttributeDef("minOrderQty", "الحد الأدنى للطلب", "Qté min commande", "Min Order Qty", AttributeType.NUMBER),
        AttributeDef("wholesalePrice", "سعر الجملة", "Prix de gros", "Wholesale Price", AttributeType.NUMBER, showInPos = true, showInReport = true)
    )

    fun forType(typeCode: String): List<AttributeDef> = when (typeCode) {
        "electronics" -> ELECTRONICS
        "clothing" -> CLOTHING
        "restaurant" -> RESTAURANT
        "pharmacy" -> PHARMACY
        "grocery" -> GROCERY
        "retail" -> RETAIL
        "services" -> SERVICES
        "wholesale" -> WHOLESALE
        else -> emptyList()
    }

    fun posAttributes(typeCode: String): List<AttributeDef> =
        forType(typeCode).filter { it.showInPos }

    fun reportAttributes(typeCode: String): List<AttributeDef> =
        forType(typeCode).filter { it.showInReport }

    fun hasAttributes(typeCode: String): Boolean =
        forType(typeCode).isNotEmpty()

    /** يحوّل JSON المخزّن في Product.attributesJson إلى خريطة آمنة بدون رمي أخطاء. */
    fun parse(json: String): Map<String, String> {
        if (json.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val result = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k, "").trim()
                if (v.isNotEmpty()) result[k] = v
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    /** يحوّل خريطة الخصائص إلى JSON مع تجاهل القيم الفارغة. */
    fun encode(values: Map<String, String>): String {
        val obj = JSONObject()
        values.forEach { (k, v) ->
            val trimmed = v.trim()
            if (k.isNotBlank() && trimmed.isNotEmpty()) {
                obj.put(k, trimmed)
            }
        }
        return if (obj.length() == 0) "" else obj.toString()
    }


    private val OPTION_LABELS: Map<String, Pair<String, String>> = mapOf(
        "جديد" to ("Neuf" to "New"),
        "مستعمل" to ("Occasion" to "Used"),
        "رجالي" to ("Homme" to "Men"),
        "نسائي" to ("Femme" to "Women"),
        "أطفال" to ("Enfants" to "Kids"),
        "للجنسين" to ("Unisexe" to "Unisex"),
        "صيفي" to ("Été" to "Summer"),
        "شتوي" to ("Hiver" to "Winter"),
        "خريفي" to ("Automne" to "Autumn"),
        "ربيعي" to ("Printemps" to "Spring"),
        "طوال العام" to ("Toute l'année" to "All Year"),
        "صغير" to ("Petit" to "Small"),
        "وسط" to ("Moyen" to "Medium"),
        "كبير" to ("Grand" to "Large"),
        "قطعة" to ("Pièce" to "Piece"),
        "كيلو" to ("Kg" to "Kg"),
        "علبة" to ("Boîte" to "Box"),
        "كرتون" to ("Carton" to "Carton"),
        "قيد الانتظار" to ("En attente" to "Pending"),
        "قيد التنفيذ" to ("En cours" to "In Progress"),
        "جاهز" to ("Prêt" to "Ready"),
        "مُسلَّم" to ("Livré" to "Delivered")
    )

    /** يترجم قيمة الخيار للعرض فقط مع إبقاء القيمة المخزنة ثابتة داخل قاعدة البيانات. */
    fun optionLabel(value: String, lang: String): String {
        val pair = OPTION_LABELS[value] ?: return value
        return when (lang) {
            "fr" -> pair.first
            "en" -> pair.second
            else -> value
        }
    }

    /** يعيد قائمة أزواج (نص العرض، النبرة اللونية) لعرضها كشرائح أنيقة. */
    fun chipItems(
        typeCode: String,
        attributesJson: String,
        lang: String,
        onlyPos: Boolean = false
    ): List<Pair<String, String>> {
        if (attributesJson.isBlank()) return emptyList()
        val parsed = parse(attributesJson)
        if (parsed.isEmpty()) return emptyList()
        val defs = if (onlyPos) posAttributes(typeCode) else forType(typeCode)
        return defs.mapNotNull { def ->
            val raw = parsed[def.key] ?: return@mapNotNull null
            when {
                def.type == AttributeType.BOOLEAN -> if (raw == "true") def.label(lang) to "danger" else null
                def.key == "expiryDate" -> "${def.label(lang)}: $raw" to "warn"
                def.key == "condition" && raw == "مستعمل" -> optionLabel(raw, lang) to "warn"
                def.key == "serviceStatus" && raw == "جاهز" -> optionLabel(raw, lang) to "success"
                def.type == AttributeType.CHOICE -> "${def.label(lang)}: ${optionLabel(raw, lang)}" to "accent"
                else -> "${def.label(lang)}: $raw" to "accent"
            }
        }
    }

    /** يعيد نصاً مختصراً للخصائص المعبّأة لعرضها في البطاقات أو شاشة البيع أو Excel. */
    fun formatSummary(
        typeCode: String,
        attributesJson: String,
        lang: String = "ar",
        onlyPos: Boolean = false,
        onlyReport: Boolean = false,
        separator: String = " • "
    ): String {
        if (attributesJson.isBlank()) return ""
        val parsed = parse(attributesJson)
        if (parsed.isEmpty()) return ""
        val defs = when {
            onlyPos -> posAttributes(typeCode)
            onlyReport -> reportAttributes(typeCode)
            else -> forType(typeCode)
        }
        val parts = defs.mapNotNull { def ->
            val raw = parsed[def.key] ?: return@mapNotNull null
            if (def.type == AttributeType.BOOLEAN) {
                if (raw == "true") def.label(lang) else null
            } else "${def.label(lang)}: $raw"
        }
        if (parts.isNotEmpty()) return parts.joinToString(separator)
        // fallback للعرض العام إذا كانت هناك قيم مخزنة لم تُطابق نوع النشاط الحالي
        return if (!onlyPos && !onlyReport) {
            parsed.entries.joinToString(separator) { "${it.key}: ${it.value}" }
        } else ""
    }
}
