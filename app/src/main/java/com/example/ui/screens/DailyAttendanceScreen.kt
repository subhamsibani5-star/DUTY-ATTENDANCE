package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.ui.components.EmployeeAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.DutyTheme

@Composable
fun DailyAttendanceScreen(
    selectedDateKey: String,
    employees: List<Employee>,
    attendanceByDate: Map<String, Map<String, AttendanceRecord>>,
    customHolidays: Set<String>,
    onShiftDate: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onMark: (Employee, AttendanceStatus, String, String) -> Unit,
    onMarkAllPresent: () -> Unit,
    onAddEmployee: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var correctionTarget by remember { mutableStateOf<Pair<Employee, AttendanceStatus>?>(null) }
    var correctionReason by remember { mutableStateOf("") }

    val activeEmployees by remember(employees) {
        derivedStateOf { employees.filter { !it.archived } }
    }
    val dateMap = attendanceByDate[selectedDateKey].orEmpty()
    val holidayLabel = remember(selectedDateKey, customHolidays) {
        DateUtils.holidayLabel(selectedDateKey, customHolidays)
    }
    val isToday = selectedDateKey == DateUtils.todayKey()

    val presentCount = remember(activeEmployees, dateMap) {
        activeEmployees.count { dateMap[it.id]?.statusEnum == AttendanceStatus.ON }
    }
    val absentCount = remember(activeEmployees, dateMap) {
        activeEmployees.count { dateMap[it.id]?.statusEnum == AttendanceStatus.OFF }
    }
    val markedTotal = presentCount + absentCount
    val pct = DateUtils.percent(presentCount, markedTotal)

    val filtered by remember(activeEmployees, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) activeEmployees
            else activeEmployees.filter {
                it.fullName.lowercase().contains(q) ||
                    it.employeeCode.lowercase().contains(q) ||
                    it.dutyType.lowercase().contains(q)
            }
        }
    }

    correctionTarget?.let { (emp, newStatus) ->
        AlertDialog(
            onDismissRequest = { correctionTarget = null },
            icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = DutyTheme.colors.gold) },
            title = { Text("Log Attendance Correction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Updating ${emp.fullName} on ${DateUtils.formatDisplayShort(selectedDateKey)} to ${if (newStatus == AttendanceStatus.ON) "ON (Present)" else "OFF (Absent)"}. The previous record will be kept in the permanent edit history.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = correctionReason,
                        onValueChange = { correctionReason = it.take(300) },
                        label = { Text("Reason / Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMark(emp, newStatus, correctionReason, correctionReason.ifBlank { "Manual correction" })
                        correctionReason = ""
                        correctionTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (newStatus == AttendanceStatus.ON) DutyTheme.colors.dutyOn else DutyTheme.colors.dutyOff
                    )
                ) {
                    Text("Save Correction")
                }
            },
            dismissButton = {
                TextButton(onClick = { correctionTarget = null }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Date Header & Live Summary Card
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            borderColor = DutyTheme.colors.gold.copy(alpha = 0.4f),
            contentPadding = 12.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onShiftDate(-1) },
                    modifier = Modifier.testTag("daily_prev_date")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .let { mod -> if (!isToday) mod.clickable { onJumpToday() } else mod }
                ) {
                    Text(
                        text = DateUtils.formatDisplayWithWeekday(selectedDateKey),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isToday) {
                            Text("TODAY", style = MaterialTheme.typography.labelSmall, color = DutyTheme.colors.gold)
                        } else {
                            Text(
                                text = "Tap for Today",
                                style = MaterialTheme.typography.labelSmall,
                                color = DutyTheme.colors.electricBlue
                            )
                        }
                        if (holidayLabel != null) {
                            Text("• $holidayLabel", style = MaterialTheme.typography.labelSmall, color = DutyTheme.colors.holiday)
                        } else if (DateUtils.isWeekend(selectedDateKey)) {
                            Text("• Weekend", style = MaterialTheme.typography.labelSmall, color = DutyTheme.colors.warning)
                        }
                    }
                }
                IconButton(
                    onClick = { onShiftDate(1) },
                    modifier = Modifier.testTag("daily_next_date")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                }
            }

            if (!isToday) {
                TextButton(onClick = onJumpToday, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Jump Back to Today", style = MaterialTheme.typography.labelSmall)
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryBadge("ON", presentCount.toString(), DutyTheme.colors.dutyOn, Modifier.weight(1f))
                SummaryBadge("OFF", absentCount.toString(), DutyTheme.colors.dutyOff, Modifier.weight(1f))
                SummaryBadge("UNMARKED", (activeEmployees.size - markedTotal).coerceAtLeast(0).toString(), MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                SummaryBadge("RATE", DateUtils.formatPercent(pct), DutyTheme.colors.gold, Modifier.weight(1f))
            }
        }

        // Search & Bulk Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter employees…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("daily_search_input")
            )
            OutlinedButton(
                onClick = onMarkAllPresent,
                enabled = activeEmployees.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                border = BorderStroke(1.dp, DutyTheme.colors.dutyOn.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DutyTheme.colors.dutyOn),
                modifier = Modifier.testTag("mark_all_present_button")
            ) {
                Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all unmarked present", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("All ON", maxLines = 1, softWrap = false)
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (activeEmployees.isEmpty()) "No active employees to mark." else "No matching employees.",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                if (activeEmployees.isEmpty()) {
                    Button(onClick = onAddEmployee) { Text("Add Employee") }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = filtered,
                    key = { it.id },
                    contentType = { "attendance_row" }
                ) { emp ->
                    val existing = dateMap[emp.id]
                    val currentStatus = existing?.statusEnum
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().testTag("daily_row_${emp.id}"),
                        borderColor = when (currentStatus) {
                            AttendanceStatus.ON -> DutyTheme.colors.dutyOn.copy(alpha = 0.45f)
                            AttendanceStatus.OFF -> DutyTheme.colors.dutyOff.copy(alpha = 0.45f)
                            null -> MaterialTheme.colorScheme.outlineVariant
                        },
                        contentPadding = 12.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EmployeeAvatar(
                                employeeId = emp.id,
                                fullName = emp.fullName,
                                photoData = emp.photoData,
                                size = 44.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = emp.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(emp.employeeCode)
                                        if (existing != null) {
                                            append(" • ")
                                            append(existing.markedTimeLabel)
                                            if (existing.revisionCount > 1L) append(" (v${existing.revisionCount})")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // One-click ON button
                            val isOn = currentStatus == AttendanceStatus.ON
                            Surface(
                                onClick = {
                                    if (existing != null && !isOn) {
                                        correctionTarget = emp to AttendanceStatus.ON
                                    } else if (!isOn) {
                                        onMark(emp, AttendanceStatus.ON, "", "Initial mark")
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isOn) DutyTheme.colors.dutyOn else DutyTheme.colors.dutyOnContainer,
                                border = BorderStroke(1.dp, DutyTheme.colors.dutyOn.copy(alpha = 0.6f)),
                                modifier = Modifier.height(48.dp).testTag("mark_on_${emp.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Mark ${emp.fullName} present",
                                        tint = if (isOn) Color.White else DutyTheme.colors.dutyOn,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "ON",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOn) Color.White else DutyTheme.colors.dutyOn
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // One-click OFF button
                            val isOff = currentStatus == AttendanceStatus.OFF
                            Surface(
                                onClick = {
                                    if (existing != null && !isOff) {
                                        correctionTarget = emp to AttendanceStatus.OFF
                                    } else if (!isOff) {
                                        onMark(emp, AttendanceStatus.OFF, "", "Initial mark")
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isOff) DutyTheme.colors.dutyOff else DutyTheme.colors.dutyOffContainer,
                                border = BorderStroke(1.dp, DutyTheme.colors.dutyOff.copy(alpha = 0.6f)),
                                modifier = Modifier.height(48.dp).testTag("mark_off_${emp.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Cancel,
                                        contentDescription = "Mark ${emp.fullName} absent",
                                        tint = if (isOff) Color.White else DutyTheme.colors.dutyOff,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "OFF",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOff) Color.White else DutyTheme.colors.dutyOff
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBadge(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(color = color, fontWeight = FontWeight.Bold), maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
