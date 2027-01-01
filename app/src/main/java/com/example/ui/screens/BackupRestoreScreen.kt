package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BackupPreview
import com.example.data.DateUtils
import com.example.data.ReportExporter
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.PrivacyNoticeBanner
import com.example.ui.theme.DutyTheme
import kotlinx.coroutines.launch

@Composable
fun BackupRestoreScreen(
    employeeCount: Int,
    archivedCount: Int,
    attendanceCount: Int,
    isBusy: Boolean,
    onExportBackup: (android.net.Uri) -> Unit,
    onRestoreBackup: (BackupPreview, () -> Unit) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingRestore by remember { mutableStateOf<BackupPreview?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ReportExporter.parseBackupPreview(context, uri)
                    .onSuccess { preview -> pendingRestore = preview }
                    .onFailure { onMessage(it.localizedMessage ?: "Invalid backup file.") }
            }
        }
    }

    pendingRestore?.let { preview ->
        ConfirmActionDialog(
            title = "Restore Backup?",
            message = "This backup was created on ${preview.exportedAtLabel} and contains ${preview.employeeCount} employee profiles and ${preview.attendanceCount} attendance records. Existing matching records will be updated and new records will be added without deleting unrelated history.",
            confirmLabel = "Restore Now",
            isDestructive = false,
            onConfirm = {
                onRestoreBackup(preview) { pendingRestore = null }
            },
            onDismiss = { pendingRestore = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cloud Inventory Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = DutyTheme.colors.gold.copy(alpha = 0.4f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = DutyTheme.colors.dutyOn, modifier = Modifier.size(28.dp))
                Column {
                    Text("Live Cloud Database Status", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Synced securely with offline persistence enabled",
                        style = MaterialTheme.typography.bodySmall,
                        color = DutyTheme.colors.dutyOn
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                InventoryTile("Employees", employeeCount.toString(), DutyTheme.colors.electricBlue, Modifier.weight(1f))
                InventoryTile("Archived", archivedCount.toString(), DutyTheme.colors.gold, Modifier.weight(1f))
                InventoryTile("Records", attendanceCount.toString(), DutyTheme.colors.dutyOn, Modifier.weight(1f))
            }
        }

        // Export Full Backup
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = DutyTheme.colors.gold)
                Text("Create Full Backup", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Saves all employee profiles (including photos), permanent 2027 attendance history, custom holidays, and settings into a portable JSON file via Android's secure file picker.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    val fileName = "duty_attendance_backup_${DateUtils.todayKey()}.json"
                    exportLauncher.launch(fileName)
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DutyTheme.colors.gold, contentColor = Color(0xFF0A0F1A)),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("backup_export_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color(0xFF0A0F1A))
                } else {
                    Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export JSON Backup")
                }
            }
        }

        // Restore Backup
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Restore, contentDescription = null, tint = DutyTheme.colors.electricBlue)
                Text("Restore from Backup", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Select a previously exported Duty Attendance JSON backup file. You'll preview the exact record count before restoring into your private cloud database.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("backup_restore_button")
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Choose Backup File to Restore")
            }
        }

        PrivacyNoticeBanner(
            text = "Keep backup files in a private, secure location because they contain employee contact details and photos."
        )

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun InventoryTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(color = accent, fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
