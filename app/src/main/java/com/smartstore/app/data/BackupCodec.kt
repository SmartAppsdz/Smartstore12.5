package com.smartstore.app.data
import com.smartstore.app.R
import com.smartstore.app.AppStrings

import org.json.JSONArray
import org.json.JSONObject

/** تحويل قاعدة البيانات إلى ملف JSON للنسخ الاحتياطي والعكس. */
object BackupCodec {
    private const val APP = "SmartStore"
    private const val SCHEMA = 7

    fun encode(s: Snapshot): String {
        val root = JSONObject()
            .put("app", APP)
            .put("schema", SCHEMA)
            .put("exportedAt", System.currentTimeMillis())
        root.put("financialYears", JSONArray(s.financialYears.map {
            JSONObject().put("id", it.id).put("label", it.label).put("startAt", it.startAt)
                .put("endAt", it.endAt).put("passwordHash", it.passwordHash)
                .put("isClosed", it.isClosed).put("createdAt", it.createdAt)
                .put("closedAt", it.closedAt ?: JSONObject.NULL)
        }))
        root.put("appSettings", JSONObject().put("id", s.appSettings.id)
            .put("activeYearId", s.appSettings.activeYearId)
            .put("masterPasswordHash", s.appSettings.masterPasswordHash))
        root.put("adminAuditLogs", JSONArray(s.adminAuditLogs.map {
            JSONObject().put("id", it.id).put("financialYearId", it.financialYearId)
                .put("username", it.username).put("accessMethod", it.accessMethod)
                .put("action", it.action).put("timestamp", it.timestamp)
        }))
        root.put("products", JSONArray(s.products.map {
            JSONObject().put("id", it.id).put("name", it.name).put("category", it.category)
                .put("sku", it.sku).put("cost", it.cost).put("price", it.price)
                .put("qty", it.qty).put("minQty", it.minQty).put("financialYearId", it.financialYearId)
                .put("brand", it.brand).put("location", it.location).put("shopCode", it.shopCode)
                .put("attributesJson", it.attributesJson)
        }))
        root.put("sales", JSONArray(s.sales.map {
            JSONObject().put("id", it.id).put("productId", it.productId ?: JSONObject.NULL)
                .put("productName", it.productName).put("qty", it.qty).put("unitPrice", it.unitPrice)
                .put("unitCost", it.unitCost).put("amount", it.amount).put("note", it.note).put("date", it.date)
                .put("financialYearId", it.financialYearId).put("customerId", it.customerId ?: JSONObject.NULL)
                .put("customerName", it.customerName).put("debtPart", it.debtPart).put("invoiceNo", it.invoiceNo ?: JSONObject.NULL)
                .put("cancelsSaleId", it.cancelsSaleId ?: JSONObject.NULL)
        }))
        root.put("purchases", JSONArray(s.purchases.map {
            JSONObject().put("id", it.id).put("productId", it.productId ?: JSONObject.NULL)
                .put("productName", it.productName).put("qty", it.qty).put("unitCost", it.unitCost)
                .put("amount", it.amount).put("supplier", it.supplier).put("date", it.date)
                .put("financialYearId", it.financialYearId).put("debtPart", it.debtPart)
        }))
        root.put("categories", JSONArray(s.categories.map {
            JSONObject().put("id", it.id).put("name", it.name).put("financialYearId", it.financialYearId)
        }))
        root.put("suppliers", JSONArray(s.suppliers.map {
            JSONObject().put("id", it.id).put("name", it.name).put("phone", it.phone)
                .put("address", it.address).put("taxId", it.taxId).put("notes", it.notes)
                .put("debt", it.debt).put("dueDate", it.dueDate).put("financialYearId", it.financialYearId)
        }))
        root.put("expenses", JSONArray(s.expenses.map {
            JSONObject().put("id", it.id).put("title", it.title).put("category", it.category)
                .put("amount", it.amount).put("note", it.note).put("date", it.date)
                .put("financialYearId", it.financialYearId)
        }))
        root.put("customers", JSONArray(s.customers.map {
            JSONObject().put("id", it.id).put("name", it.name).put("phone", it.phone)
                .put("address", it.address).put("taxId", it.taxId).put("notes", it.notes)
                .put("debt", it.debt).put("dueDate", it.dueDate).put("financialYearId", it.financialYearId)
        }))
        root.put("cashEntries", JSONArray(s.cashEntries.map {
            JSONObject().put("id", it.id).put("date", it.date).put("type", it.type)
                .put("label", it.label).put("amount", it.amount).put("financialYearId", it.financialYearId)
        }))
        // Optional for backward compatibility with existing backup files.
        root.put("proformas", JSONArray(s.proformas.map {
            JSONObject().put("id", it.id).put("financialYearId", it.financialYearId)
                .put("number", it.number).put("customerId", it.customerId ?: JSONObject.NULL)
                .put("customerName", it.customerName).put("date", it.date)
                .put("validUntil", it.validUntil).put("status", it.status)
                .put("note", it.note).put("convertedAt", it.convertedAt ?: JSONObject.NULL)
        }))
        root.put("proformaLines", JSONArray(s.proformaLines.mapIndexed { index, it ->
            JSONObject().put("id", it.id).put("proformaId", it.proformaId)
                .put("productId", it.productId).put("productName", it.productName)
                .put("qty", it.qty).put("unitPrice", it.unitPrice)
                .put("financialYearId", s.proformaLineYearIds.getOrNull(index) ?: 0L)
        }))
        root.put("users", JSONArray(s.users.map {
            JSONObject()
                .put("id", it.id)
                .put("username", it.username)
                .put("pin", PinSecurity.hashIfNeeded(it.pin))
                .put("role", it.role.name)
                .put("canAccessDashboard", it.canAccessDashboard)
                .put("canAccessStock", it.canAccessStock)
                .put("canEditStock", it.canEditStock)
                .put("canAccessSales", it.canAccessSales)
                .put("canCancelSale", it.canCancelSale)
                .put("canAccessPurchases", it.canAccessPurchases)
                .put("canCancelPurchase", it.canCancelPurchase)
                .put("canAccessReports", it.canAccessReports)
                .put("canAccessBackup", it.canAccessBackup)
                .put("canManageUsers", it.canManageUsers)
                .put("canUseBarcode", it.canUseBarcode)
        }))
        return root.toString(2)
    }

