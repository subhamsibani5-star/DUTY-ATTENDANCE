package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.data.EmployeeStats
import com.example.ui.components.AttendanceRingGauge
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DutyStatusBadge
import com.example.ui.components.EmployeeAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.DutyTheme

@Composable
fun EmployeeDetailScreen(
    employee: Employee,
    records: List<AttendanceRecord>,
    stats: EmployeeStats,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit,
    onQuickMarkToday: (AttendanceStatus) -> Unit,
) {
    BackHandler { onBack() }

    var showDeleteDialog by remember { mutableStateOf(false) }
    val todayKey = remember { DateUtils.todayKey() }
    val todayRecord = remember(records, todayKey) { records.firstOrNull { it.dateKey == todayKey } }
    val monthlyBreakdown = remember(records) {
        val grouped = records.filter { it.year == 2027L }.groupBy { it.yearMonth }
        (0..11).map { mIdx ->
            val ym = DateUtils.yearMonthFor(2027, mIdx)
            val mRecs = grouped[ym].orEmpty()
            Triple(DateUtils.shortMonthNames[mIdx], mRecs.count { it.isPresent }, mRecs.count { !it.isPresent })
        }
    }

    if (showDeleteDialog) {
        ConfirmActionDialog(
            title = "Delete ${employee.fullName}?",
            message = "This removes the employee profile from your roster. Their permanent past attendance records remain archived safely for audit integrity. Consider using Archive instead if you just want to hide them from daily roll-call.",
            confirmLabel = "Delete Profile",
            isDestructive = true,
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Back & Quick Actions Row
        item(key = "header_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to employees")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("detail_edit_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = DutyTheme.colors.electricBlue)
                    }
                    IconButton(onClick = onToggleArchive, modifier = Modifier.testTag("detail_archive_button")) {
                        Icon(
                            if (employee.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (employee.archived) "Restore employee" else "Archive employee",
                            tint = DutyTheme.colors.gold
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.testTag("detail_delete_button")) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete profile", tint = DutyTheme.colors.dutyOff)
                    }
                }
            }
        }

        // Profile Hero Card
        item(key = "profile_hero") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = DutyTheme.colors.gold.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    EmployeeAvatar(
                        employeeId = employee.id,
                        fullName = employee.fullName,
                        photoData = employee.photoData,
                        size = 76.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = employee.fullName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = employee.employeeCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = DutyTheme.colors.gold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${employee.dutyType.ifBlank { "Staff Member" }} • ${employee.genderEnum.displayLabel}" +
                                if (employee.age > 0L) " • ${employee.age} yrs" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        DutyStatusBadge(status = todayRecord?.statusEnum)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onQuickMarkToday(AttendanceStatus.ON) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DutyTheme.colors.dutyOn,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f).testTag("detail_mark_on_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark ON")
                    }
                    OutlinedButton(
                        onClick = { onQuickMarkToday(AttendanceStatus.OFF) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DutyTheme.colors.dutyOff),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DutyTheme.colors.dutyOff),
                        modifier = Modifier.weight(1f).testTag("detail_mark_off_button")
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark OFF")
                    }
                }
            }
        }

        // Permanent Attendance Summary
        item(key = "stats_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = DutyTheme.colors.electricBlue.copy(alpha = 0.35f)
            ) {
                Text("Individual Attendance Summary", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AttendanceRingGauge(
                        percentage = stats.percentage,
                        size = 90.dp,
                        strokeWidth = 9.dp,
                        label = "All-Time",
                        textColor = MaterialTheme.colorScheme.onSurface,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatLine("Total Duty Days (ON)", "${stats.presentDays}", DutyTheme.colors.dutyOn)
                        StatLine("Total Absent Days (OFF)", "${stats.absentDays}", DutyTheme.colors.dutyOff)
                        StatLine("Current Month ON", "${stats.currentMonthPresent}", DutyTheme.colors.gold)
                        StatLine("Current Month OFF", "${stats.currentMonthAbsent}", MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // 2027 Monthly Mini Grid
        item(key = "monthly_2027") {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
                Text("2027 Monthly Breakdown", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    monthlyBreakdown.chunked(4).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { (month, onCount, offCount) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(month, style = MaterialTheme.typography.labelSmall, color = DutyTheme.colors.gold)
                                        Text(
                                            text = "$onCount / $offCount",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personal Details Card
        item(key = "personal_info") {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
                Text("Profile Details", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                DetailRow(Icons.Rounded.Phone, "Mobile", employee.mobile.ifBlank { "Not set" })
                DetailRow(Icons.Rounded.Email, "Email", employee.email.ifBlank { "Not set" })
                DetailRow(Icons.Rounded.Home, "Address", employee.address.ifBlank { "Not set" })
                DetailRow(Icons.Rounded.CalendarMonth, "Date of Birth", employee.dateOfBirth.ifBlank { "Not set" })
                DetailRow(Icons.Rounded.CalendarMonth, "Joining Date", employee.joiningDate.ifBlank { "Not set" })
                if (employee.notes.isNotBlank()) {
                    DetailRow(Icons.Rounded.Notes, "Notes", employee.notes)
                }
            }
        }

        // Date-wise Attendance History
        item(key = "history_title") {
            Text(
                text = "Date-wise History (${records.size} records)",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (records.isEmpty()) {
            item(key = "no_emp_history") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No attendance records logged for ${employee.fullName} yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(records, key = { it.id }) { rec ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DateUtils.formatDisplayFull(rec.dateKey),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Marked ${rec.markedTimeLabel}" +
                                    if (rec.revisionCount > 1L) " • Edited ${rec.revisionCount - 1}x" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (rec.note.isNotBlank()) {
                                Text(
                                    text = rec.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DutyTheme.colors.electricBlue
                                )
                            }
                        }
                        DutyStatusBadge(status = rec.statusEnum)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun StatLine(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(color = color, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = DutyTheme.colors.gold, modifier = Modifier.size(18.dp).padding(top = 2.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
