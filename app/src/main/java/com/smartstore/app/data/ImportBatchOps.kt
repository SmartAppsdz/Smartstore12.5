package com.smartstore.app.data

/** عمليات الاستيراد الجماعي لمركز الاستيراد (مستخرجة من SplitStoreRepository). */
internal suspend fun importProductsBatchOp(session: YearDataSession, items: List<Product>): Int {
    if (items.isEmpty()) return 0
    return session.write {
        var n = 0
        for (p in items) {
            val clean = p.copy(
                name = p.name.trim(),
                sku = p.sku.trim(),
                category = p.category.trim().ifEmpty { "عام" },
                financialYearId = session.yearId
            )
            if (clean.id == 0L) insertProduct(clean) else updateProduct(clean)
            n++
        }
        n
    }
}

internal suspend fun importCustomersBatchOp(session: YearDataSession, items: List<Customer>): Int {
    if (items.isEmpty()) return 0
    return session.write {
        var n = 0
        for (c in items) {
            val clean = c.copy(
                name = c.name.trim(),
                phone = c.phone.trim(),
                address = c.address.trim(),
                taxId = c.taxId.trim(),
                notes = c.notes.trim(),
                financialYearId = session.yearId
            )
            if (clean.id == 0L) insertCustomer(clean) else updateCustomer(clean)
            n++
        }
        n
    }
}

internal suspend fun importSuppliersBatchOp(session: YearDataSession, items: List<Supplier>): Int {
    if (items.isEmpty()) return 0
    return session.write {
        var n = 0
        for (s in items) {
            val clean = s.copy(
                name = s.name.trim(),
                phone = s.phone.trim(),
                address = s.address.trim(),
                taxId = s.taxId.trim(),
                notes = s.notes.trim(),
                financialYearId = session.yearId
            )
            if (clean.id == 0L) insertSupplier(clean) else updateSupplier(clean)
            n++
        }
        n
    }
}
