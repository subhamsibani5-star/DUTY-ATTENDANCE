package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class AttendanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Owner must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun settingsDoc(uid: String) = userDoc(uid).collection("profile").document("owner")

    private fun employeesCol(uid: String) = userDoc(uid).collection("employees")

    private fun attendanceCol(uid: String) = userDoc(uid).collection("attendance")

    fun observeOwnerSettings(userId: String): Flow<OwnerSettings> = flow {
        val path = "users/$userId/profile/owner"
        emitAll(
            settingsDoc(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        OwnerSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: OwnerSettings(
                        userId = userId,
                        ownerEmail = auth.currentUser?.email.orEmpty(),
                        displayName = auth.currentUser?.displayName ?: "Owner"
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeEmployees(userId: String): Flow<List<Employee>> = flow {
        val path = "users/$userId/employees"
        emitAll(
            employeesCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Employee::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.employeeCode }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAttendance(userId: String): Flow<List<AttendanceRecord>> = flow {
        val path = "users/$userId/attendance"
        emitAll(
            attendanceCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareByDescending<AttendanceRecord> { it.dateKey }.thenBy { it.employeeCode })
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRevisions(userId: String, recordId: String): Flow<List<AttendanceRevision>> = flow {
        val path = "users/$userId/attendance/$recordId/revisions"
        emitAll(
            attendanceCol(userId).document(recordId).collection("revisions").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceRevision::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureOwnerSettings(userId: String): Result<OwnerSettings> {
        val path = "users/$userId/profile/owner"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            val ref = settingsDoc(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    OwnerSettings::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: OwnerSettings(userId = uid)
                Result.success(existing)
            } else {
                val email = auth.currentUser?.email.orEmpty().take(200)
                val displayName = (auth.currentUser?.displayName ?: "Owner").take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "ownerEmail" to email,
                    "displayName" to displayName,
                    "organizationName" to "Duty Attendance 2027",
                    "darkThemeEnabled" to true,
                    "employeeSeq" to 0L,
                    "customHolidays" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
                Result.success(
                    OwnerSettings(
                        userId = uid,
                        ownerEmail = email,
                        displayName = displayName
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnerSettings(
        userId: String,
        organizationName: String? = null,
        darkThemeEnabled: Boolean? = null,
        customHolidays: List<String>? = null,
    ): Result<Unit> {
        val path = "users/$userId/profile/owner"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            ensureOwnerSettings(uid).getOrThrow()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            organizationName?.let { updates["organizationName"] = it.trim().take(120).ifEmpty { "Duty Attendance 2027" } }
            darkThemeEnabled?.let { updates["darkThemeEnabled"] = it }
            customHolidays?.let { updates["customHolidays"] = it.distinct().take(100) }
            settingsDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addEmployee(userId: String, draft: Employee): Result<Employee> {
        val basePath = "users/$userId/employees"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            val fullName = draft.fullName.trim().take(120)
            require(fullName.isNotEmpty()) { "Employee full name is required." }

            // Ensure settings doc exists before incrementing employeeSeq
            ensureOwnerSettings(uid).getOrThrow()

            val settingsRef = settingsDoc(uid)
            val newDocRef = employeesCol(uid).document()
            val nextSeq = db.runTransaction { tx ->
                val snap = tx.get(settingsRef)
                val currentSeq = snap.getLong("employeeSeq") ?: 0L
                val updatedSeq = currentSeq + 1L
                tx.update(
                    settingsRef,
                    mapOf(
                        "employeeSeq" to updatedSeq,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val code = if (draft.employeeCode.isBlank()) {
                    DateUtils.formatEmployeeCode(updatedSeq)
                } else {
                    draft.employeeCode.trim().take(40)
                }
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "employeeCode" to code,
                    "fullName" to fullName,
                    "age" to draft.age.coerceIn(0L, 120L),
                    "dateOfBirth" to draft.dateOfBirth.trim().take(30),
                    "gender" to draft.genderEnum.name,
                    "mobile" to draft.mobile.trim().take(30),
                    "email" to draft.email.trim().take(150),
                    "address" to draft.address.trim().take(400),
                    "joiningDate" to draft.joiningDate.trim().take(30).ifEmpty { DateUtils.todayKey() },
                    "dutyType" to draft.dutyType.trim().take(100),
                    "notes" to draft.notes.trim().take(1000),
                    "archived" to draft.archived,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (draft.photoData.isNotBlank()) {
                    payload["photoData"] = draft.photoData.take(160_000)
                }
                tx.set(newDocRef, payload)
                code
            }.await()

            Result.success(
                draft.copy(
                    id = newDocRef.id,
                    userId = uid,
                    employeeCode = nextSeq,
                    fullName = fullName
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, basePath)
            Result.failure(e)
        }
    }

    suspend fun updateEmployee(userId: String, employee: Employee): Result<Unit> {
        val path = "users/$userId/employees/${employee.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            require(employee.id.isNotBlank()) { "Employee ID missing." }
            val fullName = employee.fullName.trim().take(120)
            require(fullName.isNotEmpty()) { "Employee full name is required." }

            val updates = mutableMapOf<String, Any>(
                "employeeCode" to employee.employeeCode.trim().take(40).ifEmpty { "DA-2027-0000" },
                "fullName" to fullName,
                "age" to employee.age.coerceIn(0L, 120L),
                "dateOfBirth" to employee.dateOfBirth.trim().take(30),
                "gender" to employee.genderEnum.name,
                "mobile" to employee.mobile.trim().take(30),
                "email" to employee.email.trim().take(150),
                "address" to employee.address.trim().take(400),
                "joiningDate" to employee.joiningDate.trim().take(30),
                "dutyType" to employee.dutyType.trim().take(100),
                "notes" to employee.notes.trim().take(1000),
                "archived" to employee.archived,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (employee.photoData.isNotBlank()) {
                updates["photoData"] = employee.photoData.take(160_000)
            } else {
                updates["photoData"] = ""
            }
            employeesCol(uid).document(employee.id).update(updates).await()
            PhotoManager.invalidateCache(employee.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setEmployeeArchived(userId: String, employeeId: String, archived: Boolean): Result<Unit> {
        val path = "users/$userId/employees/$employeeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            employeesCol(uid).document(employeeId).update(
                mapOf(
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmployee(userId: String, employeeId: String): Result<Unit> {
        val path = "users/$userId/employees/$employeeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            employeesCol(uid).document(employeeId).delete().await()
            PhotoManager.invalidateCache(employeeId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markAttendance(
        userId: String,
        employee: Employee,
        dateKey: String,
        status: AttendanceStatus,
        existingRecord: AttendanceRecord?,
        note: String = "",
        reason: String = "",
    ): Result<Unit> {
        val recordId = "${employee.id}_$dateKey"
        val path = "users/$userId/attendance/$recordId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            require(employee.id.isNotBlank()) { "Invalid employee ID." }
            require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) { "Invalid date format." }

            val timeLabel = DateUtils.currentTimeLabel()
            val stampLabel = DateUtils.currentTimestampLabel()
            val cleanNote = note.trim().take(400)
            val cleanReason = reason.trim().take(300)
            val attRef = attendanceCol(uid).document(recordId)
            val revRef = attRef.collection("revisions").document()

            val batch = db.batch()
            if (existingRecord == null) {
                batch.set(
                    attRef,
                    mapOf(
                        "userId" to uid,
                        "employeeId" to employee.id,
                        "employeeCode" to employee.employeeCode.take(40).ifEmpty { "DA-2027" },
                        "employeeName" to employee.fullName.take(120).ifEmpty { "Employee" },
                        "dateKey" to dateKey,
                        "yearMonth" to DateUtils.yearMonthOf(dateKey),
                        "year" to DateUtils.yearOf(dateKey).toLong(),
                        "status" to status.name,
                        "markedTimeLabel" to timeLabel,
                        "note" to cleanNote,
                        "revisionCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                val nextRevision = (existingRecord.revisionCount + 1L).coerceAtMost(10_000L)
                batch.update(
                    attRef,
                    mapOf(
                        "employeeCode" to employee.employeeCode.take(40).ifEmpty { existingRecord.employeeCode },
                        "employeeName" to employee.fullName.take(120).ifEmpty { existingRecord.employeeName },
                        "status" to status.name,
                        "markedTimeLabel" to timeLabel,
                        "note" to cleanNote.ifEmpty { existingRecord.note },
                        "revisionCount" to nextRevision,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.set(
                revRef,
                mapOf(
                    "userId" to uid,
                    "recordId" to recordId,
                    "employeeId" to employee.id,
                    "dateKey" to dateKey,
                    "previousStatus" to (existingRecord?.status ?: "NONE"),
                    "newStatus" to status.name,
                    "reason" to cleanReason.ifEmpty {
                        if (existingRecord == null) "Initial mark" else "Status corrected"
                    },
                    "changedAtLabel" to stampLabel,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkMarkAllPresent(
        userId: String,
        employees: List<Employee>,
        dateKey: String,
        existingByEmployeeId: Map<String, AttendanceRecord>,
    ): Result<Int> {
        val path = "users/$userId/attendance"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            val unmarked = employees.filter { !it.archived && it.id !in existingByEmployeeId }
            if (unmarked.isEmpty()) return Result.success(0)

            val timeLabel = DateUtils.currentTimeLabel()
            val stampLabel = DateUtils.currentTimestampLabel()
            // Chunk in groups of 180 employees (2 ops each = 360 < 500 batch limit)
            unmarked.chunked(180).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { emp ->
                    val recordId = "${emp.id}_$dateKey"
                    val attRef = attendanceCol(uid).document(recordId)
                    val revRef = attRef.collection("revisions").document()
                    batch.set(
                        attRef,
                        mapOf(
                            "userId" to uid,
                            "employeeId" to emp.id,
                            "employeeCode" to emp.employeeCode.take(40).ifEmpty { "DA-2027" },
                            "employeeName" to emp.fullName.take(120).ifEmpty { "Employee" },
                            "dateKey" to dateKey,
                            "yearMonth" to DateUtils.yearMonthOf(dateKey),
                            "year" to DateUtils.yearOf(dateKey).toLong(),
                            "status" to AttendanceStatus.ON.name,
                            "markedTimeLabel" to timeLabel,
                            "note" to "Bulk marked present",
                            "revisionCount" to 1L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    batch.set(
                        revRef,
                        mapOf(
                            "userId" to uid,
                            "recordId" to recordId,
                            "employeeId" to emp.id,
                            "dateKey" to dateKey,
                            "previousStatus" to "NONE",
                            "newStatus" to AttendanceStatus.ON.name,
                            "reason" to "Bulk mark all present",
                            "changedAtLabel" to stampLabel,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(unmarked.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackupJson(
        userId: String,
        jsonContent: String,
        existingEmployeeIds: Set<String>,
        existingRecordIds: Set<String>,
    ): Result<Pair<Int, Int>> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            ensureOwnerSettings(uid).getOrThrow()

            val root = JSONObject(jsonContent)
            val empArr = root.optJSONArray("employees") ?: JSONArray()
            val attArr = root.optJSONArray("attendance") ?: JSONArray()

            // Restore settings safely if present
            root.optJSONObject("settings")?.let { s ->
                val holidayList = mutableListOf<String>()
                s.optJSONArray("customHolidays")?.let { arr ->
                    for (i in 0 until arr.length().coerceAtMost(100)) {
                        arr.optString(i).takeIf { Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(it) }?.let {
                            holidayList.add(it)
                        }
                    }
                }
                updateOwnerSettings(
                    userId = uid,
                    organizationName = s.optString("organizationName", "Duty Attendance 2027"),
                    darkThemeEnabled = s.optBoolean("darkThemeEnabled", true),
                    customHolidays = holidayList
                )
            }

            var restoredEmployees = 0
            val empOps = mutableListOf<Pair<String, Map<String, Any>>>()
            for (i in 0 until empArr.length()) {
                val o = empArr.optJSONObject(i) ?: continue
                val rawDocId = o.optString("docId").filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(128)
                val docId = rawDocId.ifBlank { employeesCol(uid).document().id }
                val fullName = o.optString("fullName").trim().take(120)
                if (fullName.isEmpty()) continue
                val gender = Gender.fromRaw(o.optString("gender")).name
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "employeeCode" to o.optString("employeeCode", "DA-2027-0001").take(40),
                    "fullName" to fullName,
                    "age" to o.optLong("age", 0L).coerceIn(0L, 120L),
                    "dateOfBirth" to o.optString("dateOfBirth", "").take(30),
                    "gender" to gender,
                    "mobile" to o.optString("mobile", "").take(30),
                    "email" to o.optString("email", "").take(150),
                    "address" to o.optString("address", "").take(400),
                    "joiningDate" to o.optString("joiningDate", DateUtils.todayKey()).take(30),
                    "dutyType" to o.optString("dutyType", "").take(100),
                    "notes" to o.optString("notes", "").take(1000),
                    "archived" to o.optBoolean("archived", false),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                val photo = o.optString("photoData", "")
                if (photo.isNotBlank()) payload["photoData"] = photo.take(160_000)
                empOps.add(docId to payload)
            }

            empOps.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, payload) ->
                    val ref = employeesCol(uid).document(docId)
                    if (docId in existingEmployeeIds) {
                        val updateMap = payload.toMutableMap().apply { remove("userId") }
                        batch.update(ref, updateMap)
                    } else {
                        val createMap = payload.toMutableMap().apply {
                            put("createdAt", FieldValue.serverTimestamp())
                        }
                        batch.set(ref, createMap)
                    }
                    restoredEmployees++
                }
                batch.commit().await()
            }

            var restoredAttendance = 0
            val attOps = mutableListOf<Pair<String, Map<String, Any>>>()
            for (i in 0 until attArr.length()) {
                val o = attArr.optJSONObject(i) ?: continue
                val empId = o.optString("employeeId").filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(128)
                val dateKey = o.optString("dateKey")
                if (empId.isBlank() || !Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) continue
                val recordId = "${empId}_$dateKey"
                val status = AttendanceStatus.fromRaw(o.optString("status")).name
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "employeeId" to empId,
                    "employeeCode" to o.optString("employeeCode", "DA-2027").take(40).ifEmpty { "DA-2027" },
                    "employeeName" to o.optString("employeeName", "Employee").take(120).ifEmpty { "Employee" },
                    "dateKey" to dateKey,
                    "yearMonth" to DateUtils.yearMonthOf(dateKey),
                    "year" to DateUtils.yearOf(dateKey).toLong(),
                    "status" to status,
                    "markedTimeLabel" to o.optString("markedTimeLabel", "09:00 AM").take(40),
                    "note" to o.optString("note", "").take(400),
                    "revisionCount" to o.optLong("revisionCount", 1L).coerceIn(1L, 10_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                attOps.add(recordId to payload)
            }

            attOps.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (recordId, payload) ->
                    val ref = attendanceCol(uid).document(recordId)
                    if (recordId in existingRecordIds) {
                        val updateMap = payload.toMutableMap().apply {
                            remove("userId")
                            remove("employeeId")
                            remove("dateKey")
                            remove("yearMonth")
                            remove("year")
                        }
                        batch.update(ref, updateMap)
                    } else {
                        val createMap = payload.toMutableMap().apply {
                            put("createdAt", FieldValue.serverTimestamp())
                        }
                        batch.set(ref, createMap)
                    }
                    restoredAttendance++
                }
                batch.commit().await()
            }

            Result.success(restoredEmployees to restoredAttendance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
