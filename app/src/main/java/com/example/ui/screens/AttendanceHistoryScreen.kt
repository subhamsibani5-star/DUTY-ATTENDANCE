package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.AttendanceRevision
import com.example.data.AttendanceStatus
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.ui.components.DutyStatusBadge
import com.example.ui.components.EmployeeAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.DutyTheme

private enum class HistoryStatusFilter(val label: String) {
    ALL("All"),
    ON("ON Only"),
    OFF("OFF Only"),
    EDITED("Corrected"),
}

@Composable
fun AttendanceHistoryScreen(
    records: List<AttendanceRecord>,
    employees: List<Employee>,
    revisions: List<AttendanceRevision>,
    onInspectRevisions: (String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(HistoryStatusFilter.ALL) }
    var inspectedRecord by remember { mutableStateOf<AttendanceRecord?>(null) }

    val employeeMap = remember(employees) { employees.associateBy { it.id } }

    val filtered by remember(records, searchQuery, statusFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            records.filter { rec ->
                val matchesStatus = when (statusFilter) {
                    HistoryStatusFilter.ALL -> true
                    HistoryStatusFilter.ON -> rec.statusEnum == AttendanceStatus.ON
                    HistoryStatusFilter.OFF -> rec.statusEnum == AttendanceStatus.OFF
                    HistoryStatusFilter.EDITED -> rec.revisionCount > 1L
                }
                val matchesQuery = q.isEmpty() ||
                    rec.employeeName.lowercase().contains(q) ||
                    rec.employeeCode.lowercase().contains(q) ||
                    rec.dateKey.contains(q) ||
                    rec.note.lowercase().contains(q)
                matchesStatus && matchesQuery
            }
        }
    }

    inspectedRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { inspectedRecord = null },
            icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = DutyTheme.colors.gold) },
            title = { Text("Correction History") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${rec.employeeName} • ${DateUtils.formatDisplayFull(rec.dateKey)}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Current: ${rec.status} • Revisions logged: ${rec.revisionCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    if (revisions.isEmpty()) {
                        Text(
                            text = "Loading permanent immutable audit trail…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        revisions.forEach { rev ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${rev.previousStatus} → ${rev.newStatus}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (rev.newStatus == "ON") DutyTheme.colors.dutyOn else DutyTheme.colors.dutyOff
                                        )
                                    )
                                    Text(
                                        text = rev.reason,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = rev.changedAtLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedRecord = null }) { Text("Close") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search employee, ID, or date (2027-01-…)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("history_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HistoryStatusFilter.entries, key = { it.name }) { filter ->
                FilterChip(
                    selected = statusFilter == filter,
                    onClick = { statusFilter = filter },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DutyTheme.colors.goldContainer,
                        selectedLabelColor = DutyTheme.colors.gold
                    )
                )
            }
        }

        val onTotal = remember(filtered) { filtered.count { it.isPresent } }
        val offTotal = remember(filtered) { filtered.size - onTotal }
        Text(
            text = "${filtered.size} permanent records  •  $onTotal ON  •  $offTotal OFF  •  Tap any row for audit trail",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(56.dp), tint = DutyTheme.colors.gold.copy(alpha = 0.6f))
                Spacer(Modifier.height(12.dp))
                Text("No Attendance History Yet", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "All daily ON/OFF records are permanently archived in your private cloud database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { rec ->
                    val emp = employeeMap[rec.employeeId]
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        contentPadding = 12.dp,
                        onClick = {
                            inspectedRecord = rec
                            onInspectRevisions(rec.id)
                        }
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
                                size = 44.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = emp?.fullName ?: rec.employeeName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${DateUtils.formatDisplayShort(rec.dateKey)}  •  ${rec.markedTimeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DutyTheme.colors.gold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = rec.employeeCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (rec.revisionCount > 1L) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = DutyTheme.colors.electricBlue.copy(alpha = 0.16f),
                                            border = BorderStroke(0.5.dp, DutyTheme.colors.electricBlue.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "Edited ${rec.revisionCount - 1}x",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DutyTheme.colors.electricBlue,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            DutyStatusBadge(status = rec.statusEnum)
                        }
                    }
                }
            }
        }
    }
}
