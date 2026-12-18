package app.sinceus.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import app.sinceus.data.MemoryPick
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Wie oft jedes Erinnerungs-Widget den Moment wechselt (Issue #112). Gespeichert wird je Widget,
 * Standard ist einmal am Tag. Wählt ein Widget öfter, weckt ein ungenauer Wecker die Widgets
 * passend dazu. Android bündelt solche Wecker, damit der Akku geschont wird, deshalb kann ein
 * Wechsel ein paar Minuten später kommen.
 */
object MemoryRotation {
    private const val PREFS = "memory_widget"
    private const val ACTION = "app.sinceus.action.MEMORY_ROTATE"

    /** Gewählter Abstand in Stunden für das Widget [appWidgetId], 24 = einmal am Tag */
    fun everyHours(context: Context, appWidgetId: Int): Int =
        prefs(context).getInt(key(appWidgetId), 24).takeIf { it in MemoryPick.EVERY_HOURS } ?: 24

    fun setEveryHours(context: Context, appWidgetId: Int, hours: Int) {
        prefs(context).edit().putInt(key(appWidgetId), hours).apply()
        schedule(context)
    }

    /** Einstellungen entfernter Widgets vergessen */
    fun forget(context: Context, appWidgetIds: IntArray) {
        val edit = prefs(context).edit()
        appWidgetIds.forEach { edit.remove(key(it)) }
        edit.apply()
        schedule(context)
    }

    /** Abschnitt, in dem das Widget [appWidgetId] gerade steht */
    fun slot(context: Context, appWidgetId: Int, now: LocalDateTime = LocalDateTime.now()): Long =
        MemoryPick.slot(
            kotlinx.datetime.LocalDate(now.year, now.monthValue, now.dayOfMonth),
            now.hour,
            everyHours(context, appWidgetId),
        )

    /**
     * Plant den Wecker für das Widget, das am häufigsten wechseln soll, oder streicht ihn,
     * wenn alle einmal am Tag wechseln. Das übernimmt schon der Wecker um Mitternacht.
     */
    fun schedule(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pending(context)
        alarm.cancel(pending)
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, MemoryWidgetReceiver::class.java))
        val hours = ids.map { everyHours(context, it) }.filter { it < 24 }.minOrNull() ?: return
        val interval = hours * AlarmManager.INTERVAL_HOUR
        alarm.setInexactRepeating(AlarmManager.RTC, nextStart(hours), interval, pending)
    }

    /** Beginn des nächsten Abschnitts, eine Minute später, damit die neue Stunde sicher erreicht ist */
    private fun nextStart(hours: Int): Long {
        val now = LocalDateTime.now()
        val nextHour = (now.hour / hours + 1) * hours
        val next = now.toLocalDate().atStartOfDay().plusHours(nextHour.toLong()).plusMinutes(1)
        return next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun pending(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            ACTION.hashCode(),
            Intent(context, MemoryRotateReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun key(appWidgetId: Int) = "every_hours_$appWidgetId"
}

/** Weckt die Erinnerungs-Widgets, damit sie den nächsten Moment zeigen */
class MemoryRotateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                LoveWidget.refreshMemory(app)
            } finally {
                pending.finish()
            }
        }
    }
}
