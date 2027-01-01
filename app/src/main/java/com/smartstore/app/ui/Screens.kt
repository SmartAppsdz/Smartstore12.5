package com.smartstore.app.ui
import com.smartstore.app.util.findFragmentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.runtime.LaunchedEffect
import com.smartstore.app.AppStrings

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartstore.app.data.Product
import com.smartstore.app.data.FinancialYear
import com.smartstore.app.data.AdminAuditLog
import com.smartstore.app.data.AutoBackup
import com.smartstore.app.data.Expense
import com.smartstore.app.data.Customer
import com.smartstore.app.data.Supplier
import com.smartstore.app.data.ProductCategory
import com.smartstore.app.data.Purchase
import com.smartstore.app.data.Sale
import com.smartstore.app.data.UserAccount
import com.smartstore.app.data.UserRole
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.res.stringResource
import com.smartstore.app.R
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

enum class Tab(
    val titleRes: Int,
    val icon: ImageVector,
    /** يظهر في الشريط السفلي (يُفضَّل 5 عناصر كحد أقصى) */
    val inBottomBar: Boolean = true
) {
    DASH(R.string.tab_home, SmartIcons.Dashboard),
    STOCK(R.string.tab_stock, SmartIcons.Stock),
    SALES(R.string.tab_sales, SmartIcons.PointOfSale),
    PURCH(R.string.tab_purchases, SmartIcons.Purchases),
    REPORTS(R.string.tab_reports, SmartIcons.Reports),
    BACKUP(R.string.tab_backup, SmartIcons.BackupSync, inBottomBar = false),
    USERS(R.string.tab_users, SmartIcons.UsersManage, inBottomBar = false),
    SUPPLIERS(R.string.tab_suppliers, SmartIcons.Suppliers, inBottomBar = false),
    CUSTOMERS(R.string.tab_customers, SmartIcons.Customers, inBottomBar = false),
    CASH(R.string.tab_cash, SmartIcons.CashWallet, inBottomBar = false),
    INVENTORY(R.string.tab_inventory, SmartIcons.ListView, inBottomBar = false),
    IMPORT(R.string.tab_import, SmartIcons.CloudUpload, inBottomBar = false),
    STOCK_COUNT(R.string.tab_inventory, SmartIcons.StockCount, inBottomBar = false),
    AUDIT(R.string.tab_reports, SmartIcons.AuditHistory, inBottomBar = false),
    PROFORMA(R.string.tab_sales, SmartIcons.PointOfSale, inBottomBar = false)
}

/** Filled variant used only for the selected bottom-bar tab; all other icons stay Outlined. */
fun Tab.selectedIcon(): ImageVector = when (this) {
    Tab.DASH -> Icons.Filled.Dashboard
    Tab.STOCK -> Icons.Filled.Inventory2
    Tab.SALES -> Icons.Filled.PointOfSale
    Tab.PURCH -> Icons.Filled.ShoppingCart
    Tab.REPORTS -> Icons.Filled.BarChart
    else -> icon
}

fun Tab.isAllowed(user: UserAccount): Boolean = when (this) {
    Tab.DASH -> user.canAccessDashboard
    Tab.STOCK -> user.canAccessStock
    Tab.SALES -> user.canAccessSales
    Tab.PURCH -> user.canAccessPurchases
    Tab.REPORTS -> user.canAccessReports
    Tab.BACKUP -> user.canAccessBackup
    Tab.USERS -> user.canManageUsers
    Tab.SUPPLIERS -> user.canAccessPurchases
    Tab.CUSTOMERS -> user.canAccessSales
    Tab.CASH -> user.canAccessSales
    Tab.INVENTORY -> user.canAccessSales
    Tab.IMPORT -> user.canAccessBackup
    Tab.STOCK_COUNT -> user.canAccessStock
    Tab.AUDIT -> user.canManageUsers || user.canAccessReports
    Tab.PROFORMA -> user.canAccessSales
}

