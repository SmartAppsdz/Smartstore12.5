package com.smartstore.app.data

import android.content.Context
import androidx.room.withTransaction

/** عمليات أخذ النسخة الاحتياطية والاستعادة المرحلية الآمنة (مستخرجة من SplitStoreRepository). */
internal suspend fun collectSnapshotOp(
    registry: YearDatabaseRegistry,
    master: MasterRepository
): Snapshot {
        val years = master.financialYears()
        val products = mutableListOf<Product>()
        val sales = mutableListOf<Sale>()
        val purchases = mutableListOf<Purchase>()
        val expenses = mutableListOf<Expense>()
        val categories = mutableListOf<ProductCategory>()
        val suppliers = mutableListOf<Supplier>()
        val customers = mutableListOf<Customer>()
        val cashEntries = mutableListOf<CashEntry>()
        val proformas = mutableListOf<Proforma>()
        val proformaLines = mutableListOf<ProformaLine>()
        val proformaLineYearIds = mutableListOf<Long>()
        for (y in years) {
            val session = registry.session(y.id)
            session.read {
                products += this.products()
                sales += this.sales()
                purchases += this.purchases()
                expenses += this.expenses()
                categories += this.categories()
                suppliers += this.suppliers()
                customers += this.customers()
                cashEntries += this.cashEntries()
            }
            session.readProformas {
                val yearProformas = allForYear(y.id)
                proformas += yearProformas
                yearProformas.forEach { pro ->
                    val linesForProforma = lines(pro.id)
                    proformaLines += linesForProforma
                    repeat(linesForProforma.size) { proformaLineYearIds += y.id }
                }
            }
        }
        return Snapshot(
            products = products,
            sales = sales,
            purchases = purchases,
            users = master.users(),
            expenses = expenses,
            categories = categories,
            suppliers = suppliers,
            customers = customers,
            cashEntries = cashEntries,
            financialYears = years,
            appSettings = master.settings() ?: AppSettings(),
            adminAuditLogs = master.auditLog(),
            proformas = proformas,
            proformaLines = proformaLines,
            proformaLineYearIds = proformaLineYearIds
        )
}

