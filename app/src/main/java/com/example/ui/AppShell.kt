package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.signOutOwner
import com.example.data.AppSection
import com.example.data.AttendanceRepository
import com.example.data.DateUtils
import com.example.data.UiState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material.icons.rounded.CloudOff
import com.example.ui.screens.AddEditEmployeeScreen
import com.example.ui.screens.AttendanceHistoryScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.Calendar2027Screen
import com.example.ui.screens.DailyAttendanceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EmployeeDetailScreen
import com.example.ui.screens.EmployeesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DutyTheme
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    currentUserId: String,
    ownerEmail: String,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: AttendanceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AttendanceViewModel(AttendanceRepository(db), currentUserId, app.applicationContext)
            }
        }
    )

    val currentSection by vm.currentSection.collectAsStateWithLifecycle()
    val selectedEmployeeId by vm.selectedEmployeeId.collectAsStateWithLifecycle()
    val editingEmployeeId by vm.editingEmployeeId.collectAsStateWithLifecycle()
    val employeesState by vm.employeesState.collectAsStateWithLifecycle()
    val attendanceState by vm.attendanceState.collectAsStateWithLifecycle()
    val employees by vm.employees.collectAsStateWithLifecycle()
    val attendanceRecords by vm.attendanceRecords.collectAsStateWithLifecycle()
    val attendanceByDate by vm.attendanceByDate.collectAsStateWithLifecycle()
    val attendanceByEmployee by vm.attendanceByEmployee.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val dashboardStats by vm.dashboardStats.collectAsStateWithLifecycle()
    val selectedDateKey by vm.selectedDateKey.collectAsStateWithLifecycle()
    val calendarMonthIndex by vm.calendarMonthIndex.collectAsStateWithLifecycle()
    val calendarSelectedDate by vm.calendarSelectedDate.collectAsStateWithLifecycle()
    val selectedRevisions by vm.selectedRevisions.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    LaunchedEffect(vm) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val customHolidaySet = remember(settings.customHolidays) { settings.customHolidays.toSet() }
    val selectedEmployee = remember(employees, selectedEmployeeId) {
        selectedEmployeeId?.let { id -> employees.firstOrNull { it.id == id } }
    }
    val editingEmployee = remember(employees, editingEmployeeId) {
        editingEmployeeId?.let { id -> employees.firstOrNull { it.id == id } }
    }

    // Back button closes detail or returns secondary screens to dashboard
    if (drawerState.isOpen) {
        BackHandler { scope.launch { drawerState.close() } }
    } else if (selectedEmployee == null && currentSection != AppSection.DASHBOARD && currentSection != AppSection.ADD_EMPLOYEE) {
        BackHandler { vm.navigateTo(AppSection.DASHBOARD) }
    }

    val primaryBottomSections = remember {
        listOf(
            AppSection.DASHBOARD,
            AppSection.DAILY_ATTENDANCE,
            AppSection.CALENDAR_2027,
            AppSection.EMPLOYEES,
            AppSection.REPORTS,
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                DrawerHeader(
                    organizationName = settings.organizationName,
                    ownerEmail = ownerEmail.ifBlank { settings.ownerEmail }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AppSection.entries.forEach { section ->
                        val selected = selectedEmployee == null && currentSection == section
                        NavigationDrawerItem(
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                vm.closeEmployeeDetail()
                                if (section == AppSection.ADD_EMPLOYEE) vm.openAddEmployee()
                                else vm.navigateTo(section)
                            },
                            icon = {
                                Icon(
                                    imageVector = sectionIcon(section),
                                    contentDescription = section.label,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = { Text(section.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = DutyTheme.colors.goldContainer,
                                selectedIconColor = DutyTheme.colors.gold,
                                selectedTextColor = DutyTheme.colors.gold
                            ),
                            modifier = Modifier.testTag("drawer_nav_${section.name.lowercase()}")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationDrawerItem(
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        signOutOwner(credentialManager, scope)
                    },
                    icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign Out", tint = DutyTheme.colors.dutyOff) },
                    label = { Text("Sign Out", color = DutyTheme.colors.dutyOff) },
                    modifier = Modifier.padding(12.dp).testTag("drawer_sign_out")
                )
            }
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (isDarkTheme) {
                            listOf(Color(0xFF091021), Color(0xFF050811))
                        } else {
                            listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
                        }
                    )
                )
        ) {
            val isExpanded = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight().statusBarsPadding()
                    ) {
                        Spacer(Modifier.height(10.dp))
                        AppSection.entries.forEach { section ->
                            val selected = selectedEmployee == null && currentSection == section
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    vm.closeEmployeeDetail()
                                    if (section == AppSection.ADD_EMPLOYEE) vm.openAddEmployee()
                                    else vm.navigateTo(section)
                                },
                                icon = { Icon(sectionIcon(section), contentDescription = section.label) },
                                label = { Text(section.shortLabel, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.navigationBars,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            ),
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_menu_button")
                                ) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Open navigation menu")
                                }
                            },
                            title = {
                                Column {
                                    Text(
                                        text = when {
                                            selectedEmployee != null -> selectedEmployee.fullName
                                            currentSection == AppSection.ADD_EMPLOYEE && editingEmployee != null -> "Edit Employee"
                                            else -> currentSection.label
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Duty Attendance 2027",
                                        style = MaterialTheme.typography.labelSmall.copy(color = DutyTheme.colors.gold),
                                        maxLines = 1
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        val target = !isDarkTheme
                                        onToggleTheme(target)
                                        vm.setDarkTheme(target)
                                    },
                                    modifier = Modifier.testTag("topbar_theme_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = "Toggle dark or light mode",
                                        tint = DutyTheme.colors.gold
                                    )
                                }
                            }
                        )
                    },
                    floatingActionButton = {
                        if (selectedEmployee == null && currentSection == AppSection.EMPLOYEES) {
                            FloatingActionButton(
                                onClick = { vm.openAddEmployee() },
                                containerColor = DutyTheme.colors.gold,
                                contentColor = Color(0xFF0A0F1A),
                                modifier = Modifier.testTag("fab_add_employee")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add new employee")
                            }
                        }
                    },
                    bottomBar = {
                        if (!isExpanded && selectedEmployee == null) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                primaryBottomSections.forEach { section ->
                                    val selected = currentSection == section
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { vm.navigateTo(section) },
                                        icon = {
                                            Icon(
                                                imageVector = sectionIcon(section),
                                                contentDescription = section.label
                                            )
                                        },
                                        label = { Text(section.shortLabel, maxLines = 1, softWrap = false) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = DutyTheme.colors.gold,
                                            selectedTextColor = DutyTheme.colors.gold,
                                            indicatorColor = DutyTheme.colors.goldContainer
                                        ),
                                        modifier = Modifier.testTag("bottom_nav_${section.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isBusy) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = DutyTheme.colors.gold
                            )
                        }
                        val streamError = (employeesState as? UiState.Error)?.message
                            ?: (attendanceState as? UiState.Error)?.message
                        if (streamError != null) {
                            Surface(
                                color = DutyTheme.colors.dutyOffContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = "Cloud sync warning",
                                        tint = DutyTheme.colors.dutyOff,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = streamError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DutyTheme.colors.dutyOff
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val activeDetail = selectedEmployee
                        if (activeDetail != null) {
                            EmployeeDetailScreen(
                                employee = activeDetail,
                                records = attendanceByEmployee[activeDetail.id].orEmpty(),
                                stats = vm.statsForEmployee(activeDetail.id, attendanceRecords),
                                onBack = { vm.closeEmployeeDetail() },
                                onEdit = { vm.openEditEmployee(activeDetail.id) },
                                onToggleArchive = { vm.toggleArchiveEmployee(activeDetail) },
                                onDelete = { vm.deleteEmployee(activeDetail) },
                                onQuickMarkToday = { status ->
                                    vm.markAttendance(activeDetail, DateUtils.todayKey(), status)
                                }
                            )
                        } else {
                            when (currentSection) {
                                AppSection.DASHBOARD -> DashboardScreen(
                                    organizationName = settings.organizationName,
                                    stats = dashboardStats,
                                    employees = employees,
                                    recentRecords = attendanceRecords,
                                    onNavigate = { vm.navigateTo(it) },
                                    onAddEmployee = { vm.openAddEmployee() },
                                    onOpenEmployee = { vm.openEmployeeDetail(it) },
                                    onJumpToCalendarMonth = { monthIdx ->
                                        vm.setCalendarMonth(monthIdx)
                                        vm.navigateTo(AppSection.CALENDAR_2027)
                                    }
                                )
                                AppSection.EMPLOYEES -> EmployeesScreen(
                                    employees = employees,
                                    attendanceByDate = attendanceByDate,
                                    onAddEmployee = { vm.openAddEmployee() },
                                    onOpenEmployee = { vm.openEmployeeDetail(it) },
                                    onEditEmployee = { vm.openEditEmployee(it) }
                                )
                                AppSection.ADD_EMPLOYEE -> AddEditEmployeeScreen(
                                    existingEmployee = editingEmployee,
                                    autoCodePreview = vm.nextEmployeeCodePreview(),
                                    isBusy = isBusy,
                                    onSave = { draft, isEdit -> vm.saveEmployee(draft, isEdit) },
                                    onCancel = { vm.navigateTo(AppSection.EMPLOYEES) },
                                    onMessage = { vm.showMessage(it) }
                                )
                                AppSection.DAILY_ATTENDANCE -> DailyAttendanceScreen(
                                    selectedDateKey = selectedDateKey,
                                    employees = employees,
                                    attendanceByDate = attendanceByDate,
                                    customHolidays = customHolidaySet,
                                    onShiftDate = { vm.shiftDailyDate(it) },
                                    onJumpToday = { vm.setDailyDate(DateUtils.todayKey()) },
                                    onMark = { emp, status, note, reason ->
                                        vm.markAttendance(emp, selectedDateKey, status, note, reason)
                                    },
                                    onMarkAllPresent = { vm.markAllUnmarkedPresent(selectedDateKey) },
                                    onAddEmployee = { vm.openAddEmployee() }
                                )
                                AppSection.CALENDAR_2027 -> Calendar2027Screen(
                                    monthIndex = calendarMonthIndex,
                                    selectedDateKey = calendarSelectedDate,
                                    employees = employees,
                                    attendanceByDate = attendanceByDate,
                                    customHolidays = customHolidaySet,
                                    onChangeMonth = { vm.setCalendarMonth(it) },
                                    onSelectDate = { vm.selectCalendarDate(it) },
                                    onToggleHoliday = { vm.toggleCustomHoliday(it) },
                                    onOpenDailyForDate = { dateKey ->
                                        vm.setDailyDate(dateKey)
                                        vm.navigateTo(AppSection.DAILY_ATTENDANCE)
                                    }
                                )
                                AppSection.HISTORY -> AttendanceHistoryScreen(
                                    records = attendanceRecords,
                                    employees = employees,
                                    revisions = selectedRevisions,
                                    onInspectRevisions = { recId -> vm.loadRevisions(recId) }
                                )
                                AppSection.REPORTS -> ReportsScreen(
                                    organizationName = settings.organizationName,
                                    employees = employees,
                                    attendanceRecords = attendanceRecords,
                                    onMessage = { vm.showMessage(it) }
                                )
                                AppSection.SETTINGS -> SettingsScreen(
                                    ownerEmail = ownerEmail,
                                    settings = settings,
                                    isDarkTheme = isDarkTheme,
                                    onToggleTheme = { enabled ->
                                        onToggleTheme(enabled)
                                        vm.setDarkTheme(enabled)
                                    },
                                    onSaveOrganization = { vm.updateOrganizationName(it) },
                                    onToggleHoliday = { vm.toggleCustomHoliday(it) },
                                    onSignOut = { signOutOwner(credentialManager, scope) }
                                )
                                AppSection.BACKUP_RESTORE -> BackupRestoreScreen(
                                    employeeCount = employees.count { !it.archived },
                                    archivedCount = employees.count { it.archived },
                                    attendanceCount = attendanceRecords.size,
                                    isBusy = isBusy,
                                    onExportBackup = { uri -> vm.exportBackup(uri) },
                                    onRestoreBackup = { preview, onDone -> vm.restoreBackup(preview, onDone) },
                                    onMessage = { vm.showMessage(it) }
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
private fun DrawerHeader(organizationName: String, ownerEmail: String) {
    val logoPreview = if (LocalInspectionMode.current) painterResource(R.drawable.ic_duty_logo_1798801362498) else null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncImage(
                model = R.drawable.ic_duty_logo_1798801362498,
                contentDescription = "Duty Attendance 2027 Logo",
                placeholder = logoPreview,
                error = logoPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, DutyTheme.colors.gold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = organizationName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ownerEmail.ifBlank { "Private Owner" },
                    style = MaterialTheme.typography.bodySmall,
                    color = DutyTheme.colors.gold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun sectionIcon(section: AppSection): ImageVector = when (section) {
    AppSection.DASHBOARD -> Icons.Rounded.Dashboard
    AppSection.EMPLOYEES -> Icons.Rounded.Groups
    AppSection.ADD_EMPLOYEE -> Icons.Rounded.PersonAdd
    AppSection.DAILY_ATTENDANCE -> Icons.Rounded.HowToReg
    AppSection.CALENDAR_2027 -> Icons.Rounded.CalendarMonth
    AppSection.HISTORY -> Icons.Rounded.History
    AppSection.REPORTS -> Icons.Rounded.Assessment
    AppSection.SETTINGS -> Icons.Rounded.Settings
    AppSection.BACKUP_RESTORE -> Icons.Rounded.Backup
}
