package com.example

import com.example.data.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DutyAttendanceLogicTest {

    @Test
    fun calendar2027_hasAll12MonthsWithValidDayCounts() {
        val expectedDays = listOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        expectedDays.forEachIndexed { monthIdx, expectedCount ->
            val grid = DateUtils.buildMonthGrid(2027, monthIdx)
            val realDays = grid.filter { it.dayNumber != null }
            assertEquals("Month $monthIdx should have $expectedCount days", expectedCount, realDays.size)
            assertEquals("Grid size should be multiple of 7", 0, grid.size % 7)
            assertEquals(DateUtils.dateKeyFor(2027, monthIdx, 1), realDays.first().dateKey)
            assertEquals(DateUtils.dateKeyFor(2027, monthIdx, expectedCount), realDays.last().dateKey)
        }
    }

    @Test
    fun calendar2027_jan1AndWeekendsAreAccurate() {
        // Jan 1, 2027 is Friday (offset 5 from Sunday)
        val janGrid = DateUtils.buildMonthGrid(2027, 0)
        assertEquals(5, janGrid.indexOfFirst { it.dayNumber == 1 })
        assertFalse(DateUtils.isWeekend("2027-01-01"))
        assertTrue(DateUtils.isWeekend("2027-01-02")) // Saturday
        assertTrue(DateUtils.isWeekend("2027-01-03")) // Sunday
    }

    @Test
    fun employeeCode_formatsWithZeroPadding() {
        assertEquals("DA-2027-0001", DateUtils.formatEmployeeCode(1))
        assertEquals("DA-2027-0042", DateUtils.formatEmployeeCode(42))
        assertEquals("DA-2027-1050", DateUtils.formatEmployeeCode(1050))
    }

    @Test
    fun holidays_detectBuiltInAndCustom() {
        assertNotNull(DateUtils.holidayLabel("2027-01-01", emptySet()))
        assertNotNull(DateUtils.holidayLabel("2027-12-25", emptySet()))
        assertEquals("Custom Holiday", DateUtils.holidayLabel("2027-07-07", setOf("2027-07-07")))
    }

    @Test
    fun percent_handlesZeroAndBounds() {
        assertEquals(0f, DateUtils.percent(0, 0), 0.001f)
        assertEquals(50f, DateUtils.percent(5, 10), 0.001f)
        assertEquals(100f, DateUtils.percent(10, 10), 0.001f)
        assertEquals("75.0%", DateUtils.formatPercent(75f))
    }

    @Test
    fun dateShifting_crossesMonthBoundariesProperly() {
        assertEquals("2027-02-01", DateUtils.shiftDateKey("2027-01-31", 1))
        assertEquals("2027-01-31", DateUtils.shiftDateKey("2027-02-01", -1))
    }
}
