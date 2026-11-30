package app.sinceus.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.periodUntil
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TextsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val period = LocalDate.of(2024, 1, 1).periodUntil(LocalDate.of(2025, 3, 2))
    private val day = LocalDate.of(2026, 3, 15)

    @Test
    @Config(qualifiers = "de")
    fun german() {
        Locale.setDefault(Locale.GERMANY)
        assertEquals("1 Jahr, 2 Monate und 1 Tag", Texts.period(context, period))
        assertEquals("5 Monaten", Texts.period(context, DatePeriod(months = 5), dative = true))
        assertEquals("1. Jahrestag", Texts.milestoneTitle(context, Milestone(MilestoneKind.YEARS, 1, day)))
        assertEquals(
            "Heute seid ihr genau 5 Monate zusammen.",
            Texts.milestoneMessage(context, Milestone(MilestoneKind.MONTHS, 5, day)),
        )
        assertEquals("1.000 Tage", Texts.milestoneTitle(context, Milestone(MilestoneKind.DAYS, 1000, day)))
        assertEquals("Heute vor 2 Jahren: Erstes Date", Texts.momentMessage(context, Moment("a", "Erstes Date", day), 2))
        val moment = Milestone(MilestoneKind.MOMENT, 2, day, "Erstes Date")
        assertEquals("Erstes Date (2 Jahre)", Texts.milestoneTitle(context, moment))
        assertEquals("Heute vor 2 Jahren: Erstes Date", Texts.milestoneMessage(context, moment))
        val trip = Moment("t", "Urlaub", LocalDate.of(2026, 7, 12), endDate = LocalDate.of(2026, 7, 19))
        assertEquals("12. Juli bis 19. Juli 2026", Texts.momentDate(context, trip))
        assertEquals(
            "30. Dezember 2025 bis 2. Januar 2026",
            Texts.dateRange(context, LocalDate.of(2025, 12, 30), LocalDate.of(2026, 1, 2)),
        )
        assertEquals("12. Juli 2026", Texts.momentDate(context, trip.copy(endDate = null)))
    }

    @Test
    @Config(qualifiers = "en")
    fun english() {
        Locale.setDefault(Locale.US)
        assertEquals("1 year, 2 months and 1 day", Texts.period(context, period))
        assertEquals("1-year anniversary", Texts.milestoneTitle(context, Milestone(MilestoneKind.YEARS, 1, day)))
        assertEquals(
            "Today you have been together for exactly 5 months.",
            Texts.milestoneMessage(context, Milestone(MilestoneKind.MONTHS, 5, day)),
        )
        assertEquals("1,000 days", Texts.milestoneTitle(context, Milestone(MilestoneKind.DAYS, 1000, day)))
        assertEquals("Today 1 year ago: First date", Texts.momentMessage(context, Moment("a", "First date", day), 1))
        assertEquals("First date (1 year)", Texts.milestoneTitle(context, Milestone(MilestoneKind.MOMENT, 1, day, "First date")))
        val trip = Moment("t", "Vacation", LocalDate.of(2026, 7, 12), endDate = LocalDate.of(2026, 7, 19))
        assertEquals("July 12 to July 19, 2026", Texts.momentDate(context, trip))
    }
}
