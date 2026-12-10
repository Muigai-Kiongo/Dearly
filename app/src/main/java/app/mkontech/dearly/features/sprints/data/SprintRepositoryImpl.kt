package app.mkontech.dearly.features.sprints.data

import app.mkontech.dearly.core.database.dao.SprintDao
import app.mkontech.dearly.core.database.entity.SprintEntity
import app.mkontech.dearly.core.domain.model.Sprint
import app.mkontech.dearly.features.sprints.domain.SprintRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SprintRepositoryImpl @Inject constructor(
    private val sprintDao: SprintDao
) : SprintRepository {

    override fun getAllSprints(): Flow<List<Sprint>> {
        return sprintDao.getAllSprints().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getActiveSprint(): Flow<Sprint?> {
        return sprintDao.getActiveSprint().map { it?.toDomainModel() }
    }

    override suspend fun getSprintById(id: Int): Sprint? {
        return sprintDao.getSprintById(id)?.toDomainModel()
    }

    override suspend fun addSprint(sprint: Sprint) {
        sprintDao.insertSprint(sprint.toEntity())
    }

    override suspend fun updateSprint(sprint: Sprint) {
        sprintDao.updateSprint(sprint.toEntity())
    }

    override suspend fun deleteSprint(sprint: Sprint) {
        sprintDao.deleteSprint(sprint.toEntity())
    }
}

fun SprintEntity.toDomainModel() = Sprint(
    id = id,
    clientId = clientId,
    name = name,
    startDate = startDate,
    endDate = endDate,
    isActive = isActive
)

fun Sprint.toEntity() = SprintEntity(
    id = id,
    clientId = clientId,
    name = name,
    startDate = startDate,
    endDate = endDate,
    isActive = isActive
)
