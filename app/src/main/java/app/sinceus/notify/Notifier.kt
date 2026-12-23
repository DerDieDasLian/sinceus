package app.sinceus.notify

import app.sinceus.data.Texts
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import app.sinceus.BuildConfig
import app.sinceus.update.UpdateChecker
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import android.graphics.Bitmap
import app.sinceus.MainActivity
import app.sinceus.R
import app.sinceus.data.LoveSettings
import app.sinceus.data.Due
import app.sinceus.data.LoveMath
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import app.sinceus.data.Moment
import app.sinceus.data.MomentMath
import app.sinceus.data.Names
import app.sinceus.data.Relationship
import app.sinceus.data.LoveRepository
import app.sinceus.data.isBefore
import app.sinceus.data.now
import app.sinceus.data.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

object Notifier {
    /** Öffnet die App und startet dort Download und Installation des Updates */
    const val ACTION_INSTALL_UPDATE = "app.sinceus.action.INSTALL_UPDATE"

    private const val CHANNEL_ID = "special_days"
    private const val NOTIFICATION_ID = 1
    private const val UPDATE_CHANNEL_ID = "updates"
    private const val UPDATE_NOTIFICATION_ID = 2

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.channel_description) }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
        if (BuildConfig.UPDATE_CHECK) {
            manager.createNotificationChannel(
                NotificationChannel(
                    UPDATE_CHANNEL_ID,
                    context.getString(R.string.update_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
    }

    fun showUpdate(context: Context, release: UpdateChecker.Release) {
        if (!canNotify(context)) return
        val open = PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java)
                .setAction(ACTION_INSTALL_UPDATE)
                .putExtra(UpdateTap.EXTRA_TOKEN, UpdateTap.issue(context))
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.wine))
            .setContentTitle(context.getString(R.string.update_available, release.version))
            .setContentText(context.getString(R.string.update_tap_to_open))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Berechtigung wurde zwischenzeitlich entzogen
        }
    }

    fun canNotify(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * Titel und Zeilen der Mitteilung für [today], null = heute ist nichts Besonderes.
     * Mit Vorab-Erinnerung kommen die Anlässe in 1 oder 7 Tagen als eigene Zeilen dazu.
     */
    fun dueToday(context: Context, settings: LoveSettings, today: LocalDate): Pair<String, List<String>>? {
        val day = Due.on(settings, today) ?: return null
        return day.title to day.items.map { item ->
            item.prefix + when (item.ahead) {
                0 -> Texts.milestoneMessage(context, item.milestone)
                1 -> context.getString(R.string.remind_tomorrow, Texts.milestoneTitle(context, item.milestone))
                else -> context.getString(R.string.remind_in_week, Texts.milestoneTitle(context, item.milestone))
            }
        }
    }

    /**
     * Zeigt die Mitteilung für heute, sobald die gewählte Uhrzeit erreicht ist und heute noch keine kam.
     * Läuft beim täglichen Wecker, aber auch beim Start der App und nach einem Neustart des Handys:
     * War das Handy zur Uhrzeit aus oder hat der Akkusparer die App beendet, wird sie so nachgeholt.
     */
    suspend fun notifyIfDue(
        context: Context,
        repo: LoveRepository,
        settings: LoveSettings,
        now: LocalDateTime = LocalDateTime.now(),
    ) {
        if (!isTime(settings, now)) return
        val today = now.date
        val due = dueToday(context, settings, today) ?: return
        if (repo.markNotified(today)) show(context, due.first, due.second)
    }

    /** Mitteilungen sind an, die App ist eingerichtet und die gewählte Uhrzeit ist heute schon erreicht */
    internal fun isTime(settings: LoveSettings, now: LocalDateTime): Boolean =
        settings.notificationsEnabled && settings.onboardingDone &&
            now.time >= LocalTime(settings.notifyHour, settings.notifyMinute)

    fun show(context: Context, title: String, lines: List<String>) {
        if (lines.isEmpty() || !canNotify(context)) return
        post(context, title, lines.first(), lines.joinToString("\n"))
    }

    fun showTest(context: Context, settings: LoveSettings) {
        if (!canNotify(context)) return
        post(
            context,
            Names.join(settings.shownNames()),
            context.getString(R.string.test_notification),
            null,
        )
    }

    private fun heartIcon(context: Context): Bitmap? =
        ContextCompat.getDrawable(context, R.drawable.ic_heart_small)?.toBitmap(HEART_PX, HEART_PX)

    private const val HEART_PX = 128

    private fun post(context: Context, title: String, text: String, big: String?) {
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.wine))
            .setContentTitle(title)
            // Gezeichnetes rosa Herz rechts in der Mitteilung (Emojis sehen je nach Handy unschön aus)
            .apply { heartIcon(context)?.let { setLargeIcon(it) } }
            .setContentText(text)
            .apply { if (big != null) setStyle(NotificationCompat.BigTextStyle().bigText(big)) }
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Berechtigung wurde zwischenzeitlich entzogen
        }
    }
}
