package com.smartstore.app.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartstore.app.data.Customer
import com.smartstore.app.data.InvoiceLine
import com.smartstore.app.data.Product
import com.smartstore.app.data.Proforma
import com.smartstore.app.data.ProformaStatus
import com.smartstore.app.data.UserAccount
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProformaScreen(
    proformas: List<Proforma>,
    products: List<Product>,
    customers: List<Customer>,
    currentUser: UserAccount,
    onCreate: (List<InvoiceLine>, Long?, String, Int, (Boolean) -> Unit) -> Unit,
    onConvert: (Long, Double?, (Boolean) -> Unit) -> Unit,
    onCancel: (Long) -> Unit,
    onLoadLines: suspend (Long) -> List<InvoiceLine>,
    onAddCustomer: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> }
) {
    Tr.sync(LocalContext.current)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var filter by rememberSaveable { mutableStateOf("ALL") } // ALL / DRAFT / CONVERTED / CANCELLED
    var search by rememberSaveable { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Proforma?>(null) }
    var detailLines by remember { mutableStateOf<List<InvoiceLine>>(emptyList()) }
    var converting by remember { mutableStateOf(false) }
    var paidText by rememberSaveable { mutableStateOf("") }
    var confirmCancel by remember { mutableStateOf<Proforma?>(null) }

    val shown = proformas
        .filter { filter == "ALL" || it.status == filter }
        .filter {
            search.isBlank() ||
                it.number.contains(search, ignoreCase = true) ||
                it.customerName.contains(search, ignoreCase = true) ||
                it.note.contains(search, ignoreCase = true)
        }

    fun statusLabel(s: String) = when (s) {
        ProformaStatus.DRAFT -> tr("مسودة")
        ProformaStatus.CONVERTED -> tr("محوّل")
        ProformaStatus.CANCELLED -> tr("ملغى")
        else -> s
    }

    @Composable
    fun statusColor(s: String) = when (s) {
        ProformaStatus.DRAFT -> MaterialTheme.colorScheme.primary
        ProformaStatus.CONVERTED -> EmeraldProfit
        ProformaStatus.CANCELLED -> RoseAlert
        else -> MaterialTheme.colorScheme.onSurface
    }

    fun fmtDate(ms: Long): String =
        if (ms <= 0L) "—" else SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(tr("بحث (رقم / زبون)")) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            if (currentUser.canAccessSales) {
                Button(
                    onClick = { showCreate = true },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(SmartIcons.Add, null)
                    Spacer(Modifier.width(4.dp))
                    Text(tr("عرض سعر"))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "ALL" to tr("الكل"),
                ProformaStatus.DRAFT to tr("مسودة"),
                ProformaStatus.CONVERTED to tr("محوّل"),
                ProformaStatus.CANCELLED to tr("ملغى")
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        if (shown.isEmpty()) {
            Text(tr("لا توجد عروض أسعار بعد"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(shown, key = { it.id }) { p ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            detail = p
                            scope.launch { detailLines = onLoadLines(p.id) }
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(p.number, fontWeight = FontWeight.ExtraBold)
                            Text(
                                statusLabel(p.status),
                                color = statusColor(p.status),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(tr("الزبون: {0}", p.customerName.ifBlank { tr("نقدي / بدون زبون") }))
                        Text(tr("التاريخ: {0}", fmtDate(p.date)))
                        Text(tr("صالح حتى: {0}", fmtDate(p.validUntil)))
                        if (p.note.isNotBlank()) Text(tr("ملاحظة: {0}", p.note))
                        if (p.status == ProformaStatus.CONVERTED && p.convertedAt != null) {
                            Text(tr("حُوّل في: {0}", fmtDate(p.convertedAt!!)))
                        }
                    }
                }
            }
        }
    }

    // ——— تفاصيل العرض ———
    detail?.let { p ->
        AlertDialog(
            onDismissRequest = { detail = null; detailLines = emptyList() },
            title = { Text(tr("عرض السعر {0}", p.number)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("الحالة: {0}", statusLabel(p.status)), color = statusColor(p.status), fontWeight = FontWeight.Bold)
                    Text(tr("الزبون: {0}", p.customerName.ifBlank { tr("نقدي / بدون زبون") }))
                    Text(tr("التاريخ: {0}", fmtDate(p.date)))
                    Text(tr("صالح حتى: {0}", fmtDate(p.validUntil)))
                    if (p.note.isNotBlank()) Text(tr("ملاحظة: {0}", p.note))
                    Spacer(Modifier.height(6.dp))
                    Text(tr("البنود"), fontWeight = FontWeight.Bold)
                    if (detailLines.isEmpty()) {
                        Text(tr("جاري التحميل…"))
                    } else {
                        detailLines.forEach { line ->
                            Text("• ${line.productName}  ×${line.qty}  @ ${money(line.unitPrice)}  = ${money(line.qty * line.unitPrice)}")
                        }
                        val total = detailLines.sumOf { it.qty * it.unitPrice }
                        Text(tr("الإجمالي: {0}", money(total)), fontWeight = FontWeight.ExtraBold)
                    }
                    if (p.status == ProformaStatus.DRAFT) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = paidText,
                            onValueChange = { paidText = it },
                            label = { Text(tr("المبلغ المدفوع عند التحويل (اختياري)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (p.status == ProformaStatus.DRAFT && currentUser.canAccessSales) {
                        Button(
                            enabled = !converting,
                            onClick = {
                                converting = true
                                val paid = paidText.toDoubleOrNull()
                                onConvert(p.id, paid) { ok ->
                                    converting = false
                                    if (ok) {
                                        detail = null
                                        detailLines = emptyList()
                                        paidText = ""
                                    }
                                }
                            }
                        ) { Text(if (converting) tr("جاري التحويل…") else tr("تحويل إلى فاتورة")) }
                        OutlinedButton(onClick = { confirmCancel = p }) {
                            Text(tr("إلغاء العرض"))
                        }
                    }
                    // طباعة PDF
                    if (detailLines.isNotEmpty()) {
                        OutlinedButton(onClick = {
                            printProformaPdf(context, detailLines, p.customerName, p.number, p.date, p.validUntil, p.note)
                        }) { Text(tr("PDF")) }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { detail = null; detailLines = emptyList() }) {
                    Text(tr("إغلاق"))
                }
            }
        )
    }

    confirmCancel?.let { p ->
        AlertDialog(
            onDismissRequest = { confirmCancel = null },
            title = { Text(tr("تأكيد الإلغاء")) },
            text = { Text(tr("هل تريد إلغاء عرض السعر {0}؟ لا يمكن التراجع بعد ذلك.", p.number)) },
            confirmButton = {
                Button(onClick = {
                    onCancel(p.id)
                    confirmCancel = null
                    detail = null
                    detailLines = emptyList()
                }) { Text(tr("نعم، إلغاء")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = null }) { Text(tr("رجوع")) }
            }
        )
    }

    if (showCreate) {
        ProformaCreateDialog(
            products = products,
            customers = customers,
            onDismiss = { showCreate = false },
            onCreate = { lines, customerId, note, validDays, done ->
                onCreate(lines, customerId, note, validDays) { ok ->
                    done(ok)
                    if (ok) showCreate = false
                }
            },
            onAddCustomer = onAddCustomer
        )
    }
}

@Composable
private fun ProformaCreateDialog(
    products: List<Product>,
    customers: List<Customer>,
    onDismiss: () -> Unit,
    onCreate: (List<InvoiceLine>, Long?, String, Int, (Boolean) -> Unit) -> Unit,
    onAddCustomer: (String, String, String, String, String) -> Unit
) {
    var selected by remember { mutableStateOf<Product?>(null) }
    var qty by rememberSaveable { mutableStateOf("1") }
    var price by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var validDays by rememberSaveable { mutableStateOf("15") }
    var customerId by remember { mutableStateOf<Long?>(null) }
    var customerExpanded by remember { mutableStateOf(false) }
    var showNewCustomer by remember { mutableStateOf(false) }
    var productExpanded by remember { mutableStateOf(false) }
    val cart = remember { mutableStateListOf<InvoiceLine>() }
    var saving by remember { mutableStateOf(false) }

    if (showNewCustomer) {
        CustomerFormDialog(initial = null, onDismiss = { showNewCustomer = false }) { n, ph, a, t, no, _ ->
            onAddCustomer(n, ph, a, t, no)
            showNewCustomer = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("إنشاء عرض سعر")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // اختيار المنتج
                OutlinedTextField(
                    value = selected?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(tr("المنتج")) },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        TextButton(onClick = { productExpanded = !productExpanded }) {
                            Text(if (productExpanded) "▲" else "▼")
                        }
                    }
                )
                if (productExpanded) {
                    LazyColumn(modifier = Modifier.height(160.dp)) {
                        items(products, key = { it.id }) { p ->
                            TextButton(onClick = {
                                selected = p
                                price = p.price.toString()
                                productExpanded = false
                            }) {
                                Text("${p.name} — ${money(p.price)}")
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text(tr("الكمية")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text(tr("السعر")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val p = selected ?: return@Button
                        val q = qty.toIntOrNull() ?: return@Button
                        val pr = price.toDoubleOrNull() ?: return@Button
                        if (q <= 0 || pr < 0) return@Button
                        cart.add(InvoiceLine(p.id, p.name, q, pr))
                        selected = null
                        qty = "1"
                        price = ""
                    },
                    enabled = selected != null
                ) { Text(tr("إضافة للسلة")) }

                if (cart.isNotEmpty()) {
                    Text(tr("السلة ({0})", cart.size), fontWeight = FontWeight.Bold)
                    cart.forEachIndexed { idx, line ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${line.productName} ×${line.qty}")
                            Text(money(line.qty * line.unitPrice))
                            TextButton(onClick = { cart.removeAt(idx) }) { Text("✕") }
                        }
                    }
                    Text(
                        tr("الإجمالي: {0}", money(cart.sumOf { it.qty * it.unitPrice })),
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // الزبون
                OutlinedTextField(
                    value = customers.firstOrNull { it.id == customerId }?.name ?: tr("نقدي / بدون زبون"),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(tr("الزبون")) },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        TextButton(onClick = { customerExpanded = !customerExpanded }) {
                            Text(if (customerExpanded) "▲" else "▼")
                        }
                    }
                )
                if (customerExpanded) {
                    LazyColumn(modifier = Modifier.height(120.dp)) {
                        item {
                            TextButton(onClick = {
                                customerId = null
                                customerExpanded = false
                            }) { Text(tr("نقدي / بدون زبون")) }
                        }
                        items(customers, key = { it.id }) { c ->
                            TextButton(onClick = {
                                customerId = c.id
                                customerExpanded = false
                            }) { Text(c.name) }
                        }
                        item {
                            TextButton(onClick = {
                                customerExpanded = false
                                showNewCustomer = true
                            }) { Text(tr("+ زبون جديد")) }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(tr("ملاحظة")) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = validDays,
                    onValueChange = { validDays = it },
                    label = { Text(tr("صالح لمدة (أيام)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = cart.isNotEmpty() && !saving,
                onClick = {
                    saving = true
                    val days = validDays.toIntOrNull()?.coerceAtLeast(1) ?: 15
                    onCreate(cart.toList(), customerId, note, days) { ok ->
                        saving = false
                        if (ok) onDismiss()
                    }
                }
            ) { Text(if (saving) tr("جاري الحفظ…") else tr("إنشاء عرض السعر")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("إلغاء")) }
        }
    )
}

/** طباعة / حفظ PDF لعرض السعر (بدون تأثير ضريبي). */
fun printProformaPdf(
    context: android.content.Context,
    lines: List<InvoiceLine>,
    customerName: String,
    number: String,
    dateMs: Long,
    validUntilMs: Long,
    note: String
) {
    // نعيد استخدام محرك الفاتورة مع تسمية مختلفة عبر حفظ ملف باسم proforma
    val uri = savePdfToDownloads(
        context = context,
        lines = lines,
        customerName = customerName.ifBlank { "—" },
        invoice = null, // بدون رقم فاتورة رسمي
        thermal = false
    )
    if (uri != null) {
        android.widget.Toast.makeText(
            context,
            tr("تم حفظ عرض السعر {0}", number),
            android.widget.Toast.LENGTH_SHORT
        ).show()
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (_: Exception) { }
    } else {
        android.widget.Toast.makeText(context, tr("تعذر إنشاء ملف PDF"), android.widget.Toast.LENGTH_SHORT).show()
    }
}
