package com.example.data

import kotlinx.coroutines.flow.Flow

class WebsiteProjectRepository(private val dao: WebsiteProjectDao) {
    val allProjects: Flow<List<WebsiteProject>> = dao.getAllProjects()

    suspend fun getProjectById(id: Int): WebsiteProject? {
        return dao.getProjectById(id)
    }

    suspend fun insertProject(project: WebsiteProject): Long {
        return dao.insertProject(project)
    }

    suspend fun updateProject(project: WebsiteProject) {
        dao.updateProject(project)
    }

    suspend fun deleteProject(project: WebsiteProject) {
        dao.deleteProject(project)
    }
}
