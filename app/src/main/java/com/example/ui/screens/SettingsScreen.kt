package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.OwnerSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.PrivacyNoticeBanner
import com.example.ui.theme.DutyTheme

@Composable
fun SettingsScreen(
    ownerEmail: String,
    settings: OwnerSettings,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onSaveOrganization: (String) -> Unit,
    onToggleHoliday: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    var orgName by remember(settings.organizationName) { mutableStateOf(settings.organizationName) }
    var newHolidayKey by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Owner Account Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = DutyTheme.colors.gold.copy(alpha = 0.4f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = "Verified owner account",
                    tint = DutyTheme.colors.gold,
                    modifier = Modifier.size(34.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Private Owner Account", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = ownerEmail.ifBlank { settings.ownerEmail.ifBlank { "Authenticated Owner" } },
                        style = MaterialTheme.typography.bodySmall,
                        color = DutyTheme.colors.electricBlue
                    )
                    Text(
                        text = "Public registration disabled • Isolated cloud space",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Appearance Card
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = null,
                        tint = DutyTheme.colors.gold
                    )
                    Column {
                        Text("Dark Navy Mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (isDarkTheme) "Luxury midnight navy, gold & blue" else "Crisp architectural light theme",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = onToggleTheme,
                    modifier = Modifier.testTag("settings_theme_switch")
                )
            }
        }

        // Organization Branding Card
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
            Text("Dashboard & Report Label", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = orgName,
                onValueChange = { orgName = it.take(120) },
                label = { Text("Organization / Roster Name") },
                leadingIcon = { Icon(Icons.Rounded.Business, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("settings_org_input")
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onSaveOrganization(orgName) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.align(Alignment.End).testTag("settings_save_org_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Name")
            }
        }

        // Custom 2027 Holidays Manager
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outlineVariant) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Celebration, contentDescription = null, tint = DutyTheme.colors.holiday)
                Text("Custom 2027 Holidays", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Add custom holiday dates (YYYY-MM-DD) in addition to built-in 2027 public holidays.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newHolidayKey,
                    onValueChange = { newHolidayKey = it.take(10) },
                    placeholder = { Text("2027-08-28") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(newHolidayKey.trim())) {
                            onToggleHoliday(newHolidayKey.trim())
                            newHolidayKey = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add custom holiday", modifier = Modifier.size(18.dp))
                }
            }
            if (settings.customHolidays.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                settings.customHolidays.forEach { dateKey ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(DateUtils.formatDisplayFull(dateKey), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onToggleHoliday(dateKey) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove holiday", tint = DutyTheme.colors.dutyOff)
                        }
                    }
                }
            }
        }

        PrivacyNoticeBanner(
            text = "All employee profiles, photos, phone numbers, and attendance logs stay private to your verified account. Offline cache keeps your roster available even without internet access."
        )

        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DutyTheme.colors.dutyOff),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out Securely")
        }

        Spacer(Modifier.height(24.dp))
    }
}
