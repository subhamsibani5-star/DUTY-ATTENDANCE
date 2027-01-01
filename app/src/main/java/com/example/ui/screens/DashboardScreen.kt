package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSection
import com.example.data.AttendanceRecord
import com.example.data.DashboardStats
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.ui.components.AttendanceRingGauge
import com.example.ui.components.DutyStatusBadge
import com.example.ui.components.EmployeeAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.YearlyAttendanceBarChart
import com.example.ui.theme.DutyTheme
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    organizationName: String,
    stats: DashboardStats,
    employees: List<Employee>,
    recentRecords: List<AttendanceRecord>,
    onNavigate: (AppSection) -> Unit,
    onAddEmployee: () -> Unit,
    onOpenEmployee: (String) -> Unit,
    onJumpToCalendarMonth: (Int) -> Unit,
) {
    var currentTimeLabel by remember { mutableStateOf(DateUtils.currentTimeLabel()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeLabel = DateUtils.currentTimeLabel()
            delay(30_000L)
        }
    }

    val employeeMap = remember(employees) { employees.associateBy { it.id } }
    val todayKey = remember { DateUtils.todayKey() }
    val currentMonthName = remember {
        DateUtils.monthNames.getOrElse(DateUtils.monthIndexOf(todayKey)) { "January" }
    }
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_auth_hero_1798801362833) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Command Banner
        item(key = "hero") {
            AnimatedVisibility(visible = true, enter = fadeIn()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(DutyTheme.colors.heroStart, DutyTheme.colors.heroEnd)
                            )
                        )
                ) {
                    AsyncImage(
                        model = R.drawable.img_auth_hero_1798801362833,
                        contentDescription = "Dashboard hero backdrop",
                        placeholder = previewHero,
                        error = previewHero,
                        contentScale = ContentScale.Crop,
                        alpha = 0.28f,
                        modifier = Modifier.matchParentSize()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = organizationName.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = DutyTheme.colors.goldBright,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = DateUtils.formatDisplayWithWeekday(todayKey),
                                style = MaterialTheme.typography.titleLarge.copy(color = Color.White),
                                maxLines = 2
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Live clock • $currentTimeLabel",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = { onNavigate(AppSection.DAILY_ATTENDANCE) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DutyTheme.colors.goldBright,
                                    contentColor = Color(0xFF070D19)
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("dashboard_mark_today_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HowToReg,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Mark Today's Duty", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        AttendanceRingGauge(
                            percentage = stats.todayPercentage,
                            size = 102.dp,
                            strokeWidth = 10.dp,
                            label = "Present",
                            accentColor = DutyTheme.colors.dutyOn
                        )
                    }
                }
            }
        }

        // 4 Primary KPI Metrics (2x2 Grid)
        item(key = "kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "Total Employees",
                        value = stats.totalEmployees.toString(),
                        subtitle = if (stats.archivedEmployees > 0) "${stats.archivedEmployees} archived" else "Active roster",
                        icon = Icons.Rounded.Groups,
                        accentColor = DutyTheme.colors.electricBlue,
                        modifier = Modifier.weight(1f).testTag("kpi_employees_card"),
                        onClick = { onNavigate(AppSection.EMPLOYEES) }
                    )
                    KpiMetricCard(
                        title = "Present Today",
                        value = stats.todayPresent.toString(),
                        subtitle = "${stats.todayUnmarked} unmarked",
                        icon = Icons.Rounded.CheckCircle,
                        accentColor = DutyTheme.colors.dutyOn,
                        modifier = Modifier.weight(1f).testTag("kpi_present_card"),
                        onClick = { onNavigate(AppSection.DAILY_ATTENDANCE) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "Absent Today",
                        value = stats.todayAbsent.toString(),
                        subtitle = "OFF / No Duty",
                        icon = Icons.Rounded.Cancel,
                        accentColor = DutyTheme.colors.dutyOff,
                        modifier = Modifier.weight(1f).testTag("kpi_absent_card"),
                        onClick = { onNavigate(AppSection.DAILY_ATTENDANCE) }
                    )
                    KpiMetricCard(
                        title = "Attendance Rate",
                        value = DateUtils.formatPercent(stats.todayPercentage),
                        subtitle = "$currentMonthName: ${DateUtils.formatPercent(stats.monthPercentage)}",
                        icon = Icons.Rounded.TrendingUp,
                        accentColor = DutyTheme.colors.gold,
                        modifier = Modifier.weight(1f).testTag("kpi_rate_card"),
                        onClick = { onNavigate(AppSection.REPORTS) }
                    )
                }
            }
        }

        // Quick Actions Strip
        item(key = "quick_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionChip(
                    label = "Add Staff",
                    icon = Icons.Rounded.PersonAdd,
                    accent = DutyTheme.colors.gold,
                    modifier = Modifier.weight(1f).testTag("quick_add_employee"),
                    onClick = onAddEmployee
                )
                QuickActionChip(
                    label = "2027 Cal",
                    icon = Icons.Rounded.CalendarMonth,
                    accent = DutyTheme.colors.electricBlue,
                    modifier = Modifier.weight(1f).testTag("quick_calendar"),
                    onClick = { onNavigate(AppSection.CALENDAR_2027) }
                )
                QuickActionChip(
                    label = "Reports",
                    icon = Icons.Rounded.Assessment,
                    accent = DutyTheme.colors.dutyOn,
                    modifier = Modifier.weight(1f).testTag("quick_reports"),
                    onClick = { onNavigate(AppSection.REPORTS) }
                )
            }
        }

        // Current Month & Yearly Summary
        item(key = "summaries") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = DutyTheme.colors.electricBlue.copy(alpha = 0.28f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "2027 Attendance Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap any month bar letter to open its calendar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DutyTheme.colors.goldContainer
                    ) {
                        Text(
                            text = "Year ${DateUtils.formatPercent(stats.yearPercentage)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DutyTheme.colors.gold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryMiniPill(
                        label = currentMonthName,
                        present = stats.monthPresent,
                        absent = stats.monthAbsent,
                        pct = stats.monthPercentage,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMiniPill(
                        label = "Full Year 2027",
                        present = stats.yearPresent,
                        absent = stats.yearAbsent,
                        pct = stats.yearPercentage,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(16.dp))
                YearlyAttendanceBarChart(
                    monthly = stats.monthlyBreakdown,
                    onMonthClick = { monthIdx -> onJumpToCalendarMonth(monthIdx) }
                )
            }
        }

        // Empty Roster Onboarding Card (shown only when owner hasn't added any employee yet)
        if (employees.isEmpty()) {
            item(key = "empty_onboarding") {
                val emptyPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_roster_1798801362800) else null
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = DutyTheme.colors.gold.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_roster_1798801362800,
                            contentDescription = "Add your first employee profile",
                            placeholder = emptyPreview,
                            error = emptyPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Build Your Private Roster",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "No sample data is stored. Add your first employee with photo & auto-generated DA-2027 ID to begin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onAddEmployee,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("empty_dashboard_add_employee")
                            ) {
                                Text("Add First Employee")
                            }
                        }
                    }
                }
            }
        }

        // Recent Attendance Activity
        item(key = "recent_header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Attendance Activity",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = { onNavigate(AppSection.HISTORY) }) {
                    Text("View All")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (recentRecords.isEmpty()) {
            item(key = "no_activity") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No attendance records saved yet. Once you mark employees ON or OFF, every entry will appear permanently here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(recentRecords.take(8), key = { it.id }) { rec ->
                val emp = employeeMap[rec.employeeId]
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    contentPadding = 12.dp,
                    onClick = { if (emp != null) onOpenEmployee(emp.id) else onNavigate(AppSection.HISTORY) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${DateUtils.formatDisplayShort(rec.dateKey)} • ${rec.markedTimeLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        DutyStatusBadge(status = rec.statusEnum)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.height(52.dp),
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = DutyTheme.colors.glassSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryMiniPill(
    label: String,
    present: Int,
    absent: Int,
    pct: Float,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = DateUtils.formatPercent(pct),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$present ON  •  $absent OFF",
                style = MaterialTheme.typography.bodySmall,
                color = DutyTheme.colors.dutyOn
            )
        }
    }
}
