package com.smartstore.app.data

data class Warehouse(
    val id: Long,
    val name: String,
    val isDefault: Boolean = false
)

data class WarehouseStock(
    val warehouseId: Long,
    val productId: Long,
    val qty: Int,
    val minQty: Int = 5,
    val maxQty: Int = 100
)

data class StockTransferRecord(
    val fromWarehouseId: Long,
    val toWarehouseId: Long,
    val productId: Long,
    val qty: Int,
    val date: Long,
    val note: String = ""
)

data class StockTransferResult(
    val updatedStocks: List<WarehouseStock>,
    val record: StockTransferRecord
)

enum class StockLevelAlert { LOW, OPTIMAL, OVERSTOCK }

/**
 * محرك تعدد المخازن وتحويل البضائع وتحديد الحد الأدنى والأقصى وتقييم المخزون بالتكلفة.
 */
object WarehouseEngine {

    fun transferStock(
        stocks: List<WarehouseStock>,
        fromWarehouseId: Long,
        toWarehouseId: Long,
        productId: Long,
        qty: Int,
        now: Long = System.currentTimeMillis(),
        note: String = ""
    ): StockTransferResult {
        require(qty > 0) { "كمية التحويل يجب أن تكون أكبر من صفر" }
        require(fromWarehouseId != toWarehouseId) { "لا يمكن التحويل إلى نفس المخزن" }

        val src = stocks.firstOrNull { it.warehouseId == fromWarehouseId && it.productId == productId }
            ?: error("المنتج غير موجود في المخزن المصدر")
        require(src.qty >= qty) { "الكمية غير كافية في المخزن المصدر (المتاح: ${src.qty})" }

        val existingDst = stocks.firstOrNull { it.warehouseId == toWarehouseId && it.productId == productId }
        val updated = stocks.map { s ->
            when {
                s.warehouseId == fromWarehouseId && s.productId == productId -> s.copy(qty = s.qty - qty)
                s.warehouseId == toWarehouseId && s.productId == productId -> s.copy(qty = s.qty + qty)
                else -> s
            }
        }.let { list ->
            if (existingDst == null) {
                list + WarehouseStock(
                    warehouseId = toWarehouseId,
                    productId = productId,
                    qty = qty,
                    minQty = src.minQty,
                    maxQty = src.maxQty
                )
            } else list
        }

        val record = StockTransferRecord(
            fromWarehouseId = fromWarehouseId,
            toWarehouseId = toWarehouseId,
            productId = productId,
            qty = qty,
            date = now,
            note = note
        )
        return StockTransferResult(updated, record)
    }

    /** تقييم مخزون مستودع معين بالتكلفة الفعلية. */
    fun valuationAtCost(warehouseId: Long, stocks: List<WarehouseStock>, products: List<Product>): Double {
        val costById = products.associate { it.id to it.cost.coerceAtLeast(0.0) }
        return round2(
            stocks.filter { it.warehouseId == warehouseId }
                .sumOf { it.qty.coerceAtLeast(0) * (costById[it.productId] ?: 0.0) }
        )
    }

    /** فحص مستوى المخزون مقابل الحد الأدنى والأقصى. */
    fun levelAlert(stock: WarehouseStock): StockLevelAlert = when {
        stock.qty <= stock.minQty -> StockLevelAlert.LOW
        stock.qty > stock.maxQty -> StockLevelAlert.OVERSTOCK
        else -> StockLevelAlert.OPTIMAL
    }
}
