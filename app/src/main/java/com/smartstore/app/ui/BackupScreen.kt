package com.smartstore.app.ui

import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.smartstore.app.AppStrings

import android.net.Uri
import android.app.Activity
import com.smartstore.app.AppLanguage
import com.smartstore.app.R
import com.smartstore.app.data.InvoiceLine
import com.smartstore.app.data.Customer
import com.smartstore.app.data.PurchaseLine
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.CompositionLocalProvider
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartstore.app.data.Product
import com.smartstore.app.data.FinancialYear
import com.smartstore.app.data.AdminAuditLog
import com.smartstore.app.data.Supplier
import com.smartstore.app.data.CashEntry
import com.smartstore.app.data.Expense
import com.smartstore.app.data.Purchase
import com.smartstore.app.data.Sale
import com.smartstore.app.data.UserAccount
import com.smartstore.app.data.UserRole
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


@Composable
private fun PortableBackupPasswordDialog(
    title: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pwd by rememberSaveable { mutableStateOf("") }
    var repeat by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pwd, onValueChange = { pwd = it },
                    label = { Text(tr("كلمة السر (8 أحرف على الأقل)")) },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = repeat, onValueChange = { repeat = it },
                    label = { Text(tr("تأكيد كلمة السر")) },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (repeat.isNotEmpty() && pwd != repeat) {
                    Text(tr("كلمتا السر غير متطابقتين"), color = RoseAlert, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = pwd.length >= 8 && pwd == repeat,
                onClick = { onConfirm(pwd) }
            ) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("إلغاء")) } }
    )
}

