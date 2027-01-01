package com.smartstore.app.ui
import com.smartstore.app.AppStrings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartstore.app.R
import com.smartstore.app.data.Customer
import com.smartstore.app.data.Expense
import com.smartstore.app.data.Product
import com.smartstore.app.data.Purchase
import com.smartstore.app.data.Sale
import com.smartstore.app.data.Supplier
import com.smartstore.app.data.UserAccount
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


@Composable
fun DashboardScreen(
    products: List<Product>,
    sales: List<Sale>,
    purchases: List<Purchase>,
    expenses: List<Expense> = emptyList(),
    customers: List<Customer> = emptyList(),
    suppliers: List<Supplier> = emptyList(),
    currentUser: UserAccount,
    onNavigate: (Tab) -> Unit,
    onQuickAddProduct: () -> Unit
) {
    val dashCtx = LocalContext.current
    val sc = LocalSmartStoreColors.current
    val storeProfile = remember(sales.size) { StoreProfilePrefs.load(dashCtx) }
    val totalSales = sales.sumOf { it.amount }
    val totalPurch = purchases.sumOf { it.amount }
    val totalExpenses = expenses.sumOf { it.amount }
    val stockValue = products.sumOf { it.qty * it.cost }
    val grossProfit = sales.sumOf { it.amount - it.qty * it.unitCost }
    val profit = grossProfit - totalExpenses
    val customerDebts = customers.sumOf { it.debt.coerceAtLeast(0.0) }
    val supplierDebts = suppliers.sumOf { it.debt.coerceAtLeast(0.0) }
    val low = products.filter { it.qty <= it.minQty }.sortedBy { it.qty }
    val recentSales = sales.take(4)

    // Real daily sales totals + day labels for the last 7 days (never fake data).
    val (last7DaysSales, last7DayLabels) = remember(sales) {
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFormat = SimpleDateFormat("EE", Locale.getDefault())
        val totalsByDay = sales.groupBy { dayFormat.format(Date(it.date)) }
            .mapValues { (_, list) -> list.sumOf { it.amount }.toFloat() }
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, -6)
        val values = mutableListOf<Float>()
        val labels = mutableListOf<String>()
        repeat(7) {
            val key = dayFormat.format(cal.time)
            values.add(totalsByDay[key] ?: 0f)
            labels.add(labelFormat.format(cal.time).take(3))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        values to labels
    }
    val hasChartData = last7DaysSales.count { it > 0f } >= 1 && sales.isNotEmpty()

    LazyColumn(
        contentPadding = PaddingValues(BentoDefaults.ScreenPadding, 12.dp, BentoDefaults.ScreenPadding, 28.dp),
        verticalArrangement = Arrangement.spacedBy(BentoDefaults.GridGap)
    ) {
        // ─── Aether Elite Hero Card (Deep Teal → Obsidian + Champagne Gold accent) ─
        item {
            Card(
                shape = RoundedCornerShape(BentoDefaults.HeroRadius),
                border = BorderStroke(1.dp, BrightTeal.copy(alpha = 0.22f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.background(BrandHeroBrush)) {
                    // Single restrained Champagne Gold top hairline accent
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        ChampagneGold.copy(alpha = 0.85f),
                                        ChampagneGold.copy(alpha = 0.45f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.dash_total_sales),
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(4.dp))
                                FitValueText(
                                    text = formatMoneyWithProfile(totalSales, storeProfile),
                                    color = Color.White,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 30.sp
                                    ),
                                    minFontSize = 16f
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SmartStatusPill(
                                    text = stringResource(R.string.dash_ops_count, sales.size),
                                    containerColor = ChampagneGold.copy(alpha = 0.22f),
                                    contentColor = Color(0xFFF3D98B),
                                    leadingDot = false
                                )
                                if (totalSales > 0.0) {
                                    val marginPct = ((profit / totalSales) * 100).coerceIn(-999.0, 999.0)
                                    val pillBg = if (marginPct >= 0) EmeraldProfit.copy(alpha = 0.20f) else RoseAlert.copy(alpha = 0.22f)
                                    val pillFg = if (marginPct >= 0) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                                    SmartStatusPill(
                                        text = String.format(Locale.US, "%+.1f%%", marginPct),
                                        containerColor = pillBg,
                                        contentColor = pillFg,
                                        leadingDot = false
                                    )
                                }
                            }
                        }

                        if (hasChartData) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SalesSparkline(
                                    points = last7DaysSales,
                                    accentColor = BrightTeal,
                                    guideColor = Color.White.copy(alpha = 0.10f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    last7DayLabels.forEachIndexed { idx, lbl ->
                                        Text(
                                            text = lbl,
                                            color = if (idx == last7DayLabels.lastIndex) {
                                                BrightTeal
                                            } else {
                                                Color.White.copy(alpha = 0.50f)
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = if (idx == last7DayLabels.lastIndex) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    SmartIcons.ProfitChart,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tr("لا توجد مبيعات في آخر 7 أيام لعرض الرسم البياني"),
                                    color = Color.White.copy(alpha = 0.65f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        if (totalExpenses > 0.0) {
                            Text(
                                text = tr("بعد طرح المصاريف: {0}", money(totalExpenses)),
                                color = Color.White.copy(alpha = 0.60f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // ─── Bento Square Pair (1×1) – Net Profit & Stock Alerts ─────────
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(BentoDefaults.GridGap),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatMiniCard(
                    title = stringResource(R.string.dash_net_profit),
                    value = money(profit),
                    sub = if (profit >= 0) tr("ربح إيجابي") else tr("صافي سالب"),
                    icon = SmartIcons.ProfitChart,
                    color = if (profit >= 0) sc.successFg else sc.dangerFg,
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    title = stringResource(R.string.dash_stock_alerts),
                    value = stringResource(R.string.dash_low_count, low.size),
                    sub = if (low.isEmpty()) tr("المخزون مستقر") else tr("يحتاج إعادة تموين"),
                    icon = if (low.isEmpty()) SmartIcons.Check else SmartIcons.Warning,
                    color = if (low.isEmpty()) MaterialTheme.colorScheme.primary else sc.warnFg,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigate(Tab.STOCK) }
                )
            }
        }

        // ─── Bento Quick Actions Grid (2×2 symmetrical) ──────────────────
        item {
            val quickActions = buildList {
                if (currentUser.canAccessSales) {
                    add(Triple(stringResource(R.string.dash_action_sale), SmartIcons.PointOfSale, MaterialTheme.colorScheme.primary to { onNavigate(Tab.SALES) }))
                }
                if (currentUser.canAccessStock && currentUser.canEditStock) {
                    add(Triple(stringResource(R.string.dash_action_add_product), SmartIcons.AddProduct, BluePrimary to onQuickAddProduct))
                }
                if (currentUser.canAccessPurchases) {
                    add(Triple(stringResource(R.string.dash_action_buy), SmartIcons.Suppliers, AmberWarn to { onNavigate(Tab.PURCH) }))
                }
                if (currentUser.canAccessReports) {
                    add(Triple(stringResource(R.string.dash_action_reports), SmartIcons.Insights, EmeraldProfit to { onNavigate(Tab.REPORTS) }))
                }
                if (currentUser.canManageUsers) {
                    add(Triple(stringResource(R.string.dash_action_permissions), SmartIcons.UsersManage, IndigoAccent to { onNavigate(Tab.USERS) }))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(BentoDefaults.GridGap)) {
                quickActions.chunked(2).forEach { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(BentoDefaults.GridGap),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEach { (label, icon, meta) ->
                            QuickActionTile(
                                label = label,
                                icon = icon,
                                color = meta.first,
                                modifier = Modifier.weight(1f),
                                onClick = meta.second
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // ─── Primary KPI Pair ────────────────────────────────────────────
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatMiniCard(
                    title = stringResource(R.string.dash_stock_value),
                    value = money(stockValue),
                    sub = stringResource(R.string.dash_items_count, products.size),
                    icon = SmartIcons.Stock,
                    color = BluePrimary,
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    title = stringResource(R.string.dash_total_purchases),
                    value = money(totalPurch),
                    sub = stringResource(R.string.dash_invoices_count, purchases.size),
                    icon = SmartIcons.SalesBag,
                    color = AmberWarn,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (customerDebts > 0.0 || supplierDebts > 0.0) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMiniCard(
                        title = tr("ديون الزبائن"),
                        value = money(customerDebts),
                        sub = tr("لك على الزبائن"),
                        icon = SmartIcons.Customers,
                        color = sc.warnFg,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = currentUser.canAccessSales) { onNavigate(Tab.CUSTOMERS) }
                    )
                    StatMiniCard(
                        title = tr("ديون الموردين"),
                        value = money(supplierDebts),
                        sub = tr("عليك للموردين"),
                        icon = SmartIcons.Suppliers,
                        color = sc.dangerFg,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = currentUser.canAccessPurchases) { onNavigate(Tab.SUPPLIERS) }
                    )
                }
            }
        }

        // ─── Low Stock Alerts Section ────────────────────────────────────
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) { SectionTitle(stringResource(R.string.dash_need_restock, low.size)) }
                if (low.isNotEmpty() && currentUser.canAccessPurchases) {
                    TextButton(onClick = { onNavigate(Tab.PURCH) }) {
                        Text(
                            stringResource(R.string.dash_order),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        if (low.isEmpty()) {
            item { EmptyCard(stringResource(R.string.dash_all_good)) }
        } else {
            items(low.take(4)) { p ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = sc.elevatedSurface),
                    border = BorderStroke(1.dp, sc.cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmartIconBadge(
                            icon = SmartIcons.Warning,
                            tint = if (p.qty <= 0) sc.dangerFg else AmberWarn,
                            size = 42.dp,
                            iconSize = 20.dp,
                            cornerRadius = 13.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                p.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                stringResource(R.string.dash_remaining_min, p.qty, p.minQty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusChip(p)
                    }
                }
            }
        }

        // ─── Recent Activity Section ─────────────────────────────────────
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(stringResource(R.string.dash_recent_ops))
                if (sales.isNotEmpty() && currentUser.canAccessSales) {
                    TextButton(onClick = { onNavigate(Tab.SALES) }) {
                        Text(stringResource(R.string.dash_view_all), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (recentSales.isEmpty()) {
            item { EmptyCard(stringResource(R.string.dash_no_sales)) }
        } else {
            items(recentSales) { s ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = sc.elevatedSurface),
                    border = BorderStroke(1.dp, sc.cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmartIconBadge(
                            icon = SmartIcons.InvoiceList,
                            tint = EmeraldProfit,
                            size = 42.dp,
                            iconSize = 20.dp,
                            cornerRadius = 13.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                s.productName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                stringResource(R.string.dash_units_date, s.qty, dateText(s.date)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = sc.successBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "+${money(s.amount)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = sc.successFg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSubBox(title: String, value: String, accent: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                title,
                color = Color(0xFF94A3B8),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        FitValueText(
            text = value,
            color = accent,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            minFontSize = 10f
        )
    }
}

/** Smooth cubic Bézier sparkline with subtle guide lines and highlighted endpoint ring. */
@Composable
private fun SalesSparkline(
    points: List<Float>,
    accentColor: Color = BluePrimary,
    guideColor: Color = Color(0xFFE6EAF2)
) {
    Canvas(modifier = Modifier.fillMaxWidth().height(58.dp)) {
        if (points.size < 2) return@Canvas
        val maxVal = points.maxOrNull() ?: 1f
        val minVal = points.minOrNull() ?: 0f
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val topPad = size.height * 0.14f
        val usableH = size.height * 0.74f
        val stepX = size.width / (points.size - 1)

        // Subtle dashed horizontal guide lines
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        listOf(0.15f, 0.52f, 0.88f).forEach { frac ->
            val gy = size.height * frac
            drawLine(
                color = guideColor,
                start = Offset(0f, gy),
                end = Offset(size.width, gy),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )
        }

        val coords = points.mapIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - ((v - minVal) / range) * usableH - topPad
            Offset(x, y)
        }

        val strokePath = Path()
        val fillPath = Path()
        coords.forEachIndexed { idx, pt ->
            if (idx == 0) {
                strokePath.moveTo(pt.x, pt.y)
                fillPath.moveTo(pt.x, size.height)
                fillPath.lineTo(pt.x, pt.y)
            } else {
                val prev = coords[idx - 1]
                val controlX = (prev.x + pt.x) / 2f
                strokePath.cubicTo(controlX, prev.y, controlX, pt.y, pt.x, pt.y)
                fillPath.cubicTo(controlX, prev.y, controlX, pt.y, pt.x, pt.y)
            }
            if (idx == coords.lastIndex) {
                fillPath.lineTo(pt.x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(accentColor.copy(alpha = 0.22f), accentColor.copy(alpha = 0.01f))
            )
        )
        drawPath(
            path = strokePath,
            brush = Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.72f), accentColor)),
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val last = coords.last()
        drawCircle(color = accentColor.copy(alpha = 0.20f), radius = 7.dp.toPx(), center = last)
        drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = last)
        drawCircle(color = accentColor, radius = 2.dp.toPx(), center = last)
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val sc = LocalSmartStoreColors.current
    Card(
        shape = RoundedCornerShape(BentoDefaults.TileRadius),
        colors = CardDefaults.cardColors(containerColor = sc.elevatedSurface),
        border = BorderStroke(BentoDefaults.BorderWidth, sc.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 18.dp, horizontal = 12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            SmartIconBadge(
                icon = icon,
                tint = color,
                size = 44.dp,
                iconSize = 22.dp,
                cornerRadius = 14.dp,
                backgroundAlpha = 0.13f,
                bordered = true
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun StatMiniCard(
    title: String,
    value: String,
    sub: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier
) {
    val sc = LocalSmartStoreColors.current
    Card(
        shape = RoundedCornerShape(BentoDefaults.TileRadius),
        colors = CardDefaults.cardColors(containerColor = sc.elevatedSurface),
        border = BorderStroke(BentoDefaults.BorderWidth, sc.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmartIconBadge(
                    icon = icon,
                    tint = color,
                    size = 30.dp,
                    iconSize = 16.dp,
                    cornerRadius = 9.dp
                )
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FitValueText(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                minFontSize = 11f
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(BrandButtonBrush)
        )
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun EmptyCard(text: String) {
    val sc = LocalSmartStoreColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = sc.subtleSurface),
        border = BorderStroke(1.dp, sc.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SmartIconBadge(
                icon = SmartIcons.EmptyInbox,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 38.dp,
                iconSize = 18.dp,
                cornerRadius = 12.dp,
                backgroundAlpha = 0.10f
            )
            Text(
                text,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
internal fun StatusChip(p: Product) {
    val sc = LocalSmartStoreColors.current
    val (label, bg, fg) = when {
        p.qty <= 0 -> Triple(tr("نفد"), sc.dangerBg, sc.dangerFg)
        p.qty <= p.minQty -> Triple(tr("منخفض ({0})", p.qty), sc.warnBg, sc.warnFg)
        else -> Triple(tr("متوفر ({0})", p.qty), sc.successBg, sc.successFg)
    }
    SmartStatusPill(
        text = label,
        containerColor = bg,
        contentColor = fg,
        leadingDot = true
    )
}

/* ================= المخزون (Smart Inventory + Camera Barcode) ================= */
