package com.smartstore.app.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.ui.unit.DpOffset
import com.smartstore.app.data.UserAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartstore.app.AppLanguage
import com.smartstore.app.R

/** زر الكرة الأرضية: قائمة منسدلة لاختيار اللغة */
@Composable
fun LanguageMenuButton() {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val current = AppLanguage.get(context)
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(SmartIcons.Language, contentDescription = tr("اللغة"))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("ar" to "العربية", "fr" to "Français", "en" to "English").forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text(name, fontWeight = if (code == current) FontWeight.Bold else FontWeight.Normal) },
                    trailingIcon = if (code == current) {
                        {
                            Icon(
                                SmartIcons.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(SmartIconSize.Compact)
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        if (code != current) {
                            AppLanguage.set(context, code)
                            (context as? Activity)?.recreate()
                        }
                    }
                )
            }
        }
    }
}



/** اختيار اللغة من مركز الوصول السريع */
@Composable
fun LanguageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = AppLanguage.get(context)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("اللغة"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("ar" to "العربية", "fr" to "Français", "en" to "English").forEach { (code, name) ->
                    TextButton(
                        onClick = {
                            if (code != current) {
                                AppLanguage.set(context, code)
                                (context as? Activity)?.recreate()
                            } else onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(name, fontWeight = if (code == current) FontWeight.Bold else FontWeight.Normal)
                            if (code == current) {
                                Icon(
                                    SmartIcons.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(SmartIconSize.Compact)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("إغلاق")) } }
    )
}

/** حول البرنامج */
@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "-"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
        icon = { Icon(SmartIcons.Info, null, tint = BluePrimary) },
        title = { Text(stringResource(R.string.about_title), fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SmartStore", fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.about_version, version))
                Text(stringResource(R.string.about_developer))
            }
        }
    )
}

/** تواصل معنا: الهاتف والواتساب والإيميل */
@Composable
fun ContactDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val phone = "+213554554420"
    val email = "gacem.noureddine@gmail.com"
    fun open(uri: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
        icon = { Icon(SmartIcons.Send, null, tint = BluePrimary) },
        title = { Text(stringResource(R.string.about_contact), fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { open("tel:$phone") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(SmartIcons.Phone, null, modifier = Modifier.size(SmartIconSize.Action)); Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.about_phone, phone))
                }
                OutlinedButton(onClick = { open("https://wa.me/${phone.removePrefix("+")}") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(painterResource(R.drawable.ic_whatsapp), null, tint = Color.Unspecified, modifier = Modifier.size(SmartIconSize.Action)); Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.about_whatsapp, phone))
                }
                OutlinedButton(onClick = { open("mailto:$email") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(SmartIcons.Email, null, modifier = Modifier.size(SmartIconSize.Action)); Spacer(Modifier.width(8.dp))
                    Text(email, fontSize = 13.sp, softWrap = false)
                }
            }
        }
    )
}


/** كثافة العرض لقوائم المنتجات والفواتير */
enum class DisplayDensity {
    COMFORTABLE,
    COMPACT
}

/**
 * قائمة النقاط الثلاث (⋮) الموحّدة والمنظّمة في 3 مجموعات واضحة مع مراعاة الصلاحيات (RBAC)
 * واتجاه اللغة (RTL / LTR) وحدود الوضع الليلي (1dp hairline بدلاً من الظلال الثقيلة).
 */
