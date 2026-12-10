package app.mkontech.dearly.core.database.dao


import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import app.mkontech.dearly.core.database.entity.ClientEntity
import app.mkontech.dearly.core.database.model.ClientFinancialSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface ClientDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientEntity): Long

    @Update
    suspend fun updateClient(client: ClientEntity)

    @Delete
    suspend fun deleteClient(client: ClientEntity)

    // Flow emits automatically whenever the clients table changes
    @Query("SELECT * FROM clients ORDER BY name ASC")
    fun getAllClients(): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE id = :clientId LIMIT 1")
    suspend fun getClientById(clientId: Int): ClientEntity?

    @Query("""
        SELECT 
            c.*, 
            (SELECT SUM(amount - paidAmount) FROM payment_milestones WHERE clientId = c.id) as pendingDues
        FROM clients c
        ORDER BY name ASC
    """)
    fun getClientFinancialSummaries(): Flow<List<ClientFinancialSummary>>
}