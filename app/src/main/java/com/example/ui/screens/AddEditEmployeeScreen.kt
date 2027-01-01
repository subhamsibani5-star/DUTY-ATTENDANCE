package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DateUtils
import com.example.data.Employee
import com.example.data.Gender
import com.example.data.PhotoManager
import com.example.ui.components.EmployeeAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.PrivacyNoticeBanner
import com.example.ui.theme.DutyTheme
import kotlinx.coroutines.launch

@Composable
fun AddEditEmployeeScreen(
    existingEmployee: Employee?,
    autoCodePreview: String,
    isBusy: Boolean,
    onSave: (Employee, Boolean) -> Unit,
    onCancel: () -> Unit,
    onMessage: (String) -> Unit,
) {
    BackHandler { onCancel() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEdit = existingEmployee != null

    var fullName by remember(existingEmployee?.id) { mutableStateOf(existingEmployee?.fullName.orEmpty()) }
    var employeeCode by remember(existingEmployee?.id, autoCodePreview) {
        mutableStateOf(existingEmployee?.employeeCode?.ifBlank { autoCodePreview } ?: autoCodePreview)
    }
    var dateOfBirth by remember(existingEmployee?.id) { mutableStateOf(existingEmployee?.dateOfBirth.orEmpty()) }
    var ageText by remember(existingEmployee?.id) {
        mutableStateOf(existingEmployee?.age?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var gender by remember(existingEmployee?.id) { mutableStateOf(existingEmployee?.genderEnum ?: Gender.MALE) }
    var mobile by remember(existingEmployee?.id) { mutableStateOf(existingEmployee?.mobile.orEmpty()) }
    var email by remember(existingEmployee?.id) { mutableStateOf(existingEmployee?.email.orEmpty()) }
    var address by remember(existingEmployee?.id) { mutableStateOf(existingEmployee?.address.orEmpty()) }
    var joiningDate by remember(existingEmployee?.id) {
        mutableStateOf(existingEmployee?.joiningDate?.ifBlank { DateUtils.todayKey() } ?: DateUtils.todayKey())
    }
    var dutyType by remember(existingEmployee?.id) { mutableStateOf(existingEmployee?.dutyType.orEmpty()) }
    var notes by remember(existingEmployee?.id) { mutableStateOf(existingEmployee?.notes.orEmpty()) }
    var photoData by remember(existingEmployee?.id) { mutableStateOf(existingEmployee?.photoData.orEmpty()) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val avatarCacheKey = remember(existingEmployee?.id, photoData.hashCode()) {
        existingEmployee?.id?.takeIf { it.isNotBlank() } ?: "draft_${photoData.hashCode()}"
    }

    fun processSelectedUri(uri: Uri) {
        scope.launch {
            isProcessingPhoto = true
            PhotoManager.encodeUriToBase64Thumbnail(context, uri)
                .onSuccess { encoded ->
                    photoData = encoded
                    PhotoManager.invalidateCache(avatarCacheKey)
                    onMessage("Photo compressed and ready for encrypted private storage.")
                }
                .onFailure { err ->
                    onMessage(err.localizedMessage ?: "Failed to process selected photo.")
                }
            isProcessingPhoto = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) processSelectedUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            processSelectedUri(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = PhotoManager.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            onMessage("Camera permission denied. You can still choose a photo from your gallery.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PrivacyNoticeBanner(
            text = "Private consent notice: Employee photos, phone numbers, email addresses, and personal notes are stored exclusively inside your private owner account and are never shared publicly."
        )

        // Photo Capture & Upload Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = DutyTheme.colors.gold.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                EmployeeAvatar(
                    employeeId = avatarCacheKey,
                    fullName = fullName.ifBlank { "New Staff" },
                    photoData = photoData,
                    size = 78.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isEdit) "Update Employee Photo" else "Employee Profile Photo",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (isProcessingPhoto) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Optimizing photo…", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPermission) {
                                        val uri = PhotoManager.createCameraCaptureUri(context)
                                        pendingCameraUri = uri
                                        cameraLauncher.launch(uri)
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("capture_photo_button")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Camera", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("pick_photo_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Gallery", maxLines = 1, softWrap = false)
                            }
                        }
                        if (photoData.isNotBlank()) {
                            OutlinedButton(
                                onClick = { photoData = "" },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, DutyTheme.colors.dutyOff.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DutyTheme.colors.dutyOff)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remove Photo", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Core Identity Section
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
            Text(
                text = "Identity & Duty Role",
                style = MaterialTheme.typography.titleMedium,
                color = DutyTheme.colors.gold
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = employeeCode,
                onValueChange = { if (isEdit) employeeCode = it.take(40) },
                label = { Text(if (isEdit) "Employee ID" else "Employee ID (Auto-Generated)") },
                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                readOnly = !isEdit,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("employee_code_input")
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it.take(120)
                    if (nameError != null) nameError = null
                },
                label = { Text("Full Name *") },
                isError = nameError != null,
                supportingText = nameError?.let { msg -> { Text(msg) } },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("employee_name_input")
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = dutyType,
                onValueChange = { dutyType = it.take(100) },
                label = { Text("Job Position / Duty Type") },
                placeholder = { Text("e.g., Field Supervisor, Night Guard, Driver") },
                leadingIcon = { Icon(Icons.Rounded.Work, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("employee_duty_input")
            )
            Spacer(Modifier.height(10.dp))

            Text("Gender", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Gender.entries.forEach { option ->
                    FilterChip(
                        selected = gender == option,
                        onClick = { gender = option },
                        label = { Text(option.displayLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DutyTheme.colors.goldContainer,
                            selectedLabelColor = DutyTheme.colors.gold
                        ),
                        modifier = Modifier.testTag("gender_${option.name.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = dateOfBirth,
                    onValueChange = { raw ->
                        dateOfBirth = raw.take(10)
                        DateUtils.calculateAgeFromDob(dateOfBirth)?.let { autoAge ->
                            ageText = autoAge.toString()
                        }
                    },
                    label = { Text("Date of Birth") },
                    placeholder = { Text("YYYY-MM-DD") },
                    leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f).testTag("employee_dob_input")
                )
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { raw -> ageText = raw.filter { it.isDigit() }.take(3) },
                    label = { Text("Age") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.8f).testTag("employee_age_input")
                )
            }
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = joiningDate,
                onValueChange = { joiningDate = it.take(10) },
                label = { Text("Joining Date (YYYY-MM-DD)") },
                leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("employee_joining_input")
            )
        }

        // Contact & Notes Section
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
            Text(
                text = "Contact & Additional Notes",
                style = MaterialTheme.typography.titleMedium,
                color = DutyTheme.colors.electricBlue
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = mobile,
                onValueChange = { mobile = it.take(30) },
                label = { Text("Mobile Number") },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("employee_mobile_input")
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it.take(150) },
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("employee_email_input")
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = address,
                onValueChange = { address = it.take(400) },
                label = { Text("Address") },
                leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("employee_address_input")
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1000) },
                label = { Text("Additional Notes") },
                leadingIcon = { Icon(Icons.Rounded.Notes, contentDescription = null) },
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("employee_notes_input")
            )
        }

        if (isEdit) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DutyTheme.colors.dutyOnContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Safe editing enabled: updating this profile never modifies or removes permanent attendance history.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = DutyTheme.colors.dutyOn,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val trimmedName = fullName.trim()
                    if (trimmedName.isEmpty()) {
                        nameError = "Please enter the employee's full name."
                        return@Button
                    }
                    val draft = Employee(
                        id = existingEmployee?.id.orEmpty(),
                        userId = existingEmployee?.userId.orEmpty(),
                        employeeCode = if (isEdit) employeeCode.trim() else "",
                        fullName = trimmedName,
                        age = (ageText.toLongOrNull() ?: 0L).coerceIn(0L, 120L),
                        dateOfBirth = dateOfBirth.trim(),
                        gender = gender.name,
                        mobile = mobile.trim(),
                        email = email.trim(),
                        address = address.trim(),
                        joiningDate = joiningDate.trim().ifEmpty { DateUtils.todayKey() },
                        dutyType = dutyType.trim(),
                        notes = notes.trim(),
                        photoData = photoData,
                        archived = existingEmployee?.archived ?: false,
                        createdAt = existingEmployee?.createdAt,
                        updatedAt = null
                    )
                    onSave(draft, isEdit)
                },
                enabled = !isBusy && !isProcessingPhoto,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DutyTheme.colors.gold),
                modifier = Modifier.weight(1.4f).height(52.dp).testTag("save_employee_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEdit) "Save Changes" else "Save Employee")
                }
            }
        }
    }
}
