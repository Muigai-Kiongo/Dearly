package app.mkontech.dearly.core.database.dao


import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.mkontech.dearly.core.database.entity.ProjectEntity
import app.mkontech.dearly.core.database.entity.ProjectClientCrossRef
import app.mkontech.dearly.core.database.model.ProjectWithClients
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjectClientCrossRefs(crossRefs: List<ProjectClientCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjectClientCrossRef(crossRef: ProjectClientCrossRef)

    @Query("DELETE FROM project_client_cross_ref WHERE projectId = :projectId")
    suspend fun deleteProjectClientCrossRefs(projectId: Int)

    @Transaction
    @Query("SELECT * FROM projects ORDER BY title ASC")
    fun getAllProjects(): Flow<List<ProjectWithClients>>

    @Transaction
    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Int): ProjectWithClients?
}