    fun decode(text: String): Snapshot {
        val root = JSONObject(text)
        require(root.optString("app") == APP) { AppStrings.s(R.string.backup_not_smartstore) }

        val products = root.getJSONArray("products").let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Product(
                    id = o.getLong("id"), name = o.getString("name"), category = o.optString("category", "عام"),
                    sku = o.optString("sku"), cost = o.getDouble("cost"), price = o.getDouble("price"),
                    qty = o.getInt("qty"), minQty = o.optInt("minQty", 5), financialYearId = o.optLong("financialYearId", 1L),
                    brand = o.optString("brand", ""), location = o.optString("location", ""),
                    shopCode = o.optString("shopCode", ""), attributesJson = o.optString("attributesJson", "")
                )
            }
        }
        val sales = root.getJSONArray("sales").let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Sale(
                    id = o.getLong("id"), productId = if (o.isNull("productId")) null else o.getLong("productId"),
                    productName = o.getString("productName"), qty = o.getInt("qty"),
                    unitPrice = o.getDouble("unitPrice"), unitCost = o.getDouble("unitCost"),
                    amount = o.getDouble("amount"), note = o.optString("note"), date = o.getLong("date"),
                    financialYearId = o.optLong("financialYearId", 1L),
                    customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                    customerName = o.optString("customerName", ""), debtPart = o.optDouble("debtPart", 0.0),
                    invoiceNo = if (o.isNull("invoiceNo")) null else o.optLong("invoiceNo"),
                    cancelsSaleId = if (!o.has("cancelsSaleId") || o.isNull("cancelsSaleId")) null else o.optLong("cancelsSaleId")
                )
            }
        }
        val purchases = root.getJSONArray("purchases").let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Purchase(
                    id = o.getLong("id"), productId = if (o.isNull("productId")) null else o.getLong("productId"),
                    productName = o.getString("productName"), qty = o.getInt("qty"),
                    unitCost = o.getDouble("unitCost"), amount = o.getDouble("amount"),
                    supplier = o.optString("supplier"), date = o.getLong("date"),
                    financialYearId = o.optLong("financialYearId", 1L), debtPart = o.optDouble("debtPart", 0.0)
                )
            }
        }
        val expensesArr = root.optJSONArray("expenses")
        val expenses = if (expensesArr != null) List(expensesArr.length()) { i ->
            val o = expensesArr.getJSONObject(i)
            Expense(
                id = o.optLong("id", 0L), title = o.optString("title", "مصروف"),
                category = o.optString("category", "عام"), amount = o.optDouble("amount", 0.0),
                note = o.optString("note", ""), date = o.optLong("date", System.currentTimeMillis()),
                financialYearId = o.optLong("financialYearId", 1L)
            )
        } else emptyList()
        val categoriesArr = root.optJSONArray("categories")
        val categories = if (categoriesArr != null) List(categoriesArr.length()) { i ->
            val o = categoriesArr.getJSONObject(i)
            ProductCategory(id = o.optLong("id", 0L), name = o.optString("name", "عام"), financialYearId = o.optLong("financialYearId", 1L))
        } else emptyList()
        val suppliersArr = root.optJSONArray("suppliers")
        val suppliers = if (suppliersArr != null) List(suppliersArr.length()) { i ->
            val o = suppliersArr.getJSONObject(i)
            Supplier(
                id = o.optLong("id", 0L), name = o.optString("name", ""),
                phone = o.optString("phone", ""), address = o.optString("address", ""),
                taxId = o.optString("taxId", ""), notes = o.optString("notes", ""),
                debt = o.optDouble("debt", 0.0), dueDate = o.optLong("dueDate", 0L),
                financialYearId = o.optLong("financialYearId", 1L)
            )
        } else emptyList()
        val customersArr = root.optJSONArray("customers")
        val customers = if (customersArr != null) List(customersArr.length()) { i ->
            val o = customersArr.getJSONObject(i)
            Customer(
                id = o.optLong("id", 0L), name = o.optString("name", ""),
                phone = o.optString("phone", ""), address = o.optString("address", ""),
                taxId = o.optString("taxId", ""), notes = o.optString("notes", ""),
                debt = o.optDouble("debt", 0.0), dueDate = o.optLong("dueDate", 0L),
                financialYearId = o.optLong("financialYearId", 1L)
            )
        } else emptyList()
        val cashEntriesArr = root.optJSONArray("cashEntries")
        val cashEntries = if (cashEntriesArr != null) List(cashEntriesArr.length()) { i ->
            val o = cashEntriesArr.getJSONObject(i)
            CashEntry(
                id = o.optLong("id", 0L), date = o.optLong("date", System.currentTimeMillis()),
                type = o.optString("type", ""), label = o.optString("label", ""),
                amount = o.optDouble("amount", 0.0), financialYearId = o.optLong("financialYearId", 1L)
            )
        } else emptyList()
        val proformasArr = root.optJSONArray("proformas")
        val proformas = if (proformasArr != null) List(proformasArr.length()) { i ->
            val o = proformasArr.getJSONObject(i)
            Proforma(
                id = o.optLong("id", 0L), financialYearId = o.optLong("financialYearId", 1L),
                number = o.optString("number", ""),
                customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                customerName = o.optString("customerName", ""), date = o.optLong("date", 0L),
                validUntil = o.optLong("validUntil", 0L), status = o.optString("status", ProformaStatus.DRAFT),
                note = o.optString("note", ""),
                convertedAt = if (o.isNull("convertedAt")) null else o.optLong("convertedAt")
            )
        } else emptyList()
        val proformaLinesArr = root.optJSONArray("proformaLines")
        val proformaLineYearIds = mutableListOf<Long>()
        val proformaLines = if (proformaLinesArr != null) List(proformaLinesArr.length()) { i ->
            val o = proformaLinesArr.getJSONObject(i)
            proformaLineYearIds += o.optLong("financialYearId", 0L)
            ProformaLine(
                id = o.optLong("id", 0L), proformaId = o.optLong("proformaId", 0L),
                productId = o.optLong("productId", 0L), productName = o.optString("productName", ""),
                qty = o.optInt("qty", 0), unitPrice = o.optDouble("unitPrice", 0.0)
            )
        } else emptyList()
        require(proformaLines.indices.all { index ->
            val line = proformaLines[index]
            val yearId = proformaLineYearIds.getOrNull(index) ?: 0L
            proformas.any { it.id == line.proformaId && (yearId == 0L || it.financialYearId == yearId) }
        }) {
            "النسخة الاحتياطية تحتوي على تفاصيل عرض سعر دون العرض المرتبط بها"
        }
        val usersArr = root.optJSONArray("users")
        val users = if (usersArr != null) {
            List(usersArr.length()) { i ->
                val o = usersArr.getJSONObject(i)
                val role = runCatching { UserRole.valueOf(o.optString("role", "SELLER")) }.getOrDefault(UserRole.SELLER)
                UserAccount(
                    id = o.optLong("id", 0L),
                    username = o.optString("username", AppStrings.s(role.labelRes)),
                    pin = o.optString("pin", "").trim().let { rawPin ->
                        require(rawPin.isNotEmpty()) { "ملف النسخة الاحتياطية يحتوي على مستخدم بدون رمز PIN صالح" }
                        PinSecurity.hashIfNeeded(rawPin)
                    },
                    role = role,
                    canAccessDashboard = o.optBoolean("canAccessDashboard", false),
                    canAccessStock = o.optBoolean("canAccessStock", false),
                    canEditStock = o.optBoolean("canEditStock", false),
                    canAccessSales = o.optBoolean("canAccessSales", false),
                    canCancelSale = o.optBoolean("canCancelSale", false),
                    canAccessPurchases = o.optBoolean("canAccessPurchases", false),
                    canCancelPurchase = o.optBoolean("canCancelPurchase", false),
                    canAccessReports = o.optBoolean("canAccessReports", false),
                    canAccessBackup = o.optBoolean("canAccessBackup", false),
                    canManageUsers = o.optBoolean("canManageUsers", false),
                    canUseBarcode = o.optBoolean("canUseBarcode", true)
                )
            }
        } else {
            emptyList()
        }
        val yearsArray = root.optJSONArray("financialYears")
        val financialYears = if (yearsArray != null && yearsArray.length() > 0) {
            List(yearsArray.length()) { i ->
                val o = yearsArray.getJSONObject(i)
                FinancialYear(
                    id = o.getLong("id"), label = o.optString("label", "السنة المالية"),
                    startAt = o.optLong("startAt", 0L), endAt = o.optLong("endAt", 0L),
                    passwordHash = o.optString("passwordHash", ""), isClosed = o.optBoolean("isClosed", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    closedAt = if (o.isNull("closedAt")) null else o.optLong("closedAt")
                )
            }
        } else {
            // Legacy backups did not carry year metadata. Recreate placeholders for every referenced year ID.
            val referencedIds = (products.map { it.financialYearId } + sales.map { it.financialYearId } +
                purchases.map { it.financialYearId } + expenses.map { it.financialYearId } +
                categories.map { it.financialYearId } + suppliers.map { it.financialYearId } +
                customers.map { it.financialYearId } + cashEntries.map { it.financialYearId } +
                proformas.map { it.financialYearId }).toSet().ifEmpty { setOf(1L) }
            val now = java.util.Calendar.getInstance()
            val y = now.get(java.util.Calendar.YEAR)
            val start = java.util.Calendar.getInstance().apply { set(y, 0, 1, 0, 0, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
            val end = java.util.Calendar.getInstance().apply { set(y, 11, 31, 23, 59, 59); set(java.util.Calendar.MILLISECOND, 999) }.timeInMillis
            referencedIds.sorted().map { id -> FinancialYear(id = id, label = "سنة مستعادة $id", startAt = start, endAt = end, passwordHash = "") }
        }
        val settingsObj = root.optJSONObject("appSettings")
        val settings = if (settingsObj != null) AppSettings(
            id = settingsObj.optInt("id", 1), activeYearId = settingsObj.optLong("activeYearId", financialYears.first().id),
            masterPasswordHash = settingsObj.optString("masterPasswordHash", "")
        ) else AppSettings(activeYearId = financialYears.first().id)
        val auditArray = root.optJSONArray("adminAuditLogs")
        val auditLogs = if (auditArray != null) List(auditArray.length()) { i ->
            val o = auditArray.getJSONObject(i)
            AdminAuditLog(id = o.optLong("id", 0L), financialYearId = o.optLong("financialYearId", financialYears.first().id),
                username = o.optString("username", ""), accessMethod = o.optString("accessMethod", ""),
                action = o.optString("action", ""), timestamp = o.optLong("timestamp", System.currentTimeMillis()))
        } else emptyList()
        return Snapshot(
            products = products, sales = sales, purchases = purchases, users = users,
            expenses = expenses, categories = categories, suppliers = suppliers,
            customers = customers, cashEntries = cashEntries, financialYears = financialYears,
            appSettings = settings, adminAuditLogs = auditLogs,
            proformas = proformas, proformaLines = proformaLines,
            proformaLineYearIds = proformaLineYearIds
        )
    }
}
