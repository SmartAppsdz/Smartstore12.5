package com.smartstore.app

/**
 * تعريف نسخة التطبيق الحالية (Standard أو Enterprise) من Gradle Product Flavors.
 * استخدم `EditionConfig.isEnterprise` لإظهار أو إخفاء ميزات Enterprise دون تكرار المشروع.
 */
object EditionConfig {
    val isEnterprise: Boolean
        get() = BuildConfig.IS_ENTERPRISE

    val displayEdition: String
        get() = if (isEnterprise) "Enterprise" else "Standard"
}
