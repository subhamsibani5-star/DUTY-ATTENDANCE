package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.data.ReportExporter
import com.example.ui.components.GlassCard
import com.example.ui.theme.DutyTheme
import kotlinx.coroutines.launch

private enum class ReportScope(val label: String) {
    MONTHLY("Monthly"),
    YEARLY("Yearly 2027"),
    INDIVIDUAL("Individual"),
}

@Composable
fun ReportsScreen(
    organizationName: String,
    employees: List<Employee>,
    attendanceRecords: List<AttendanceRecord>,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var reportScope by remember { mutableStateOf(ReportScope.MONTHLY) }
    var selectedMonthIdx by remember { mutableIntStateOf(DateUtils.monthIndexOf(DateUtils.todayKey())) }
    var selectedEmployeeId by remember { mutableStateOf(employees.firstOrNull()?.id) }
    var showEmpDropdown by remember { mutableStateOf(false) }
    var showMonthDropdown by remember { mutableStateOf(false) }

    val activeEmployee = remember(employees, selectedEmployeeId) {
        employees.firstOrNull { it.id == selectedEmployeeId } ?: employees.firstOrNull()
    }
    val selectedYearMonth = DateUtils.yearMonthFor(2027, selectedMonthIdx)

    val reportData = remember(reportScope, selectedYearMonth, activeEmployee?.id, attendanceRecords, employees) {
        when (reportScope) {
            ReportScope.MONTHLY -> {
                val filtered = attendanceRecords.filter { it.yearMonth == selectedYearMonth }
                val present = filtered.count { it.isPresent }
                val absent = filtered.size - present
                ReportPayload(
                    title = "$organizationName — Monthly Report",
                    subtitle = "${DateUtils.monthNames[selectedMonthIdx]} 2027",
                    summary = listOf(
                        "Total Marks" to filtered.size.toString(),
                        "ON (Present)" to present.toString(),
                        "OFF (Absent)" to absent.toString(),
                        "Rate" to DateUtils.formatPercent(DateUtils.percent(present, filtered.size))
                    ),
                    headers = listOf("Date", "ID", "Employee", "Status", "Time"),
                    weights = listOf(1.1f, 1.15f, 1.7f, 0.7f, 0.9f),
                    rows = filtered.map { listOf(it.dateKey, it.employeeCode, it.employeeName, it.status, it.markedTimeLabel) }
                )
            }
            ReportScope.YEARLY -> {
                val yearly = attendanceRecords.filter { it.year == 2027L }
                val present = yearly.count { it.isPresent }
                val absent = yearly.size - present
                val grouped = yearly.groupBy { it.yearMonth }
                ReportPayload(
                    title = "$organizationName — Yearly Report 2027",
                    subtitle = "January – December 2027 Summary",
                    summary = listOf(
                        "Staff" to employees.size.toString(),
                        "ON Days" to present.toString(),
                        "OFF Days" to absent.toString(),
                        "Rate" to DateUtils.formatPercent(DateUtils.percent(present, yearly.size))
                    ),
                    headers = listOf("Month", "ON (Present)", "OFF (Absent)", "Total", "Attendance %"),
                    weights = listOf(1.4f, 1f, 1f, 0.9f, 1.1f),
                    rows = (0..11).map { mIdx ->
                        val ym = DateUtils.yearMonthFor(2027, mIdx)
                        val mRecs = grouped[ym].orEmpty()
                        val p = mRecs.count { it.isPresent }
                        val a = mRecs.size - p
                        listOf(
                            "${DateUtils.monthNames[mIdx]} 2027",
                            p.toString(),
                            a.toString(),
                            mRecs.size.toString(),
                            DateUtils.formatPercent(DateUtils.percent(p, mRecs.size))
                        )
                    }
                )
            }
            ReportScope.INDIVIDUAL -> {
                val emp = activeEmployee
                val filtered = if (emp != null) attendanceRecords.filter { it.employeeId == emp.id } else emptyList()
                val present = filtered.count { it.isPresent }
                val absent = filtered.size - present
                ReportPayload(
                    title = emp?.fullName ?: "Individual Employee Report",
                    subtitle = emp?.let { "${it.employeeCode} • ${it.dutyType.ifBlank { "Staff" }}" } ?: "No employee selected",
                    summary = listOf(
                        "Duty Days" to present.toString(),
                        "Absent Days" to absent.toString(),
                        "Total Marks" to filtered.size.toString(),
                        "Rate" to DateUtils.formatPercent(DateUtils.percent(present, filtered.size))
                    ),
                    headers = listOf("Date", "Status", "Time", "Note"),
                    weights = listOf(1.1f, 0.7f, 0.95f, 1.8f),
                    rows = filtered.map { listOf(it.dateKey, it.status, it.markedTimeLabel, it.note.ifBlank { "—" }) }
                )
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ReportExporter.exportAttendancePdfToUri(
                    context = context,
                    uri = uri,
                    title = reportData.title,
                    subtitle = reportData.subtitle,
                    summaryLines = reportData.summary,
                    rows = reportData.rows,
                    headers = reportData.headers,
                    columnWeights = reportData.weights
                ).onSuccess {
                    onMessage("PDF attendance report saved successfully.")
                }.onFailure {
                    onMessage(it.localizedMessage ?: "Failed to save PDF report.")
                }
            }
        }
    }

    val excelCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val counts = attendanceRecords.groupBy { it.employeeId }.mapValues { (_, list) ->
                    val p = list.count { it.isPresent }
                    p to (list.size - p)
                }
                ReportExporter.exportEmployeesCsvToUri(
                    context = context,
                    uri = uri,
                    employees = employees,
                    attendanceByEmployee = counts
                ).onSuccess {
                    onMessage("Excel-compatible employee list exported (.csv).")
                }.onFailure {
                    onMessage(it.localizedMessage ?: "Failed to export employee list.")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "scope_selector") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ReportScope.entries.forEach { option ->
                    FilterChip(
                        selected = reportScope == option,
                        onClick = { reportScope = option },
                        label = { Text(option.label, maxLines = 1, softWrap = false) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DutyTheme.colors.goldContainer,
                            selectedLabelColor = DutyTheme.colors.gold
                        ),
                        modifier = Modifier.weight(1f).testTag("report_scope_${option.name.lowercase()}")
                    )
                }
            }
        }

        if (reportScope == ReportScope.MONTHLY) {
            item(key = "month_picker") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showMonthDropdown = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Month: ${DateUtils.monthNames[selectedMonthIdx]} 2027")
                    }
                    DropdownMenu(expanded = showMonthDropdown, onDismissRequest = { showMonthDropdown = false }) {
                        DateUtils.monthNames.forEachIndexed { idx, name ->
                            DropdownMenuItem(
                                text = { Text("$name 2027") },
                                onClick = {
                                    selectedMonthIdx = idx
                                    showMonthDropdown = false
                                }
                            )
                        }
                    }
                }
            }
        }

        if (reportScope == ReportScope.INDIVIDUAL) {
            item(key = "emp_picker") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showEmpDropdown = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(activeEmployee?.let { "${it.fullName} (${it.employeeCode})" } ?: "No employees yet")
                    }
                    DropdownMenu(expanded = showEmpDropdown, onDismissRequest = { showEmpDropdown = false }) {
                        employees.forEach { emp ->
                            DropdownMenuItem(
                                text = { Text("${emp.fullName} (${emp.employeeCode})") },
                                onClick = {
                                    selectedEmployeeId = emp.id
                                    showEmpDropdown = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Export & Print Actions Card
        item(key = "export_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = DutyTheme.colors.gold.copy(alpha = 0.4f)
            ) {
                Text("Export & Print Reports", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val fileName = "duty_report_${reportScope.name.lowercase()}_2027.pdf"
                            pdfLauncher.launch(fileName)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DutyTheme.colors.gold, contentColor = Color(0xFF0A0F1A)),
                        modifier = Modifier.weight(1f).testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            ReportExporter.printAttendanceReport(
                                context = context,
                                jobName = "Duty_Attendance_2027_${reportScope.name}",
                                title = reportData.title,
                                subtitle = reportData.subtitle,
                                summaryLines = reportData.summary,
                                rows = reportData.rows,
                                headers = reportData.headers,
                                columnWeights = reportData.weights
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DutyTheme.colors.electricBlue),
                        modifier = Modifier.weight(1f).testTag("print_report_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print", maxLines = 1, softWrap = false)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { excelCsvLauncher.launch("duty_employees_2027.csv") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("export_excel_button")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Employee List to Excel (.CSV)")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Report Summary KPIs
        item(key = "preview_summary") {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
                Text(reportData.title, style = MaterialTheme.typography.titleMedium)
                Text(reportData.subtitle, style = MaterialTheme.typography.bodySmall, color = DutyTheme.colors.gold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    reportData.summary.forEach { (k, v) ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(v, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                Text(k, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Preview Rows
        item(key = "table_header") {
            Surface(
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    reportData.headers.forEachIndexed { i, h ->
                        Text(
                            text = h,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = DutyTheme.colors.gold),
                            modifier = Modifier.weight(reportData.weights.getOrElse(i) { 1f }),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (reportData.rows.isEmpty()) {
            item(key = "empty_report") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No records found for this report period yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(reportData.rows.take(150)) { row ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        row.forEachIndexed { i, cell ->
                            val tint = when (cell) {
                                "ON" -> DutyTheme.colors.dutyOn
                                "OFF" -> DutyTheme.colors.dutyOff
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Text(
                                text = cell,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = tint,
                                    fontWeight = if (cell == "ON" || cell == "OFF") FontWeight.Bold else FontWeight.Normal
                                ),
                                modifier = Modifier.weight(reportData.weights.getOrElse(i) { 1f }),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

private data class ReportPayload(
    val title: String,
    val subtitle: String,
    val summary: List<Pair<String, String>>,
    val headers: List<String>,
    val weights: List<Float>,
    val rows: List<List<String>>,
)
