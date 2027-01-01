package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.ui.components.DutyStatusBadge
import com.example.ui.components.EmployeeAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.LegendDot
import com.example.ui.theme.DutyTheme

@Composable
fun Calendar2027Screen(
    monthIndex: Int,
    selectedDateKey: String,
    employees: List<Employee>,
    attendanceByDate: Map<String, Map<String, AttendanceRecord>>,
    customHolidays: Set<String>,
    onChangeMonth: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onToggleHoliday: (String) -> Unit,
    onOpenDailyForDate: (String) -> Unit,
) {
    var filterEmployeeId by remember { mutableStateOf<String?>(null) }
    var showEmployeeMenu by remember { mutableStateOf(false) }

    val employeeMap = remember(employees) { employees.associateBy { it.id } }
    val selectedFilterEmployee = filterEmployeeId?.let { employeeMap[it] }
    val todayKey = remember { DateUtils.todayKey() }
    val gridCells = remember(monthIndex) { DateUtils.buildMonthGrid(2027, monthIndex) }
    val dayRecordsMap = attendanceByDate[selectedDateKey].orEmpty()
    val holidayLabel = remember(selectedDateKey, customHolidays) {
        DateUtils.holidayLabel(selectedDateKey, customHolidays)
    }
    val isBuiltInHoliday = selectedDateKey in DateUtils.builtInHolidays2027

    val filteredDayRecords = remember(dayRecordsMap, filterEmployeeId) {
        val list = if (filterEmployeeId != null) {
            listOfNotNull(dayRecordsMap[filterEmployeeId])
        } else {
            dayRecordsMap.values.sortedBy { it.employeeCode }
        }
        list
    }
    val dayPresent = remember(filteredDayRecords) { filteredDayRecords.count { it.isPresent } }
    val dayAbsent = remember(filteredDayRecords) { filteredDayRecords.count { !it.isPresent } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Month Selector Pills (Jan–Dec 2027)
        item(key = "month_pills") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(DateUtils.shortMonthNames) { idx, label ->
                    val isSelected = idx == monthIndex
                    FilterChip(
                        selected = isSelected,
                        onClick = { onChangeMonth(idx) },
                        label = { Text(label, maxLines = 1, softWrap = false) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DutyTheme.colors.goldContainer,
                            selectedLabelColor = DutyTheme.colors.gold
                        ),
                        modifier = Modifier.testTag("calendar_month_$idx")
                    )
                }
            }
        }

        // Individual Employee Calendar Filter
        item(key = "emp_filter") {
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showEmployeeMenu = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("calendar_employee_filter")
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = selectedFilterEmployee?.let { "${it.fullName} (${it.employeeCode})" }
                            ?: "Viewing: All Employees (Tap to filter 1 person)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start
                    )
                }
                DropdownMenu(
                    expanded = showEmployeeMenu,
                    onDismissRequest = { showEmployeeMenu = false },
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    DropdownMenuItem(
                        text = { Text("All Employees") },
                        onClick = {
                            filterEmployeeId = null
                            showEmployeeMenu = false
                        }
                    )
                    employees.forEach { emp ->
                        DropdownMenuItem(
                            text = { Text("${emp.fullName} (${emp.employeeCode})") },
                            onClick = {
                                filterEmployeeId = emp.id
                                showEmployeeMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Main Calendar Grid Card
        item(key = "calendar_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = DutyTheme.colors.gold.copy(alpha = 0.35f),
                contentPadding = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onChangeMonth((monthIndex - 1).coerceAtLeast(0)) },
                        enabled = monthIndex > 0,
                        modifier = Modifier.testTag("calendar_prev_month")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = DateUtils.formatMonthYear(2027, monthIndex),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { onChangeMonth((monthIndex + 1).coerceAtMost(11)) },
                        enabled = monthIndex < 11,
                        modifier = Modifier.testTag("calendar_next_month")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    DateUtils.weekdayHeaders.forEachIndexed { idx, day ->
                        val isWk = idx == 0 || idx == 6
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isWk) DutyTheme.colors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                        )
                    }
                }

                // Week rows
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    gridCells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { cell ->
                                if (cell.dayNumber == null || cell.dateKey == null) {
                                    Box(modifier = Modifier.weight(1f).aspectRatio(0.95f))
                                } else {
                                    val key = cell.dateKey
                                    val isSelected = key == selectedDateKey
                                    val isToday = key == todayKey
                                    val hol = DateUtils.holidayLabel(key, customHolidays)
                                    val recs = attendanceByDate[key].orEmpty()
                                    val hasOn: Boolean
                                    val hasOff: Boolean
                                    if (filterEmployeeId != null) {
                                        val r = recs[filterEmployeeId]
                                        hasOn = r?.statusEnum == AttendanceStatus.ON
                                        hasOff = r?.statusEnum == AttendanceStatus.OFF
                                    } else {
                                        hasOn = recs.values.any { it.isPresent }
                                        hasOff = recs.values.any { !it.isPresent }
                                    }

                                    val cellBg = when {
                                        isSelected -> DutyTheme.colors.electricBlue.copy(alpha = 0.25f)
                                        hol != null -> DutyTheme.colors.holiday.copy(alpha = 0.16f)
                                        cell.isWeekend -> DutyTheme.colors.weekendBg
                                        else -> Color.Transparent
                                    }
                                    val cellBorder = when {
                                        isSelected -> DutyTheme.colors.gold
                                        isToday -> DutyTheme.colors.electricBlue
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.95f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellBg)
                                            .border(
                                                width = if (isSelected || isToday) 1.5.dp else 0.7.dp,
                                                color = cellBorder,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSelectDate(key) }
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = cell.dayNumber.toString(),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                    color = when {
                                                        isSelected -> DutyTheme.colors.gold
                                                        hol != null -> DutyTheme.colors.holiday
                                                        cell.isWeekend -> DutyTheme.colors.warning
                                                        else -> MaterialTheme.colorScheme.onSurface
                                                    }
                                                ),
                                                maxLines = 1
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                if (hasOn) {
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(DutyTheme.colors.dutyOn))
                                                }
                                                if (hasOff) {
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(DutyTheme.colors.dutyOff))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LegendDot(DutyTheme.colors.dutyOn, "ON")
                    LegendDot(DutyTheme.colors.dutyOff, "OFF")
                    LegendDot(DutyTheme.colors.warning, "Weekend")
                    LegendDot(DutyTheme.colors.holiday, "Holiday")
                }
            }
        }

        // Selected Date Detailed Summary Card
        item(key = "selected_date_header") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = DutyTheme.colors.electricBlue.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateUtils.formatDisplayWithWeekday(selectedDateKey),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "$dayPresent ON (Present)  •  $dayAbsent OFF (Absent)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (holidayLabel != null) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Celebration, contentDescription = null, tint = DutyTheme.colors.holiday, modifier = Modifier.size(14.dp))
                                Text(holidayLabel, style = MaterialTheme.typography.labelSmall, color = DutyTheme.colors.holiday)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onOpenDailyForDate(selectedDateKey) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("calendar_mark_date_button")
                    ) {
                        Icon(Icons.Rounded.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark / Edit Date", maxLines = 1, softWrap = false)
                    }
                    if (!isBuiltInHoliday) {
                        OutlinedButton(
                            onClick = { onToggleHoliday(selectedDateKey) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DutyTheme.colors.holiday.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("calendar_toggle_holiday")
                        ) {
                            Icon(Icons.Rounded.Celebration, contentDescription = null, tint = DutyTheme.colors.holiday, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (selectedDateKey in customHolidays) "Unset Holiday" else "Set Holiday",
                                color = DutyTheme.colors.holiday,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        if (filteredDayRecords.isEmpty()) {
            item(key = "no_date_records") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No attendance marked for ${DateUtils.formatDisplayShort(selectedDateKey)}. Tap 'Mark / Edit Date' above to record duty status.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredDayRecords, key = { it.id }) { rec ->
                val emp = employeeMap[rec.employeeId]
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmployeeAvatar(
                            employeeId = rec.employeeId,
                            fullName = emp?.fullName ?: rec.employeeName,
                            photoData = emp?.photoData.orEmpty(),
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = emp?.fullName ?: rec.employeeName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${rec.employeeCode} • ${rec.markedTimeLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DutyStatusBadge(status = rec.statusEnum)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
