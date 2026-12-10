package app.mkontech.dearly.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.mkontech.dearly.core.database.entity.CalendarLinkEntity

@Dao
interface CalendarLinkDao {
    @Query("SELECT * FROM calendar_links WHERE kind = :kind AND localId = :localId")
    suspend fun get(kind: String, localId: Int): CalendarLinkEntity?

    @Query("SELECT googleEventId FROM calendar_links")
    suspend fun allGoogleIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(link: CalendarLinkEntity)

    @Query("DELETE FROM calendar_links WHERE kind = :kind AND localId = :localId")
    suspend fun delete(kind: String, localId: Int)
}
