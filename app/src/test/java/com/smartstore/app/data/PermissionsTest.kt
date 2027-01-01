package com.smartstore.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionsTest {

    @Test
    fun adminHasAllPermissionsEnabled() {
        val admin = UserAccount.defaultsFor(UserRole.ADMIN, "مدير", "123456")
        assertTrue(admin.canAccessDashboard)
        assertTrue(admin.canAccessStock)
        assertTrue(admin.canEditStock)
        assertTrue(admin.canAccessSales)
        assertTrue(admin.canCancelSale)
        assertTrue(admin.canAccessPurchases)
        assertTrue(admin.canCancelPurchase)
        assertTrue(admin.canAccessReports)
        assertTrue(admin.canAccessBackup)
        assertTrue(admin.canManageUsers)
    }

    @Test
    fun cashierIsRestrictedToSalesOnly() {
        val cashier = UserAccount.defaultsFor(UserRole.CASHIER, "كاشير", "111111")
        assertTrue(cashier.canAccessSales)
        assertFalse(cashier.canCancelSale)
        assertFalse(cashier.canAccessStock)
        assertFalse(cashier.canEditStock)
        assertFalse(cashier.canAccessPurchases)
        assertFalse(cashier.canCancelPurchase)
        assertFalse(cashier.canAccessReports)
        assertFalse(cashier.canAccessBackup)
        assertFalse(cashier.canManageUsers)
    }

    @Test
    fun stockManagerCannotAccessReportsOrUsers() {
        val stock = UserAccount.defaultsFor(UserRole.STOCK_MANAGER, "مخزن", "222222")
        assertTrue(stock.canAccessStock)
        assertTrue(stock.canEditStock)
        assertFalse(stock.canManageUsers)
        assertFalse(stock.canAccessBackup)
    }
}
