package app.mkontech.dearly.features.projects.domain

import app.mkontech.dearly.core.domain.model.Project
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
    fun getAllProjects(): Flow<List<Project>>
    fun getProjectsForClient(clientId: Int): Flow<List<Project>>
    suspend fun getProjectById(id: Int): Project?
    suspend fun addProject(project: Project)
    suspend fun updateProject(project: Project)
    suspend fun deleteProject(project: Project)
}