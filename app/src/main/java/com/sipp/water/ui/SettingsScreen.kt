package com.sipp.water.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sipp.water.ReminderScheduler
import com.sipp.water.WaterSettings
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: WaterSettings,
    onUpdateSettings: (WaterSettings) -> Unit,
    onTestNotification: () -> Unit
) {
    val context = LocalContext.current
    val nf = remember { NumberFormat.getIntegerInstance(Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SippColors.Background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "ตั้งค่า",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp)
                )
                Text(
                    text = "ปรับเป้าหมายและจังหวะการแจ้งเตือน",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SippColors.Muted
                )
            }
        }

        // Daily Goal Card
        item {
            SettingsCard(title = "เป้าหมายต่อวัน") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${nf.format(settings.dailyGoalMl)} ml",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = SippColors.Ink
                    )
                    Text(
                        text = "ประมาณ ${(settings.dailyGoalMl / 250f).roundToInt()} แก้ว",
                        fontSize = 12.sp,
                        color = SippColors.Muted
                    )
                }

                Slider(
                    value = settings.dailyGoalMl.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 50f).roundToInt() * 50).coerceIn(1000, 4000)
                        onUpdateSettings(settings.copy(dailyGoalMl = snapped))
                    },
                    valueRange = 1000f..4000f,
                    colors = SliderDefaults.colors(
                        thumbColor = SippColors.SkyDark,
                        activeTrackColor = SippColors.Sky,
                        inactiveTrackColor = SippColors.SurfaceAlt
                    )
                )

                // Weight calculator row
                val recommendedFromWeight = ((settings.weightKg * 33) / 50f).roundToInt() * 50
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "คำนวณจากน้ำหนักตัว (${settings.weightKg} กก.)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = SippColors.InkSoft
                        )
                        Text(
                            text = "แนะนำ ${nf.format(recommendedFromWeight)} ml/วัน",
                            fontSize = 12.sp,
                            color = SippColors.MintDark
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SippColors.MintSoft,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                onUpdateSettings(
                                    settings.copy(dailyGoalMl = recommendedFromWeight.coerceIn(1000, 4000))
                                )
                            }
                    ) {
                        Text(
                            text = "ใช้ค่านี้",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SippColors.MintDark,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Slider(
                    value = settings.weightKg.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(weightKg = it.roundToInt())) },
                    valueRange = 35f..130f,
                    colors = SliderDefaults.colors(
                        thumbColor = SippColors.MintDark,
                        activeTrackColor = SippColors.Mint,
                        inactiveTrackColor = SippColors.SurfaceAlt
                    )
                )
            }
        }

        // Default cup when pressing checkmark in notification
        item {
            SettingsCard(title = "ปริมาณเมื่อกด ✓ ในแจ้งเตือน") {
                Text(
                    text = "เวลากดติ๊กถูกบนแถบแจ้งเตือน ระบบจะบันทึกปริมาณนี้ทันที",
                    fontSize = 12.sp,
                    color = SippColors.Muted
                )
                ChipSelectorRow(
                    options = listOf(150, 200, 250, 300, 350, 500),
                    selected = settings.defaultCupMl,
                    label = { "$it ml" },
                    activeBg = SippColors.SkySoft,
                    activeFg = SippColors.SkyDark,
                    onSelect = { onUpdateSettings(settings.copy(defaultCupMl = it)) }
                )
            }
        }

        // Reminders Card
        item {
            SettingsCard(title = "การแจ้งเตือน") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "เปิดเตือนดื่มน้ำอัตโนมัติ",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = SippColors.Ink
                        )
                        Text(
                            text = "ทำงานออฟไลน์แม้ปิดแอปแล้ว",
                            fontSize = 12.sp,
                            color = SippColors.Muted
                        )
                    }
                    Switch(
                        checked = settings.remindersEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings(settings.copy(remindersEnabled = enabled))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SippColors.MintDark,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = SippColors.Border
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ความถี่ในการเตือน",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = SippColors.InkSoft
                )
                ChipSelectorRow(
                    options = listOf(30, 45, 60, 90, 120, 180),
                    selected = settings.intervalMinutes,
                    label = { if (it >= 60 && it % 60 == 0) "${it / 60} ชม." else "$it น." },
                    activeBg = SippColors.MintSoft,
                    activeFg = SippColors.MintDark,
                    onSelect = { onUpdateSettings(settings.copy(intervalMinutes = it)) }
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ทดเวลาเพิ่มเมื่อกด ✗ (Snooze)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = SippColors.InkSoft
                )
                ChipSelectorRow(
                    options = listOf(5, 10, 15, 20, 30),
                    selected = settings.snoozeMinutes,
                    label = { "+$it น." },
                    activeBg = SippColors.LavenderSoft,
                    activeFg = SippColors.LavenderDark,
                    onSelect = { onUpdateSettings(settings.copy(snoozeMinutes = it)) }
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ช่วงเวลาแจ้งเตือน (ไม่กวนตอนนอน)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = SippColors.InkSoft
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimePickerChip(
                        label = "เริ่ม",
                        timeText = ReminderScheduler.formatTime(settings.startTime),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    onUpdateSettings(settings.copy(startHour = h, startMinute = m))
                                },
                                settings.startHour,
                                settings.startMinute,
                                true
                            ).show()
                        }
                    )
                    TimePickerChip(
                        label = "สิ้นสุด",
                        timeText = ReminderScheduler.formatTime(settings.endTime),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    onUpdateSettings(settings.copy(endHour = h, endMinute = m))
                                },
                                settings.endHour,
                                settings.endMinute,
                                true
                            ).show()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onTestNotification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SippColors.SkyDark,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "ทดสอบแจ้งเตือนทันที (ลองกด ✓ / ✗)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Info footer
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SippColors.SurfaceAlt,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "ข้อมูลทั้งหมดถูกเก็บไว้ในเครื่องของคุณแบบออฟไลน์ 100% ไม่ต้องใช้อินเทอร์เน็ตและไม่มีการส่งข้อมูลออกนอกเครื่อง",
                    fontSize = 12.sp,
                    color = SippColors.InkSoft,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SippColors.Surface,
        border = BorderStroke(1.dp, SippColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            content()
        }
    }
}

@Composable
private fun ChipSelectorRow(
    options: List<Int>,
    selected: Int,
    label: (Int) -> String,
    activeBg: Color,
    activeFg: Color,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSelected) activeBg else SippColors.SurfaceAlt,
                border = if (isSelected) BorderStroke(1.dp, activeFg.copy(alpha = 0.45f)) else null,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(option) }
            ) {
                Text(
                    text = label(option),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) activeFg else SippColors.InkSoft,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun TimePickerChip(
    label: String,
    timeText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SippColors.SurfaceAlt,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = label, fontSize = 11.sp, color = SippColors.Muted)
                Text(
                    text = timeText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SippColors.Ink
                )
            }
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = SippColors.InkSoft,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
