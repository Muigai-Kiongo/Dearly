package app.mkontech.dearly.features.projects.data

import app.mkontech.dearly.core.database.dao.ProjectDao
import app.mkontech.dearly.core.database.entity.ProjectEntity
import app.mkontech.dearly.core.database.entity.ProjectClientCrossRef
import app.mkontech.dearly.core.database.model.ProjectWithClients
import app.mkontech.dearly.core.domain.model.Project
import app.mkontech.dearly.core.domain.mapper.toDomainModel
import app.mkontech.dearly.features.projects.domain.ProjectRepository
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
        // Updated to use the new relation-aware query if needed, 
        // but for now let's just filter the result of all projects 
        // or add a specific query in DAO for this.
        return projectDao.getAllProjects().map { entities ->
            entities.filter { rel -> rel.clients.any { it.id == clientId } }
                .map { it.toDomainModel() }
        }
    }

    override suspend fun getProjectById(id: Int): Project? {
        return projectDao.getProjectById(id)?.toDomainModel()
    }

    override suspend fun addProject(project: Project) {
        // Editing goes through UPDATE; REPLACE would cascade-delete the project's tasks.
        if (project.id != 0 && projectDao.getProjectById(project.id) != null) {
            updateProject(project)
            return
        }
        val projectId = projectDao.insertProject(project.toEntity()).toInt()
        
        // Link clients
        project.clients.forEach { client ->
            projectDao.insertProjectClientCrossRef(
                ProjectClientCrossRef(projectId = projectId, clientId = client.id)
            )
        }
    }

    override suspend fun updateProject(project: Project) {
        projectDao.updateProject(project.toEntity())
        // Update links (simplest way: delete all and re-insert)
        projectDao.deleteProjectClientCrossRefs(project.id)
        project.clients.forEach { client ->
            projectDao.insertProjectClientCrossRef(
                ProjectClientCrossRef(projectId = project.id, clientId = client.id)
            )
        }
    }

    override suspend fun deleteProject(project: Project) {
        projectDao.deleteProject(project.toEntity())
        projectDao.deleteProjectClientCrossRefs(project.id)
    }
}

fun ProjectWithClients.toDomainModel() = Project(
    id = project.id,
    title = project.title,
    deadline = project.deadline,
    totalFixedPrice = project.totalFixedPrice,
    progressPercentage = project.progressPercentage,
    clients = clients.map { it.toDomainModel() }
)

fun ProjectEntity.toDomainModel() = Project(
    id = id,
    title = title,
    deadline = deadline,
    totalFixedPrice = totalFixedPrice,
    progressPercentage = progressPercentage
)

fun Project.toEntity() = ProjectEntity(
    id = id,
    title = title,
    deadline = deadline,
    totalFixedPrice = totalFixedPrice,
    progressPercentage = progressPercentage
)
