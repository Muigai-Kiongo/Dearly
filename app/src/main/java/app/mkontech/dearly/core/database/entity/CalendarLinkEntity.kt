package app.mkontech.dearly.core.database.entity

import androidx.room.Entity

/**
 * Remembers which Google Calendar event mirrors a Dearly task or event, so
 * edits update that event instead of creating duplicates. Kept in its own
 * table so saving a task/event (Room REPLACE) can never wipe the link.
 */
@Entity(tableName = "calendar_links", primaryKeys = ["kind", "localId"])
data class CalendarLinkEntity(
    val kind: String,          // "task" or "event"
    val localId: Int,
    val googleEventId: String,
    val syncedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val KIND_TASK = "task"
        const val KIND_EVENT = "event"
    }
}
