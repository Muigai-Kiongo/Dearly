package tech.mkon.dearly.features.sprints.domain

import tech.mkon.dearly.core.domain.model.Sprint
import kotlinx.coroutines.flow.Flow

interface SprintRepository {
    fun getAllSprints(): Flow<List<Sprint>>
    fun getActiveSprint(): Flow<Sprint?>
    suspend fun getSprintById(id: Int): Sprint?
    suspend fun addSprint(sprint: Sprint)
    suspend fun updateSprint(sprint: Sprint)
    suspend fun deleteSprint(sprint: Sprint)
}