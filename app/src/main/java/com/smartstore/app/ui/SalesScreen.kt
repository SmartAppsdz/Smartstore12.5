package com.smartstore.app.ui

import com.smartstore.app.data.ActivityRegistry
import com.smartstore.app.data.BusinessAttributeCatalog
import com.smartstore.app.AppStrings

import android.net.Uri
import android.app.Activity
import com.smartstore.app.AppLanguage
import com.smartstore.app.R
import com.smartstore.app.data.InvoiceLine
import com.smartstore.app.data.Customer
import com.smartstore.app.data.DiscountSpec
import com.smartstore.app.data.DiscountType
import com.smartstore.app.data.HeldCart
import com.smartstore.app.data.allocateDiscountToLines
import com.smartstore.app.data.applyInvoiceDiscounts
import com.smartstore.app.data.computeSplitPayment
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
import androidx.compose.foundation.BorderStroke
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen(
    products: List<Product>,
    sales: List<Sale>,
    currentUser: UserAccount,
    onRecordBatch: (List<InvoiceLine>, String, Long?, Double?, Boolean, (Boolean) -> Unit) -> Unit,
    onCancel: (Sale) -> Unit,
    customers: List<Customer> = emptyList(),
    onAddCustomer: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onReturn: (Sale, Int, (Boolean) -> Unit) -> Unit = { _, _, _ -> }
) {
    var expanded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Product?>(null) }
    var qty by rememberSaveable { mutableStateOf("1") }
    var productSearch by rememberSaveable { mutableStateOf("") }
    var quickMode by rememberSaveable {
        mutableStateOf(currentUser.role == UserRole.CASHIER || !currentUser.canCancelSale)
    }
    var price by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var toCancel by remember { mutableStateOf<Sale?>(null) }
    var toReturn by remember { mutableStateOf<Sale?>(null) }
    var returnQtyText by remember { mutableStateOf("") }
    var returning by remember { mutableStateOf(false) }
    var showSaleScanner by remember { mutableStateOf(false) }
    val cart = remember { mutableStateListOf<InvoiceLine>() }
    val heldCarts = remember { mutableStateListOf<HeldCart>() }
    var nextHeldId by remember { mutableStateOf(1L) }
    var useSplitPayment by remember { mutableStateOf(false) }
    var splitCashText by rememberSaveable { mutableStateOf("") }
    var splitCardText by rememberSaveable { mutableStateOf("") }
    var splitTransferText by rememberSaveable { mutableStateOf("") }
    var useDiscount by remember { mutableStateOf(false) }
    var discountPercentMode by remember { mutableStateOf(true) }
    var discountText by rememberSaveable { mutableStateOf("") }
    var printLines by remember { mutableStateOf<List<InvoiceLine>?>(null) }
    var printCustomer by remember { mutableStateOf("") }
    var customerId by remember { mutableStateOf<Long?>(null) }
    var customerExpanded by remember { mutableStateOf(false) }
    var showNewCustomer by remember { mutableStateOf(false) }
    var paidText by rememberSaveable { mutableStateOf("") }

    fun holdCurrentCart() {
        if (cart.isEmpty()) return
        val cid = customerId
        val label = customers.find { it.id == cid }?.name?.takeIf { it.isNotBlank() } ?: tr("معلّقة #{0}", nextHeldId)
        heldCarts.add(HeldCart(id = nextHeldId++, label = label, lines = cart.toList(), customerId = cid, note = note.trim()))
        cart.clear()
        customerId = null
        note = ""
        paidText = ""
        splitCashText = ""
        splitCardText = ""
        splitTransferText = ""
        useSplitPayment = false
        discountText = ""
        useDiscount = false
    }

    fun resumeHeldCart(held: HeldCart) {
        if (cart.isNotEmpty()) holdCurrentCart()
        heldCarts.removeAll { it.id == held.id }
        cart.clear()
        cart.addAll(held.lines)
        customerId = held.customerId
        note = held.note
    }
    var wantInvoice by remember { mutableStateOf(false) }
    var printWithInvoice by remember { mutableStateOf(false) }
    var btPrintLines by remember { mutableStateOf<List<Sale>?>(null) }
    if (showNewCustomer) {
        CustomerFormDialog(initial = null, onDismiss = { showNewCustomer = false }) { n, ph, a, t, no, _ ->
            onAddCustomer(n, ph, a, t, no); showNewCustomer = false
        }
    }
    val printContext = LocalContext.current
    printLines?.let { lines ->
        val inv = if (printWithInvoice) InvoicePrinter.latestInvoice(sales) else null
        InvoicePreviewDialog(
            lines = lines,
            customerName = printCustomer,
            invoice = inv,
            onPrintA4 = { printInvoice(printContext, lines, printCustomer, inv, false); printLines = null },
            onPrintThermal = { printInvoice(printContext, lines, printCustomer, inv, true); printLines = null },
            onDismiss = { printLines = null }
        )
    }
    var saving by remember { mutableStateOf(false) }
    var scanNotice by remember { mutableStateOf<String?>(null) }

    val qNum = qty.toIntOrNull() ?: 0
    val pNum = price.toDoubleOrNull() ?: 0.0
    val lineTotal = (qNum * pNum).coerceAtLeast(0.0)

    val appCtx = LocalContext.current
    val activeType = remember(appCtx) { ActivityRegistry.activeType(appCtx) }
    val attrLang = Tr.lang
    fun applyScannedBarcode(code: String) {
        val clean = code.trim()
        val match = products.firstOrNull {
            it.sku.equals(clean, ignoreCase = true) ||
                (it.shopCode.isNotBlank() && it.shopCode.equals(clean, ignoreCase = true)) ||
                (it.attributesJson.isNotBlank() && BusinessAttributeCatalog.parse(it.attributesJson).let { m ->
                    m["imei"]?.equals(clean, ignoreCase = true) == true ||
                        m["workOrderNo"]?.equals(clean, ignoreCase = true) == true
                })
        }
        if (match != null) {
            selected = match
            price = match.price.toString()
            scanNotice = appCtx.getString(R.string.sales_scan_ok, match.name)
            if (quickMode) {
                val pr = match.price
                val inCart = cart.filter { it.productId == match.id }.sumOf { it.qty }
                if (1 + inCart <= match.qty) {
                    val idx = cart.indexOfFirst { it.productId == match.id && kotlin.math.abs(it.unitPrice - pr) < 0.0001 }
                    if (idx >= 0) {
                        val old = cart[idx]
                        cart[idx] = old.copy(qty = old.qty + 1)
                    } else {
                        cart.add(InvoiceLine(match.id, match.name, 1, pr))
                    }
                } else {
                    scanNotice = appCtx.getString(R.string.sales_err_stock, (match.qty - inCart).coerceAtLeast(0))
                }
            }
        } else {
            scanNotice = appCtx.getString(R.string.sales_scan_not_found, clean)
        }
    }


    fun addOneToCart(p: Product) {
        val pr = if (selected?.id == p.id) (price.toDoubleOrNull() ?: p.price) else p.price
        val inCart = cart.filter { it.productId == p.id }.sumOf { it.qty }
        if (1 + inCart <= p.qty) {
            // merge into existing line if same product+price
            val idx = cart.indexOfFirst { it.productId == p.id && kotlin.math.abs(it.unitPrice - pr) < 0.0001 }
            if (idx >= 0) {
                val old = cart[idx]
                cart[idx] = old.copy(qty = old.qty + 1)
            } else {
                cart.add(InvoiceLine(p.id, p.name, 1, pr))
            }
            scanNotice = null
        } else {
            scanNotice = appCtx.getString(R.string.sales_err_stock, (p.qty - inCart).coerceAtLeast(0))
        }
    }

    val posItems: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
        if (products.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.sales_quick_pick), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    if (currentUser.canUseBarcode) {
                        FilledTonalButton(
                            onClick = { showSaleScanner = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(SmartIcons.BarcodeScan, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.sales_scan_btn), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                scanNotice?.let { info ->
                    Text(
                        text = info,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected != null) EmeraldProfit else AmberWarn,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    products.filter { it.qty > 0 }.take(10).forEach { p ->
                        val isSel = selected?.id == p.id
                        val sc = LocalSmartStoreColors.current
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else sc.elevatedSurface
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSel) MaterialTheme.colorScheme.primary else sc.cardBorder
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isSel) 2.dp else 0.5.dp),
                            modifier = Modifier.width(136.dp).clickable {
                                selected = p
                                price = p.price.toString()
                                scanNotice = null
                            }
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(p.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(money(p.price), fontWeight = FontWeight.ExtraBold, color = BluePrimary, style = MaterialTheme.typography.labelMedium)
                                Text(stringResource(R.string.common_available, p.qty), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val posChips = remember(p.attributesJson, activeType, attrLang) {
                                    BusinessAttributeCatalog.chipItems(activeType, p.attributesJson, attrLang, onlyPos = true)
                                }
                                if (posChips.isNotEmpty()) {
                                    AttributeChipBadge(text = posChips.first().first, tone = posChips.first().second)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            val sc = LocalSmartStoreColors.current
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = sc.elevatedSurface),
                border = BorderStroke(1.dp, sc.cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SmartIconBadge(
                                icon = SmartIcons.PointOfSale,
                                tint = BluePrimary,
                                size = 38.dp,
                                iconSize = 20.dp,
                                cornerRadius = 12.dp,
                                bordered = true
                            )
                            Text(stringResource(R.string.sales_quick_invoice), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        }
                        if (currentUser.canUseBarcode) {
                            IconButton(onClick = { showSaleScanner = true }) {
                                Icon(SmartIcons.BarcodeScan, stringResource(R.string.sales_scan_cd), tint = BluePrimary)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = productSearch,
                        onValueChange = { productSearch = it; expanded = true },
                        label = { Text(tr("بحث سريع عن منتج")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            if (productSearch.isNotBlank()) {
                                IconButton(onClick = { productSearch = "" }) {
                                    Icon(SmartIcons.Close, contentDescription = tr("مسح"))
                                }
                            }
                        }
                    )

                    val filteredProducts = remember(products, productSearch) {
                        val q = productSearch.trim()
                        if (q.isEmpty()) products
                        else products.filter {
                            it.name.contains(q, ignoreCase = true) ||
                                it.sku.contains(q, ignoreCase = true) ||
                                it.shopCode.contains(q, ignoreCase = true)
                        }
                    }

                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = selected?.let { stringResource(R.string.sales_selected_fmt, it.name, it.qty) } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.common_product_required)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            if (filteredProducts.isEmpty()) {
                                DropdownMenuItem(text = { Text(tr("لا نتائج")) }, onClick = { expanded = false })
                            }
                            filteredProducts.take(40).forEach { p ->
                                DropdownMenuItem(
                                    text = {
                                        val posSummary = BusinessAttributeCatalog.formatSummary(activeType, p.attributesJson, attrLang, onlyPos = true)
                                        Column {
                                            Text(stringResource(R.string.sales_item_fmt, p.name, p.qty))
                                            if (posSummary.isNotBlank()) {
                                                Text(posSummary, style = MaterialTheme.typography.labelSmall, color = CyanAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    },
                                    onClick = {
                                        selected = p
                                        price = p.price.toString()
                                        productSearch = ""
                                        scanNotice = null
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    selected?.let { sel ->
                        val selChips = remember(sel.attributesJson, activeType, attrLang) {
                            BusinessAttributeCatalog.chipItems(activeType, sel.attributesJson, attrLang, onlyPos = true)
                        }
                        if (selChips.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selChips.forEach { (label, tone) ->
                                    AttributeChipBadge(text = label, tone = tone)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qty,
                            onValueChange = { qty = it },
                            label = { Text(stringResource(R.string.common_qty)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it },
                            label = { Text(stringResource(R.string.sales_unit_price)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(stringResource(R.string.sales_note)) },
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )


                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 5, 10).forEach { n ->
                            FilterChip(
                                selected = qty == n.toString(),
                                onClick = { qty = n.toString() },
                                label = { Text("×$n") }
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = {
                                val p = selected
                                val pr = price.toDoubleOrNull() ?: p?.price
                                if (p != null && pr != null) {
                                    val inCart = cart.filter { it.productId == p.id }.sumOf { it.qty }
                                    if (1 + inCart <= p.qty) {
                                        cart.add(InvoiceLine(p.id, p.name, 1, pr))
                                        scanNotice = null
                                    } else {
                                        scanNotice = appCtx.getString(R.string.sales_err_stock, (p.qty - inCart).coerceAtLeast(0))
                                    }
                                }
                            },
                            label = { Text(tr("+1 سريع")) },
                            enabled = selected != null
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.sales_total_due), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(money(lineTotal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = EmeraldProfit)
                    }

                    Button(
                        onClick = {
                            val p = selected
                            val q = qty.toIntOrNull(); val pr = price.toDoubleOrNull()
                            if (p != null && q != null && pr != null) {
                                val inCart = cart.filter { it.productId == p.id }.sumOf { it.qty }
                                if (q + inCart <= p.qty) {
                                    if (pr < p.cost) android.widget.Toast.makeText(appCtx, tr("تنبيه: سعر البيع ({0}) أقل من سعر الشراء ({1}) للمنتج {2}", money(pr), money(p.cost), p.name), android.widget.Toast.LENGTH_LONG).show()
                                    cart.add(InvoiceLine(p.id, p.name, q, pr))
                                    selected = null; qty = "1"; price = ""; scanNotice = null
                                } else {
                                    scanNotice = appCtx.getString(R.string.sales_err_stock, (p.qty - inCart).coerceAtLeast(0))
                                }
                            }
                        },
                        enabled = selected != null && qNum > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(SmartIcons.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.sales_add_to_invoice), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (heldCarts.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    heldCarts.toList().forEach { h ->
                        AssistChip(
                            onClick = { resumeHeldCart(h) },
                            label = { Text("${h.label} • ${money(h.total)}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = {
                                Icon(
                                    SmartIcons.Close,
                                    contentDescription = tr("حذف"),
                                    modifier = Modifier.size(16.dp).clickable { heldCarts.removeAll { it.id == h.id } }
                                )
                            }
                        )
                    }
                }
            }
        }

        if (cart.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.sales_cart_title, cart.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        cart.forEachIndexed { index, line ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text(line.productName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        stringResource(R.string.common_line_fmt, line.qty, money(line.unitPrice), money(line.qty * line.unitPrice)),
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { cart.removeAt(index) }) {
                                    Icon(SmartIcons.Delete, stringResource(R.string.common_delete), tint = RoseAlert)
                                }
                            }
                        }
                        val selectedCustomer = customers.find { it.id == customerId }
                        ExposedDropdownMenuBox(expanded = customerExpanded, onExpandedChange = { customerExpanded = it }) {
                            OutlinedTextField(
                                value = selectedCustomer?.name ?: tr("بدون زبون (بيع نقدي)"),
                                onValueChange = {}, readOnly = true, label = { Text(tr("الزبون")) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(customerExpanded) },
                                shape = RoundedCornerShape(14.dp), singleLine = true,
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = customerExpanded, onDismissRequest = { customerExpanded = false }) {
                                DropdownMenuItem(text = { Text(tr("بدون زبون (بيع نقدي)")) }, onClick = { customerId = null; customerExpanded = false })
                                customers.forEach { c ->
                                    DropdownMenuItem(text = { Text(c.name) }, onClick = { customerId = c.id; customerExpanded = false })
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { showNewCustomer = true }) { Text(tr("+ زبون جديد")) }
                            if (selectedCustomer != null) {
                                Text(tr("الدين الحالي: {0}", money(selectedCustomer.debt)), color = if (selectedCustomer.debt > 0) RoseAlert else EmeraldProfit)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = useSplitPayment, onCheckedChange = { useSplitPayment = it })
                            Text(tr("تقسيم الدفع"))
                        }
                        val cartTotal = cart.sumOf { it.qty * it.unitPrice }
                        val splitResult = if (useSplitPayment) {
                            val cVal = splitCashText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            val kVal = splitCardText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            val tVal = splitTransferText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            runCatching { computeSplitPayment(cartTotal, cVal, kVal, tVal) }
                        } else null
                        if (useSplitPayment) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = splitCashText, onValueChange = { splitCashText = it },
                                    label = { Text(tr("نقداً")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = splitCardText, onValueChange = { splitCardText = it },
                                    label = { Text(tr("بطاقة")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = splitTransferText, onValueChange = { splitTransferText = it },
                                    label = { Text(tr("تحويل")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f)
                                )
                            }
                            splitResult?.onSuccess { br ->
                                Text(
                                    tr("المدفوع: {0} | المتبقي ديناً: {1}", money(br.paid), money(br.debt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (br.debt > 0) RoseAlert else EmeraldProfit,
                                    fontWeight = FontWeight.Bold
                                )
                            }?.onFailure { err ->
                                Text(err.message ?: tr("قيمة غير صالحة"), style = MaterialTheme.typography.bodySmall, color = RoseAlert)
                            }
                        } else if (selectedCustomer != null) {
                            OutlinedTextField(
                                value = paidText, onValueChange = { paidText = it },
                                label = { Text(tr("المبلغ المدفوع (فارغ = المبلغ كاملاً)")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp), singleLine = true, modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = useDiscount, onCheckedChange = { useDiscount = it })
                            Text(tr("خصم الفاتورة"))
                        }
                        val discountResult = if (useDiscount) {
                            val dVal = discountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            val spec = DiscountSpec(if (discountPercentMode) DiscountType.PERCENT else DiscountType.FIXED, dVal)
                            runCatching { applyInvoiceDiscounts(cart.toList(), invoiceDiscount = spec) }
                        } else null
                        if (useDiscount) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssistChip(
                                    onClick = { discountPercentMode = true },
                                    label = { Text("%") }
                                )
                                AssistChip(
                                    onClick = { discountPercentMode = false },
                                    label = { Text(tr("مبلغ")) }
                                )
                                OutlinedTextField(
                                    value = discountText,
                                    onValueChange = { discountText = it },
                                    label = { Text(if (discountPercentMode) tr("نسبة الخصم %") else tr("قيمة الخصم")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            discountResult?.onFailure { err ->
                                Text(err.message ?: tr("خصم غير صالح"), style = MaterialTheme.typography.bodySmall, color = RoseAlert)
                            }
                        }
                        val effectiveTotal = discountResult?.getOrNull()?.netTotal ?: cartTotal
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = wantInvoice, onCheckedChange = { wantInvoice = it })
                            Text(tr("إصدار فاتورة رسمية للزبون"))
                        }
                        HorizontalDivider()
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(EmeraldProfit.copy(alpha = 0.09f))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(stringResource(R.string.sales_total_due), fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
                            Text(money(effectiveTotal), fontWeight = FontWeight.ExtraBold, color = EmeraldProfit, maxLines = 1, softWrap = false, fontSize = 16.sp)
                        }
                        val splitBreakdown = splitResult?.getOrNull()
                        val discountOk = !useDiscount || discountResult?.isSuccess == true
                        val canSubmitSplit = discountOk && (!useSplitPayment || (splitBreakdown != null && (splitBreakdown.debt == 0.0 || customerId != null)))
                        if (useSplitPayment && splitBreakdown != null && splitBreakdown.debt > 0.0 && customerId == null) {
                            Text(tr("اختر زبوناً لتسجيل الجزء الآجل (الدين)"), style = MaterialTheme.typography.bodySmall, color = RoseAlert)
                        }
                        Button(
                            onClick = {
                                if (!saving && canSubmitSplit) {
                                    saving = true
                                    val discObj = discountResult?.getOrNull()
                                    val snapshot = if (useDiscount && discObj != null) {
                                        allocateDiscountToLines(cart.toList(), discObj)
                                    } else {
                                        cart.toList()
                                    }
                                    val paidValue = if (useSplitPayment) {
                                        splitBreakdown?.paid
                                    } else if (customerId == null) null else paidText.replace(',', '.').toDoubleOrNull()
                                    val discNote = discObj?.summaryNote.orEmpty()
                                    val splitNote = if (useSplitPayment && splitBreakdown != null) splitBreakdown.summaryNote() else ""
                                    val finalNote = listOf(note.trim(), discNote, splitNote).filter { it.isNotBlank() }.joinToString(" ")
                                    val chosenName = customers.find { it.id == customerId }?.name ?: ""
                                    onRecordBatch(snapshot, finalNote, customerId, paidValue, wantInvoice) { ok ->
                                        saving = false
                                        if (ok) {
                                            cart.clear(); note = ""; printLines = snapshot; printCustomer = chosenName
                                            customerId = null; paidText = ""
                                            splitCashText = ""; splitCardText = ""; splitTransferText = ""; useSplitPayment = false
                                            discountText = ""; useDiscount = false
                                            printWithInvoice = wantInvoice; wantInvoice = false
                                        }
                                    }
                                }
                            },
                            enabled = cart.isNotEmpty() && !saving && canSubmitSplit,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldProfit),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(SmartIcons.Success, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.sales_confirm), fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { holdCurrentCart() }) {
                                Text(tr("تعليق الفاتورة"))
                            }
                            TextButton(onClick = { cart.clear() }) {
                                Text(stringResource(R.string.common_clear_cart), color = RoseAlert)
                            }
                        }
                    }
                }
            }
        }

    }

    val historyItems: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
        item { SectionTitle(stringResource(R.string.sales_history, sales.size)) }
        if (sales.isEmpty()) item { EmptyCard(stringResource(R.string.sales_none)) }
        items(sales, key = { it.id }) { s ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.productName, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.common_line_fmt, s.qty, money(s.unitPrice), money(s.amount)), style = MaterialTheme.typography.bodySmall, color = EmeraldProfit, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = buildString {
                                append(dateText(s.date))
                                if (s.note.isNotBlank()) append(" • ${s.note}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        val invoiceLines = if (s.invoiceNo != null) {
                            sales.filter { it.invoiceNo == s.invoiceNo }.ifEmpty { listOf(s) }
                        } else {
                            listOf(s)
                        }
                        btPrintLines = invoiceLines
                    }) {
                        Icon(SmartIcons.Receipt, tr("طباعة إيصال حراري"), tint = EmeraldProfit)
                    }
                    if (currentUser.canCancelSale && s.qty > 0) {
                        IconButton(onClick = { toReturn = s; returnQtyText = "1" }) {
                            Icon(SmartIcons.ReturnOrder, tr("مرتجع جزئي"), tint = BluePrimary)
                        }
                        IconButton(onClick = { toCancel = s }) {
                            Icon(SmartIcons.CancelTransaction, stringResource(R.string.sales_cancel_cd), tint = RoseAlert)
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        Column(Modifier.fillMaxSize()) {
            // شريط وضع الكاشير السريع
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = quickMode,
                    onClick = { quickMode = !quickMode },
                    label = { Text(if (quickMode) tr("وضع الكاشير: تشغيل") else tr("وضع الكاشير: إيقاف")) }
                )
                if (currentUser.canUseBarcode) {
                    FilledTonalButton(onClick = { showSaleScanner = true }) {
                        Icon(SmartIcons.BarcodeScan, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("مسح"))
                    }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (quickMode) {
                    // شبكة منتجات سريعة + سلة
                    val gridProducts = remember(products, productSearch) {
                        val q = productSearch.trim()
                        val base = products.filter { it.qty > 0 }
                        if (q.isEmpty()) base else base.filter {
                            it.name.contains(q, true) || it.sku.contains(q, true) || it.shopCode.contains(q, true)
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, if (cart.isNotEmpty()) 96.dp else 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = productSearch,
                                onValueChange = { productSearch = it },
                                label = { Text(tr("بحث سريع عن منتج")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            scanNotice?.let { info ->
                                Text(
                                    info,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (info.contains("لم") || info.contains("not", true)) AmberWarn else EmeraldProfit,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                        item {
                            Text(tr("اضغط على المنتج لإضافته (+1)"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        items(gridProducts.chunked(if (wide) 4 else 2)) { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { p ->
                                    val inCart = cart.filter { it.productId == p.id }.sumOf { it.qty }
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { addOneToCart(p) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (inCart > 0)
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            else MaterialTheme.colorScheme.surface
                                        )
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(p.name, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                            Text(money(p.price), fontWeight = FontWeight.ExtraBold, color = EmeraldProfit)
                                            Text(tr("متوفر: {0}", p.qty), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (inCart > 0) {
                                                Text(tr("في السلة: {0}", inCart), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                // pad incomplete rows
                                repeat((if (wide) 4 else 2) - row.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        if (cart.isNotEmpty()) {
                            item {
                                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(tr("السلة ({0})", cart.size), fontWeight = FontWeight.ExtraBold)
                                        cart.forEachIndexed { index, line ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text("${line.productName} ×${line.qty}", modifier = Modifier.weight(1f))
                                                Text(money(line.qty * line.unitPrice), fontWeight = FontWeight.Bold)
                                                IconButton(onClick = { cart.removeAt(index) }) {
                                                    Icon(SmartIcons.Close, null, tint = RoseAlert)
                                                }
                                            }
                                        }
                                        Text(tr("الإجمالي: {0}", money(cart.sumOf { it.qty * it.unitPrice })), fontWeight = FontWeight.ExtraBold, color = EmeraldProfit)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(checked = wantInvoice, onCheckedChange = { wantInvoice = it })
                                            Text(tr("إصدار فاتورة"))
                                        }
                                        Button(
                                            onClick = {
                                                if (!saving && cart.isNotEmpty()) {
                                                    saving = true
                                                    val snapshot = cart.toList()
                                                    val paidValue = paidText.toDoubleOrNull()
                                                    val chosenName = customers.find { it.id == customerId }?.name ?: ""
                                                    onRecordBatch(snapshot, note.trim(), customerId, paidValue, wantInvoice) { ok ->
                                                        saving = false
                                                        if (ok) {
                                                            cart.clear(); note = ""; printLines = snapshot; printCustomer = chosenName
                                                            printWithInvoice = wantInvoice; wantInvoice = false
                                                            paidText = ""
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = cart.isNotEmpty() && !saving,
                                            modifier = Modifier.fillMaxWidth().height(52.dp),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(if (saving) tr("جاري الحفظ…") else tr("تأكيد البيع"), fontWeight = FontWeight.Bold)
                                        }
                                        TextButton(onClick = { holdCurrentCart() }, modifier = Modifier.align(Alignment.End)) {
                                            Text(tr("تعليق الفاتورة"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (wide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(1.05f).fillMaxHeight(),
                            contentPadding = PaddingValues(16.dp, 8.dp, 8.dp, 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            content = posItems
                        )
                        LazyColumn(
                            modifier = Modifier.weight(0.95f).fillMaxHeight(),
                            contentPadding = PaddingValues(8.dp, 8.dp, 16.dp, 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            content = historyItems
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        posItems()
                        historyItems()
                    }
                }
            }
        }
    }

    if (showSaleScanner) {
        BarcodeScannerDialog(
            title = stringResource(R.string.sales_scan_title),
            onScanned = { code -> applyScannedBarcode(code) },
            onDismiss = { showSaleScanner = false }
        )
    }

    toReturn?.let { s ->
        AlertDialog(
            onDismissRequest = { if (!returning) toReturn = null },
            title = { Text(tr("مرتجع جزئي")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("منتج: {0} — الكمية المباعة: {1}", s.productName, s.qty))
                    Text(tr("سعر الوحدة: {0}", money(s.unitPrice)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = returnQtyText,
                        onValueChange = { returnQtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(tr("الكمية المرتجعة")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        tr("المبلغ المسترد: {0}", money((returnQtyText.toIntOrNull() ?: 0) * s.unitPrice)),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !returning && (returnQtyText.toIntOrNull() ?: 0) in 1..s.qty,
                    onClick = {
                        val q = returnQtyText.toIntOrNull() ?: return@TextButton
                        returning = true
                        onReturn(s, q) { ok ->
                            returning = false
                            if (ok) { toReturn = null; returnQtyText = "" }
                        }
                    }
                ) { Text(tr("تأكيد المرتجع"), color = EmeraldProfit) }
            },
            dismissButton = { TextButton(onClick = { toReturn = null }) { Text(tr("إلغاء")) } }
        )
    }

    btPrintLines?.let { lines ->
        BluetoothPrintDialog(sales = lines, onDismiss = { btPrintLines = null })
    }

    toCancel?.let { s ->
        AlertDialog(
            onDismissRequest = { toCancel = null },
            title = { Text(stringResource(R.string.sales_cancel_title)) },
            text = { Text(stringResource(R.string.sales_cancel_msg, s.qty)) },
            confirmButton = { TextButton(onClick = { onCancel(s); toCancel = null }) { Text(stringResource(R.string.common_confirm), color = RoseAlert) } },
            dismissButton = { TextButton(onClick = { toCancel = null }) { Text(stringResource(R.string.common_back)) } }
        )
    }
}

/* ================= الشراء (+ Camera Barcode) ================= */
