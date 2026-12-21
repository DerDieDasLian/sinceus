package app.sinceus.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import app.sinceus.data.Due
import app.sinceus.data.LoveSettings
import app.sinceus.data.monthValue
import app.sinceus.data.plusDays
import app.sinceus.ui.milestoneMessageText
import app.sinceus.ui.milestoneTitleText
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.remind_in_week
import app.sinceus.ui.res.remind_tomorrow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Eine geplante Mitteilung an einem Tag, zur gewählten Uhrzeit */
data class PlannedNotification(val year: Int, val month: Int, val day: Int, val title: String, val body: String)

/**
 * Mitteilungen des Systems. Auf dem iPhone plant die App sie im Voraus, weil sie nicht wie
 * auf Android jeden Tag selbst nachsehen kann. Auf Android kümmert sich die App selbst darum.
 */
expect object LocalNotifications {
    /** Fragt nach der Erlaubnis; [onResult] bekommt, ob Mitteilungen erlaubt sind */
    fun request(onResult: (Boolean) -> Unit)

    /** Ob Mitteilungen gerade erlaubt sind */
    fun check(onResult: (Boolean) -> Unit)

    /** Ersetzt alle geplanten Mitteilungen */
    fun schedule(items: List<PlannedNotification>, hour: Int, minute: Int)

    fun cancelAll()

    /** Testmitteilung gleich jetzt */
    fun showNow(title: String, body: String)
}

/** So viele Tage im Voraus; das iPhone hält höchstens 64 Mitteilungen bereit */
private const val PLAN_DAYS = 60

/** Hält die geplanten Mitteilungen passend zu den Einstellungen */
@Composable
fun NotificationSync(s: LoveSettings, today: LocalDate) {
    val days = remember(s, today) {
        (0 until PLAN_DAYS).mapNotNull { d ->
            val day = today.plusDays(d.toLong())
            Due.on(s, day)?.let { day to it }
        }
    }
    val plan = days.map { (day, due) ->
        val lines = due.items.map { item ->
            item.prefix + when (item.ahead) {
                0 -> milestoneMessageText(item.milestone)
                1 -> stringResource(Res.string.remind_tomorrow, milestoneTitleText(item.milestone))
                else -> stringResource(Res.string.remind_in_week, milestoneTitleText(item.milestone))
            }
        }
        PlannedNotification(day.year, day.monthValue, day.day, due.title, lines.joinToString("\n"))
    }
    val active = s.notificationsEnabled && s.onboardingDone
    LaunchedEffect(plan, active, s.notifyHour, s.notifyMinute) {
        if (active) LocalNotifications.schedule(plan, s.notifyHour, s.notifyMinute) else LocalNotifications.cancelAll()
    }
}
