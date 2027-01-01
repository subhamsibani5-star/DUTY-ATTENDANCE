package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSection
import com.example.data.AttendanceRecord
import com.example.data.AttendanceRepository
import com.example.data.AttendanceRevision
import com.example.data.AttendanceStatus
import com.example.data.BackupPreview
import com.example.data.DashboardStats
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.data.EmployeeStats
import com.example.data.MonthlySummary
import com.example.data.OwnerSettings
import com.example.data.ReportExporter
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.data.friendlyErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AttendanceViewModel(
    private val repository: AttendanceRepository,
    val currentUserId: String,
    private val appContext: Context,
) : ViewModel() {

    private val _currentSection = MutableStateFlow(AppSection.DASHBOARD)
    val currentSection: StateFlow<AppSection> = _currentSection.asStateFlow()

    private val _selectedEmployeeId = MutableStateFlow<String?>(null)
    val selectedEmployeeId: StateFlow<String?> = _selectedEmployeeId.asStateFlow()

    private val _editingEmployeeId = MutableStateFlow<String?>(null)
    val editingEmployeeId: StateFlow<String?> = _editingEmployeeId.asStateFlow()

    private val _selectedDateKey = MutableStateFlow(DateUtils.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _calendarMonthIndex = MutableStateFlow(
        DateUtils.monthIndexOf(DateUtils.todayKey()).let { if (DateUtils.todayKey().startsWith("2027")) it else 0 }
    )
    val calendarMonthIndex: StateFlow<Int> = _calendarMonthIndex.asStateFlow()

    private val _calendarSelectedDate = MutableStateFlow(
        if (DateUtils.todayKey().startsWith("2027")) DateUtils.todayKey() else "2027-01-01"
    )
    val calendarSelectedDate: StateFlow<String> = _calendarSelectedDate.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val settingsState: StateFlow<UiState<OwnerSettings>> = repository.observeOwnerSettings(currentUserId)
        .map<OwnerSettings, UiState<OwnerSettings>> { UiState.Success(it) }
        .catch { error -> handleStreamError("settings", error) { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val employeesState: StateFlow<UiState<List<Employee>>> = repository.observeEmployees(currentUserId)
        .map<List<Employee>, UiState<List<Employee>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("employees", error) { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> = repository.observeAttendance(currentUserId)
        .map<List<AttendanceRecord>, UiState<List<AttendanceRecord>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("attendance", error) { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val employees: StateFlow<List<Employee>> = employeesState
        .map { if (it is UiState.Success) it.data else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val attendanceRecords: StateFlow<List<AttendanceRecord>> = attendanceState
        .map { if (it is UiState.Success) it.data else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val settings: StateFlow<OwnerSettings> = settingsState
        .map { if (it is UiState.Success) it.data else OwnerSettings(userId = currentUserId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), OwnerSettings(userId = currentUserId))

    // Fast lookup map: dateKey -> (employeeId -> AttendanceRecord)
    val attendanceByDate: StateFlow<Map<String, Map<String, AttendanceRecord>>> = attendanceRecords
        .map { list ->
            val map = HashMap<String, MutableMap<String, AttendanceRecord>>()
            for (rec in list) {
                map.getOrPut(rec.dateKey) { HashMap() }[rec.employeeId] = rec
            }
            map
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    // Fast lookup map: employeeId -> List<AttendanceRecord>
    val attendanceByEmployee: StateFlow<Map<String, List<AttendanceRecord>>> = attendanceRecords
        .map { list -> list.groupBy { it.employeeId } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    val dashboardStats: StateFlow<DashboardStats> = combine(employees, attendanceRecords) { empList, attList ->
        computeDashboardStats(empList, attList)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardStats())

    private val _selectedRevisions = MutableStateFlow<List<AttendanceRevision>>(emptyList())
    val selectedRevisions: StateFlow<List<AttendanceRevision>> = _selectedRevisions.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureOwnerSettings(currentUserId)
        }
    }

    fun navigateTo(section: AppSection) {
        if (section != AppSection.ADD_EMPLOYEE) {
            _editingEmployeeId.value = null
        }
        _currentSection.value = section
    }

    fun openEmployeeDetail(employeeId: String) {
        _selectedEmployeeId.value = employeeId
    }

    fun closeEmployeeDetail() {
        _selectedEmployeeId.value = null
    }

    fun openEditEmployee(employeeId: String) {
        _editingEmployeeId.value = employeeId
        _selectedEmployeeId.value = null
        _currentSection.value = AppSection.ADD_EMPLOYEE
    }

    fun openAddEmployee() {
        _editingEmployeeId.value = null
        _currentSection.value = AppSection.ADD_EMPLOYEE
    }

    fun setDailyDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftDailyDate(deltaDays: Int) {
        _selectedDateKey.value = DateUtils.shiftDateKey(_selectedDateKey.value, deltaDays)
    }

    fun setCalendarMonth(monthZeroBased: Int) {
        val clamped = monthZeroBased.coerceIn(0, 11)
        _calendarMonthIndex.value = clamped
        _calendarSelectedDate.value = DateUtils.dateKeyFor(2027, clamped, 1)
    }

    fun selectCalendarDate(dateKey: String) {
        _calendarSelectedDate.value = dateKey
        if (dateKey.startsWith("2027-")) {
            _calendarMonthIndex.value = DateUtils.monthIndexOf(dateKey)
        }
    }

    fun nextEmployeeCodePreview(): String {
        val next = settings.value.employeeSeq + 1L
        return DateUtils.formatEmployeeCode(next)
    }

    fun saveEmployee(draft: Employee, isEdit: Boolean, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isEdit) {
                repository.updateEmployee(currentUserId, draft).map { draft }
            } else {
                repository.addEmployee(currentUserId, draft)
            }
            _isBusy.value = false
            result.onSuccess { saved ->
                _editingEmployeeId.value = null
                _snackbarEvents.tryEmit(
                    if (isEdit) "Updated ${saved.fullName}'s profile."
                    else "Added ${saved.fullName} (${saved.employeeCode})."
                )
                onSaved()
                _currentSection.value = AppSection.EMPLOYEES
            }.onFailure { err ->
                _snackbarEvents.tryEmit(friendlyErrorMessage(err))
            }
        }
    }

    fun toggleArchiveEmployee(employee: Employee) {
        viewModelScope.launch {
            _isBusy.value = true
            val target = !employee.archived
            val result = repository.setEmployeeArchived(currentUserId, employee.id, target)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (target) "${employee.fullName} archived. Attendance history preserved."
                    else "${employee.fullName} restored to active roster."
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(friendlyErrorMessage(err))
            }
        }
    }

    fun deleteEmployee(employee: Employee) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteEmployee(currentUserId, employee.id)
            _isBusy.value = false
            result.onSuccess {
                if (_selectedEmployeeId.value == employee.id) _selectedEmployeeId.value = null
                _snackbarEvents.tryEmit("Removed ${employee.fullName}'s profile. Permanent attendance history kept for records.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(friendlyErrorMessage(err))
            }
        }
    }

    fun markAttendance(
        employee: Employee,
        dateKey: String,
        status: AttendanceStatus,
        note: String = "",
        reason: String = "",
    ) {
        val existing = attendanceByDate.value[dateKey]?.get(employee.id)
        viewModelScope.launch {
            val result = repository.markAttendance(
                userId = currentUserId,
                employee = employee,
                dateKey = dateKey,
                status = status,
                existingRecord = existing,
                note = note,
                reason = reason
            )
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    "${employee.fullName}: ${if (status == AttendanceStatus.ON) "ON (Present)" else "OFF (Absent)"} on ${DateUtils.formatDisplayShort(dateKey)}"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(friendlyErrorMessage(err))
            }
        }
    }

    fun markAllUnmarkedPresent(dateKey: String) {
        val existingMap = attendanceByDate.value[dateKey].orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.bulkMarkAllPresent(
                userId = currentUserId,
                employees = employees.value,
                dateKey = dateKey,
                existingByEmployeeId = existingMap
            )
            _isBusy.value = false
            result.onSuccess { count ->
                _snackbarEvents.tryEmit(
                    if (count == 0) "All active employees are already marked for this date."
                    else "Marked $count employees ON (Present) for ${DateUtils.formatDisplayShort(dateKey)}."
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(friendlyErrorMessage(err))
            }
        }
    }

    fun loadRevisions(recordId: String) {
        viewModelScope.launch {
            _selectedRevisions.value = emptyList()
            repository.observeRevisions(currentUserId, recordId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error loading revisions", fsError ?: error)
                }
                .collect { list ->
                    _selectedRevisions.value = list
                }
        }
    }

    fun updateOrganizationName(name: String) {
        viewModelScope.launch {
            repository.updateOwnerSettings(currentUserId, organizationName = name)
                .onSuccess { _snackbarEvents.tryEmit("Organization name saved.") }
                .onFailure { _snackbarEvents.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            ThemePreferences.setDarkTheme(appContext, enabled)
            repository.updateOwnerSettings(currentUserId, darkThemeEnabled = enabled)
                .onFailure { _snackbarEvents.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun toggleCustomHoliday(dateKey: String) {
        viewModelScope.launch {
            val current = settings.value.customHolidays.toMutableList()
            val added: Boolean
            if (dateKey in current) {
                current.remove(dateKey)
                added = false
            } else {
                current.add(dateKey)
                added = true
            }
            repository.updateOwnerSettings(currentUserId, customHolidays = current.sorted())
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (added) "Marked ${DateUtils.formatDisplayShort(dateKey)} as Holiday."
                        else "Removed custom holiday on ${DateUtils.formatDisplayShort(dateKey)}."
                    )
                }
                .onFailure { _snackbarEvents.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = ReportExporter.exportBackupJsonToUri(
                context = appContext,
                uri = uri,
                settings = settings.value,
                employees = employees.value,
                attendanceRecords = attendanceRecords.value
            )
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Full backup exported successfully.")
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to export backup.")
            }
        }
    }

    fun restoreBackup(preview: BackupPreview, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.restoreFromBackupJson(
                userId = currentUserId,
                jsonContent = preview.jsonContent,
                existingEmployeeIds = employees.value.map { it.id }.toSet(),
                existingRecordIds = attendanceRecords.value.map { it.id }.toSet(),
            )
            _isBusy.value = false
            result.onSuccess { (empCount, attCount) ->
                _snackbarEvents.tryEmit("Restored $empCount employees and $attCount attendance records.")
                onDone()
            }.onFailure {
                _snackbarEvents.tryEmit(friendlyErrorMessage(it))
            }
        }
    }

    fun showMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun statsForEmployee(employeeId: String, records: List<AttendanceRecord>): EmployeeStats {
        val currentMonth = DateUtils.currentYearMonth()
        val empRecords = records.filter { it.employeeId == employeeId }
        val present = empRecords.count { it.isPresent }
        val absent = empRecords.size - present
        val mPresent = empRecords.count { it.yearMonth == currentMonth && it.isPresent }
        val mAbsent = empRecords.count { it.yearMonth == currentMonth && !it.isPresent }
        return EmployeeStats(
            presentDays = present,
            absentDays = absent,
            totalMarked = empRecords.size,
            percentage = DateUtils.percent(present, empRecords.size),
            currentMonthPresent = mPresent,
            currentMonthAbsent = mAbsent
        )
    }

    private fun computeDashboardStats(
        empList: List<Employee>,
        attList: List<AttendanceRecord>
    ): DashboardStats {
        val active = empList.filter { !it.archived }
        val archived = empList.size - active.size
        val today = DateUtils.todayKey()
        val currentMonth = DateUtils.currentYearMonth()
        val targetYear = if (today.startsWith("2027")) 2027L else DateUtils.yearOf(today).toLong()

        val activeIds = active.map { it.id }.toSet()
        val todayRecords = attList.filter { it.dateKey == today && it.employeeId in activeIds }
        val todayPresent = todayRecords.count { it.isPresent }
        val todayAbsent = todayRecords.count { !it.isPresent }
        val todayUnmarked = (active.size - todayPresent - todayAbsent).coerceAtLeast(0)

        val monthRecords = attList.filter { it.yearMonth == currentMonth }
        val monthPresent = monthRecords.count { it.isPresent }
        val monthAbsent = monthRecords.size - monthPresent

        val yearRecords = attList.filter { it.year == targetYear }
        val yearPresent = yearRecords.count { it.isPresent }
        val yearAbsent = yearRecords.size - yearPresent

        val groupedByMonth = yearRecords.groupBy { it.yearMonth }
        val breakdown = (0..11).map { mIdx ->
            val ym = DateUtils.yearMonthFor(targetYear.toInt(), mIdx)
            val mRecs = groupedByMonth[ym].orEmpty()
            val p = mRecs.count { it.isPresent }
            val a = mRecs.size - p
            MonthlySummary(
                yearMonth = ym,
                monthLabel = DateUtils.monthNames[mIdx],
                shortLabel = DateUtils.shortMonthNames[mIdx],
                presentCount = p,
                absentCount = a,
                percentage = DateUtils.percent(p, mRecs.size)
            )
        }

        return DashboardStats(
            totalEmployees = active.size,
            archivedEmployees = archived,
            todayPresent = todayPresent,
            todayAbsent = todayAbsent,
            todayUnmarked = todayUnmarked,
            todayPercentage = DateUtils.percent(todayPresent, todayPresent + todayAbsent),
            monthPresent = monthPresent,
            monthAbsent = monthAbsent,
            monthPercentage = DateUtils.percent(monthPresent, monthRecords.size),
            yearPresent = yearPresent,
            yearAbsent = yearAbsent,
            yearPercentage = DateUtils.percent(yearPresent, yearRecords.size),
            monthlyBreakdown = breakdown
        )
    }

    private suspend inline fun handleStreamError(
        streamName: String,
        error: Throwable,
        emitError: (UiState.Error) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $streamName", rootError)
        emitError(UiState.Error(friendlyErrorMessage(rootError)))
    }

    private companion object {
        const val TAG = "AttendanceVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
