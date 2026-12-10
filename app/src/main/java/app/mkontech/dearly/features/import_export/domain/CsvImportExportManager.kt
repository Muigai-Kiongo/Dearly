package app.mkontech.dearly.features.import_export.domain

import android.content.Context
import android.net.Uri
import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import com.github.doyaaaaaken.kotlincsv.dsl.csvWriter
import app.mkontech.dearly.core.domain.model.Event
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.features.events.domain.EventRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.OutputStream
import javax.inject.Inject

class CsvImportExportManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskRepository: TaskRepository,
    private val eventRepository: EventRepository
) {
    suspend fun exportData(uri: Uri) {
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            exportData(outputStream)
        }
    }

    suspend fun exportData(outputStream: OutputStream) {
        val tasks = taskRepository.getAllTasks().first()
        val events = eventRepository.getAllEvents().first()

        csvWriter().open(outputStream) {
            writeRow(listOf("Type", "Title", "Description", "StartTime", "EndTime", "IsCompleted"))
            tasks.forEach { task ->
                writeRow(listOf("Task", task.title, task.description ?: "", task.startTime?.toString() ?: "", "", task.isCompleted.toString()))
            }
            events.forEach { event ->
                writeRow(listOf("Event", event.title, event.description ?: "", event.startTime.toString(), event.endTime.toString(), ""))
            }
        }
    }

    fun readCsvHeaders(uri: Uri): List<String>? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                csvReader().open(inputStream) {
                    readAllWithHeaderAsSequence().firstOrNull()?.keys?.toList()
                        ?: readAllAsSequence().firstOrNull()
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun importTasks(uri: Uri, mapping: Map<String, String>) {
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            val rows = csvReader().readAllWithHeader(inputStream)
            val tasksToInsert = rows.map { row ->
                Task(
                    id = 0,
                    title = row[mapping["Title"]] ?: "Imported Task",
                    description = row[mapping["Description"]],
                    isCompleted = row[mapping["IsCompleted"]]?.toBoolean() ?: false,
                    startTime = row[mapping["StartTime"]]?.toLongOrNull()
                )
            }
            taskRepository.insertTasks(tasksToInsert)
        }
    }
}