package com.smartstore.app.ui

import com.smartstore.app.BuildConfig

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartstore.app.AppStrings
import com.smartstore.app.data.UserAccount

private data class HubItem(
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreHubSheet(
    currentUser: UserAccount,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onNavigate: (Tab) -> Unit,
    onOpenStoreSettings: () -> Unit,
    onOpenShiftStart: () -> Unit,
    onOpenShiftClose: () -> Unit,
    onSwitchAccount: () -> Unit,
    onToggleDark: () -> Unit,
    onLogout: () -> Unit,
    onOpenPrintCenter: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenContact: () -> Unit = {},
    onOpenLanguage: () -> Unit = {},
    onOpenPasswordVault: () -> Unit = {}
) {
    val sc = LocalSmartStoreColors.current

    val dailyItems = buildList {
        if (currentUser.canAccessSales) {
            add(HubItem(tr("الزبائن"), SmartIcons.Customers, BluePrimary) { onDismiss(); onNavigate(Tab.CUSTOMERS) })
            add(HubItem(tr("الصندوق"), SmartIcons.CashWallet, EmeraldProfit) { onDismiss(); onNavigate(Tab.CASH) })
            add(HubItem(tr("المخزون والفواتير"), SmartIcons.ListView, BluePrimary) { onDismiss(); onNavigate(Tab.INVENTORY) })
            add(HubItem(tr("عروض الأسعار"), SmartIcons.PointOfSale, Color(0xFF475569)) { onDismiss(); onNavigate(Tab.PROFORMA) })
        }
        if (currentUser.canAccessPurchases) {
            add(HubItem(tr("الموردون"), SmartIcons.Suppliers, AmberWarn) { onDismiss(); onNavigate(Tab.SUPPLIERS) })
        }
        if (currentUser.canAccessSales) {
            add(HubItem(tr("بداية الدوام"), SmartIcons.ShiftStart, EmeraldProfit) { onDismiss(); onOpenShiftStart() })
            add(HubItem(tr("إغلاق الدوام"), SmartIcons.ShiftClose, BluePrimary) { onDismiss(); onOpenShiftClose() })
        }
        if (currentUser.canAccessStock) {
            add(HubItem(tr("الجرد"), SmartIcons.StockCount, Color(0xFF475569)) { onDismiss(); onNavigate(Tab.STOCK_COUNT) })
        }
    }

    val adminItems = buildList {
        if (currentUser.canManageUsers) {
            add(HubItem(tr("الصلاحيات"), SmartIcons.UsersManage, BluePrimary) { onDismiss(); onNavigate(Tab.USERS) })
            add(HubItem(tr("كلمات السر"), SmartIcons.Key, Color(0xFF475569)) { onDismiss(); onOpenPasswordVault() })
        }
        if (currentUser.canAccessBackup) {
            add(HubItem(tr("النسخ الاحتياطي"), SmartIcons.BackupSync, BluePrimary) { onDismiss(); onNavigate(Tab.BACKUP) })
            add(HubItem(tr("الاستيراد"), SmartIcons.CloudUpload, Color(0xFF475569)) { onDismiss(); onNavigate(Tab.IMPORT) })
        }
        add(HubItem(tr("المتجر والعملة"), SmartIcons.StoreBrand, Color(0xFF475569)) { onDismiss(); onOpenStoreSettings() })
        add(HubItem(tr("تبديل الحساب"), SmartIcons.SwitchUser, BluePrimary) { onDismiss(); onSwitchAccount() })
        add(HubItem(if (isDark) tr("الوضع الفاتح") else tr("الوضع الداكن"), if (isDark) SmartIcons.LightMode else SmartIcons.DarkMode, AmberWarn) { onDismiss(); onToggleDark() })
        if (currentUser.canManageUsers || currentUser.canAccessReports) {
            add(HubItem(tr("سجل التدقيق"), SmartIcons.AuditHistory, Color(0xFF475569)) { onDismiss(); onNavigate(Tab.AUDIT) })
        }
    }

    val toolsItems = buildList {
        add(HubItem(tr("الطباعة"), SmartIcons.Print, BluePrimary) { onDismiss(); onOpenPrintCenter() })
        add(HubItem(tr("اللغة"), SmartIcons.Language, Color(0xFF475569)) { onDismiss(); onOpenLanguage() })
        add(HubItem(tr("حول التطبيق"), SmartIcons.Info, Color(0xFF475569)) { onDismiss(); onOpenAbout() })
        add(HubItem(tr("تواصل معنا"), SmartIcons.Phone, EmeraldProfit) { onDismiss(); onOpenContact() })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Executive Gradient Profile Card
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.22f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BrandHeroBrush)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(BrandEmblemBrush)
                            .border(
                                1.5.dp,
                                CyanAccent.copy(alpha = 0.55f),
                                RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentUser.username.trim().take(1).uppercase().ifEmpty { "S" },
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentUser.username,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        SmartStatusPill(
                            text = AppStrings.s(currentUser.role.labelRes),
                            containerColor = CyanAccent.copy(alpha = 0.16f),
                            contentColor = CyanAccent,
                            leadingDot = true,
                            bordered = true
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .size(SmartIconSize.TouchTarget)
                            .clickable { onDismiss(); onToggleDark() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isDark) SmartIcons.LightMode else SmartIcons.DarkMode,
                                contentDescription = if (isDark) tr("الوضع الفاتح") else tr("الوضع الداكن"),
                                tint = if (isDark) sc.warnFg else AmberWarn,
                                modifier = Modifier.size(SmartIconSize.Action)
                            )
                        }
                    }
                }
            }

            if (dailyItems.isNotEmpty()) {
                HubSectionLabel(tr("العمليات اليومية"))
                HubSectionList(dailyItems)
            }

            HubSectionLabel(tr("الإدارة والإعدادات"))
            HubSectionList(adminItems)

            HubSectionLabel(tr("أدوات ومساعدة"))
            HubSectionList(toolsItems)

            OutlinedButton(
                onClick = { onDismiss(); onLogout() },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = sc.dangerBg.copy(alpha = 0.6f),
                    contentColor = RoseAlert
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(top = 2.dp)
            ) {
                Icon(SmartIcons.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("تسجيل الخروج"), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }

            Text(
                text = "SmartStore v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun HubSectionLabel(title: String) {
    Row(
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier.width(3.dp).height(15.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun HubSectionList(items: List<HubItem>) {
    val sc = LocalSmartStoreColors.current
    Card(
        shape = RoundedCornerShape(BentoDefaults.TileRadius),
        colors = CardDefaults.cardColors(containerColor = sc.elevatedSurface),
        border = BorderStroke(BentoDefaults.BorderWidth, sc.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = item.onClick)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SmartIconBadge(
                        icon = item.icon,
                        tint = item.color,
                        size = 38.dp,
                        iconSize = 20.dp,
                        cornerRadius = 11.dp,
                        backgroundAlpha = 0.09f,
                        bordered = false
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        SmartIcons.ChevronEnd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f),
                        modifier = Modifier.size(SmartIconSize.Action)
                    )
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 66.dp, end = 14.dp),
                        color = sc.dividerSoft
                    )
                }
            }
        }
    }
}
