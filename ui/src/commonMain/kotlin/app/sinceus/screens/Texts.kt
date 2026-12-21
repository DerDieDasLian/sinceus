package app.sinceus.screens

import androidx.compose.ui.text.intl.Locale
import app.sinceus.data.CounterMath
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/**
 * Texte der Vorschau auf Deutsch und Englisch, wie in der Android-App.
 * Weitere Sprachen kommen, wenn die Bildschirme mit der Android-App zusammengelegt werden.
 */
class Texts(private val german: Boolean) {
    val appName = "Since Us"
    val preview = if (german) "Vorschau für iPhone" else "iPhone preview"
    val welcome = if (german) {
        "Hier siehst du eure Daten aus einer Sicherung der Android-App: den Zähler, die nächsten besonderen Tage und eure Momente."
    } else {
        "See your data from a backup of the Android app: the counter, upcoming special days and your moments."
    }
    val howTo = if (german) {
        "So geht's: In der Android-App unter Einstellungen eine Sicherung erstellen, die Datei aufs iPhone bringen (z. B. iCloud Drive, Nextcloud oder per Mail) und hier auswählen."
    } else {
        "How it works: create a backup in the Android app's settings, get the file onto your iPhone (e.g. iCloud Drive, Nextcloud or email) and pick it here."
    }
    val pick = if (german) "Sicherung auswählen" else "Choose backup"
    val pickOther = if (german) "Andere Sicherung" else "Other backup"
    val broken = if (german) {
        "Das ist keine Sicherung von Since Us, oder sie ist beschädigt."
    } else {
        "This is not a Since Us backup, or it is damaged."
    }
    val readOnly = if (german) {
        "Diese Vorschau zeigt nur an. Ändern, Abgleich, Widgets und Mitteilungen kommen später."
    } else {
        "This preview only shows your data. Editing, sync, widgets and notifications will come later."
    }
    val together = if (german) "Zusammen seit" else "Together since"
    val upcoming = if (german) "Nächste besondere Tage" else "Upcoming special days"
    val moments = if (german) "Momente" else "Moments"
    val noMoments = if (german) "Noch keine Momente in dieser Sicherung." else "No moments in this backup yet."
    val today = if (german) "heute" else "today"

    fun days(n: Long) = count(n, "Tag", "Tage", "day", "days")
    fun weeks(n: Long) = count(n, "Woche", "Wochen", "week", "weeks")
    fun months(n: Long) = count(n, "Monat", "Monate", "month", "months")
    fun years(n: Long) = count(n, "Jahr", "Jahre", "year", "years")

    /** „2 Jahre, 3 Monate und 5 Tage“, Teile mit 0 fallen weg */
    fun period(years: Int, months: Int, days: Int): String {
        val parts = listOfNotNull(
            years.takeIf { it > 0 }?.let { years(it.toLong()) },
            months.takeIf { it > 0 }?.let { months(it.toLong()) },
            days.takeIf { it > 0 || (years == 0 && months == 0) }?.let { days(it.toLong()) },
        )
        val and = if (german) " und " else " and "
        return if (parts.size == 1) parts[0] else parts.dropLast(1).joinToString(", ") + and + parts.last()
    }

    /** „morgen“, „übermorgen“, „in 5 Tagen“ */
    fun inDays(n: Long): String = when {
        n <= 0L -> today
        n == 1L -> if (german) "morgen" else "tomorrow"
        n == 2L -> if (german) "übermorgen" else "in 2 days"
        else -> if (german) "in ${number(n)} Tagen" else "in ${number(n)} days"
    }

    fun milestone(m: Milestone): String = if (CounterMath.isCounter(m)) {
        // Zähler eines Moments, z. B. „Hochzeit: 100 Tage“ (Issue #113)
        "${m.title.orEmpty()}: ${plainMilestone(m)}"
    } else {
        plainMilestone(m)
    }

    private fun plainMilestone(m: Milestone): String = when (m.kind) {
        MilestoneKind.YEARS -> if (german) "${number(m.value)}. Jahrestag" else "${number(m.value)}-year anniversary"
        MilestoneKind.MONTHS -> months(m.value)
        MilestoneKind.DAYS -> days(m.value)
        MilestoneKind.WEEKS -> weeks(m.value)
        MilestoneKind.MOMENT -> "${m.title.orEmpty()} (${years(m.value)})"
        MilestoneKind.BIRTHDAY -> if (german) "Geburtstag von ${m.title.orEmpty()}" else "${m.title.orEmpty()}'s birthday"
        MilestoneKind.PLANNED -> m.title.orEmpty()
        MilestoneKind.HALF_LIFE -> if (german) {
            "Halbes Leben von ${m.title.orEmpty()} zusammen"
        } else {
            "Half of ${m.title.orEmpty()}'s life together"
        }
    }

    /** „15.03.2025“ oder „Mar 15, 2025“ */
    fun date(d: LocalDate): String = if (german) {
        "${two(d.day)}.${two(d.month.number)}.${d.year}"
    } else {
        "${MONTHS_EN[d.month.number - 1]} ${d.day}, ${d.year}"
    }

    /** Zeitraum eines Moments, „01.08.2025 bis 14.08.2025“ */
    fun range(from: LocalDate, to: LocalDate): String =
        if (from == to) date(from) else date(from) + (if (german) " bis " else " to ") + date(to)

    /** Zahl mit Tausenderpunkt (DE) oder Komma (EN) */
    fun number(n: Long): String {
        val digits = kotlin.math.abs(n).toString()
        val separator = if (german) '.' else ','
        val grouped = digits.reversed().chunked(3).joinToString(separator.toString()).reversed()
        return if (n < 0) "-$grouped" else grouped
    }

    private fun count(n: Long, oneDe: String, manyDe: String, oneEn: String, manyEn: String): String =
        number(n) + " " + if (german) (if (n == 1L) oneDe else manyDe) else (if (n == 1L) oneEn else manyEn)

    private fun two(n: Int) = n.toString().padStart(2, '0')

    companion object {
        private val MONTHS_EN = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        /** Deutsch, wenn das Gerät auf Deutsch steht, sonst Englisch */
        fun current(): Texts = Texts(Locale.current.language == "de")
    }
}
