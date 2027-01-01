package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttendanceStatus
import com.example.data.MonthlySummary
import com.example.data.PhotoManager
import com.example.ui.theme.DutyTheme

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = DutyTheme.colors.glassBorder,
    backgroundColor: Color = DutyTheme.colors.glassSurface,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(
            brush = Brush.linearGradient(
                colors = if (DutyTheme.colors.isDark) {
                    listOf(backgroundColor, backgroundColor.copy(alpha = 0.78f))
                } else {
                    listOf(backgroundColor, backgroundColor)
                }
            )
        )
        .border(BorderStroke(1.dp, borderColor), shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
        .padding(contentPadding)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun EmployeeAvatar(
    employeeId: String,
    fullName: String,
    photoData: String,
    size: Dp = 48.dp,
    ringColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    var bitmap by remember(employeeId, photoData) {
        mutableStateOf<ImageBitmap?>(
            if (photoData.isNotBlank()) PhotoManager.getCachedBitmap(employeeId) else null
        )
    }

    LaunchedEffect(employeeId, photoData) {
        bitmap = if (photoData.isNotBlank()) {
            PhotoManager.decodeBase64ToBitmap(employeeId, photoData)
        } else {
            null
        }
    }

    val initials = remember(fullName) {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "EM"
        }
    }

    val borderStroke = ringColor ?: DutyTheme.colors.gold.copy(alpha = 0.5f)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        DutyTheme.colors.electricBlue.copy(alpha = 0.85f),
                        DutyTheme.colors.gold.copy(alpha = 0.7f)
                    )
                )
            )
            .border(1.5.dp, borderStroke, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "Profile photo of $fullName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            Text(
                text = initials,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (size.value * 0.34f).sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun DutyStatusBadge(
    status: AttendanceStatus?,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, icon, label) = when (status) {
        AttendanceStatus.ON -> Quadruple(
            DutyTheme.colors.dutyOnContainer,
            DutyTheme.colors.dutyOn,
            Icons.Rounded.CheckCircle,
            "ON • Present"
        )
        AttendanceStatus.OFF -> Quadruple(
            DutyTheme.colors.dutyOffContainer,
            DutyTheme.colors.dutyOff,
            Icons.Rounded.Cancel,
            "OFF • Absent"
        )
        null -> Quadruple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.HourglassEmpty,
            "Unmarked"
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    GlassCard(
        modifier = modifier,
        borderColor = accentColor.copy(alpha = 0.32f),
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AttendanceRingGauge(
    percentage: Float,
    size: Dp = 104.dp,
    strokeWidth: Dp = 10.dp,
    label: String = "Today",
    accentColor: Color = DutyTheme.colors.dutyOn,
    trackColor: Color = Color.White.copy(alpha = 0.14f),
    textColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (percentage / 100f).coerceIn(0f, 1f) * 360f,
        animationSpec = spring(stiffness = 220f),
        label = "ring_sweep"
    )

    val goldBrightColor = DutyTheme.colors.goldBright
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(strokeWidth / 2)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            if (animatedSweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(accentColor, goldBrightColor, accentColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    style = stroke
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${percentage.toInt()}%",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = textColor.copy(alpha = 0.72f)
                )
            )
        }
    }
}

@Composable
fun YearlyAttendanceBarChart(
    monthly: List<MonthlySummary>,
    modifier: Modifier = Modifier,
    onMonthClick: ((Int) -> Unit)? = null,
) {
    val presentColor = DutyTheme.colors.dutyOn
    val absentColor = DutyTheme.colors.dutyOff
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val maxTotal = remember(monthly) {
        monthly.maxOfOrNull { it.presentCount + it.absentCount }?.coerceAtLeast(1) ?: 1
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .padding(horizontal = 4.dp)
        ) {
            val count = monthly.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.54f).coerceIn(8f, 28f)
            val maxH = size.height - 8f

            monthly.forEachIndexed { idx, summary ->
                val centerX = idx * slotW + slotW / 2f
                val left = centerX - barW / 2f

                // Track background
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 4f),
                    size = Size(barW, maxH),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                val total = summary.presentCount + summary.absentCount
                if (total > 0) {
                    val totalH = (total.toFloat() / maxTotal.toFloat()) * maxH
                    val presentH = (summary.presentCount.toFloat() / total.toFloat()) * totalH
                    val absentH = totalH - presentH

                    if (absentH > 0f) {
                        drawRoundRect(
                            color = absentColor,
                            topLeft = Offset(left, 4f + maxH - totalH),
                            size = Size(barW, absentH),
                            cornerRadius = CornerRadius(5f, 5f)
                        )
                    }
                    if (presentH > 0f) {
                        drawRoundRect(
                            color = presentColor,
                            topLeft = Offset(left, 4f + maxH - presentH),
                            size = Size(barW, presentH),
                            cornerRadius = CornerRadius(5f, 5f)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            monthly.forEachIndexed { idx, m ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .let { mod ->
                            if (onMonthClick != null) mod.clickable { onMonthClick(idx) } else mod
                        }
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = m.shortLabel.take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (m.presentCount + m.absentCount > 0)
                            DutyTheme.colors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(color = presentColor, label = "ON (Present)")
            LegendDot(color = absentColor, label = "OFF (Absent)")
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PrivacyNoticeBanner(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, DutyTheme.colors.electricBlue.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Private data protection",
                tint = DutyTheme.colors.electricBlue,
                modifier = Modifier.size(18.dp).padding(top = 1.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (isDestructive) DutyTheme.colors.dutyOff else DutyTheme.colors.gold
            )
        },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) DutyTheme.colors.dutyOff else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("dialog_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("dialog_cancel_button")) {
                Text("Cancel")
            }
        }
    )
}
