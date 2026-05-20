package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WebsiteProjectDao {
    @Query("SELECT * FROM website_projects ORDER BY lastModified DESC")
    fun getAllProjects(): Flow<List<WebsiteProject>>

    @Query("SELECT * FROM website_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Int): WebsiteProject?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: WebsiteProject): Long

    @Update
    suspend fun updateProject(project: WebsiteProject)

    @Delete
    suspend fun deleteProject(project: WebsiteProject)
}
