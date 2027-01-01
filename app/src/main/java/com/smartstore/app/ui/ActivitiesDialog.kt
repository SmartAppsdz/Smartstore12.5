package com.smartstore.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.smartstore.app.data.ActivityRegistry
import com.smartstore.app.data.ActivityVault
import com.smartstore.app.data.BusinessActivity
import com.smartstore.app.security.PasswordVaultScreen
import com.smartstore.app.security.VaultEntry
import com.smartstore.app.ui.setup.BUSINESS_TYPES
import com.smartstore.app.ui.setup.NewActivityFlow
import com.smartstore.app.util.findActivity

/** زر النشاط في الشريط العلوي: يفتح قائمة الأنشطة. */
@Composable
fun ActivitySwitchButton() {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(SmartIcons.StoreBrand, contentDescription = tr("النشاط"))
    }
    if (open) ActivitiesDialog { open = false }
}

fun activityTypeLabel(code: String): String =
    BUSINESS_TYPES.firstOrNull { it.code == code }?.label ?: code

/** قائمة الأنشطة: التبديل، الحذف بالرموز، مدير كلمات السر، ونشاط جديد. */
@Composable
fun ActivitiesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var activities by remember { mutableStateOf(ActivityRegistry.list(context)) }
    val activeId = ActivityRegistry.activeId()
    var pending by remember { mutableStateOf<BusinessActivity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var vault by remember { mutableStateOf(false) }
    var askReveal by remember { mutableStateOf<BusinessActivity?>(null) }
    var askConfirm by remember { mutableStateOf<BusinessActivity?>(null) }
    var revealed by remember { mutableStateOf<Long?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("الأنشطة"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                activities.forEach { a ->
                    val isActive = a.id == activeId
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { if (isActive) onDismiss() else pending = a },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(a.name, fontWeight = FontWeight.SemiBold)
                                Text(activityTypeLabel(a.type), style = MaterialTheme.typography.bodySmall)
                            }
                            if (isActive) Icon(SmartIcons.Check, contentDescription = null)
                        }
                        // زر الحذف يظهر بعد رمز الإظهار فقط، ولا يظهر للنشاط الحالي أو الأول
                        if (!isActive && a.id != ActivityRegistry.LEGACY_ID) {
                            if (revealed == a.id) {
                                IconButton(onClick = { askConfirm = a }) {
                                    Icon(SmartIcons.Delete, contentDescription = tr("حذف"), tint = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                IconButton(onClick = { askReveal = a }) {
                                    Icon(SmartIcons.Key, contentDescription = tr("إظهار الحذف"))
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                TextButton(onClick = { vault = true }, modifier = Modifier.fillMaxWidth()) { Text(tr("مدير كلمات السر")) }
                TextButton(onClick = { creating = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(SmartIcons.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("نشاط جديد"))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("إغلاق")) } }
    )

    // التبديل مع تأكيد
    pending?.let { target ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(tr("تبديل النشاط")) },
            text = { Text(tr("الانتقال إلى «{0}»؟", target.name)) },
            confirmButton = {
                TextButton(onClick = {
                    ActivityRegistry.switchTo(context, target.id)
                    context.findActivity()?.recreate()
                }) { Text(tr("تبديل")) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(tr("إلغاء")) } }
        )
    }

    // رمز الإظهار
    askReveal?.let { target ->
        CodeDialog(
            title = tr("رمز إظهار الحذف"),
            onDismiss = { askReveal = null },
            onOk = { code ->
                when {
                    !ActivityVault.hasCodes(context, target.id) -> message = "هذا النشاط لا يملك رموز حذف."
                    ActivityVault.checkReveal(context, target.id, code) -> revealed = target.id
                    else -> message = "رمز غير صحيح."
                }
                askReveal = null
            }
        )
    }

    // رمز التأكيد ثم الحذف
    askConfirm?.let { target ->
        CodeDialog(
            title = tr("رمز تأكيد الحذف «{0}»", target.name),
            onDismiss = { askConfirm = null },
            onOk = { code ->
                if (ActivityVault.checkConfirm(context, target.id, code)) {
                    if (ActivityVault.deleteActivity(context, target.id)) {
                        activities = ActivityRegistry.list(context)
                        revealed = null
                        message = null
                    } else message = "تعذّر حذف النشاط."
                } else message = "رمز التأكيد غير صحيح."
                askConfirm = null
            }
        )
    }

    if (vault) {
        Dialog(onDismissRequest = { vault = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val names = activities.associate { it.id to it.name }
                val entries = ActivityVault.rows(context).map {
                    VaultEntry(names[it.activityId] ?: "نشاط محذوف", it.username, it.encrypted)
                }
                PasswordVaultScreen(entries = entries, onBack = { vault = false })
            }
        }
    }

    if (creating) {
        Dialog(onDismissRequest = { creating = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                NewActivityFlow(onCancel = { creating = false })
            }
        }
    }
}

/** حوار إدخال رمز رقمي. */
@Composable
private fun CodeDialog(title: String, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit).take(8) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                label = { Text("الرمز") }
            )
        },
        confirmButton = { TextButton(onClick = { onOk(code) }, enabled = code.isNotEmpty()) { Text(tr("تأكيد")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("إلغاء")) } }
    )
}
