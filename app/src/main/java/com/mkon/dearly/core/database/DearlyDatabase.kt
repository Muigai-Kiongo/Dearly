package com.mkon.dearly.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mkon.dearly.core.database.dao.ClientDao
import com.mkon.dearly.core.database.dao.ProjectDao
import com.mkon.dearly.core.database.dao.TaskDao
import com.mkon.dearly.core.database.entity.ClientEntity
import com.mkon.dearly.core.database.entity.ProjectEntity
import com.mkon.dearly.core.database.entity.TaskEntity

@Database(
    entities = [
        ClientEntity::class,
        ProjectEntity::class,
        TaskEntity::class
    ],
    version = 5,
    exportSchema = false // Set to true later if you want Room to generate schema history files
)
abstract class DearlyDatabase : RoomDatabase() {

    // Room will automatically generate the code for these when the app compiles
    abstract val clientDao: ClientDao
    abstract val projectDao: ProjectDao
    abstract val taskDao: TaskDao
}