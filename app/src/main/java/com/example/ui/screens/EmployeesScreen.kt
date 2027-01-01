package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.ui.components.DutyStatusBadge
import com.example.ui.components.EmployeeAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.DutyTheme

private enum class EmployeeFilter(val label: String) {
    ACTIVE("Active"),
    PRESENT("ON Today"),
    ABSENT("OFF Today"),
    UNMARKED("Unmarked"),
    ARCHIVED("Archived"),
}

@Composable
fun EmployeesScreen(
    employees: List<Employee>,
    attendanceByDate: Map<String, Map<String, AttendanceRecord>>,
    onAddEmployee: () -> Unit,
    onOpenEmployee: (String) -> Unit,
    onEditEmployee: (String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(EmployeeFilter.ACTIVE) }
    val todayKey = remember { DateUtils.todayKey() }
    val todayMap = attendanceByDate[todayKey].orEmpty()

    val filteredEmployees by remember(employees, todayMap, searchQuery, activeFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            employees.filter { emp ->
                val matchesFilter = when (activeFilter) {
                    EmployeeFilter.ACTIVE -> !emp.archived
                    EmployeeFilter.ARCHIVED -> emp.archived
                    EmployeeFilter.PRESENT -> !emp.archived && todayMap[emp.id]?.statusEnum == AttendanceStatus.ON
                    EmployeeFilter.ABSENT -> !emp.archived && todayMap[emp.id]?.statusEnum == AttendanceStatus.OFF
                    EmployeeFilter.UNMARKED -> !emp.archived && emp.id !in todayMap
                }
                val matchesQuery = q.isEmpty() ||
                    emp.fullName.lowercase().contains(q) ||
                    emp.employeeCode.lowercase().contains(q) ||
                    emp.dutyType.lowercase().contains(q) ||
                    emp.mobile.contains(q)
                matchesFilter && matchesQuery
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search name, ID (DA-2027-…), duty type") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search employees") },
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
                .testTag("employee_search_input")
        )

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(EmployeeFilter.entries, key = { it.name }) { filter ->
                val selected = activeFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { activeFilter = filter },
                    label = { Text(filter.label, maxLines = 1, softWrap = false) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DutyTheme.colors.goldContainer,
                        selectedLabelColor = DutyTheme.colors.gold
                    ),
                    modifier = Modifier.testTag("employee_filter_${filter.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredEmployees.size} ${if (filteredEmployees.size == 1) "employee" else "employees"} shown",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Total stored: ${employees.size}",
                style = MaterialTheme.typography.labelSmall,
                color = DutyTheme.colors.gold
            )
        }

        if (filteredEmployees.isEmpty()) {
            val emptyPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_roster_1798801362800) else null
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AsyncImage(
                    model = R.drawable.img_empty_roster_1798801362800,
                    contentDescription = "No employees found",
                    placeholder = emptyPreview,
                    error = emptyPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 200.dp, height = 148.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (employees.isEmpty()) "No Employees Yet" else "No Matches Found",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (employees.isEmpty()) {
                        "Add unlimited employee profiles with photos, IDs, contact details, and duty positions."
                    } else {
                        "Try adjusting your search query or filter chip."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onAddEmployee,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("empty_employees_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Employee")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = filteredEmployees,
                    key = { it.id },
                    contentType = { "employee_card" }
                ) { emp ->
                    val status = todayMap[emp.id]?.statusEnum
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("employee_item_${emp.id}"),
                        borderColor = if (emp.archived) MaterialTheme.colorScheme.outline
                        else DutyTheme.colors.glassBorder.copy(alpha = 0.7f),
                        contentPadding = 12.dp,
                        onClick = { onOpenEmployee(emp.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EmployeeAvatar(
                                employeeId = emp.id,
                                fullName = emp.fullName,
                                photoData = emp.photoData,
                                size = 50.dp,
                                ringColor = when {
                                    emp.archived -> MaterialTheme.colorScheme.outline
                                    status == AttendanceStatus.ON -> DutyTheme.colors.dutyOn
                                    status == AttendanceStatus.OFF -> DutyTheme.colors.dutyOff
                                    else -> DutyTheme.colors.gold.copy(alpha = 0.6f)
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = emp.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (emp.archived) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Archive,
                                                    contentDescription = "Archived",
                                                    modifier = Modifier.size(11.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text("Archived", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = "${emp.employeeCode}  •  ${emp.dutyType.ifBlank { "Staff" }}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = DutyTheme.colors.gold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DutyStatusBadge(status = status)
                                    if (emp.mobile.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Phone,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = emp.mobile,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onEditEmployee(emp.id) },
                                modifier = Modifier.testTag("edit_employee_${emp.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit ${emp.fullName}",
                                    tint = DutyTheme.colors.electricBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
