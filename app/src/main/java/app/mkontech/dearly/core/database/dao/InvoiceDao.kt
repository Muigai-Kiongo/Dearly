package app.mkontech.dearly.core.database.dao

import androidx.room.*
import app.mkontech.dearly.core.database.entity.InvoiceEntity
import app.mkontech.dearly.core.database.entity.InvoiceStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices")
    fun getAllInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE clientId = :clientId")
    fun getInvoicesForClient(clientId: Int): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun getInvoiceById(id: Int): InvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Delete
    suspend fun deleteInvoice(invoice: InvoiceEntity)

    @Query("UPDATE invoices SET status = :status WHERE id = :id")
    suspend fun updateInvoiceStatus(id: Int, status: InvoiceStatus)

    @Query("UPDATE invoices SET googleDriveLink = :link WHERE id = :id")
    suspend fun updateDriveLink(id: Int, link: String)
}
