package com.smartstore.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class WarehouseEngineTest {

    @Test
    fun transferConservesTotalStockAcrossWarehouses() {
        val initial = listOf(
            WarehouseStock(warehouseId = 1L, productId = 10L, qty = 20),
            WarehouseStock(warehouseId = 2L, productId = 10L, qty = 5)
        )
        val result = WarehouseEngine.transferStock(initial, fromWarehouseId = 1L, toWarehouseId = 2L, productId = 10L, qty = 8, now = 1000L)

        assertEquals(12, result.updatedStocks.first { it.warehouseId == 1L }.qty)
        assertEquals(13, result.updatedStocks.first { it.warehouseId == 2L }.qty)
        assertEquals(25, result.updatedStocks.sumOf { it.qty })
        assertEquals(8, result.record.qty)
    }

    @Test
    fun transferCreatesDestinationEntryIfMissing() {
        val initial = listOf(WarehouseStock(warehouseId = 1L, productId = 10L, qty = 10))
        val result = WarehouseEngine.transferStock(initial, fromWarehouseId = 1L, toWarehouseId = 3L, productId = 10L, qty = 4)

        assertEquals(6, result.updatedStocks.first { it.warehouseId == 1L }.qty)
        assertEquals(4, result.updatedStocks.first { it.warehouseId == 3L }.qty)
    }

    @Test
    fun transferRejectsInsufficientSourceStock() {
        val initial = listOf(WarehouseStock(warehouseId = 1L, productId = 10L, qty = 3))
        val error = runCatching {
            WarehouseEngine.transferStock(initial, fromWarehouseId = 1L, toWarehouseId = 2L, productId = 10L, qty = 5)
        }.exceptionOrNull()
        assertNotNull(error)
    }

    @Test
    fun transferRejectsSameWarehouse() {
        val initial = listOf(WarehouseStock(warehouseId = 1L, productId = 10L, qty = 10))
        val error = runCatching {
            WarehouseEngine.transferStock(initial, fromWarehouseId = 1L, toWarehouseId = 1L, productId = 10L, qty = 2)
        }.exceptionOrNull()
        assertNotNull(error)
    }

    @Test
    fun computesValuationAndMinMaxAlerts() {
        val products = listOf(Product(id = 10L, name = "قهوة", cost = 50.0, price = 90.0, qty = 10))
        val stocks = listOf(
            WarehouseStock(1L, 10L, qty = 2, minQty = 5, maxQty = 20),
            WarehouseStock(2L, 10L, qty = 25, minQty = 5, maxQty = 20),
            WarehouseStock(3L, 10L, qty = 10, minQty = 5, maxQty = 20)
        )
        assertEquals(100.0, WarehouseEngine.valuationAtCost(1L, stocks, products), 0.001)
        assertEquals(StockLevelAlert.LOW, WarehouseEngine.levelAlert(stocks[0]))
        assertEquals(StockLevelAlert.OVERSTOCK, WarehouseEngine.levelAlert(stocks[1]))
        assertEquals(StockLevelAlert.OPTIMAL, WarehouseEngine.levelAlert(stocks[2]))
    }
}
