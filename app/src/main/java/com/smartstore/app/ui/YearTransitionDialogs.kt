package com.smartstore.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.smartstore.app.data.Product

/**
 * الانتقال إلى سنة جديدة: الخطوة 1 تطلب كلمة مرور المدير وبيانات السنة الجديدة،
 * والخطوة 2 تعرض الجرد السنوي لإدخال الكمية الفعلية لكل منتوج، وتصبح هذه الكميات
 * الرصيد المعتمد في السنة الجديدة.
 */
@Composable
fun YearTransitionDialogs(
    products: List<Product>,
    onVerifyMaster: (String, (Boolean) -> Unit) -> Unit,
    onConfirm: (String, String, String, Map<Long, Int>) -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableStateOf(1) }
    var masterPassword by rememberSaveable { mutableStateOf("") }
    var newLabel by rememberSaveable { mutableStateOf("") }
    var newYearPassword by rememberSaveable { mutableStateOf("") }
    var verifying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val counted = remember { mutableStateMapOf<Long, String>() }

    val allCounted = products.all { counted[it.id]?.toIntOrNull() != null }
    val countedNumber = products.count { counted[it.id]?.toIntOrNull() != null }

    if (step == 1) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(tr("انتقال إلى سنة جديدة"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = masterPassword,
                        onValueChange = { masterPassword = it; error = null },
                        label = { Text(tr("كلمة مرور المدير")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newLabel,
                        onValueChange = { newLabel = it },
                        label = { Text(tr("اسم السنة المالية الجديدة")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newYearPassword,
                        onValueChange = { newYearPassword = it },
                        label = { Text(tr("كلمة مرور السنة الجديدة (8 أحرف على الأقل)")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = masterPassword.isNotBlank() && newLabel.isNotBlank() &&
                        newYearPassword.length >= 8 && !verifying,
                    onClick = {
                        verifying = true
                        onVerifyMaster(masterPassword) { ok ->
                            verifying = false
                            if (ok) {
                                error = null
                                step = 2
                            } else {
                                error = tr("كلمة مرور المدير غير صحيحة")
                            }
                        }
                    }
                ) { Text(tr("متابعة إلى الجرد السنوي")) }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(tr("إلغاء")) } }
        )
    } else {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(
                    Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        tr("الجرد السنوي للسنة الجديدة"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr("أدخل الكمية الفعلية لكل منتوج. هذه الكميات هي الرصيد المعتمد في السنة الجديدة."),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        tr("أدخلت {0} من {1} منتوج", countedNumber, products.size),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(products, key = { it.id }) { p ->
                            OutlinedTextField(
                                value = counted[p.id] ?: "",
                                onValueChange = { v -> if (v.all { it.isDigit() }) counted[p.id] = v },
                                label = { Text("${p.name}  (${tr("النظام")}: ${p.qty})") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { step = 1 }, modifier = Modifier.weight(1f)) { Text(tr("رجوع")) }
                        Button(
                            enabled = allCounted,
                            onClick = {
                                val map = products.associate { it.id to (counted[it.id]?.toIntOrNull() ?: 0) }
                                onConfirm(masterPassword, newLabel, newYearPassword, map)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(tr("إغلاق وفتح سنة جديدة")) }
                    }
                }
            }
        }
    }
}
