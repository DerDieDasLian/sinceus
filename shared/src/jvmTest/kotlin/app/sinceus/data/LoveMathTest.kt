package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoveMathTest {

    private val start = LocalDate.of(2025, 3, 15)

    @Test
    fun matchesOriginalApp() {
        // 15.03. bis 15.08.: genau 5 Monate, 21 Wochen, 153 Tage
        val t = LoveMath.together(start, LocalDate.of(2025, 8, 15))
        assertEquals(5, t.totalMonths)
        assertEquals(21, t.totalWeeks)
        assertEquals(153, t.totalDays)
    }

    @Test
    fun monthlyAnniversary() {
        val m = LoveMath.milestonesOn(start, LocalDate.of(2025, 8, 15))
        assertEquals(listOf(Milestone(MilestoneKind.MONTHS, 5, LocalDate.of(2025, 8, 15))), m)
    }

    @Test
    fun monthEndIsClamped() {
        val s = LocalDate.of(2026, 1, 31)
        assertEquals(MilestoneKind.MONTHS, LoveMath.milestonesOn(s, LocalDate.of(2026, 2, 28)).single().kind)
        assertTrue(LoveMath.milestonesOn(s, LocalDate.of(2026, 3, 1)).isEmpty())
    }

    @Test
    fun yearlyAnniversary() {
        val m = LoveMath.milestonesOn(start, LocalDate.of(2026, 3, 15))
        assertEquals(MilestoneKind.YEARS, m.first().kind)
        assertEquals(1, m.first().value)
    }

    @Test
    fun hundredDays() {
        val m = LoveMath.milestonesOn(start, start.plusDays(200))
        assertTrue(m.any { it.kind == MilestoneKind.DAYS && it.value == 200L })
    }

    @Test
    fun upcomingIsSortedAndInFuture() {
        val today = LocalDate.of(2025, 8, 15)
        val next = LoveMath.upcoming(start, today, 3)
        assertEquals(3, next.size)
        assertTrue(next.all { it.date.isAfter(today) })
        assertEquals(next.sortedBy { it.date }, next)
        assertEquals(LocalDate.of(2025, 9, 15), next.first().date)
    }

    @Test
    fun previousMilestone() {
        assertEquals(LocalDate.of(2025, 8, 15), LoveMath.previousMilestoneDate(start, LocalDate.of(2025, 8, 20)))
        assertEquals(start, LoveMath.previousMilestoneDate(start, start.plusDays(3)))
    }

    @Test
    fun liveSpan() {
        val zone = TimeZone.UTC
        val s = liveSpan(start.atTime(0, 0), LocalDateTime(2025, 8, 15, 12, 46, 33), zone)
        assertEquals(listOf(0, 5, 0, 12, 46, 33), listOf(s.years, s.months, s.days, s.hours, s.minutes, s.seconds))
        assertEquals(153, s.totalDays)
        assertEquals(153L * 24 + 12, s.totalHours)
        assertEquals((153L * 24 + 12) * 3600 + 46 * 60 + 33, s.totalSeconds)
    }

    @Test
    fun liveSpanCountdown() {
        val s = liveSpan(
            LocalDateTime(2025, 8, 15, 22, 0),
            LocalDate(2025, 8, 17).atTime(0, 0),
            TimeZone.UTC,
        )
        assertEquals(listOf(0, 0, 1, 2, 0, 0), listOf(s.years, s.months, s.days, s.hours, s.minutes, s.seconds))
    }
}
