package com.archive2027.domain

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.*
import org.junit.Test

class CalendarTest {
    @Test fun monthGridRetainsEveryLeapDayInOrder() {
        val month = YearMonth.of(2028, 2)
        val grid = monthGrid(month)
        assertEquals(0, grid.size % 7)
        assertEquals(2, grid.indexOf(month.atDay(1)))
        assertEquals((1..29).map(month::atDay), grid.filterNotNull())
    }

    @Test fun periodBoundariesCoverQuarterAndWeekCrossingYears() {
        val day = LocalDate.of(2027, 1, 1)
        assertEquals(LocalDate.of(2026, 12, 28), Horizon.WEEK.starts(day))
        assertEquals(LocalDate.of(2027, 1, 3), Horizon.WEEK.ends(Horizon.WEEK.starts(day)))
        assertEquals(LocalDate.of(2027, 3, 31), Horizon.QUARTER.ends(Horizon.QUARTER.starts(day)))
    }

    @Test fun attendanceKeepsPastCompletionsWhenCheckpointRetires() {
        val date = LocalDate.of(2027, 6, 1)
        val goal = Goal("goal", "Read", "Personal", Horizon.MONTH, date, date.plusDays(29))
        val item = Checkpoint("item", goal.id, "Read a chapter", date, date.plusDays(2))
        val data = Archive(goals = listOf(goal), checkpoints = listOf(item),
            completions = setOf(Completion(item.id, date)))
        assertEquals(Attendance(1, 2), data.attendance(date, date.plusDays(3)))
        assertEquals(1, data.streak(date.plusDays(1)))
        assertFalse(Attendance(0, 0).atLeast(100))
        assertFalse(Attendance(2, 3).atLeast(67))
        assertTrue(Attendance(2, 3).atLeast(66))
    }
}
