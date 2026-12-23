package com.sipp.water.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sipp.water.ReminderScheduler
import com.sipp.water.WaterLog
import com.sipp.water.WaterSettings
import java.text.NumberFormat
import java.util.Locale

@Composable
fun TodayScreen(
    todayTotalMl: Int,
    todayLogs: List<WaterLog>,
    settings: WaterSettings,
    streakDays: Int,
    nextReminderMillis: Long?,
    isSnoozed: Boolean,
    hasNotificationPermission: Boolean,
    onAddWater: (Int) -> Unit,
    onUndo: () -> Unit,
    onDeleteLog: (String) -> Unit,
    onTestNotification: () -> Unit,
    onRequestPermission: () -> Unit
) {
    val nf = remember { NumberFormat.getIntegerInstance(Locale.US) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val rawProgress = if (settings.dailyGoalMl > 0) {
        todayTotalMl.toFloat() / settings.dailyGoalMl.toFloat()
    } else 0f
    val percent = (rawProgress * 100).toInt()
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "water_ring_progress"
    )
    val reachedGoal = todayTotalMl >= settings.dailyGoalMl

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SippColors.Background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sipp",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 26.sp,
                            letterSpacing = (-0.8).sp
                        )
                    )
                    Text(
                        text = if (reachedGoal) "ครบเป้าหมายวันนี้แล้ว ✨" else "ค่อย ๆ จิบให้สดชื่นทั้งวัน",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SippColors.Muted
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Streak chip
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (streakDays > 0) SippColors.MintSoft else SippColors.Surface,
                        border = BorderStroke(1.dp, if (streakDays > 0) SippColors.Mint.copy(alpha = 0.45f) else SippColors.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (streakDays > 0) SippColors.MintDark else SippColors.Muted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$streakDays วัน",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (streakDays > 0) SippColors.MintDark else SippColors.InkSoft
                            )
                        }
                    }

                    // Quick test notification button
                    Surface(
                        shape = CircleShape,
                        color = SippColors.Surface,
                        border = BorderStroke(1.dp, SippColors.Border),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (hasNotificationPermission) onTestNotification()
                                else onRequestPermission()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (hasNotificationPermission) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                contentDescription = "ทดสอบแจ้งเตือน",
                                tint = if (hasNotificationPermission) SippColors.SkyDark else SippColors.PeachDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Permission banner if missing
        if (!hasNotificationPermission) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SippColors.PeachSoft,
                    border = BorderStroke(1.dp, SippColors.Peach.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRequestPermission() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = SippColors.PeachDark,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ยังไม่ได้เปิดสิทธิ์แจ้งเตือน",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = SippColors.Ink
                            )
                            Text(
                                text = "แตะที่นี่เพื่ออนุญาตให้แจ้งเตือนดื่มน้ำ",
                                fontSize = 12.sp,
                                color = SippColors.InkSoft
                            )
                        }
                    }
                }
            }
        }

        // Hero Progress Ring Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SippColors.Surface,
                border = BorderStroke(1.dp, SippColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 18.dp.toPx()
                            // Track
                            drawArc(
                                color = SippColors.SurfaceAlt,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            // Progress
                            if (animatedProgress > 0f) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(
                                            SippColors.Sky,
                                            SippColors.Mint,
                                            SippColors.Lavender,
                                            SippColors.Sky
                                        )
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = animatedProgress * 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (reachedGoal) Icons.Rounded.CheckCircle else Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = if (reachedGoal) SippColors.MintDark else SippColors.Sky,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = nf.format(todayTotalMl),
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold,
                                color = SippColors.Ink,
                                letterSpacing = (-1.2).sp
                            )
                            Text(
                                text = "จาก ${nf.format(settings.dailyGoalMl)} ml • $percent%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = SippColors.Muted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Next reminder status pill
                    val reminderLabel = when {
                        !settings.remindersEnabled -> "ปิดการแจ้งเตือนชั่วคราว"
                        nextReminderMillis != null -> {
                            val timeText = ReminderScheduler.formatTriggerTime(nextReminderMillis) ?: "-"
                            if (isSnoozed) "เลื่อนเตือนไว้ที่ $timeText" else "เตือนรอบถัดไป $timeText"
                        }
                        else -> "ยังไม่ตั้งรอบแจ้งเตือน"
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            !settings.remindersEnabled -> SippColors.SurfaceAlt
                            isSnoozed -> SippColors.LavenderSoft
                            else -> SippColors.SkySoft
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = when {
                                    !settings.remindersEnabled -> SippColors.Muted
                                    isSnoozed -> SippColors.LavenderDark
                                    else -> SippColors.SkyDark
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = reminderLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = when {
                                    !settings.remindersEnabled -> SippColors.InkSoft
                                    isSnoozed -> SippColors.LavenderDark
                                    else -> SippColors.SkyDark
                                }
                            )
                        }
                    }
                }
            }
        }

        // Quick Add Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "บันทึกด่วน",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (todayLogs.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SippColors.Surface,
                                border = BorderStroke(1.dp, SippColors.Border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onUndo() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Undo,
                                        contentDescription = "ย้อนกลับ",
                                        tint = SippColors.InkSoft,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "ย้อนกลับ",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = SippColors.InkSoft
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SippColors.LavenderSoft,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showCustomDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "กำหนดเอง",
                                    tint = SippColors.LavenderDark,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "กำหนดเอง",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SippColors.LavenderDark
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val quickPresets = listOf(
                        Triple(150, SippColors.SkySoft, SippColors.SkyDark),
                        Triple(250, SippColors.MintSoft, SippColors.MintDark),
                        Triple(350, SippColors.LavenderSoft, SippColors.LavenderDark),
                        Triple(500, SippColors.PeachSoft, SippColors.PeachDark)
                    )
                    quickPresets.forEach { (amount, bg, fg) ->
                        QuickCupCard(
                            amountMl = amount,
                            containerColor = bg,
                            accentColor = fg,
                            modifier = Modifier.weight(1f),
                            onClick = { onAddWater(amount) }
                        )
                    }
                }
            }
        }

        // Today's Logs Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "บันทึกวันนี้",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${todayLogs.size} ครั้ง",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        if (todayLogs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SippColors.Surface,
                    border = BorderStroke(1.dp, SippColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = SippColors.Border,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "ยังไม่มีรายการวันนี้",
                            fontWeight = FontWeight.Medium,
                            color = SippColors.InkSoft,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "กดปุ่มด้านบนหรือกด ✓ จากการแจ้งเตือนได้เลย",
                            color = SippColors.Muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(todayLogs, key = { it.id }) { log ->
                WaterLogRow(
                    log = log,
                    nf = nf,
                    onDelete = { onDeleteLog(log.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showCustomDialog) {
        CustomAmountDialog(
            initialAmount = settings.defaultCupMl,
            onDismiss = { showCustomDialog = false },
            onConfirm = { amount ->
                showCustomDialog = false
                onAddWater(amount)
            }
        )
    }
}

@Composable
private fun QuickCupCard(
    amountMl: Int,
    containerColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 15.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WaterDrop,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "+$amountMl",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = SippColors.Ink
            )
            Text(
                text = "ml",
                fontSize = 11.sp,
                color = accentColor,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun WaterLogRow(
    log: WaterLog,
    nf: NumberFormat,
    onDelete: () -> Unit
) {
    val isFromNotification = log.source == "notification"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SippColors.Surface,
        border = BorderStroke(1.dp, SippColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isFromNotification) SippColors.MintSoft else SippColors.SkySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFromNotification) Icons.Rounded.CheckCircle else Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = if (isFromNotification) SippColors.MintDark else SippColors.SkyDark,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "+${nf.format(log.amountMl)} ml",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = SippColors.Ink
                )
                Text(
                    text = "${log.formattedTime()} • ${if (isFromNotification) "จากแจ้งเตือน ✓" else "บันทึกในแอป"}",
                    fontSize = 12.sp,
                    color = SippColors.Muted
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "ลบรายการ",
                    tint = SippColors.Muted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomAmountDialog(
    initialAmount: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var text by remember { mutableStateOf(initialAmount.toString()) }
    val parsed = text.toIntOrNull()
    val valid = parsed != null && parsed in 10..2000

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SippColors.Surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text("กำหนดปริมาณเอง", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ใส่ปริมาณน้ำที่ดื่ม (10 – 2,000 ml)",
                    fontSize = 13.sp,
                    color = SippColors.Muted
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() } && value.length <= 4) {
                            text = value
                        }
                    },
                    singleLine = true,
                    suffix = { Text("ml") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (valid) onConfirm(parsed!!) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = SippColors.SkyDark),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("บันทึก")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก", color = SippColors.InkSoft)
            }
        }
    )
}
