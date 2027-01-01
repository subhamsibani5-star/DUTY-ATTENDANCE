package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val yearMonthFormat get() = SimpleDateFormat("yyyy-MM", Locale.US)
    private val displayFullFormat get() = SimpleDateFormat("dd MMMM yyyy", Locale.US)
    private val displayShortFormat get() = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val displayDayFormat get() = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.US)
    private val timeFormat get() = SimpleDateFormat("hh:mm a", Locale.US)
    private val timestampLabelFormat get() = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)

    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val shortMonthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    val weekdayHeaders = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    // Curated public holidays for 2027 (user can also toggle custom holidays in Settings or Calendar)
    val builtInHolidays2027: Map<String, String> = mapOf(
        "2027-01-01" to "New Year's Day",
        "2027-01-26" to "Republic Day",
        "2027-03-22" to "Holi Festival",
        "2027-03-26" to "Good Friday",
        "2027-05-01" to "Labour Day",
        "2027-08-15" to "Independence Day",
        "2027-10-02" to "Gandhi Jayanti",
        "2027-10-29" to "Diwali",
        "2027-12-25" to "Christmas Day"
    )

    fun todayKey(): String = isoFormat.format(Date())

    fun currentYearMonth(): String = yearMonthFormat.format(Date())

    fun currentTimeLabel(): String = timeFormat.format(Date())

    fun currentTimestampLabel(): String = timestampLabelFormat.format(Date())

    fun yearMonthOf(dateKey: String): String =
        if (dateKey.length >= 7) dateKey.substring(0, 7) else "2027-01"

    fun yearOf(dateKey: String): Int =
        dateKey.take(4).toIntOrNull() ?: 2027

    fun monthIndexOf(dateKey: String): Int =
        (dateKey.substringOrNull(5, 7)?.toIntOrNull() ?: 1).coerceIn(1, 12) - 1

    fun dateKeyFor(year: Int, monthZeroBased: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)

    fun yearMonthFor(year: Int, monthZeroBased: Int): String =
        String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)

    fun parseDate(dateKey: String): Date? = try {
        isoFormat.parse(dateKey)
    } catch (_: Exception) {
        null
    }

    fun formatDisplayFull(dateKey: String): String {
        val date = parseDate(dateKey) ?: return dateKey
        return displayFullFormat.format(date)
    }

    fun formatDisplayShort(dateKey: String): String {
        val date = parseDate(dateKey) ?: return dateKey
        return displayShortFormat.format(date)
    }

    fun formatDisplayWithWeekday(dateKey: String): String {
        val date = parseDate(dateKey) ?: return dateKey
        return displayDayFormat.format(date)
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val name = monthNames.getOrElse(monthZeroBased.coerceIn(0, 11)) { "January" }
        return "$name $year"
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val date = parseDate(dateKey) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = date
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return isoFormat.format(cal.time)
    }

    fun isWeekend(year: Int, monthZeroBased: Int, day: Int): Boolean {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
    }

    fun isWeekend(dateKey: String): Boolean {
        val date = parseDate(dateKey) ?: return false
        val cal = Calendar.getInstance().apply { time = date }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
    }

    fun holidayLabel(dateKey: String, customHolidays: Set<String>): String? {
        return builtInHolidays2027[dateKey]
            ?: if (dateKey in customHolidays) "Custom Holiday" else null
    }

    data class CalendarDayCell(
        val dayNumber: Int?, // null for leading/trailing grid padding
        val dateKey: String?,
        val isWeekend: Boolean = false,
    )

    fun buildMonthGrid(year: Int, monthZeroBased: Int): List<CalendarDayCell> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val cells = mutableListOf<CalendarDayCell>()
        repeat(firstDayOffset) {
            cells.add(CalendarDayCell(null, null))
        }
        for (day in 1..daysInMonth) {
            val key = dateKeyFor(year, monthZeroBased, day)
            cells.add(CalendarDayCell(day, key, isWeekend(year, monthZeroBased, day)))
        }
        while (cells.size % 7 != 0) {
            cells.add(CalendarDayCell(null, null))
        }
        return cells
    }

    fun calculateAgeFromDob(dobKey: String): Int? {
        val dobDate = parseDate(dobKey) ?: return null
        val dob = Calendar.getInstance().apply { time = dobDate }
        val today = Calendar.getInstance()
        var age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
        if (today.get(Calendar.DAY_OF_YEAR) < dob.get(Calendar.DAY_OF_YEAR)) {
            age--
        }
        return age.takeIf { it in 0..120 }
    }

    fun formatEmployeeCode(sequence: Long): String =
        String.format(Locale.US, "DA-2027-%04d", sequence.coerceAtLeast(1L))

    fun percent(part: Int, total: Int): Float =
        if (total <= 0) 0f else (part.toFloat() / total.toFloat() * 100f).coerceIn(0f, 100f)

    fun formatPercent(value: Float): String =
        String.format(Locale.US, "%.1f%%", value)

    private fun String.substringOrNull(start: Int, end: Int): String? =
        if (length >= end && start >= 0 && start <= end) substring(start, end) else null
}
