package app.mkontech.dearly.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import app.mkontech.dearly.core.database.entity.SprintEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SprintDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSprint(sprint: SprintEntity)

    @Update
    suspend fun updateSprint(sprint: SprintEntity)

    @Delete
    suspend fun deleteSprint(sprint: SprintEntity)

    @Query("SELECT * FROM sprints ORDER BY startDate DESC")
    fun getAllSprints(): Flow<List<SprintEntity>>

    @Query("SELECT * FROM sprints WHERE isActive = 1 LIMIT 1")
    fun getActiveSprint(): Flow<SprintEntity?>

    @Query("SELECT * FROM sprints WHERE id = :id")
    suspend fun getSprintById(id: Int): SprintEntity?
}