package com.smartstore.app.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartstore.app.ui.SmartIcons
import com.smartstore.app.ui.tr
import com.smartstore.app.util.findFragmentActivity

/** عنصر في مدير كلمات السر: حساب مستخدم ضمن نشاط. */
data class VaultEntry(
    val activityName: String,
    val username: String,
    val encryptedPassword: String
)

/**
 * مدير كلمات السر: قائمة الحسابات مع أنشطتها.
 * الفك يتم فقط بعد تأكيد البصمة، ولا تُعرض كلمة السر إلا مؤقتاً.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordVaultScreen(entries: List<VaultEntry>, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context.findFragmentActivity()
    val clipboard = LocalClipboardManager.current
    var revealed by remember { mutableStateOf<Pair<VaultEntry, String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var revealing by remember { mutableStateOf(false) }

    val bioStatus = remember { SecretVault.biometricStatus(context) }

    fun request(entry: VaultEntry) {
        error = null
        if (activity == null) {
            error = tr("تعذّر فتح شاشة البصمة")
            return
        }
        if (bioStatus != SecretVault.BioStatus.AVAILABLE) {
            error = when (bioStatus) {
                SecretVault.BioStatus.NONE_ENROLLED ->
                    tr("لا توجد بصمة مسجّلة. سجّل بصمة من إعدادات الهاتف أولاً.")
                SecretVault.BioStatus.NO_HARDWARE ->
                    tr("هذا الجهاز لا يدعم البصمة.")
                SecretVault.BioStatus.UNAVAILABLE ->
                    tr("البصمة غير متاحة حالياً. حاول لاحقاً.")
                else -> tr("تعذّر التحقق بالبصمة")
            }
            return
        }
        val cipher = SecretVault.newDecryptCipher(entry.encryptedPassword)
        if (cipher == null) {
            error = tr("تعذّر فتح المفتاح. تأكد من تسجيل بصمة على الجهاز.")
            return
        }
        revealing = true
        SecretVault.authenticate(
            activity,
            cipher,
            tr("عرض كلمة السر"),
            onSuccess = { c ->
                revealing = false
                revealed = entry to SecretVault.decrypt(c, entry.encryptedPassword)
            },
            onError = {
                revealing = false
                error = it
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("مدير كلمات السر"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SmartIcons.Close, contentDescription = tr("رجوع"))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                tr("كلمات السر محفوظة مشفّرة على الجهاز. العرض يتطلب البصمة فقط."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            when (bioStatus) {
                SecretVault.BioStatus.AVAILABLE -> { /* ok */ }
                SecretVault.BioStatus.NONE_ENROLLED ->
                    Text(
                        tr("لا توجد بصمة مسجّلة. سجّل بصمة من إعدادات الهاتف أولاً."),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                SecretVault.BioStatus.NO_HARDWARE ->
                    Text(
                        tr("هذا الجهاز لا يدعم البصمة."),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                SecretVault.BioStatus.UNAVAILABLE ->
                    Text(
                        tr("البصمة غير متاحة حالياً. حاول لاحقاً."),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
            }

            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(12.dp))

            if (entries.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("لا توجد كلمات سر محفوظة بعد"), fontWeight = FontWeight.Bold)
                        Text(
                            tr("عند إنشاء أو تعديل مستخدم، ستُحفظ كلمة السر هنا بعد تأكيد البصمة."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(entries, key = { "${it.activityName}|${it.username}|${it.encryptedPassword}" }) { e ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(e.username, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        e.activityName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text("••••••••", style = MaterialTheme.typography.bodyMedium)
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { request(e) },
                                    enabled = !revealing && bioStatus == SecretVault.BioStatus.AVAILABLE,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(if (revealing) tr("جاري التحقق…") else tr("عرض"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    revealed?.let { (entry, pass) ->
        AlertDialog(
            onDismissRequest = { revealed = null },
            title = { Text(entry.username, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("كلمة السر:"), style = MaterialTheme.typography.bodySmall)
                    Text(pass, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        tr("يُفضّل نسخها ثم إغلاق النافذة فوراً."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(pass))
                }) { Text(tr("نسخ")) }
            },
            dismissButton = {
                OutlinedButton(onClick = { revealed = null }) { Text(tr("إغلاق")) }
            }
        )
    }
}
