package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "website_projects")
data class WebsiteProject(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val htmlCode: String,
    val cssCode: String,
    val jsCode: String,
    val lastModified: Long = System.currentTimeMillis()
)
