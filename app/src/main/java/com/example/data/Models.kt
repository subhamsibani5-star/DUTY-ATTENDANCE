package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class Gender(val displayLabel: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): Gender =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class AttendanceStatus(val label: String) {
    ON("Present / Duty Done"),
    OFF("Absent / No Duty");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: OFF
    }
}

enum class AppSection(val label: String, val shortLabel: String) {
    DASHBOARD("Home Dashboard", "Home"),
    EMPLOYEES("Employees", "Staff"),
    ADD_EMPLOYEE("Add Employee", "Add"),
    DAILY_ATTENDANCE("Daily Attendance", "Duty"),
    CALENDAR_2027("2027 Calendar", "Calendar"),
    HISTORY("Attendance History", "History"),
    REPORTS("Reports", "Reports"),
    SETTINGS("Settings", "Settings"),
    BACKUP_RESTORE("Backup & Restore", "Backup"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class OwnerSettings(
    @DocumentId val id: String = "owner",
    val userId: String = "",
    val ownerEmail: String = "",
    val displayName: String = "Owner",
    val organizationName: String = "Duty Attendance 2027",
    val darkThemeEnabled: Boolean = true,
    val employeeSeq: Long = 0L,
    val customHolidays: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val employeeCode: String = "",
    val fullName: String = "",
    val age: Long = 0L,
    val dateOfBirth: String = "",
    val gender: String = Gender.MALE.name,
    val mobile: String = "",
    val email: String = "",
    val address: String = "",
    val joiningDate: String = "",
    val dutyType: String = "",
    val notes: String = "",
    val photoData: String = "",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val genderEnum: Gender get() = Gender.fromRaw(gender)
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val employeeId: String = "",
    val employeeCode: String = "",
    val employeeName: String = "",
    val dateKey: String = "",
    val yearMonth: String = "",
    val year: Long = 2027L,
    val status: String = AttendanceStatus.ON.name,
    val markedTimeLabel: String = "",
    val note: String = "",
    val revisionCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: AttendanceStatus get() = AttendanceStatus.fromRaw(status)
    val isPresent: Boolean get() = statusEnum == AttendanceStatus.ON
}

@Keep
@IgnoreExtraProperties
data class AttendanceRevision(
    @DocumentId val id: String = "",
    val userId: String = "",
    val recordId: String = "",
    val employeeId: String = "",
    val dateKey: String = "",
    val previousStatus: String = "NONE",
    val newStatus: String = AttendanceStatus.ON.name,
    val reason: String = "",
    val changedAtLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class MonthlySummary(
    val yearMonth: String,
    val monthLabel: String,
    val shortLabel: String,
    val presentCount: Int,
    val absentCount: Int,
    val percentage: Float,
)

data class DashboardStats(
    val totalEmployees: Int = 0,
    val archivedEmployees: Int = 0,
    val todayPresent: Int = 0,
    val todayAbsent: Int = 0,
    val todayUnmarked: Int = 0,
    val todayPercentage: Float = 0f,
    val monthPresent: Int = 0,
    val monthAbsent: Int = 0,
    val monthPercentage: Float = 0f,
    val yearPresent: Int = 0,
    val yearAbsent: Int = 0,
    val yearPercentage: Float = 0f,
    val monthlyBreakdown: List<MonthlySummary> = emptyList(),
)

data class EmployeeStats(
    val presentDays: Int = 0,
    val absentDays: Int = 0,
    val totalMarked: Int = 0,
    val percentage: Float = 0f,
    val currentMonthPresent: Int = 0,
    val currentMonthAbsent: Int = 0,
)

data class BackupPreview(
    val jsonContent: String,
    val employeeCount: Int,
    val attendanceCount: Int,
    val exportedAtLabel: String,
)
