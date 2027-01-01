package com.smartstore.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** عرض سعر / فاتورة مبدئية (Facture proforma). لا تُنشئ مخزوناً ولا ديناً ولا حركة صندوق إلا عند التحويل. */
@Entity(tableName = "proformas", indices = [Index(value = ["financialYearId", "number"], unique = true)])
data class Proforma(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val financialYearId: Long,
    val number: String,
    val customerId: Long? = null,
    val customerName: String = "",
    val date: Long,
    val validUntil: Long,
    val status: String = ProformaStatus.DRAFT,
    val note: String = "",
    val convertedAt: Long? = null
)

@Entity(tableName = "proforma_lines", indices = [Index("proformaId")])
data class ProformaLine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val proformaId: Long,
    val productId: Long,
    val productName: String,
    val qty: Int,
    val unitPrice: Double
)

object ProformaStatus {
    const val DRAFT = "DRAFT"
    const val CONVERTED = "CONVERTED"
    const val CANCELLED = "CANCELLED"
}

@Dao
interface ProformaDao {
    @Query("SELECT * FROM proformas WHERE financialYearId = :yearId ORDER BY date DESC")
    fun observeForYear(yearId: Long): Flow<List<Proforma>>

    @Query("SELECT * FROM proformas WHERE financialYearId = :yearId ORDER BY date DESC, id DESC")
    suspend fun allForYear(yearId: Long): List<Proforma>

    @Query("SELECT * FROM proformas WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): Proforma?

    @Query("SELECT * FROM proforma_lines WHERE proformaId = :proformaId")
    suspend fun lines(proformaId: Long): List<ProformaLine>

    @Query("SELECT COUNT(*) FROM proformas WHERE financialYearId = :yearId")
    suspend fun countForYear(yearId: Long): Int

    @Insert
    suspend fun insert(row: Proforma): Long

    @Insert
    suspend fun insertLines(rows: List<ProformaLine>)

    @Update
    suspend fun update(row: Proforma)
}
