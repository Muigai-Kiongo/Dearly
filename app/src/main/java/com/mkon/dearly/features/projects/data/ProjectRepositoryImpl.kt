package com.mkon.dearly.features.projects.data

import com.mkon.dearly.core.database.dao.ProjectDao
import com.mkon.dearly.core.database.entity.ProjectEntity
import com.mkon.dearly.core.domain.model.Project
import com.mkon.dearly.features.projects.domain.ProjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ProjectRepositoryImpl @Inject constructor(
    private val projectDao: ProjectDao
) : ProjectRepository {

    override fun getAllProjects(): Flow<List<Project>> {
        return projectDao.getAllProjects().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getProjectsForClient(clientId: Int): Flow<List<Project>> {
        return projectDao.getProjectsForClient(clientId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getProjectById(id: Int): Project? {
        return projectDao.getProjectById(id)?.toDomainModel()
    }

    override suspend fun addProject(project: Project) {
        projectDao.insertProject(project.toEntity())
    }

    override suspend fun deleteProject(project: Project) {
        projectDao.deleteProject(project.toEntity())
    }
}

fun ProjectEntity.toDomainModel() = Project(
    id = id,
    clientId = clientId,
    title = title,
    deadline = deadline
)

fun Project.toEntity() = ProjectEntity(
    id = id,
    clientId = clientId,
    title = title,
    deadline = deadline
)