internal suspend fun restoreSplitOp(
    context: Context,
    registry: YearDatabaseRegistry,
    master: MasterRepository,
    s: Snapshot
) {
        val years = s.financialYears
        require(years.isNotEmpty()) { "النسخة الاحتياطية لا تحتوي على سنوات مالية" }
        val yearIds = years.map { it.id }
        require(yearIds.all { it > 0L } && yearIds.toSet().size == yearIds.size) {
            "معرّفات السنوات المالية غير صالحة أو مكررة"
        }
        val yearIdSet = yearIds.toSet()
        require(s.appSettings.id == 1 && s.appSettings.activeYearId in yearIdSet) {
            "السنة النشطة في النسخة غير موجودة"
        }
        require(s.users.isNotEmpty() && s.users.any { it.role == UserRole.ADMIN }) {
            "النسخة لا تحتوي على حساب مدير؛ أوقفنا الاستعادة لتجنب قفل التطبيق"
        }
        require(s.users.all { it.id > 0L } && s.users.map { it.id }.toSet().size == s.users.size &&
            s.users.map { it.username.trim().lowercase() }.toSet().size == s.users.size) {
            "حسابات المستخدمين في النسخة غير صالحة أو مكررة"
        }
        require(years.map { it.label.trim().lowercase() }.toSet().size == years.size) {
            "أسماء السنوات المالية في النسخة مكررة"
        }
        require(s.products.all { it.financialYearId in yearIdSet } &&
            s.sales.all { it.financialYearId in yearIdSet } &&
            s.purchases.all { it.financialYearId in yearIdSet } &&
            s.expenses.all { it.financialYearId in yearIdSet } &&
            s.categories.all { it.financialYearId in yearIdSet } &&
            s.suppliers.all { it.financialYearId in yearIdSet } &&
            s.customers.all { it.financialYearId in yearIdSet } &&
            s.cashEntries.all { it.financialYearId in yearIdSet } &&
            s.proformas.all { it.financialYearId in yearIdSet } &&
            s.adminAuditLogs.all { it.financialYearId in yearIdSet }) {
            "توجد سجلات مرتبطة بسنة مالية غير موجودة"
        }

        // Product/customer IDs are local to a year database; validate references
        // against the matching year, not against a global set of IDs.
        val proformaIds = s.proformas.map { it.id }.toSet()
        require((s.proformaLineYearIds.isEmpty() || s.proformaLineYearIds.size == s.proformaLines.size) &&
            s.proformaLines.indices.all { index ->
                val line = s.proformaLines[index]
                val yearId = s.proformaLineYearIds.getOrNull(index)
                s.proformas.any { it.id == line.proformaId && (yearId == null || it.financialYearId == yearId) } &&
                    line.qty > 0 && line.unitPrice >= 0.0
            }) {
            "النسخة تحتوي على تفاصيل عروض أسعار غير صالحة"
        }
        require(s.proformas.all { it.id > 0L && it.number.isNotBlank() && it.status in setOf(ProformaStatus.DRAFT, ProformaStatus.CONVERTED, ProformaStatus.CANCELLED) }) {
            "النسخة تحتوي على عروض أسعار غير صالحة"
        }
        val productIdsByYear = s.products.groupBy { it.financialYearId }
            .mapValues { (_, rows) -> rows.map { it.id }.toSet() }
        val customerIdsByYear = s.customers.groupBy { it.financialYearId }
            .mapValues { (_, rows) -> rows.map { it.id }.toSet() }
        require(s.sales.all { sale ->
            (sale.productId == null || sale.productId in productIdsByYear[sale.financialYearId].orEmpty()) &&
                (sale.customerId == null || sale.customerId in customerIdsByYear[sale.financialYearId].orEmpty())
        } && s.purchases.all { purchase ->
            purchase.productId == null || purchase.productId in productIdsByYear[purchase.financialYearId].orEmpty()
        }) {
            "النسخة تحتوي على مراجع منتجات أو زبائن غير صالحة داخل السنة المالية"
        }

        val stagedFiles = mutableListOf<FinancialYearFile>()
        val createdStageNames = mutableListOf<String>()
        var committed = false
        try {
            // Prepare complete year databases without touching the currently active set.
            for (year in years) {
                val token = java.util.UUID.randomUUID().toString().replace("-", "")
                val fileName = "financial_year_${year.id}_restore_$token.db"
                check(!context.getDatabasePath(DbNames.resolve(fileName)).exists()) { "ملف استعادة مؤقت موجود مسبقاً" }
                createdStageNames += fileName
                val stagedDb = YearDataDatabase.open(context, fileName)
                try {
                    stagedDb.withTransaction {
                        val dao = stagedDb.data()
                        dao.clearAllYearData()
                        dao.putProducts(s.products.filter { it.financialYearId == year.id })
                        dao.putSales(s.sales.filter { it.financialYearId == year.id })
                        dao.putPurchases(s.purchases.filter { it.financialYearId == year.id })
                        dao.putExpenses(s.expenses.filter { it.financialYearId == year.id })
                        dao.putCategories(s.categories.filter { it.financialYearId == year.id })
                        dao.putSuppliers(s.suppliers.filter { it.financialYearId == year.id })
                        dao.putCustomers(s.customers.filter { it.financialYearId == year.id })
                        dao.putCashEntries(s.cashEntries.filter { it.financialYearId == year.id })
                        val yearProformas = s.proformas.filter { it.financialYearId == year.id }
                        dao.putProformas(yearProformas)
                        val yearProformaIds = yearProformas.map { it.id }.toSet()
                        val yearLines = s.proformaLines.filterIndexed { index, line ->
                            line.proformaId in yearProformaIds &&
                                (s.proformaLineYearIds.getOrNull(index) == null || s.proformaLineYearIds[index] == year.id)
                        }
                        dao.putProformaLines(yearLines)
                    }
                    val dao = stagedDb.data()
                    check(dao.productCount() == s.products.count { it.financialYearId == year.id } &&
                        dao.saleCount() == s.sales.count { it.financialYearId == year.id } &&
                        dao.purchaseCount() == s.purchases.count { it.financialYearId == year.id } &&
                        dao.expenseCount() == s.expenses.count { it.financialYearId == year.id } &&
                        dao.categoryCount() == s.categories.count { it.financialYearId == year.id } &&
                        dao.supplierCount() == s.suppliers.count { it.financialYearId == year.id } &&
                        dao.customerCount() == s.customers.count { it.financialYearId == year.id } &&
                        dao.cashEntryCount() == s.cashEntries.count { it.financialYearId == year.id } &&
                        dao.proformaCount() == s.proformas.count { it.financialYearId == year.id } &&
                        dao.proformaLineCount() == s.proformaLines.indices.count { index ->
                            val line = s.proformaLines[index]
                            line.proformaId in s.proformas.filter { it.financialYearId == year.id }.map { it.id }.toSet() &&
                                (s.proformaLineYearIds.getOrNull(index) == null || s.proformaLineYearIds[index] == year.id)
                        }) {
                        "فشل التحقق من بيانات السنة ${year.label} أثناء الاستعادة"
                    }
                } finally {
                    stagedDb.close()
                }
                stagedFiles += FinancialYearFile(year.id, fileName)
            }

            // Close cached handles before the atomic mapping switch in master.db.
            registry.closeAll()
            val masterDb = MasterDatabase.get(context)
            val masterDao = masterDb.masterDao()
            masterDb.withTransaction {
                masterDao.clearYears()
                masterDao.clearUsers()
                masterDao.clearAudit()
                masterDao.clearFiles()
                masterDao.clearJournal()
                masterDao.putYears(years)
                masterDao.putSettings(s.appSettings)
                masterDao.putUsers(s.users.map { it.copy(pin = PinSecurity.hashIfNeeded(it.pin)) })
                masterDao.putAudit(s.adminAuditLogs)
                masterDao.putFiles(stagedFiles)
                masterDao.putMigrationState(
                    SplitMigrationState(completed = true, completedAt = System.currentTimeMillis())
                )
            }
            committed = true
        } finally {
            if (!committed) {
                createdStageNames.forEach { fileName ->
                    runCatching { context.deleteDatabase(DbNames.resolve(fileName)) }
                }
            }
        }
}
