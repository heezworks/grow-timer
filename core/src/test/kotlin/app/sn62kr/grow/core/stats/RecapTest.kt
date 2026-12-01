package app.sn62kr.grow.core.stats

import app.sn62kr.grow.core.model.Session
import app.sn62kr.grow.core.model.Source
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecapTest {
    private fun s(act: String, date: String, min: Int) = Session("$act-$date-$min", act, 0, min * 60, date, Source.TIMER, 0, 0)

    @Test fun milestones() {
        assertEquals(1, Milestones.crossed(50 * 60, 70 * 60))
        assertNull(Milestones.crossed(70 * 60, 80 * 60))
        assertEquals(listOf(1, 5), Milestones.between(0, 6 * 3600))
        assertEquals(5, Milestones.crossed(0, 6 * 3600)) // 한 번에 둘을 넘으면 큰 것
        assertEquals(Milestones.Next(5, 3600), Milestones.next(4 * 3600))
        assertEquals(Milestones.Next(1, 3600), Milestones.next(0))
        assertNull(Milestones.next(1000 * 3600))
        assertEquals(listOf(1, 5, 10), Milestones.reached(12 * 3600))
    }

    @Test fun weekRange() {
        val wed = LocalDate.of(2026, 12, 2)
        assertEquals(LocalDate.of(2026, 11, 30) to LocalDate.of(2026, 12, 6), Recap.range(Span.WEEK, wed, DayOfWeek.MONDAY))
        assertEquals(LocalDate.of(2026, 11, 23) to LocalDate.of(2026, 11, 29), Recap.range(Span.WEEK, wed, DayOfWeek.MONDAY, 1))
        assertEquals(LocalDate.of(2026, 11, 29) to LocalDate.of(2026, 12, 5), Recap.range(Span.WEEK, wed, DayOfWeek.SUNDAY))
        assertEquals(LocalDate.of(2026, 11, 1) to LocalDate.of(2026, 11, 30), Recap.range(Span.MONTH, wed, DayOfWeek.MONDAY, 1))
    }

    @Test fun recapCountsOnlyTheRangeButMilestonesUseHistory() {
        val all = listOf(
            s("guitar", "2026-11-10", 50),          // 기간 앞: 50분
            s("guitar", "2026-11-24", 30),          // 이번 주: 누적 80분 → 1시간 넘음
            s("guitar", "2026-11-26", 40),
            s("book", "2026-11-26", 20),
            s("book", "2026-11-30", 600),           // 기간 뒤
        )
        val r = Recap.of(Span.WEEK, LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29), all)
        assertEquals(90 * 60L, r.totalSec)
        assertEquals(2, r.days)
        assertEquals(3, r.sessions)
        assertEquals(listOf("guitar" to 70 * 60L, "book" to 20 * 60L), r.perActivity)
        assertEquals(LocalDate.of(2026, 11, 26) to 60 * 60L, r.bestDay)
        assertEquals(40 * 60, r.longestSec)
        assertEquals(listOf("guitar" to 1), r.milestones)
    }

    @Test fun emptyWeekIsJustEmpty() {
        val r = Recap.of(Span.WEEK, LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29), emptyList())
        assertTrue(r.isEmpty); assertNull(r.bestDay); assertEquals(0, r.longestSec)
    }
}
