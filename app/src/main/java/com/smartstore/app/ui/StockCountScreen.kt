package com.smartstore.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartstore.app.data.Product

/** أسباب فرق الجرد السريعة */
enum class AuditReason(val labelAr: String) {
    DAMAGED("تالف"),
    LOSS("فقدان"),
    ENTRY_ERROR("خطأ إدخال"),
    RETURN("مرتجع")
}

/**
 * جرد المخزون: إدخال الكمية الفعلية ومقارنتها بالنظام، مع تحديد سبب الفرق وشريط ملخّص سفلي.
 */
@Composable
fun StockCountScreen(
    products: List<Product>,
    canEdit: Boolean,
    onApply: (productId: Long, countedQty: Int) -> Unit,
    onScanBarcode: (() -> Unit)? = null
) {
    val sc = LocalSmartStoreColors.current
    val cs = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    var onlyDiff by rememberSaveable { mutableStateOf(false) }
    val counted = remember { mutableStateMapOf<Long, String>() }
    val reasons = remember { mutableStateMapOf<Long, AuditReason>() }

    val filtered = remember(products, query) {
        val q = query.trim()
        products.filter {
            q.isEmpty() || it.name.contains(q, true) || it.sku.contains(q, true) || it.category.contains(q, true)
        }.sortedBy { it.name }
    }

    val rows = remember(filtered, counted.toMap(), onlyDiff) {
        filtered.map { p ->
            val text = counted[p.id]
            val n = text?.toIntOrNull()
            Triple(p, text, n)
        }.filter { (p, _, n) -> !onlyDiff || (n != null && n != p.qty) }
    }

    val diffItems = remember(products, counted.toMap()) {
        products.mapNotNull { p ->
            val n = counted[p.id]?.toIntOrNull() ?: return@mapNotNull null
            val d = n - p.qty
            if (d != 0) p.id to d else null
        }
    }
    val netVariance = diffItems.sumOf { it.second }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("جرد المخزون"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            tr("أدخل الكمية الفعلية ثم اضغط تطبيق. الفرق يُحدَّث في المخزون ويُسجَّل في سجل التدقيق."),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text(tr("بحث")) },
                leadingIcon = { Icon(SmartIcons.Search, null) },
                shape = RoundedCornerShape(13.dp)
            )
            if (onScanBarcode != null) {
                FilledTonalIconButton(
                    onClick = onScanBarcode,
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Icon(SmartIcons.BarcodeScan, contentDescription = tr("مسح الباركود"))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = onlyDiff,
                onClick = { onlyDiff = !onlyDiff },
                label = {
                    val label = if (diffItems.isNotEmpty()) {
                        tr("فروقات فقط ({0})", diffItems.size)
                    } else {
                        tr("فروقات فقط")
                    }
                    Text(label)
                }
            )
            Spacer(Modifier.weight(1f))
            Text(
                tr("{0} منتج", filtered.size),
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(rows, key = { it.first.id }) { (p, text, n) ->
                val diff = n?.let { it - p.qty }
                val hasDiff = diff != null && diff != 0
                val borderColor = when {
                    diff == null || diff == 0 -> sc.cardBorder
                    diff > 0 -> sc.successFg.copy(alpha = 0.7f)
                    else -> sc.dangerFg.copy(alpha = 0.7f)
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = sc.elevatedSurface),
                    border = BorderStroke(1.dp, borderColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(SmartIcons.StockCount, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOf(p.category, p.sku).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "—" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Text(
                                tr("نظام: {0}", p.qty),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = text ?: "",
                                onValueChange = { counted[p.id] = it.filter { ch -> ch.isDigit() } },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                label = { Text(tr("الكمية الفعلية")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(13.dp),
                                enabled = canEdit
                            )
                            if (hasDiff && diff != null) {
                                val badgeBg = if (diff > 0) sc.successBg else sc.dangerBg
                                val badgeFg = if (diff > 0) sc.successFg else sc.dangerFg
                                val signText = if (diff > 0) "⁦+$diff⁩" else "⁦$diff⁩"
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = signText,
                                        color = badgeFg,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val v = counted[p.id]?.toIntOrNull() ?: return@Button
                                    onApply(p.id, v)
                                    counted.remove(p.id)
                                    reasons.remove(p.id)
                                },
                                enabled = canEdit && hasDiff,
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(tr("تطبيق")) }
                        }
                        if (hasDiff && canEdit) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val selectedReason = reasons[p.id]
                                AuditReason.values().forEach { reason ->
                                    FilterChip(
                                        selected = selectedReason == reason,
                                        onClick = {
                                            if (selectedReason == reason) reasons.remove(p.id)
                                            else reasons[p.id] = reason
                                        },
                                        label = { Text(tr(reason.labelAr), style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (diffItems.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = sc.elevatedSurface,
                border = BorderStroke(1.dp, sc.cardBorderStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val netStr = if (netVariance > 0) "⁦+$netVariance⁩" else "⁦$netVariance⁩"
                    val netColor = when {
                        netVariance > 0 -> sc.successFg
                        netVariance < 0 -> sc.dangerFg
                        else -> cs.onSurface
                    }
                    Text(
                        tr("{0} عناصر بها فرق", diffItems.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        netStr,
                        style = MaterialTheme.typography.titleMedium,
                        color = netColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
