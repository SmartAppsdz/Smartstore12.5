package com.smartstore.app.ui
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
import com.smartstore.app.data.AccountingEngine
import com.smartstore.app.data.DailyInsightEngine
import com.smartstore.app.data.InsightTone
import com.smartstore.app.data.SmartStoreAssistant
import com.smartstore.app.data.buildSellerStats
import com.smartstore.app.data.UserAccount
import com.smartstore.app.data.UserRole
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


@Composable
fun ReportsScreen(
    products: List<Product>, sales: List<Sale>, purchases: List<Purchase>,
    expenses: List<Expense> = emptyList(),
    onAddExpense: (String, String, Double, String) -> Unit = { _, _, _, _ -> },
    historicalTotals: HistoricalTotals = HistoricalTotals(),
    supplierDebtTotal: Double = 0.0,
    customerDebtTotal: Double = 0.0,
    cashEntries: List<CashEntry> = emptyList(),
    onCloseDay: (Double, Double) -> Unit = { _, _ -> },
    customers: List<Customer> = emptyList()
) {
    
    // —— ملخص تنفيذي سريع ——
    val dayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todaySalesAmt = sales.filter { it.date >= dayStart }.sumOf { it.amount }
    val todayCost = sales.filter { it.date >= dayStart }.sumOf { it.qty * it.unitCost }
    val todayExp = expenses.filter { it.date >= dayStart }.sumOf { it.amount }
    val kpiNet = todaySalesAmt - todayCost - todayExp
    val topProducts = sales.groupBy { it.productName }.map { (n, list) -> n to list.sumOf { it.amount } }.sortedByDescending { it.second }.take(5)
    val deadStock = products.filter { it.qty > 0 && sales.none { s -> s.productId == it.id } }.take(5)

data class RowStat(val name: String, val qty: Int, val revenue: Double, val cost: Double) {
        val profit get() = revenue - cost
        val margin get() = if (revenue == 0.0) 0.0 else profit / revenue * 100
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    var period by rememberSaveable { mutableStateOf("كل الفترة") }
    var rangeStart by rememberSaveable { mutableStateOf(0L) }
    var rangeEnd by rememberSaveable { mutableStateOf(Long.MAX_VALUE) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var expenseTitle by rememberSaveable { mutableStateOf("") }
    var expenseCategory by rememberSaveable { mutableStateOf("عام") }
    var expenseAmount by rememberSaveable { mutableStateOf("") }
    var expenseNote by rememberSaveable { mutableStateOf("") }
    var showCloseDayDialog by remember { mutableStateOf(false) }
    var countedCashText by rememberSaveable { mutableStateOf("") }

    fun setQuickPeriod(value: String) {
        val cal = Calendar.getInstance()
        when (value) {
            "يومي" -> { cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0) }
            "شهري" -> { cal.set(Calendar.DAY_OF_MONTH, 1); cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0) }
            "سنوي" -> { cal.set(Calendar.MONTH, Calendar.JANUARY); cal.set(Calendar.DAY_OF_MONTH, 1); cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0) }
        }
        period = value
        rangeStart = cal.timeInMillis
        rangeEnd = System.currentTimeMillis()
    }

    val filteredSales = sales.filter { it.date in rangeStart..rangeEnd }
    val filteredExpenses = expenses.filter { it.date in rangeStart..rangeEnd }
    val filteredPurchases = purchases.filter { it.date in rangeStart..rangeEnd }
    val totalPurchases = filteredPurchases.sumOf { it.amount }
    val inventoryValue = products.sumOf { it.qty * it.cost }
    val totalRev = filteredSales.sumOf { it.amount }
    val grossProfit = filteredSales.sumOf { it.amount - it.qty * it.unitCost }
    val totalExpenses = filteredExpenses.sumOf { it.amount }
    val totalProfit = grossProfit - totalExpenses
    val avgOrder = if (filteredSales.isEmpty()) 0.0 else totalRev / filteredSales.size

    val rows = filteredSales.groupBy { it.productName }.map { (name, list) ->
        RowStat(name, list.sumOf { it.qty }, list.sumOf { it.amount }, list.sumOf { it.qty * it.unitCost })
    }.sortedByDescending { it.profit }

    
    data class CustomerStat(val name: String, val revenue: Double, val lines: Int, val debt: Double)
    val topCustomers = filteredSales
        .filter { it.customerName.isNotBlank() || it.customerId != null }
        .groupBy { s ->
            s.customerName.takeIf { it.isNotBlank() }
                ?: customers.firstOrNull { it.id == s.customerId }?.name
                ?: "—"
        }
        .map { (name, list) ->
            val cid = list.firstOrNull()?.customerId
            val debt = customers.firstOrNull { it.id == cid }?.debt
                ?: customers.firstOrNull { it.name == name }?.debt
                ?: 0.0
            CustomerStat(name, list.sumOf { it.amount }, list.size, debt)
        }
        .sortedByDescending { it.revenue }
        .take(10)

    val lowMargin = rows.filter { it.revenue > 0 }.sortedBy { it.margin }.take(5)

    val maxProfit = rows.maxOfOrNull { it.profit.coerceAtLeast(1.0) } ?: 1.0

    val sellerStats = remember(sales) { buildSellerStats(sales).take(5) }
    var assistantQuery by remember { mutableStateOf("") }
    var assistantReply by remember { mutableStateOf("") }

    val accounting = remember(products, sales, expenses, cashEntries, customers, supplierDebtTotal) {
        val virtualSuppliers = if (supplierDebtTotal > 0.0) listOf(Supplier(name = "إجمالي الموردين", debt = supplierDebtTotal)) else emptyList()
        AccountingEngine.buildReport(
            products = products,
            sales = sales,
            expenses = expenses,
            cashEntries = cashEntries,
            customers = customers,
            suppliers = virtualSuppliers
        )
    }

    val dailyInsight = remember(products, sales, expenses, cashEntries, customers) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val dayStart = cal.timeInMillis
        val dayEnd = dayStart + 86_399_999L
        DailyInsightEngine.build(
            products = products,
            sales = sales,
            expenses = expenses,
            cashEntries = cashEntries,
            customers = customers,
            dayStartMs = dayStart,
            dayEndMs = dayEnd
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(BrandHeroBrush)
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                tr("التقرير اليومي الذكي"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                tr("صافي اليوم"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ChampagneGold.copy(alpha = 0.22f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                tr("Offline BI"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ChampagneGold
                            )
                        }
                    }

                    Text(
                        money(dailyInsight.todayNetProfit),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (dailyInsight.todayNetProfit >= 0.0) BrightTeal else Color(0xFFFFB4AB)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            tr("المبيعات") to money(dailyInsight.todaySalesRevenue),
                            tr("المصاريف") to money(dailyInsight.todayExpenses),
                            tr("الصندوق") to money(dailyInsight.todayNetCash)
                        ).forEach { (label, value) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    label,
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    value,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tr("تكلفة المخزون"),
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            money(dailyInsight.inventoryCostValue),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tr("قيمة البيع"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            money(dailyInsight.inventoryRetailValue),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tr("الهامش المتوقع"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            money(dailyInsight.potentialInventoryMargin),
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldProfit,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (dailyInsight.highlights.isNotEmpty()) {
                        HorizontalDivider()
                        dailyInsight.highlights.forEach { hit ->
                            val accent = when (hit.tone) {
                                InsightTone.PROFIT -> EmeraldProfit
                                InsightTone.WARNING -> AmberWarn
                                InsightTone.ALERT -> RoseAlert
                                InsightTone.INFO -> DeepTeal
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.08f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(hit.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent)
                                    Text(hit.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("الملخص المالي"),
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        tr("الأرباح والخسائر"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    listOf(
                        Triple(tr("الإيرادات"), money(accounting.profitAndLoss.revenue), MaterialTheme.colorScheme.onSurface),
                        Triple(tr("التكلفة"), money(accounting.profitAndLoss.costOfGoodsSold), MaterialTheme.colorScheme.onSurfaceVariant),
                        Triple(tr("مصاريف ثابتة"), money(accounting.profitAndLoss.fixedExpenses), MaterialTheme.colorScheme.onSurfaceVariant),
                        Triple(tr("مصاريف متغيرة"), money(accounting.profitAndLoss.variableExpenses), MaterialTheme.colorScheme.onSurfaceVariant),
                        Triple(tr("صافي الربح"), money(accounting.profitAndLoss.netProfit), if (accounting.profitAndLoss.netProfit >= 0.0) EmeraldProfit else RoseAlert)
                    ).forEach { (lbl, valText, col) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(lbl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.weight(1f))
                            Text(valText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = col, maxLines = 1, softWrap = false)
                        }
                    }
                    HorizontalDivider()
                    Text(
                        tr("التدفق النقدي"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    listOf(
                        Triple(tr("الداخل"), money(accounting.cashFlow.cashInflows), EmeraldProfit),
                        Triple(tr("الخارج"), money(accounting.cashFlow.cashOutflows), RoseAlert),
                        Triple(tr("الرصيد"), money(accounting.cashFlow.closingBalance), MaterialTheme.colorScheme.onSurface)
                    ).forEach { (lbl, valText, col) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(lbl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.weight(1f))
                            Text(valText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = col, maxLines = 1, softWrap = false)
                        }
                    }
                    HorizontalDivider()
                    Text(
                        tr("الميزانية"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    listOf(
                        Triple(tr("الأصول"), money(accounting.balanceSheet.totalAssets), MaterialTheme.colorScheme.onSurface),
                        Triple(tr("الالتزامات"), money(accounting.balanceSheet.totalLiabilities), MaterialTheme.colorScheme.onSurfaceVariant),
                        Triple(tr("الملكية"), money(accounting.balanceSheet.equity), EmeraldProfit)
                    ).forEach { (lbl, valText, col) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(lbl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.weight(1f))
                            Text(valText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = col, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (sellerStats.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("أداء البائعين"), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                        sellerStats.forEach { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(st.sellerName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        tr("بنود: {0} • متوسط: {1}", st.lineCount, money(st.averageTicket)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(money(st.netRevenue), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    Text(
                                        tr("ربح: {0}", money(st.netProfit)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (st.netProfit >= 0.0) EmeraldProfit else RoseAlert,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("المساعد الذكي"), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                        Text(tr("Offline"), style = MaterialTheme.typography.labelSmall, color = DeepTeal, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ربح اليوم؟", "المصاريف؟", "الصندوق؟", "مخزون راكد؟", "الديون؟", "أفضل بائع؟").forEach { prompt ->
                            AssistChip(
                                onClick = {
                                    assistantQuery = prompt
                                    assistantReply = SmartStoreAssistant.answer(prompt, dailyInsight, accounting, sellerStats) { money(it) }
                                },
                                label = { Text(tr(prompt)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = assistantQuery,
                        onValueChange = { assistantQuery = it },
                        label = { Text(tr("اسأل عن بيانات متجرك…")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            TextButton(onClick = {
                                assistantReply = SmartStoreAssistant.answer(assistantQuery, dailyInsight, accounting, sellerStats) { money(it) }
                            }) { Text(tr("اسأل")) }
                        }
                    )
                    if (assistantReply.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeepTeal.copy(alpha = 0.08f))
                                .padding(10.dp)
                        ) {
                            Text(assistantReply, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("ملخص تنفيذي — اليوم"), fontWeight = FontWeight.ExtraBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("مبيعات")); Text(money(todaySalesAmt), fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("تكلفة المبيعات")); Text(money(todayCost))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("مصاريف")); Text(money(todayExp))
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("صافي تقديري"), fontWeight = FontWeight.Bold)
                        Text(money(kpiNet), fontWeight = FontWeight.ExtraBold, color = if (kpiNet >= 0) EmeraldProfit else RoseAlert)
                    }
                    if (topProducts.isNotEmpty()) {
                        Text(tr("أفضل المنتجات اليوم"), fontWeight = FontWeight.SemiBold)
                        topProducts.forEach { (name, amt) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(name, maxLines = 1, modifier = Modifier.weight(1f))
                                Text(money(amt))
                            }
                        }
                    }
                    if (deadStock.isNotEmpty()) {
                        Text(tr("منتجات بلا حركة (عينة)"), fontWeight = FontWeight.SemiBold, color = AmberWarn)
                        deadStock.forEach { p -> Text("• ${p.name} (${p.qty})") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("مديونية الزبائن")); Text(money(customerDebtTotal), color = RoseAlert)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("مديونية الموردين")); Text(money(supplierDebtTotal), color = AmberWarn)
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.rep_period_title), fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    listOf("كل الفترة", "يومي", "شهري", "سنوي").forEach { option ->
                        FilterChip(selected = period == option, onClick = {
                            if (option == "كل الفترة") { period = option; rangeStart = 0L; rangeEnd = Long.MAX_VALUE }
                            else setQuickPeriod(option)
                        }, label = { Text(when (option) { "كل الفترة" -> stringResource(R.string.rep_period_all); "يومي" -> stringResource(R.string.rep_period_day); "شهري" -> stringResource(R.string.rep_period_month); else -> stringResource(R.string.rep_period_year) }) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = if (rangeStart == 0L) System.currentTimeMillis() else rangeStart }
                        DatePickerDialog(context, { _, y, m, d ->
                            val picked = Calendar.getInstance().apply { set(y, m, d, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
                            rangeStart = picked.timeInMillis; period = "مخصص"
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.rep_from_fmt, if (rangeStart == 0L) stringResource(R.string.rep_beginning) else SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(rangeStart)))) }
                    OutlinedButton(onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = if (rangeEnd == Long.MAX_VALUE) System.currentTimeMillis() else rangeEnd }
                        DatePickerDialog(context, { _, y, m, d ->
                            val picked = Calendar.getInstance().apply { set(y, m, d, 23, 59, 59); set(Calendar.MILLISECOND, 999) }
                            rangeEnd = picked.timeInMillis; period = "مخصص"
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.rep_to_fmt, if (rangeEnd == Long.MAX_VALUE) stringResource(R.string.rep_today) else SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(rangeEnd)))) }
                }
                Button(onClick = { showExpenseDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(SmartIcons.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.rep_new_expense))
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.rep_historical_title), fontWeight = FontWeight.ExtraBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FitText(stringResource(R.string.dash_total_sales), modifier = Modifier.weight(1f)); Text(softWrap = false, maxLines = 1, text = money(historicalTotals.salesRevenue), fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FitText(stringResource(R.string.dash_total_purchases), modifier = Modifier.weight(1f)); Text(softWrap = false, maxLines = 1, text = money(historicalTotals.purchaseTotal), fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FitText(stringResource(R.string.rep_total_expenses), modifier = Modifier.weight(1f)); Text(softWrap = false, maxLines = 1, text = money(historicalTotals.expenseTotal), fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FitText(tr("إجمالي ديون الموردين"), modifier = Modifier.weight(1f)); Text(softWrap = false, maxLines = 1, text = money(supplierDebtTotal), fontWeight = FontWeight.Bold, color = if (supplierDebtTotal > 0) RoseAlert else EmeraldProfit)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FitText(tr("إجمالي ديون الزبائن"), modifier = Modifier.weight(1f)); Text(softWrap = false, maxLines = 1, text = money(customerDebtTotal), fontWeight = FontWeight.Bold, color = if (customerDebtTotal > 0) EmeraldProfit else RoseAlert)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FitText(stringResource(R.string.rep_historical_profit), modifier = Modifier.weight(1f)); Text(softWrap = false, maxLines = 1, text = money(historicalTotals.netProfit), fontWeight = FontWeight.ExtraBold, color = if (historicalTotals.netProfit >= 0) EmeraldProfit else RoseAlert)
                    }
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(NavyHeroStart, NavyHeroEnd)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.rep_perf_summary), color = CyanAccent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.dash_net_profit), color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall)
                                FitValueText(money(totalProfit), color = if (totalProfit >= 0) Color(0xFF34D399) else RoseAlert, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.rep_expenses), color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall)
                                FitValueText(money(totalExpenses), color = Color(0xFFFBBF24), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.rep_avg_invoice), color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall)
                                FitValueText(money(avgOrder), color = Color.White, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                            }
                        }
                    }
                }
            }
        }

        item {
            val todayStart = remember {
                Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            val todaySales = sales.filter { it.date >= todayStart }
            val todayExpenses = expenses.filter { it.date >= todayStart }
            val expectedCash = cashEntries.filter { it.date >= todayStart }.sumOf { it.amount }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(SmartIcons.PointOfSale, null, tint = EmeraldProfit)
                        Text(tr("تقفيل اليوم"), fontWeight = FontWeight.ExtraBold)
                    }
                    SummaryLine(tr("مبيعات اليوم ({0} عملية)", todaySales.size), money(todaySales.sumOf { it.amount }), EmeraldProfit)
                    SummaryLine(tr("مصاريف اليوم"), money(todayExpenses.sumOf { it.amount }), RoseAlert)
                    SummaryLine(tr("النقد المتوقع في الصندوق"), money(expectedCash), BluePrimary)
                    OutlinedButton(
                        onClick = { countedCashText = ""; showCloseDayDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(SmartIcons.Success, null); Spacer(Modifier.width(8.dp)); Text(tr("إجراء تقفيل اليوم"))
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.rep_stock_purchases), fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.rep_purchases_period))
                        Text(money(totalPurchases), fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.rep_stock_now))
                        Text(money(inventoryValue), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { SectionTitle(stringResource(R.string.rep_expenses_title, filteredExpenses.size)) }
        if (filteredExpenses.isEmpty()) item { EmptyCard(stringResource(R.string.rep_no_expenses)) }
        items(filteredExpenses, key = { "expense-${it.id}" }) { expense ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(expense.title, fontWeight = FontWeight.Bold)
                        Text("${expense.category} • ${dateText(expense.date)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(money(expense.amount), fontWeight = FontWeight.ExtraBold, color = RoseAlert)
                }
            }
        }

        
        item { SectionTitle(tr("أفضل الزبائن")) }
        if (topCustomers.isEmpty()) {
            item { EmptyCard(tr("لا توجد مبيعات مرتبطة بزبائن في الفترة")) }
        } else {
            items(topCustomers) { c ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.name, fontWeight = FontWeight.Bold)
                            Text(money(c.revenue), fontWeight = FontWeight.ExtraBold, color = EmeraldProfit)
                        }
                        Text(
                            tr("{0} عملية • دين حالي: {1}", c.lines, money(c.debt)),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (c.debt > 0) RoseAlert else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { SectionTitle(tr("أقل هامش ربح (منتجات)")) }
        if (lowMargin.isEmpty()) {
            item { EmptyCard(tr("لا توجد بيانات هامش")) }
        } else {
            items(lowMargin) { r ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(r.name, fontWeight = FontWeight.Bold)
                            Text(
                                tr("إيراد {0} • تكلفة {1}", money(r.revenue), money(r.cost)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "${"%.1f".format(r.margin)}%",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (r.margin >= 15) EmeraldProfit else if (r.margin >= 5) AmberWarn else RoseAlert
                        )
                    }
                }
            }
        }

        item { SectionTitle(stringResource(R.string.rep_profit_by_product)) }
        if (rows.isEmpty()) item { EmptyCard(stringResource(R.string.rep_no_analytics)) }
        items(rows) { r ->
            val progress = (r.profit / maxProfit).toFloat().coerceIn(0.05f, 1f)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(r.name, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${money(r.profit)} (${money(r.margin)}%)",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (r.profit >= 0) EmeraldProfit else RoseAlert
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (r.profit >= 0) EmeraldProfit else RoseAlert,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = stringResource(R.string.rep_row_fmt, r.qty, money(r.revenue), money(r.cost)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showCloseDayDialog) {
        val todayStart = remember {
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val expected = cashEntries.filter { it.date >= todayStart }.sumOf { it.amount }
        val counted = countedCashText.toDoubleOrNull()
        AlertDialog(
            onDismissRequest = { showCloseDayDialog = false },
            title = { Text(tr("تقفيل اليوم")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("النقد المتوقع: {0}", money(expected)), fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = countedCashText,
                        onValueChange = { countedCashText = it },
                        label = { Text(tr("النقد المعدود فعلياً")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (counted != null) {
                        val diff = counted - expected
                        Text(
                            tr("الفرق: {0}", money(diff)),
                            color = if (diff == 0.0) EmeraldProfit else if (diff > 0) EmeraldProfit else RoseAlert,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        tr("يُسجَّل الفرق في الصندوق فقط. لا يُغلق أي بيانات أخرى."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = counted != null,
                    onClick = {
                        onCloseDay(expected, counted ?: expected)
                        showCloseDayDialog = false
                    }
                ) { Text(tr("تأكيد التقفيل")) }
            },
            dismissButton = { TextButton(onClick = { showCloseDayDialog = false }) { Text(tr("إلغاء")) } }
        )
    }

    if (showExpenseDialog) {
        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text(stringResource(R.string.rep_expense_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = expenseTitle, onValueChange = { expenseTitle = it }, label = { Text(stringResource(R.string.rep_expense_desc)) }, singleLine = true)
                    OutlinedTextField(value = expenseCategory, onValueChange = { expenseCategory = it }, label = { Text(stringResource(R.string.common_category)) }, singleLine = true)
                    OutlinedTextField(value = expenseAmount, onValueChange = { expenseAmount = it }, label = { Text(stringResource(R.string.rep_amount)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(value = expenseNote, onValueChange = { expenseNote = it }, label = { Text(stringResource(R.string.rep_note)) }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = {
                val amount = expenseAmount.toDoubleOrNull()
                if (expenseTitle.isNotBlank() && amount != null && amount > 0) {
                    onAddExpense(expenseTitle, expenseCategory, amount, expenseNote)
                    expenseTitle = ""; expenseCategory = "عام"; expenseAmount = ""; expenseNote = ""; showExpenseDialog = false
                }
            }) { Text(stringResource(R.string.rep_save_expense)) } },
            dismissButton = { TextButton(onClick = { showExpenseDialog = false }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
}

/* ================= النسخ الاحتياطي ================= */