@Composable
fun BackupScreen(
    onExport: (Uri) -> Unit,
    onExportExcel: (Uri) -> Unit = {},
    onImport: (Uri) -> Unit,
    onWipe: (String) -> Unit,
    financialYears: List<FinancialYear> = emptyList(),
    activeYearId: Long = 1L,
    adminAuditLogs: List<AdminAuditLog> = emptyList(),
    onSetMasterPassword: (String, String) -> Unit = { _, _ -> },
    onSetYearPassword: (Long, String, String) -> Unit = { _, _, _ -> },
    onOpenYear: (Long, String) -> Unit = { _, _ -> },
    onCreateNextYear: (String, String, String) -> Unit = { _, _, _ -> },
    passwordManagerUnlocked: Boolean = false,
    onUnlockPasswordManager: (String) -> Unit = {},
    onRenameYear: (Long, String, String) -> Unit = { _, _, _ -> },
    onResetYearPassword: (Long, String, String) -> Unit = { _, _, _ -> },
    onLockPasswordManager: () -> Unit = {},
    licenseActivated: Boolean = false,
    onOpenActivation: () -> Unit = {},
    autoBackupInfo: String = "",
    onAutoBackupNow: () -> Unit = {},
    shareInfo: String = "",
    onShareBackup: () -> Unit = {},
    onRestoreAutoBackup: () -> Unit = {},
    onExportWithPassword: (Uri, String) -> Unit = { _, _ -> },
    onImportWithPassword: (Uri, String) -> Unit = { _, _ -> },
    onSaveSync: (String, String) -> Unit = { _, _ -> },
    onSyncNow: () -> Unit = {},
    syncUrlSeed: String = "",
    syncTokenSeed: String = "",
    syncLastAt: String = "",
    products: List<Product> = emptyList(),
    masterSet: Boolean = false,
    onRefreshMaster: () -> Unit = {},
    onSetRecoveryPhrase: (String, String) -> Unit = { _, _ -> },
    onResetMasterPassword: (String, String) -> Unit = { _, _ -> },
    onVerifyMaster: (String, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onCreateNextYearWithCount: (String, String, String, Map<Long, Int>) -> Unit = { _, _, _, _ -> }
) {
    var confirmWipe by remember { mutableStateOf(false) }
    var portablePassword by rememberSaveable { mutableStateOf("") }
    var passwordForExport by remember { mutableStateOf(false) }
    var passwordForImport by remember { mutableStateOf(false) }
    var pendingExportPassword by remember { mutableStateOf<String?>(null) }
    var pendingImportPassword by remember { mutableStateOf<String?>(null) }
    var syncUrl by rememberSaveable { mutableStateOf(syncUrlSeed) }
    var syncToken by rememberSaveable { mutableStateOf(syncTokenSeed) }
    var confirmAutoRestore by remember { mutableStateOf(false) }
    var requestWipePassword by remember { mutableStateOf(false) }
    var wipePassword by rememberSaveable { mutableStateOf("") }
    var wipePasswordError by remember { mutableStateOf(false) }
    var masterPassword by rememberSaveable { mutableStateOf("") }
    var newYearPassword by rememberSaveable { mutableStateOf("") }
    var newYearLabel by rememberSaveable { mutableStateOf("") }
    var yearPassword by rememberSaveable { mutableStateOf("") }
    var showYears by remember { mutableStateOf(false) }
    var showTransition by remember { mutableStateOf(false) }
    var recoveryPhrase by rememberSaveable { mutableStateOf("") }
    var showRecovery by remember { mutableStateOf(false) }
    var recoveryInput by remember { mutableStateOf("") }
    var recoveryNewPassword by remember { mutableStateOf("") }
    var recoveryConfirm by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExport) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImport) }
    val excelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri -> uri?.let(onExportExcel) }

    val encryptedExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pwd = pendingExportPassword
        if (uri != null && pwd != null) onExportWithPassword(uri, pwd)
        pendingExportPassword = null
    }

    val encryptedImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val pwd = pendingImportPassword
        if (uri != null && pwd != null) onImportWithPassword(uri, pwd)
        pendingImportPassword = null
    }

    if (passwordForExport) PortableBackupPasswordDialog(
        title = tr("كلمة سر النسخة"),
        confirm = tr("تصدير"),
        onDismiss = { passwordForExport = false; portablePassword = "" },
        onConfirm = { pwd ->
            pendingExportPassword = pwd
            portablePassword = ""
            passwordForExport = false
            encryptedExportLauncher.launch("SmartStore-backup-encrypted.ssb")
        }
    )
    if (passwordForImport) PortableBackupPasswordDialog(
        title = tr("كلمة سر النسخة"),
        confirm = tr("فتح الملف"),
        onDismiss = { passwordForImport = false; portablePassword = "" },
        onConfirm = { pwd ->
            pendingImportPassword = pwd
            portablePassword = ""
            passwordForImport = false
            encryptedImportLauncher.launch(arrayOf("application/octet-stream", "*/*"))
        }
    )

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(SmartIcons.Verified, null, tint = if (licenseActivated) EmeraldProfit else AmberWarn)
                    Text(stringResource(R.string.backup_license_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    if (licenseActivated)
                        stringResource(R.string.backup_licensed)
                    else
                        stringResource(R.string.backup_trial),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!licenseActivated) {
                    Button(
                        onClick = onOpenActivation,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(stringResource(R.string.backup_open_activation), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(SmartIcons.BackupSync, null, tint = BluePrimary)
                    Text(stringResource(R.string.backup_section_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    stringResource(R.string.backup_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { exportLauncher.launch("SmartStore-v2-backup.json") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(SmartIcons.Export, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.backup_export))
                }
                OutlinedButton(
                    onClick = { excelLauncher.launch("SmartStore-Excel-Export.xlsx") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(SmartIcons.ExportSpreadsheet, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.backup_export_excel))
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(SmartIcons.Import, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.backup_import))
                }

                HorizontalDivider()

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(SmartIcons.BackupSync, null, tint = BluePrimary)
                    Text(tr("النسخ التلقائي"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    if (autoBackupInfo.isBlank()) tr("لا توجد نسخة تلقائية بعد")
                    else tr("آخر نسخة تلقائية: {0}", autoBackupInfo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    tr("تُحفظ نسخة مشفّرة كل يوم على هذا الجهاز (آخر 7 نسخ)."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onAutoBackupNow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(SmartIcons.BackupSync, null); Spacer(Modifier.width(8.dp)); Text(tr("نسخ احتياطي الآن"))
                }
                Text(
                    shareInfo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                OutlinedButton(
                    onClick = onShareBackup,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(SmartIcons.Share, null, modifier = Modifier.size(SmartIconSize.Action)); Spacer(Modifier.width(8.dp)); Text(tr("إرسال آخر نسخة خارج الهاتف"))
                }
                if (autoBackupInfo.isNotBlank()) {
                    OutlinedButton(
                        onClick = { confirmAutoRestore = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(SmartIcons.Restore, null, modifier = Modifier.size(SmartIconSize.Action)); Spacer(Modifier.width(8.dp)); Text(tr("استعادة آخر نسخة تلقائية"))
                    }
                }
                if (confirmAutoRestore) {
                    AlertDialog(
                        onDismissRequest = { confirmAutoRestore = false },
                        title = { Text(tr("استعادة آخر نسخة تلقائية")) },
                        text = { Text(tr("سيتم استبدال البيانات الحالية بالنسخة التلقائية. هل تريد المتابعة؟")) },
                        confirmButton = {
                            TextButton(onClick = { confirmAutoRestore = false; onRestoreAutoBackup() }) {
                                Text(tr("استعادة"))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmAutoRestore = false }) { Text(tr("إلغاء")) }
                        }
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(SmartIcons.Lock, null, tint = BluePrimary)
                    Text(tr("نسخة محمولة بكلمة سر"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    tr("نسخة مشفّرة بمفتاح من كلمة سرك. تعمل على هاتف جديد، بعكس النسخة التلقائية اليومية."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { portablePassword = ""; passwordForExport = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(SmartIcons.Export, null); Spacer(Modifier.width(8.dp)); Text(tr("تصدير بكلمة سر"))
                }
                OutlinedButton(
                    onClick = { portablePassword = ""; passwordForImport = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(SmartIcons.Import, null); Spacer(Modifier.width(8.dp)); Text(tr("استيراد نسخة محمية"))
                }
                Text(
                    tr("كلمة السر لا تُحفظ في التطبيق. احفظها في مكان آمن."),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(SmartIcons.CloudUpload, null, tint = EmeraldProfit)
                    Text(tr("مزامنة مع لوحة الإدارة"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    tr("إرسال المبيعات الجديدة إلى رابط HTTP يستقبل JSON. اترك الحقول فارغة لتعطيل المزامنة."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = syncUrl, onValueChange = { syncUrl = it },
                    label = { Text(tr("رابط المزامنة")) },
                    placeholder = { Text("https://example.com/api/sales") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = syncToken, onValueChange = { syncToken = it },
                    label = { Text(tr("رمز المزامنة (اختياري)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onSaveSync(syncUrl, syncToken) }, modifier = Modifier.weight(1f)) {
                        Text(tr("حفظ الإعدادات"))
                    }
                    Button(onClick = onSyncNow, modifier = Modifier.weight(1f)) {
                        Text(tr("مزامنة الآن"))
                    }
                }
                if (syncLastAt.isNotBlank()) {
                    Text(
                        tr("آخر مزامنة: {0}", syncLastAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Button(onClick = { showYears = true }, modifier = Modifier.fillMaxWidth()) { Text(tr("إدارة السنوات المالية")) }
        if (showYears) {
            LaunchedEffect(Unit) { onRefreshMaster() }
            Dialog(onDismissRequest = { showYears = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.years_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(stringResource(R.string.years_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!masterSet) {
                                Text(tr("لم تُعيَّن كلمة مرور المدير بعد. عيّنها مع كلمة للتذكر قبل استعمال السنوات المالية."), style = MaterialTheme.typography.bodySmall, color = AmberWarn)
                                OutlinedTextField(value = masterPassword, onValueChange = { masterPassword = it }, label = { Text(tr("كلمة مرور المدير (8 أحرف على الأقل)")) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = recoveryPhrase, onValueChange = { recoveryPhrase = it }, label = { Text(tr("كلمة للتذكر (8 أحرف على الأقل)")) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                                Button(onClick = { onSetMasterPassword(masterPassword, recoveryPhrase) }, enabled = masterPassword.length >= 8 && recoveryPhrase.trim().length >= 8, modifier = Modifier.fillMaxWidth()) { Text(tr("تعيين كلمة المدير")) }
                            } else {
                                Text(tr("كلمة مرور المدير مُعيَّنة. تفتح جميع السنوات."), style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { showTransition = true }, enabled = financialYears.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text(tr("انتقال إلى سنة جديدة")) }
                                TextButton(onClick = { showRecovery = true }) { Text(tr("نسيت كلمة المرور؟")) }
                            }
                            HorizontalDivider()
                            financialYears.forEach { year ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.weight(1f)) {
                                            Text(year.label, fontWeight = FontWeight.Bold)
                                            Text(when { year.id == activeYearId -> stringResource(R.string.years_status_open); year.isClosed -> stringResource(R.string.years_status_archived); else -> stringResource(R.string.years_status_inactive) }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (year.isClosed) Text(stringResource(R.string.years_archived), color = AmberWarn, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedTextField(value = yearPassword, onValueChange = { yearPassword = it }, label = { Text(stringResource(R.string.years_pwd_label, year.label)) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { onSetYearPassword(year.id, yearPassword, masterPassword) }, enabled = yearPassword.length >= 8, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.years_set_pwd)) }
                                        Button(onClick = { onOpenYear(year.id, yearPassword); yearPassword = "" }, enabled = yearPassword.isNotBlank(), modifier = Modifier.weight(1f)) { Text(if (year.isClosed) stringResource(R.string.years_open_review) else stringResource(R.string.years_open)) }
                                    }
                                }
                                HorizontalDivider()
                            }
                            HorizontalDivider()
                            Text(stringResource(R.string.pm_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            Text(stringResource(R.string.pm_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!passwordManagerUnlocked) {
                                Button(onClick = { onUnlockPasswordManager(masterPassword) }, enabled = masterPassword.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.pm_open)) }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.pm_verified), color = EmeraldProfit, fontWeight = FontWeight.Bold)
                                    TextButton(onClick = onLockPasswordManager) { Text(stringResource(R.string.pm_lock)) }
                                }
                                financialYears.forEach { year ->
                                    var editedLabel by remember(year.id, year.label) { mutableStateOf(year.label) }
                                    var replacementPassword by remember(year.id) { mutableStateOf("") }
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(year.label, fontWeight = FontWeight.Bold)
                                            OutlinedTextField(value = editedLabel, onValueChange = { editedLabel = it }, label = { Text(stringResource(R.string.year_edit_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                            OutlinedButton(onClick = { onRenameYear(year.id, editedLabel, masterPassword) }, enabled = editedLabel.isNotBlank() && editedLabel != year.label, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.year_save_name)) }
                                            OutlinedTextField(value = replacementPassword, onValueChange = { replacementPassword = it }, label = { Text(stringResource(R.string.year_new_pwd)) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                                            Button(onClick = { onResetYearPassword(year.id, replacementPassword, masterPassword); replacementPassword = "" }, enabled = replacementPassword.length >= 8, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.year_reset_pwd)) }
                                        }
                                    }
                                }
                            }
                            Text(stringResource(R.string.audit_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (adminAuditLogs.isEmpty()) Text(stringResource(R.string.audit_empty), style = MaterialTheme.typography.bodySmall)
                            adminAuditLogs.take(12).forEach { log ->
                                val actionLabel = when (log.action) {
                                    "OPEN_ARCHIVED_READ_ONLY" -> stringResource(R.string.audit_open_archived)
                                    "OPEN_ACTIVE_YEAR" -> stringResource(R.string.audit_open_active)
                                    "SET_MASTER_PASSWORD" -> stringResource(R.string.audit_set_master)
                                    "SET_YEAR_PASSWORD" -> stringResource(R.string.audit_set_year)
                                    "RESET_YEAR_PASSWORD" -> stringResource(R.string.audit_reset_year)
                                    "RENAME_FINANCIAL_YEAR" -> stringResource(R.string.audit_rename_year)
                                    "OPEN_PASSWORD_MANAGER" -> stringResource(R.string.audit_open_pm)
                                    "WIPE_ALL_DATA" -> stringResource(R.string.audit_wipe)
                                    else -> if (log.action.startsWith("CLOSE_YEAR_AND_CARRY_STOCK")) stringResource(R.string.audit_close_carry) else log.action
                                }
                                val methodLabel = if (log.accessMethod == "MASTER_PASSWORD") stringResource(R.string.audit_method_master) else stringResource(R.string.audit_method_year)
                                Text("${log.username} • $actionLabel • $methodLabel • ${dateText(log.timestamp)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(stringResource(R.string.audit_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        if (showRecovery) {
            AlertDialog(
                onDismissRequest = { showRecovery = false },
                title = { Text(tr("استرجاع كلمة مرور المدير"), fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = recoveryInput, onValueChange = { recoveryInput = it }, label = { Text(tr("كلمة التذكر")) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = recoveryNewPassword, onValueChange = { recoveryNewPassword = it }, label = { Text(tr("كلمة مرور المدير الجديدة (8 أحرف على الأقل)")) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = recoveryConfirm, onValueChange = { recoveryConfirm = it }, label = { Text(tr("تأكيد كلمة المرور الجديدة")) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        enabled = recoveryInput.isNotBlank() && recoveryNewPassword.length >= 8 && recoveryNewPassword == recoveryConfirm,
                        onClick = {
                            onResetMasterPassword(recoveryInput, recoveryNewPassword)
                            showRecovery = false
                            recoveryInput = ""; recoveryNewPassword = ""; recoveryConfirm = ""
                        }
                    ) { Text(tr("إعادة التعيين")) }
                },
                dismissButton = { TextButton(onClick = { showRecovery = false }) { Text(tr("إلغاء")) } }
            )
        }
        if (showTransition) {
            YearTransitionDialogs(
                products = products,
                onVerifyMaster = onVerifyMaster,
                onConfirm = { m, l, p, c ->
                    onCreateNextYearWithCount(m, l, p, c)
                    showTransition = false
                    showYears = false
                },
                onDismiss = { showTransition = false }
            )
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.danger_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = RoseAlert)
                OutlinedButton(
                    onClick = { confirmWipe = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(SmartIcons.DeleteForever, null, tint = RoseAlert)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.danger_wipe), color = RoseAlert)
                }
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text(stringResource(R.string.wipe_title)) },
            text = { Text(stringResource(R.string.wipe_msg)) },
            confirmButton = { TextButton(onClick = { confirmWipe = false; requestWipePassword = true }) { Text(stringResource(R.string.wipe_continue), color = RoseAlert) } },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text(tr("إلغاء")) } }
        )
    }

    if (requestWipePassword) {
        AlertDialog(
            onDismissRequest = { requestWipePassword = false; wipePassword = ""; wipePasswordError = false },
            title = { Text(stringResource(R.string.wipe_pwd_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.wipe_pwd_hint))
                    OutlinedTextField(value = wipePassword, onValueChange = { wipePassword = it; wipePasswordError = false }, label = { Text(stringResource(R.string.wipe_pwd_label)) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
                    if (wipePasswordError) Text(stringResource(R.string.wipe_pwd_wrong), color = RoseAlert)
                }
            },
            confirmButton = { TextButton(onClick = { if (wipePassword.isNotBlank()) { requestWipePassword = false; val supplied = wipePassword; wipePassword = ""; onWipe(supplied) } else wipePasswordError = true }) { Text(stringResource(R.string.wipe_confirm), color = RoseAlert) } },
            dismissButton = { TextButton(onClick = { requestWipePassword = false; wipePassword = "" }) { Text(tr("إلغاء")) } }
        )
    }
}


/* ================= اللغة ================= */
@Composable
fun LanguageCard() {
    val context = LocalContext.current
    val current = AppLanguage.get(context)
    val options = listOf("ar" to "العربية", "fr" to "Français", "en" to "English")
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(SmartIcons.Settings, null, tint = BluePrimary)
                Text(stringResource(R.string.language_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            options.forEach { (code, name) ->
                if (code == current) {
                    Button(onClick = {}, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            AppLanguage.set(context, code)
                            (context as? Activity)?.recreate()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/* ================= حول البرنامج ================= */
@Composable
fun AboutCard() {
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "-"
    }
    fun open(uri: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) }
    }
    val phone = "+213554554420"
    val email = "gacem.noureddine@gmail.com"

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(SmartIcons.Info, null, tint = BluePrimary)
                Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            Text("SmartStore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.about_version, version), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.about_developer), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            HorizontalDivider()
            Text(stringResource(R.string.about_contact), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { open("tel:$phone") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Icon(SmartIcons.Phone, null); Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.about_phone, phone), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = { open("https://wa.me/${phone.removePrefix("+")}") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Icon(SmartIcons.Send, null); Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.about_whatsapp, phone), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = { open("mailto:$email") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Icon(SmartIcons.Email, null); Spacer(Modifier.width(8.dp))
                Text(email, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