@Composable
fun SmartStoreOverflowMenu(
    account: UserAccount? = null,
    density: DisplayDensity = DisplayDensity.COMFORTABLE,
    showInvoiceActions: Boolean = true,
    onExportCsvPdf: (() -> Unit)? = null,
    onPrintShareInvoice: (() -> Unit)? = null,
    onDuplicateInvoice: (() -> Unit)? = null,
    onToggleDensity: (() -> Unit)? = null,
    onOpenLanguageOrContact: (() -> Unit)? = null,
    onBackupNow: (() -> Unit)? = null,
    onResetFilters: (() -> Unit)? = null,
    onVoidOrArchive: (() -> Unit)? = null,
    voidLabel: String = tr("إلغاء / أرشفة")
) {
    var expanded by remember { mutableStateOf(false) }
    val sc = LocalSmartStoreColors.current
    val cs = MaterialTheme.colorScheme

    val canExport = (account?.canAccessReports == true) || (account?.canAccessStock == true)
    val canInvoice = showInvoiceActions && (account?.canAccessSales != false)
    val canBackup = account?.canAccessBackup == true
    val canVoid = (account?.canCancelSale == true) || (account?.canCancelPurchase == true)

    val hasGroup1 = (onExportCsvPdf != null && canExport) ||
        (onPrintShareInvoice != null && canInvoice) ||
        (onDuplicateInvoice != null && canInvoice)
    val hasGroup2 = onToggleDensity != null || onOpenLanguageOrContact != null ||
        (onBackupNow != null && canBackup)
    val hasGroup3 = onResetFilters != null || (onVoidOrArchive != null && canVoid)

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                SmartIcons.MoreOverflow,
                contentDescription = tr("المزيد"),
                tint = cs.onSurface
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(0.dp, 4.dp),
            modifier = Modifier
                .widthIn(min = 232.dp)
                .background(sc.elevatedSurface, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            containerColor = sc.elevatedSurface,
            border = BorderStroke(1.dp, sc.cardBorderStrong),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            /* ── Group 1: Document & Export Actions ── */
            if (onExportCsvPdf != null && canExport) {
                DropdownMenuItem(
                    text = { Text(tr("تصدير CSV / PDF"), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(SmartIcons.Export, null) },
                    onClick = { expanded = false; onExportCsvPdf() },
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }
            if (onPrintShareInvoice != null && canInvoice) {
                DropdownMenuItem(
                    text = { Text(tr("طباعة / مشاركة الفاتورة"), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(SmartIcons.Print, null) },
                    onClick = { expanded = false; onPrintShareInvoice() },
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }
            if (onDuplicateInvoice != null && canInvoice) {
                DropdownMenuItem(
                    text = { Text(tr("نسخ الفاتورة"), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(SmartIcons.Copy, null) },
                    onClick = { expanded = false; onDuplicateInvoice() },
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }

            if (hasGroup1 && hasGroup2) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    thickness = 1.dp,
                    color = sc.dividerSoft
                )
            }

            /* ── Group 2: Workspace & System Controls ── */
            if (onToggleDensity != null) {
                val densityText = if (density == DisplayDensity.COMFORTABLE) {
                    tr("كثافة العرض: مريح")
                } else {
                    tr("كثافة العرض: مضغوط")
                }
                DropdownMenuItem(
                    text = { Text(densityText, style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(SmartIcons.Density, null) },
                    onClick = { expanded = false; onToggleDensity() },
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }
            if (onOpenLanguageOrContact != null) {
                DropdownMenuItem(
                    text = { Text(tr("اللغة / بيانات التواصل"), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(SmartIcons.Language, null) },
                    onClick = { expanded = false; onOpenLanguageOrContact() },
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }
            if (onBackupNow != null && canBackup) {
                DropdownMenuItem(
                    text = { Text(tr("نسخ احتياطي تلقائي الآن"), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(SmartIcons.BackupQuick, null) },
                    onClick = { expanded = false; onBackupNow() },
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }

            if ((hasGroup1 || hasGroup2) && hasGroup3) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    thickness = 1.dp,
                    color = sc.cardBorderStrong
                )
            }

            /* ── Group 3: Reset & Destructive Actions ── */
            if (onResetFilters != null) {
                DropdownMenuItem(
                    text = { Text(tr("إعادة ضبط الفلاتر"), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(SmartIcons.Refresh, null) },
                    onClick = { expanded = false; onResetFilters() },
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }
            if (onVoidOrArchive != null && canVoid) {
                DropdownMenuItem(
                    text = {
                        Text(
                            voidLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = { Icon(SmartIcons.DeleteOutline, null) },
                    colors = MenuDefaults.itemColors(
                        textColor = sc.dangerFg,
                        leadingIconColor = sc.dangerFg
                    ),
                    onClick = { expanded = false; onVoidOrArchive() },
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .background(sc.dangerBg.copy(alpha = 0.45f))
                )
            }
        }
    }
}