fun money(v: Double) = CurrencyFormat.format(v)
fun dateText(ms: Long) = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date(ms))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartStoreApp(vm: MainViewModel) {
    // تشفير كلمات سر الحسابات الجديدة أو المغيّرة بعد تأكيد البصمة
    val vaultActivity = LocalContext.current.findFragmentActivity()
    LaunchedEffect(vaultActivity) {
        vm.vaultRequests.collect { (user, pass) ->
            vaultActivity?.let { act ->
                com.smartstore.app.data.ActivityVault.storePassword(
                    act, com.smartstore.app.data.ActivityRegistry.activeId(), user, pass
                ) {}
            }
        }
    }
    Tr.sync(androidx.compose.ui.platform.LocalContext.current)
    val context = androidx.compose.ui.platform.LocalContext.current
    val products by vm.products.collectAsState()
    val masterSet by vm.masterSet.collectAsState()
    val sales by vm.sales.collectAsState()
    val purchases by vm.purchases.collectAsState()
    val expenses by vm.expenses.collectAsState()
    val historicalTotals by vm.historicalTotals.collectAsState()
    val users by vm.users.collectAsState()
    val financialYears by vm.financialYears.collectAsState()
    val activeYearId by vm.activeYearId.collectAsState()
    val adminAuditLogs by vm.adminAuditLogs.collectAsState()
    val passwordManagerUnlocked by vm.passwordManagerUnlocked.collectAsState()
    val categories by vm.categories.collectAsState()
    val suppliers by vm.suppliers.collectAsState()
    val customers by vm.customers.collectAsState()
    val cashEntries by vm.cashEntries.collectAsState()
    val proformas by vm.proformas.collectAsState()
    val sessionUser by vm.loggedInUser.collectAsState()
    val loginError by vm.loginError.collectAsState()
    val storageReady by vm.storageReady.collectAsState()
    val autoBackupInfo by vm.autoBackupInfo.collectAsState()
    val shareInfo by vm.shareInfo.collectAsState()
    val dark by vm.darkMode.collectAsState()
    val isDark = dark ?: isSystemInDarkTheme()

    // لا يبدأ التطبيق داخل لوحة الإدارة: يلزم اسم حساب وكلمة سر.
    if (sessionUser == null) {
        SmartStoreTheme(darkTheme = isDark) {
            LoginScreen(users = users, error = loginError, storageReady = storageReady, onSubmit = vm::login)
        }
        return
    }
    val currentUser = sessionUser!!

    val allowedTabs = remember(currentUser) {
        Tab.entries.filter { it.isAllowed(currentUser) }.ifEmpty { listOf(Tab.SALES) }
    }
    val bottomTabs = remember(allowedTabs) {
        allowedTabs.filter { it.inBottomBar }.ifEmpty { allowedTabs.take(5) }
    }

    var tab by rememberSaveable { mutableStateOf(Tab.DASH) }
    var openAddProductFromDash by remember { mutableStateOf(false) }
    var showSwitchAccountDialog by remember { mutableStateOf(false) }
    var showActivation by remember { mutableStateOf(false) }
    var showPrintCenter by remember { mutableStateOf(false) }
    var showOnboarding by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showContact by remember { mutableStateOf(false) }
    var licenseTick by remember { mutableStateOf(0) }
    val licenseNow = remember(licenseTick) {
        com.smartstore.app.license.LicenseManager.status(context)
    }
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(currentUser.id, allowedTabs) {
        if (tab !in allowedTabs) {
            tab = allowedTabs.first()
        }
    }

    LaunchedEffect(Unit) { vm.messages.collect { snack.showSnackbar(it) } }
    LaunchedEffect(Unit) {
        if (!OnboardingPrefs.seen(context)) showOnboarding = true
    }

    SmartStoreTheme(darkTheme = isDark) {
    Scaffold(
        topBar = {
            Column {
            TopAppBar(
                title = {
                    // Keep title on one line — many action icons used to force mid-word wrap (e.g. المخزون → المخزو / ن)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(BrandEmblemBrush)
                                .border(
                                    1.dp,
                                    Brush.linearGradient(listOf(CyanAccent.copy(alpha = 0.65f), BluePrimary.copy(alpha = 0.25f))),
                                    RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(SmartIcons.StoreBrand, null, tint = CyanAccent, modifier = Modifier.size(19.dp))
                        }
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = if (tab == Tab.DASH) "SmartStore" else stringResource(tab.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (tab == Tab.DASH) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = currentUser.username,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = AppStrings.s(currentUser.role.labelRes),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                actions = {
                    ActivitySwitchButton()
                    var showMore by remember { mutableStateOf(false) }
                    var showStoreSettings by remember { mutableStateOf(false) }
                    var showShiftClose by remember { mutableStateOf(false) }
                    var showShiftStart by remember { mutableStateOf(false) }
                    var showPasswordVault by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(SmartIconSize.TouchTarget)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showMore = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LocalSmartStoreColors.current.subtleSurface,
                            border = BorderStroke(1.dp, LocalSmartStoreColors.current.cardBorder),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    SmartIcons.MoreHub,
                                    contentDescription = tr("المزيد"),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(SmartIconSize.Action)
                                )
                            }
                        }
                    }
                    if (showMore) {
                        MoreHubSheet(
                            currentUser = currentUser,
                            isDark = isDark,
                            onDismiss = { showMore = false },
                            onNavigate = { target ->
                                if (target.isAllowed(currentUser)) tab = target
                                else showSwitchAccountDialog = true
                            },
                            onOpenStoreSettings = { showStoreSettings = true },
                            onOpenShiftStart = { showShiftStart = true },
                            onOpenShiftClose = { showShiftClose = true },
                            onSwitchAccount = { showSwitchAccountDialog = true },
                            onToggleDark = { vm.toggleDark(isDark) },
                            onLogout = { vm.logout() },
                            onOpenPrintCenter = { showPrintCenter = true },
                            onOpenAbout = { showAbout = true },
                            onOpenContact = { showContact = true },
                            onOpenLanguage = { showLanguage = true },
                            onOpenPasswordVault = { showPasswordVault = true }
                        )
                    }
                    if (showPasswordVault) {
                        androidx.compose.ui.window.Dialog(
                            onDismissRequest = { showPasswordVault = false },
                            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
                        ) {
                            androidx.compose.material3.Surface(
                                Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.background
                            ) {
                                val names = com.smartstore.app.data.ActivityRegistry.list(context)
                                    .associate { it.id to it.name }
                                val entries = com.smartstore.app.data.ActivityVault.rows(context).map {
                                    com.smartstore.app.security.VaultEntry(
                                        names[it.activityId] ?: tr("نشاط محذوف"),
                                        it.username,
                                        it.encrypted
                                    )
                                }
                                com.smartstore.app.security.PasswordVaultScreen(
                                    entries = entries,
                                    onBack = { showPasswordVault = false }
                                )
                            }
                        }
                    }
                    if (showStoreSettings) StoreSettingsDialog { showStoreSettings = false }
                    if (showShiftStart) {
                        ShiftStartDialog(
                            cashEntries = cashEntries,
                            onConfirm = { expected, counted -> vm.startShift(expected, counted); showShiftStart = false },
                            onDismiss = { showShiftStart = false }
                        )
                    }
                    if (showShiftClose) {
                        ShiftCloseDialog(
                            sales = sales,
                            purchases = purchases,
                            expenses = expenses,
                            cashEntries = cashEntries,
                            onCloseShift = { expected, counted -> vm.closeDay(expected, counted); showShiftClose = false },
                            onDismiss = { showShiftClose = false }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            HorizontalDivider(
                color = LocalSmartStoreColors.current.dividerSoft,
                thickness = 1.dp
            )
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(
                    color = LocalSmartStoreColors.current.dividerSoft,
                    thickness = 1.dp
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    tonalElevation = 5.dp,
                    shadowElevation = 5.dp,
                    border = BorderStroke(1.dp, LocalSmartStoreColors.current.cardBorder.copy(alpha = 0.75f))
                ) {
                NavigationBar(
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    bottomTabs.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            ),
                            icon = {
                                val iconScale by animateFloatAsState(
                                    targetValue = if (tab == t) 1.08f else 1f,
                                    animationSpec = tween(durationMillis = 160),
                                    label = "navIconScale"
                                )
                                Icon(
                                    if (tab == t) t.selectedIcon() else t.icon,
                                    contentDescription = stringResource(t.titleRes),
                                    modifier = Modifier
                                        .size(SmartIconSize.Nav)
                                        .scale(iconScale)
                                )
                            },
                            label = {
                                Text(
                                    stringResource(t.titleRes),
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    fontWeight = if (tab == t) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
                }
            }
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            val activeFinancialYear = financialYears.firstOrNull { it.id == activeYearId }
            if (activeFinancialYear?.isClosed == true) {
                val sc = LocalSmartStoreColors.current
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = sc.archiveBg),
                    border = BorderStroke(1.dp, sc.archiveIcon.copy(alpha = 0.30f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(SmartIcons.Lock, null, tint = sc.archiveIcon)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("{0}: وضع الأرشيف، للقراءة والمراجعة فقط. جميع عمليات التعديل محظورة.", activeFinancialYear.label), color = sc.archiveFg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (!licenseNow.activated && licenseNow.trialDaysLeft >= 0) {
                TrialBanner(
                    daysLeft = licenseNow.trialDaysLeft,
                    onActivateClick = { showActivation = true },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Box(Modifier.fillMaxSize()) {
            if (!tab.isAllowed(currentUser)) {
                AccessDeniedCard(
                    roleLabel = AppStrings.s(currentUser.role.labelRes),
                    onSwitchAccount = { showSwitchAccountDialog = true }
                )
            } else {
                Crossfade(targetState = tab, animationSpec = tween(220), label = "tabTransition") { activeTab ->
                when (activeTab) {
                    Tab.DASH -> DashboardScreen(
                        products = products,
                        sales = sales,
                        purchases = purchases,
                        expenses = expenses,
                        customers = customers,
                        suppliers = suppliers,
                        currentUser = currentUser,
                        onNavigate = { target ->
                            if (target.isAllowed(currentUser)) tab = target
                            else showSwitchAccountDialog = true
                        },
                        onQuickAddProduct = {
                            if (currentUser.canAccessStock && currentUser.canEditStock) {
                                openAddProductFromDash = true
                                tab = Tab.STOCK
                            }
                        }
                    )
                    Tab.STOCK -> StockScreen(
                        products = products,
                        currentUser = currentUser,
                        autoOpenAdd = openAddProductFromDash,
                        onConsumeAutoOpen = { openAddProductFromDash = false },
                        onSave = vm::saveProduct,
                        onDelete = vm::deleteProduct,
                        categoryNames = categories.map { it.name },
                        onAddCategory = vm::addCategory
                    )
                    Tab.SALES -> SalesScreen(
                        products = products,
                        sales = sales,
                        currentUser = currentUser,
                        onRecordBatch = vm::recordSaleBatch,
                        onCancel = vm::cancelSale,
                        customers = customers,
                        onAddCustomer = { n, ph, a, t, no -> vm.addCustomer(n, ph, a, t, no) },
                        onReturn = { sale, qty, done -> vm.returnSaleLine(sale, qty, "", done) }
                    )
                    Tab.PROFORMA -> ProformaScreen(
                        proformas = proformas,
                        products = products,
                        customers = customers,
                        currentUser = currentUser,
                        onCreate = { lines, customerId, note, validDays, done ->
                            vm.createProforma(lines, customerId, note, validDays, done)
                        },
                        onConvert = { id, paid, done -> vm.convertProforma(id, paid, done) },
                        onCancel = { id -> vm.cancelProforma(id) },
                        onLoadLines = { id -> vm.proformaLines(id) },
                        onAddCustomer = { n, ph, a, t, no -> vm.addCustomer(n, ph, a, t, no) }
                    )
                    Tab.PURCH -> PurchasesScreen(
                        products = products,
                        purchases = purchases,
                        currentUser = currentUser,
                        onRecordBatch = vm::recordPurchaseBatch,
                        onCancel = vm::cancelPurchase,
                        suppliers = suppliers,
                        onAddSupplier = { n, ph, a -> vm.addSupplier(n, ph, a) },
                        onAddProduct = { vm.saveProduct(it) }
                    )
                    Tab.INVENTORY -> InventoryScreen(products = products, sales = sales, purchases = purchases)
                    Tab.CASH -> CashScreen(
                        entries = cashEntries,
                        suppliers = suppliers,
                        customers = customers,
                        onSetOpening = { vm.setOpeningBalance(it) }
                    )
                    Tab.CUSTOMERS -> CustomersScreen(
                        customers = customers,
                        onAdd = { n, ph, a, t, no -> vm.addCustomer(n, ph, a, t, no) },
                        onUpdate = { id, n, ph, a, t, no, due -> vm.updateCustomer(id, n, ph, a, t, no, due) },
                        onDebt = { id, amt, pay -> vm.adjustCustomerDebt(id, amt, pay) }
                    )
                    Tab.SUPPLIERS -> SuppliersScreen(
                        suppliers = suppliers,
                        onAdd = { n, ph, a, t, no -> vm.addSupplier(n, ph, a, t, no) },
                        onUpdate = { id, n, ph, a, t, no, due -> vm.updateSupplier(id, n, ph, a, t, no, due) },
                        onDebt = { id, amt, pay -> vm.adjustSupplierDebt(id, amt, pay) }
                    )
                    Tab.REPORTS -> ReportsScreen(
                        products, sales, purchases, expenses, vm::recordExpense, historicalTotals,
                        supplierDebtTotal = suppliers.sumOf { it.debt },
                        customerDebtTotal = customers.sumOf { it.debt },
                        cashEntries = cashEntries,
                        onCloseDay = vm::closeDay,
                        customers = customers
                    )
                    Tab.BACKUP -> BackupScreen(
                        onExport = vm::exportTo,
                        onExportExcel = vm::exportExcel,
                        onImport = vm::importFrom,
                        onWipe = vm::wipe,
                        financialYears = financialYears,
                        activeYearId = activeYearId,
                        adminAuditLogs = adminAuditLogs,
                        onSetMasterPassword = vm::setMasterPassword,
                        onSetYearPassword = vm::setYearPassword,
                        onOpenYear = vm::openFinancialYear,
                        masterSet = masterSet, onRefreshMaster = vm::refreshMasterState, products = products, onVerifyMaster = vm::verifyMasterPassword, onSetRecoveryPhrase = vm::setRecoveryPhrase, onResetMasterPassword = vm::resetMasterPasswordWithRecovery, onCreateNextYearWithCount = vm::createNextFinancialYear,
                        passwordManagerUnlocked = passwordManagerUnlocked,
                        onUnlockPasswordManager = vm::unlockPasswordManager,
                        onRenameYear = vm::renameFinancialYear,
                        onResetYearPassword = vm::resetYearPassword,
                        onLockPasswordManager = vm::lockPasswordManager,
                        autoBackupInfo = autoBackupInfo,
                        onAutoBackupNow = vm::runAutoBackupNow,
                        shareInfo = shareInfo,
                        onShareBackup = {
                            val file = AutoBackup.latest(context)
                            if (file == null) {
                                android.widget.Toast.makeText(context, tr("لا توجد نسخة تلقائية بعد"), android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "application/octet-stream"
                                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(android.content.Intent.createChooser(send, tr("إرسال النسخة")))
                                vm.markBackupShared()
                            }
                        },
                        onRestoreAutoBackup = vm::restoreLatestAutoBackup,
                        licenseActivated = licenseNow.activated,
                        onOpenActivation = { showActivation = true },
                        onExportWithPassword = vm::exportEncryptedTo,
                        onImportWithPassword = vm::importEncryptedFrom,
                        onSaveSync = vm::saveSyncSettings,
                        onSyncNow = vm::syncNow,
                        syncUrlSeed = com.smartstore.app.data.AdminSync.url(context),
                        syncTokenSeed = com.smartstore.app.data.AdminSync.token(context),
                        syncLastAt = com.smartstore.app.data.AdminSync.lastSyncText(context)
                    )
                    Tab.IMPORT -> ImportCenterScreen(
                        canImport = currentUser.canAccessBackup,
                        products = products,
                        customers = customers,
                        suppliers = suppliers,
                        onCommitProducts = { headers, rows, mapping, onDup ->
                            vm.importProductsFromSheet(headers, rows, mapping, onDup)
                        },
                        onCommitCustomers = { headers, rows, mapping, onDup ->
                            vm.importCustomersFromSheet(headers, rows, mapping, onDup)
                        },
                        onCommitSuppliers = { headers, rows, mapping, onDup ->
                            vm.importSuppliersFromSheet(headers, rows, mapping, onDup)
                        }
                    )
                    Tab.USERS -> UsersPermissionsScreen(
                        users = users,
                        currentUser = currentUser,
                        onSaveUser = vm::saveUser,
                        onDeleteUser = vm::deleteUser,
                        onSwitchUser = vm::switchUser
                    )
                    Tab.STOCK_COUNT -> StockCountScreen(
                        products = products,
                        canEdit = currentUser.canEditStock || currentUser.role.name == "ADMIN",
                        onApply = { id, qty -> vm.applyStockCount(id, qty) }
                    )
                    Tab.AUDIT -> AuditLogScreen(logs = adminAuditLogs)
                }
                } // Crossfade
            }
            } // Box
        } // Column
    } // Scaffold content

    if (showSwitchAccountDialog) {
        SwitchAccountDialog(
            users = users,
            currentUser = currentUser,
            onVerifyPin = vm::verifyUserPin,
            onSelectUser = { chosen ->
                vm.switchUser(chosen)
                showSwitchAccountDialog = false
            },
            onDismiss = { showSwitchAccountDialog = false }
        )
    }

    if (showOnboarding) {
        OnboardingDialog {
            OnboardingPrefs.mark(context)
            showOnboarding = false
        }
    }
    if (showAbout) AboutDialog { showAbout = false }
    if (showContact) ContactDialog { showContact = false }
    if (showLanguage) LanguageDialog { showLanguage = false }

    if (showPrintCenter) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showPrintCenter = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                PrintCenterScreen(
                    products = products,
                    sales = sales,
                    purchases = purchases,
                    onClose = { showPrintCenter = false },
                    canVoid = currentUser.canCancelSale || currentUser.role.name == "ADMIN",
                    onVoidInvoice = { no, reason ->
                        vm.voidInvoice(no, reason) { ok -> if (ok) { /* list refreshes via flows */ } }
                    }
                )
            }
        }
    }

    if (showActivation && !licenseNow.activated) {
        // شاشة تفعيل يمكن فتحها في أي وقت قبل/بعد انتهاء التجربة
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showActivation = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize()) {
                ActivationScreen(
                    status = licenseNow,
                    forced = false,
                    onActivated = {
                        licenseTick++
                        showActivation = false
                    },
                    onDismiss = { showActivation = false }
                )
            }
        }
    }
    } // SmartStoreTheme
}

@Composable
private fun AccessDeniedCard(roleLabel: String, onSwitchAccount: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = LocalSmartStoreColors.current.elevatedSurface),
            border = BorderStroke(1.dp, LocalSmartStoreColors.current.cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SmartIconBadge(
                    icon = SmartIcons.Lock,
                    tint = RoseAlert,
                    size = 64.dp,
                    iconSize = 30.dp,
                    cornerRadius = 20.dp,
                    backgroundAlpha = 0.12f,
                    bordered = true
                )
                Text(tr("لا توجد صلاحية للوصول"), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                Text(
                    tr("حسابك الحالي ({0}) لا يملك صلاحية فتح هذا القسم. يمكن للأدمين تعديل الصلاحيات أو التبديل إلى حساب مخوّل.", roleLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SmartGradientButton(
                    text = tr("تبديل الحساب"),
                    height = 48.dp,
                    onClick = onSwitchAccount
                )
            }
        }
    }
}

@Composable
private fun SwitchAccountDialog(
    users: List<UserAccount>,
    currentUser: UserAccount,
    onVerifyPin: (UserAccount, String) -> Boolean,
    onSelectUser: (UserAccount) -> Unit,
    onDismiss: () -> Unit
) {
    var pendingUser by remember { mutableStateOf<UserAccount?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    if (pendingUser == null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(tr("تبديل الحساب النشط"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    users.forEach { u ->
                        val active = u.id == currentUser.id
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else LocalSmartStoreColors.current.subtleSurface
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else LocalSmartStoreColors.current.cardBorder
                            ),
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (u.id == currentUser.id) {
                                    onDismiss()
                                } else {
                                    pendingUser = u
                                    pinInput = ""
                                    pinError = null
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) BrandEmblemBrush else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = u.username.trim().take(1).uppercase().ifEmpty { "U" },
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(u.username, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(stringResource(R.string.users_role_only, AppStrings.s(u.role.labelRes)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (active) {
                                    SmartStatusPill(
                                        text = tr("نشط"),
                                        containerColor = LocalSmartStoreColors.current.successBg,
                                        contentColor = LocalSmartStoreColors.current.successFg,
                                        leadingDot = true
                                    )
                                } else {
                                    SmartIconBadge(
                                        icon = SmartIcons.Lock,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 32.dp,
                                        iconSize = 16.dp,
                                        cornerRadius = 10.dp,
                                        backgroundAlpha = 0.10f
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(tr("إغلاق")) } }
        )
    } else {
        val target = pendingUser!!
        AlertDialog(
            onDismissRequest = { pendingUser = null },
            title = { Text(tr("رمز الدخول: {0}", target.username), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.users_role_only, AppStrings.s(target.role.labelRes)), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it; pinError = null },
                        label = { Text(tr("أدخل رمز PIN")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    pinError?.let { Text(it, color = RoseAlert, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (onVerifyPin(target, pinInput)) {
                        onSelectUser(target)
                    } else {
                        pinError = tr("رمز PIN غير صحيح")
                    }
                }) { Text(tr("دخول")) }
            },
            dismissButton = { TextButton(onClick = { pendingUser = null }) { Text(tr("رجوع")) } }
        )
    }
}

/* ================= الرئيسية (Intelligent Dashboard) ================= */
