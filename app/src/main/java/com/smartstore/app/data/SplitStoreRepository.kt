package com.smartstore.app.data
import com.smartstore.app.R
import com.smartstore.app.AppStrings

import android.content.Context
import androidx.room.withTransaction
import java.util.Calendar

/**
 * V6.0 store operations against a single year database via [YearDataSession].
 * Master metadata (users, settings, years, audit) stays in [MasterRepository].
 */
class SplitStoreRepository(
    private val context: Context,
    private val registry: YearDatabaseRegistry,
    private val master: MasterRepository
) {
    private suspend fun activeSession(): YearDataSession = registry.activeSession()

    private suspend fun requireWritable() {
        val settings = master.settings() ?: error(AppStrings.s(R.string.err_year_missing))
        val year = master.financialYear(settings.activeYearId)
            ?: error(AppStrings.s(R.string.err_year_missing))
        check(!year.isClosed) { AppStrings.s(R.string.repo_year_archived) }
    }

    suspend fun recordSale(productId: Long, qty: Int, unitPrice: Double, note: String) {
        requireWritable()
        val session = activeSession()
        session.write {
            require(qty > 0) { AppStrings.s(R.string.err_qty_positive) }
            val p = product(productId) ?: error(AppStrings.s(R.string.err_product_missing))
            if (qty > p.qty) error(AppStrings.s(R.string.err_stock_only, p.qty))
            updateProduct(p.copy(qty = p.qty - qty))
            insertSale(
                Sale(
                    productId = p.id, productName = p.name, qty = qty,
                    unitPrice = unitPrice, unitCost = p.cost,
                    amount = qty * unitPrice, note = note, date = System.currentTimeMillis(),
                    financialYearId = session.yearId
                )
            )
        }
    }

    suspend fun recordSaleBatch(
        lines: List<InvoiceLine>,
        note: String,
        customer: Customer? = null,
        paid: Double? = null,
        withInvoice: Boolean = false
    ) {
        requireWritable()
        val session = activeSession()
        session.write {
            require(lines.isNotEmpty()) { AppStrings.s(R.string.err_invoice_empty_sale) }
            lines.forEach { require(it.qty > 0) { AppStrings.s(R.string.err_qty_positive) } }
            val yearId = session.yearId
            val invoiceNo = if (withInvoice) (maxInvoiceNo(yearId) ?: 0L) + 1L else null
            val invoiceTotal = lines.sumOf { it.qty * it.unitPrice }
            val paidAmount = paid ?: invoiceTotal
            require(paidAmount >= 0.0 && paidAmount <= invoiceTotal) {
                "المبلغ المدفوع يجب أن يكون بين 0 ومجموع الفاتورة"
            }
            val dueTotal = invoiceTotal - paidAmount
            require(customer != null || dueTotal == 0.0) { "اختر الزبون لتسجيل البيع بالدين" }

            var allocatedDebt = 0.0
            lines.forEachIndexed { index, line ->
                val p = product(line.productId) ?: error(AppStrings.s(R.string.err_product_missing))
                if (line.qty > p.qty) error(AppStrings.s(R.string.err_stock_only, p.qty))
                val lineAmount = line.qty * line.unitPrice
                val lineDebt = if (index == lines.lastIndex) {
                    dueTotal - allocatedDebt
                } else if (invoiceTotal > 0.0) {
                    dueTotal * lineAmount / invoiceTotal
                } else 0.0
                allocatedDebt += lineDebt
                updateProduct(p.copy(qty = p.qty - line.qty))
                insertSale(
                    Sale(
                        productId = p.id, productName = p.name, qty = line.qty,
                        unitPrice = line.unitPrice, unitCost = p.cost, amount = lineAmount,
                        note = note, date = System.currentTimeMillis(), financialYearId = yearId,
                        customerId = customer?.id, customerName = customer?.name ?: "",
                        debtPart = lineDebt, invoiceNo = invoiceNo
                    )
                )
            }
            if (paidAmount > 0.0) {
                insertCashEntry(
                    CashEntry(
                        date = System.currentTimeMillis(), type = "SALE", label = "بيع",
                        amount = paidAmount, financialYearId = yearId
                    )
                )
            }
            if (customer != null && dueTotal > 0.0) {
                val freshCustomer = customer(customer.id) ?: error("الزبون غير موجود")
                updateCustomer(freshCustomer.copy(debt = freshCustomer.debt + dueTotal))
            }
        }
    }

    /** ينشئ عرض سعر جديداً بترقيم PRO-XXXX؛ لا يمس المخزون ولا الدين ولا الصندوق. */
    suspend fun createProforma(lines: List<InvoiceLine>, customer: Customer?, note: String, validDays: Int = 15): Long {
        requireWritable()
        return createProformaOp(activeSession(), lines, customer, note, validDays)
    }

    /** يحوّل عرض السعر إلى بيع فعلي عبر [recordSaleBatch]. */
    suspend fun convertProforma(proformaId: Long, paid: Double? = null) {
        requireWritable()
        convertProformaOp(activeSession(), proformaId, paid) { lines, note, customer, p, withInvoice ->
            recordSaleBatch(lines, note = note, customer = customer, paid = p, withInvoice = withInvoice)
        }
    }

    suspend fun cancelProforma(proformaId: Long) {
        requireWritable()
        cancelProformaOp(activeSession(), proformaId)
    }

    /** علامة الإلغاء المخزّنة في حقل ملاحظة السطر العكسي. */
    private fun cancelMark(saleId: Long) = cancelMarkFor(saleId)

    /** أرقام البيوع الملغاة في السنة (تُقرأ من السطور العكسية). */
    private fun cancelledIds(all: List<Sale>): Set<Long> = cancelledSaleIds(all)

    /**
     * Returns already-returned quantity for one original sale line.
     * New return rows carry the source sale id. Older rows did not, so they are
     * matched conservatively by invoice/product/price/customer to avoid allowing
     * a duplicate refund when an old backup is opened.
     */
    private fun returnedQtyForSale(sale: Sale, all: List<Sale>): Int {
        val exactPrefix = "مرتجع#${sale.id}|"
        val exact = all.filter { it.qty < 0 && it.note.startsWith(exactPrefix) }.sumOf { -it.qty }
        val legacy = all.filter { row ->
            row.qty < 0 && row.note.startsWith("مرتجع") && !row.note.startsWith("مرتجع#") &&
                row.invoiceNo == sale.invoiceNo && row.productId == sale.productId &&
                kotlin.math.abs(row.unitPrice - sale.unitPrice) < 0.000001 &&
                row.customerId == sale.customerId
        }.sumOf { -it.qty }
        return exact + legacy
    }

    suspend fun cancelSale(sale: Sale, username: String = "system") {
        requireWritable()
        require(sale.qty > 0) { "لا يمكن إلغاء سطر مرتجع" }
        val session = activeSession()
        session.write {
            val allSales = sales()
            check(sale.id !in cancelledIds(allSales)) { "هذا البيع ملغى مسبقاً" }
            val original = allSales.firstOrNull { it.id == sale.id }
                ?: error("عملية البيع الأصلية غير موجودة")
            check(original.qty > 0) { "لا يمكن إلغاء سطر مرتجع" }
            check(returnedQtyForSale(original, allSales) == 0) {
                "لا يمكن إلغاء هذا البيع بعد تسجيل مرتجع جزئي؛ ألغِ المرتجع أولاً لتجنب تكرار المخزون والمبالغ"
            }
            original.productId?.let { pid ->
                product(pid)?.let { p -> updateProduct(p.copy(qty = p.qty + original.qty)) }
            }
            // لا نحذف البيع الأصلي: نضيف سطراً عكسياً يلغي أثره في المجاميع
            insertSale(reversalOf(original, System.currentTimeMillis()))
            val cashPart = original.amount - original.debtPart
            if (cashPart != 0.0) {
                insertCashEntry(
                    CashEntry(
                        date = System.currentTimeMillis(), type = "CANCEL_SALE",
                        label = "إلغاء بيع: ${original.productName}", amount = -cashPart,
                        financialYearId = original.financialYearId
                    )
                )
            }
            if (original.customerId != null && original.debtPart != 0.0) {
                customer(original.customerId)?.let { c ->
                    updateCustomer(c.copy(debt = (c.debt - original.debtPart).coerceAtLeast(0.0)))
                }
            }
        }
        master.recordAudit(
            AdminAuditLog(
                financialYearId = sale.financialYearId,
                username = username,
                accessMethod = "APP",
                action = "CANCEL_SALE id=${sale.id} ${sale.productName} x${sale.qty}"
            )
        )
    }

    /** مرتجع جزئي لبند بيع: يعيد الكمية للمخزون ويخصم المبلغ والدين. */
    suspend fun returnSaleLine(sale: Sale, qty: Int, reason: String = "") {
        requireWritable()
        require(qty > 0 && qty <= sale.qty) { "كمية المرتجع يجب أن تكون بين 1 و${sale.qty}" }
        val session = activeSession()
        session.write {
            val allSales = sales()
            val original = allSales.firstOrNull { it.id == sale.id }
                ?: error("عملية البيع الأصلية غير موجودة")
            require(original.qty > 0) { "لا يمكن تسجيل مرتجع على سطر مرتجع" }
            val alreadyReturned = returnedQtyForSale(original, allSales)
            val remainingQty = original.qty - alreadyReturned
            require(remainingQty > 0 && qty <= remainingQty) {
                "الكمية المتبقية للمرتجع هي $remainingQty فقط"
            }
            val ratio = qty.toDouble() / original.qty
            val refundTotal = qty * original.unitPrice
            val debtCut = (original.debtPart * ratio).coerceIn(0.0, original.debtPart)
            val cashRefund = refundTotal - debtCut
            original.productId?.let { pid ->
                product(pid)?.let { p -> updateProduct(p.copy(qty = p.qty + qty)) }
            }
            if (original.customerId != null && debtCut > 0) {
                customer(original.customerId)?.let { c ->
                    updateCustomer(c.copy(debt = (c.debt - debtCut).coerceAtLeast(0.0)))
                }
            }
            insertSale(
                Sale(
                    productId = original.productId, productName = original.productName, qty = -qty,
                    unitPrice = original.unitPrice, unitCost = original.unitCost,
                    amount = -refundTotal, note = "مرتجع#${original.id}|" + if (reason.isNotBlank()) reason else "", date = System.currentTimeMillis(),
                    financialYearId = original.financialYearId,
                    customerId = original.customerId, customerName = original.customerName,
                    debtPart = -debtCut, invoiceNo = original.invoiceNo
                )
            )
            if (cashRefund > 0) {
                insertCashEntry(
                    CashEntry(
                        date = System.currentTimeMillis(), type = "RETURN",
                        label = "مرتجع بيع: ${original.productName}", amount = -cashRefund,
                        financialYearId = original.financialYearId
                    )
                )
            }
        }
    }


    /** إلغاء فاتورة كاملة برقمها: يعيد المخزون والصندوق ودين الزبون. */
    suspend fun voidInvoice(invoiceNo: Long, reason: String, username: String) {
        requireWritable()
        val session = activeSession()
        session.write {
            val all = sales()
            val done = cancelledIds(all)
            val lines = all.filter { it.invoiceNo == invoiceNo && it.qty > 0 && it.id !in done }
            check(lines.isNotEmpty()) { "لا توجد بنود لهذه الفاتورة" }
            check(all.none { it.invoiceNo == invoiceNo && it.qty < 0 && it.note.startsWith("مرتجع") }) {
                "لا يمكن إلغاء الفاتورة بعد تسجيل مرتجع جزئي؛ عالج المرتجع أولاً لتجنب تكرار المخزون والمبالغ"
            }
            for (sale in lines) {
                sale.productId?.let { pid ->
                    product(pid)?.let { p -> updateProduct(p.copy(qty = p.qty + sale.qty)) }
                }
                insertSale(
                    Sale(
                        productId = sale.productId, productName = sale.productName, qty = -sale.qty,
                        unitPrice = sale.unitPrice, unitCost = sale.unitCost,
                        amount = -sale.amount, note = cancelMark(sale.id), cancelsSaleId = sale.id, date = System.currentTimeMillis(),
                        financialYearId = sale.financialYearId,
                        customerId = sale.customerId, customerName = sale.customerName,
                        debtPart = -sale.debtPart, invoiceNo = sale.invoiceNo
                    )
                )
                val cashPart = sale.amount - sale.debtPart
                if (cashPart != 0.0) {
                    insertCashEntry(
                        CashEntry(
                            date = System.currentTimeMillis(), type = "VOID_INVOICE",
                            label = "إلغاء فاتورة $invoiceNo: ${sale.productName}", amount = -cashPart,
                            financialYearId = sale.financialYearId
                        )
                    )
                }
                if (sale.customerId != null && sale.debtPart != 0.0) {
                    customer(sale.customerId)?.let { c ->
                        updateCustomer(c.copy(debt = (c.debt - sale.debtPart).coerceAtLeast(0.0)))
                    }
                }
            }
        }
        master.recordAudit(
            AdminAuditLog(
                financialYearId = session.yearId,
                username = username,
                accessMethod = "APP",
                action = "VOID_INVOICE #$invoiceNo reason=${reason.ifBlank { "-" }}"
            )
        )
    }

    /** تطبيق جرد: يضبط كمية المنتج ويسجّل التدقيق. */
    suspend fun applyStockCount(productId: Long, countedQty: Int, username: String) {
        requireWritable()
        require(countedQty >= 0) { "الكمية المحسوبة يجب أن تكون ≥ 0" }
        val session = activeSession()
        var before = 0
        session.write {
            val p = product(productId) ?: error("منتج غير موجود")
            before = p.qty
            updateProduct(p.copy(qty = countedQty))
            val delta = countedQty - before
            if (delta != 0) {
                insertCashEntry(
                    CashEntry(
                        date = System.currentTimeMillis(),
                        type = "STOCK_COUNT",
                        label = "جرد ${p.name}: $before → $countedQty",
                        amount = 0.0,
                        financialYearId = session.yearId
                    )
                )
            }
        }
        master.recordAudit(
            AdminAuditLog(
                financialYearId = session.yearId,
                username = username,
                accessMethod = "APP",
                action = "STOCK_COUNT product=$productId $before→$countedQty"
            )
        )
    }

    suspend fun logBusinessAction(username: String, action: String) {
        val yearId = try { activeSession().yearId } catch (_: Exception) { 1L }
        master.recordAudit(
            AdminAuditLog(
                financialYearId = yearId,
                username = username.ifBlank { "system" },
                accessMethod = "APP",
                action = action
            )
        )
    }

    /** بداية الدوام: يسجّل فرق الصندوق بين المتوقع والعدّ الفعلي عند بداية الدوام. */
    suspend fun recordShiftStart(expected: Double, counted: Double) {
        requireWritable()
        val session = activeSession()
        session.write {
            insertCashEntry(
                CashEntry(
                    date = System.currentTimeMillis(), type = "DAY_OPEN",
                    label = "بداية الدوام (فرق الصندوق)", amount = counted - expected,
                    financialYearId = session.yearId
                )
            )
        }
    }

    /** تقفيل اليوم: يسجّل فرق الصندوق بين المتوقع والعدّ الفعلي. */
        suspend fun recordDayClose(expected: Double, counted: Double, username: String = "system") {
        requireWritable()
        val session = activeSession()
        val yearId = session.yearId
        session.write {
            insertCashEntry(
                CashEntry(
                    date = System.currentTimeMillis(), type = "DAY_CLOSE",
                    label = "إغلاق الدوام (فرق الصندوق)", amount = counted - expected,
                    financialYearId = yearId
                )
            )
        }
        master.recordAudit(
            AdminAuditLog(
                financialYearId = yearId,
                username = username,
                accessMethod = "APP",
                action = "DAY_CLOSE expected=$expected counted=$counted diff=${counted - expected}"
            )
        )
    }

    suspend fun recordPurchase(productId: Long, qty: Int, unitCost: Double, supplier: String) {
        requireWritable()
        val session = activeSession()
        session.write {
            require(qty > 0) { AppStrings.s(R.string.err_qty_positive) }
            val p = product(productId) ?: error(AppStrings.s(R.string.err_product_missing))
            val amount = qty * unitCost
            updateProduct(p.copy(qty = p.qty + qty, cost = unitCost))
            insertCashEntry(
                CashEntry(
                    date = System.currentTimeMillis(), type = "PURCHASE",
                    label = "شراء: ${p.name}", amount = -amount,
                    financialYearId = session.yearId
                )
            )
            insertPurchase(
                Purchase(
                    productId = p.id, productName = p.name, qty = qty, unitCost = unitCost,
                    amount = amount, supplier = supplier, date = System.currentTimeMillis(),
                    financialYearId = session.yearId
                )
            )
        }
    }

    suspend fun recordPurchaseBatch(lines: List<PurchaseLine>, supplier: String, paid: Double? = null) {
        requireWritable()
        val session = activeSession()
        session.write {
            require(lines.isNotEmpty()) { AppStrings.s(R.string.err_invoice_empty_purchase) }
            lines.forEach { require(it.qty > 0) { AppStrings.s(R.string.err_qty_positive) } }
            val yearId = session.yearId
            val total = lines.sumOf { it.qty * it.unitCost }
            val paidAmount = paid ?: total
            require(paidAmount >= 0.0 && paidAmount <= total) {
                "المبلغ المدفوع يجب أن يكون بين 0 ومجموع الفاتورة"
            }
            val due = total - paidAmount
            if (due > 0.0) {
                require(supplierByName(supplier.trim(), yearId) != null) {
                    "أضف المورد أولاً ليُسجَّل عليه الدين"
                }
            }

            var allocatedDebt = 0.0
            lines.forEachIndexed { index, line ->
                val p = product(line.productId) ?: error(AppStrings.s(R.string.err_product_missing))
                val lineAmount = line.qty * line.unitCost
                val lineDebt = if (index == lines.lastIndex) {
                    due - allocatedDebt
                } else if (total > 0.0) {
                    due * lineAmount / total
                } else 0.0
                allocatedDebt += lineDebt
                updateProduct(p.copy(qty = p.qty + line.qty, cost = line.unitCost, location = line.location.ifBlank { p.location }))
                insertPurchase(
                    Purchase(
                        productId = p.id, productName = p.name, qty = line.qty,
                        unitCost = line.unitCost, amount = lineAmount, supplier = supplier,
                        date = System.currentTimeMillis(), financialYearId = yearId,
                        debtPart = lineDebt, location = line.location.ifBlank { p.location }
                    )
                )
            }
            if (paidAmount > 0.0) {
                insertCashEntry(
                    CashEntry(
                        date = System.currentTimeMillis(), type = "PURCHASE",
                        label = "شراء من $supplier", amount = -paidAmount,
                        financialYearId = yearId
                    )
                )
            }
            if (due > 0.0) {
                val freshSupplier = supplierByName(supplier.trim(), yearId)
                    ?: error("أضف المورد أولاً ليُسجَّل عليه الدين")
                updateSupplier(freshSupplier.copy(debt = freshSupplier.debt + due))
            }
        }
    }

    suspend fun cancelPurchase(purchase: Purchase) {
        requireWritable()
        val session = activeSession()
        session.write {
            purchase.productId?.let { pid ->
                product(pid)?.let { p ->
                    check(p.qty >= purchase.qty) { AppStrings.s(R.string.err_cancel_stock) }
                    updateProduct(p.copy(qty = p.qty - purchase.qty))
                }
            }
            deletePurchase(purchase)
            val cashPart = purchase.amount - purchase.debtPart
            if (cashPart != 0.0) {
                insertCashEntry(
                    CashEntry(
                        date = System.currentTimeMillis(), type = "CANCEL_PURCHASE",
                        label = "إلغاء شراء: ${purchase.productName}", amount = cashPart,
                        financialYearId = purchase.financialYearId
                    )
                )
            }
            if (purchase.debtPart > 0.0) {
                supplierByName(purchase.supplier.trim(), purchase.financialYearId)?.let { sup ->
                    updateSupplier(sup.copy(debt = (sup.debt - purchase.debtPart).coerceAtLeast(0.0)))
                }
            }
        }
    }

    suspend fun recordExpense(title: String, category: String, amount: Double, note: String) {
        requireWritable()
        val session = activeSession()
        session.write {
            require(title.isNotBlank()) { AppStrings.s(R.string.err_expense_title) }
            require(amount > 0.0) { AppStrings.s(R.string.err_expense_amount) }
            insertExpense(
                Expense(
                    title = title.trim(), category = category.trim().ifBlank { "عام" },
                    amount = amount, note = note.trim(), date = System.currentTimeMillis(),
                    financialYearId = session.yearId
                )
            )
            insertCashEntry(
                CashEntry(
                    date = System.currentTimeMillis(), type = "EXPENSE", label = title.trim(),
                    amount = -amount, financialYearId = session.yearId
                )
            )
        }
    }

    suspend fun saveProduct(p: Product) {
        requireWritable()
        val session = activeSession()
        session.write {
            val row = p.copy(financialYearId = session.yearId)
            if (row.id == 0L) insertProduct(row) else updateProduct(row)
        }
    }

    suspend fun deleteProduct(p: Product) {
        requireWritable()
        activeSession().write { deleteProduct(p) }
    }

    suspend fun addCategory(name: String) {
        requireWritable()
        val session = activeSession()
        session.write {
            insertCategory(ProductCategory(name = name.trim(), financialYearId = session.yearId))
        }
    }

    suspend fun addCustomer(name: String, phone: String, address: String, taxId: String, notes: String) {
        requireWritable()
        val session = activeSession()
        session.write {
            insertCustomer(
                Customer(
                    name = name.trim(), phone = phone, address = address,
                    taxId = taxId, notes = notes, financialYearId = session.yearId
                )
            )
        }
    }

    suspend fun updateCustomer(c: Customer) {
        requireWritable()
        activeSession().write { updateCustomer(c) }
    }

    suspend fun addSupplier(name: String, phone: String, address: String, taxId: String = "", notes: String = "") {
        requireWritable()
        val session = activeSession()
        session.write {
            insertSupplier(
                Supplier(
                    name = name.trim(), phone = phone, address = address,
                    taxId = taxId, notes = notes, financialYearId = session.yearId
                )
            )
        }
    }

    suspend fun updateSupplier(s: Supplier) {
        requireWritable()
        activeSession().write { updateSupplier(s) }
    }

    suspend fun setOpeningBalance(amount: Double) {
        requireWritable()
        val session = activeSession()
        session.write {
            insertCashEntry(
                CashEntry(
                    date = System.currentTimeMillis(),
                    type = "OPENING",
                    label = "رصيد افتتاحي",
                    amount = amount,
                    financialYearId = session.yearId
                )
            )
        }
    }

    /** Full snapshot across master + every year file. */
    suspend fun snapshot(): Snapshot = collectSnapshotOp(registry, master)

    suspend fun productBySku(sku: String): Product? =
        activeSession().read { productBySku(sku) }

    suspend fun products(): List<Product> =
        activeSession().read { products() }

    suspend fun customers(): List<Customer> =
        activeSession().read { customers() }

    suspend fun suppliers(): List<Supplier> =
        activeSession().read { suppliers() }

    suspend fun saveProductFull(p: Product): String {
        requireWritable()
        val session = activeSession()
        session.write {
            val exists = products().any { it.name.equals(p.name, true) && it.id != p.id }
            if (exists) error(AppStrings.s(R.string.vm_product_exists))
            val normalizedSku = p.sku.trim()
            if (normalizedSku.isNotEmpty()) {
                val dup = productBySku(normalizedSku)
                if (dup != null && dup.id != p.id) error(AppStrings.s(R.string.vm_sku_used))
            }
            val clean = p.copy(
                name = p.name.trim(),
                sku = normalizedSku,
                category = p.category.trim().ifEmpty { "عام" },
                financialYearId = session.yearId
            )
            if (clean.id == 0L) {
                val newId = insertProduct(clean)
                if (clean.qty > 0) {
                    val amount = clean.qty * clean.cost
                    val now = System.currentTimeMillis()
                    insertCashEntry(CashEntry(date = now, type = "PURCHASE", label = "شراء: ${clean.name}", amount = -amount, financialYearId = session.yearId))
                    insertPurchase(
                        Purchase(
                            productId = newId, productName = clean.name, qty = clean.qty, unitCost = clean.cost,
                            amount = amount, supplier = "", date = now, financialYearId = session.yearId
                        )
                    )
                }
            } else updateProduct(clean)
        }
        return AppStrings.s(R.string.vm_product_saved)
    }

    suspend fun deleteProductFull(p: Product) {
        requireWritable()
        activeSession().write { deleteProduct(p) }
    }

    /**
     * Bulk product import used by Import Center.
     * - Single transaction for the whole batch.
     * - Does NOT create purchase/cash side-effects (stock is set as opening levels).
     * - Updates existing rows by id; inserts when id == 0.
     */
    suspend fun importProductsBatch(items: List<Product>): Int {
        requireWritable()
        return importProductsBatchOp(activeSession(), items)
    }

    suspend fun importCustomersBatch(items: List<Customer>): Int {
        requireWritable()
        return importCustomersBatchOp(activeSession(), items)
    }

    suspend fun importSuppliersBatch(items: List<Supplier>): Int {
        requireWritable()
        return importSuppliersBatchOp(activeSession(), items)
    }


    suspend fun addCategoryFull(name: String): String {
        requireWritable()
        val session = activeSession()
        val id = session.write {
            insertCategoryIgnore(ProductCategory(name = name.trim(), financialYearId = session.yearId))
        }
        return if (id == -1L) AppStrings.s(R.string.vm_cat_exists) else AppStrings.s(R.string.vm_cat_added)
    }

    suspend fun addCustomerFull(name: String, phone: String, address: String, taxId: String, notes: String): String {
        requireWritable()
        val session = activeSession()
        val id = session.write {
            insertCustomer(
                Customer(
                    name = name.trim(), phone = phone.trim(), address = address.trim(),
                    taxId = taxId.trim(), notes = notes.trim(), financialYearId = session.yearId
                )
            )
        }
        return if (id == -1L) "اسم الزبون موجود مسبقاً" else "تمت إضافة الزبون"
    }

    suspend fun updateCustomerFull(id: Long, name: String, phone: String, address: String, taxId: String, notes: String, dueDate: Long): String {
        requireWritable()
        activeSession().write {
            val c = customer(id) ?: error("الزبون غير موجود")
            updateCustomer(
                c.copy(
                    name = name.trim(), phone = phone.trim(), address = address.trim(),
                    taxId = taxId.trim(), notes = notes.trim(), dueDate = dueDate
                )
            )
        }
        return "تم تحديث الزبون"
    }

    suspend fun adjustCustomerDebtFull(id: Long, amount: Double, isPayment: Boolean): String {
        requireWritable()
        require(amount > 0) { "المبلغ يجب أن يكون أكبر من صفر" }
        activeSession().write {
            val c = customer(id) ?: error("الزبون غير موجود")
            val newDebt = if (isPayment) c.debt - amount else c.debt + amount
            updateCustomer(c.copy(debt = newDebt))
            if (isPayment) {
                insertCashEntry(
                    CashEntry(
                        date = System.currentTimeMillis(),
                        type = "CUSTOMER_PAYMENT",
                        label = "تحصيل دين: ${c.name}",
                        amount = amount,
                        financialYearId = c.financialYearId
                    )
                )
            }
        }
        return if (isPayment) "تم تسجيل الدفعة" else "تمت إضافة الدين"
    }

    suspend fun setOpeningBalanceFull(amount: Double): String {
        requireWritable()
        val session = activeSession()
        session.write {
            deleteOpening()
            insertCashEntry(
                CashEntry(
                    date = System.currentTimeMillis(),
                    type = "OPENING",
                    label = "الرصيد الافتتاحي",
                    amount = amount,
                    financialYearId = session.yearId
                )
            )
        }
        return "تم تعيين الرصيد الافتتاحي"
    }

    suspend fun addSupplierFull(name: String, phone: String, address: String, taxId: String, notes: String): String {
        requireWritable()
        val session = activeSession()
        val id = session.write {
            insertSupplier(
                Supplier(
                    name = name.trim(), phone = phone.trim(), address = address.trim(),
                    taxId = taxId.trim(), notes = notes.trim(), financialYearId = session.yearId
                )
            )
        }
        return if (id == -1L) AppStrings.s(R.string.vm_sup_exists) else AppStrings.s(R.string.vm_sup_added)
    }

    suspend fun updateSupplierFull(id: Long, name: String, phone: String, address: String, taxId: String, notes: String, dueDate: Long): String {
        requireWritable()
        activeSession().write {
            val s = supplier(id) ?: error("المورد غير موجود")
            updateSupplier(
                s.copy(
                    name = name.trim(), phone = phone.trim(), address = address.trim(),
                    taxId = taxId.trim(), notes = notes.trim(), dueDate = dueDate
                )
            )
        }
        return "تم تحديث المورد"
    }

    suspend fun adjustSupplierDebtFull(id: Long, amount: Double, isPayment: Boolean): String {
        requireWritable()
        require(amount > 0) { "المبلغ يجب أن يكون أكبر من صفر" }
        activeSession().write {
            val s = supplier(id) ?: error("المورد غير موجود")
            val newDebt = if (isPayment) s.debt - amount else s.debt + amount
            updateSupplier(s.copy(debt = newDebt))
            if (isPayment) {
                insertCashEntry(
                    CashEntry(
                        date = System.currentTimeMillis(),
                        type = "SUPPLIER_PAYMENT",
                        label = "تسديد دين: ${s.name}",
                        amount = -amount,
                        financialYearId = s.financialYearId
                    )
                )
            }
        }
        return if (isPayment) "تم تسجيل الدفعة" else "تمت إضافة الدين"
    }

    /**
     * Crash-safe staged restore. Every year database is fully written and verified
     * under a new immutable filename before master.db atomically switches mappings.
     * Old database files are retained as recovery copies; they are not deleted here.
     */
    suspend fun restoreSplit(s: Snapshot) = restoreSplitOp(context, registry, master, s)

}


