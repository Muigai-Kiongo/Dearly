package app.mkontech.dearly.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.mkontech.dearly.MainActivity
import app.mkontech.dearly.R
import app.mkontech.dearly.core.database.dao.AppNotificationDao
import app.mkontech.dearly.core.database.entity.AppNotificationEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import javax.inject.Inject
import javax.inject.Singleton

/** What a reminder is about; decides its icon, colour and where tapping it goes. */
enum class NotificationKind { EVENT, DUE_TODAY, DUE_TOMORROW, OVERDUE, INVOICE_OVERDUE }

/** Tracks whether a Dearly screen is on show, so reminders pop up in-app instead of in the tray. */
object AppVisibility {
    @Volatile var isForeground: Boolean = false
}

/**
 * Single entry point for reminders. Every reminder is saved to the in-app inbox
 * (once, thanks to its dedupe key), then shown as a pop-up banner when the app
 * is open or as a phone notification when it isn't.
 */
@Singleton
class AppNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: AppNotificationDao
) {
    private val bannerQueue = Channel<AppNotificationEntity>(Channel.BUFFERED)

    /** Pop-ups waiting to be shown. Buffered, so items raised while locked show after unlock. */
    val banners: Flow<AppNotificationEntity> = bannerQueue.receiveAsFlow()
    val inbox: Flow<List<AppNotificationEntity>> = dao.observeAll()
    val unreadCount: Flow<Int> = dao.observeUnreadCount()

    /** Returns false when this exact reminder was already raised. */
    suspend fun post(kind: NotificationKind, title: String, body: String, targetId: Int?, dedupeKey: String): Boolean {
        val draft = AppNotificationEntity(kind = kind.name, title = title, body = body, targetId = targetId, dedupeKey = dedupeKey)
        val id = dao.insert(draft)
        if (id == -1L) return false
        val item = draft.copy(id = id.toInt())
        if (AppVisibility.isForeground) bannerQueue.trySend(item) else showSystem(item)
        dao.pruneRead(System.currentTimeMillis() - 30L * DAY_MS)
        return true
    }

    suspend fun markRead(id: Int) {
        dao.markRead(id)
        NotificationManagerCompat.from(context).cancel(TRAY_ID_BASE + id)
    }

    suspend fun markAllRead() = dao.markAllRead()
    suspend fun delete(id: Int) = dao.delete(id)
    suspend fun clearAll() = dao.clearAll()

    private fun showSystem(item: AppNotificationEntity) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Events, task deadlines and overdue invoices"
                }
            )
        }
        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN, destinationFor(item))
            putExtra(EXTRA_NOTIFICATION_ID, item.id)
        }
        val pending = PendingIntent.getActivity(
            context, item.id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_dearly)
            .setColor(accentArgb(item.kind))
            .setContentTitle(item.title)
            .setContentText(item.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(item.body))
            .setCategory(if (item.kind == NotificationKind.EVENT.name) NotificationCompat.CATEGORY_EVENT else NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        runCatching { manager.notify(TRAY_ID_BASE + item.id, notification) } // no permission: inbox still has it
    }

    companion object {
        const val CHANNEL_ID = "dearly_reminders"
        const val EXTRA_NOTIFICATION_ID = "dearly.notification_id"
        private const val TRAY_ID_BASE = 40_000
        private const val DAY_MS = 24L * 60 * 60 * 1000

        /** Destination string understood by DearlyApp, e.g. "task:12". */
        fun destinationFor(item: AppNotificationEntity): String {
            val id = item.targetId ?: return MainActivity.OPEN_NOTIFICATIONS
            return when (item.kind) {
                NotificationKind.EVENT.name -> "event:$id"
                NotificationKind.INVOICE_OVERDUE.name -> "invoice:$id"
                else -> "task:$id"
            }
        }

        private fun accentArgb(kind: String): Int = when (kind) {
            NotificationKind.EVENT.name -> 0xFF00F0FF.toInt()
            NotificationKind.OVERDUE.name, NotificationKind.INVOICE_OVERDUE.name -> 0xFFFF3366.toInt()
            else -> 0xFFFFB300.toInt()
        }
    }
}
