package com.sipp.water.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sipp.water.DailySummary
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StatsScreen(
    last7Days: List<DailySummary>,
    streakDays: Int
) {
    val nf = remember { NumberFormat.getIntegerInstance(Locale.US) }
    var selectedIndex by remember(last7Days.size) {
        mutableIntStateOf((last7Days.size - 1).coerceAtLeast(0))
    }

    val averageMl = if (last7Days.isEmpty()) 0 else last7Days.sumOf { it.totalMl } / last7Days.size
    val completedDays = last7Days.count { it.reachedGoal }
    val selectedDay = last7Days.getOrNull(selectedIndex)
    val maxBarValue = maxOf(
        last7Days.maxOfOrNull { maxOf(it.totalMl, it.goalMl) } ?: 2000,
        500
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SippColors.Background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "สถิติ",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp)
                )
                Text(
                    text = "ภาพรวมการดื่มน้ำ 7 วันล่าสุด",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SippColors.Muted
                )
            }
        }

        // Summary Bento Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricCard(
                    title = "Streak",
                    value = "$streakDays",
                    unit = "วันติด",
                    bg = SippColors.MintSoft,
                    accent = SippColors.MintDark,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "เฉลี่ย/วัน",
                    value = nf.format(averageMl),
                    unit = "ml",
                    bg = SippColors.SkySoft,
                    accent = SippColors.SkyDark,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "ครบเป้า",
                    value = "$completedDays/7",
                    unit = "วัน",
                    bg = SippColors.LavenderSoft,
                    accent = SippColors.LavenderDark,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-day Bar Chart Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = SippColors.Surface,
                border = BorderStroke(1.dp, SippColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "กราฟรายสัปดาห์",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = selectedDay?.let {
                                    "${thaiDateLabel(it.date)} • ${nf.format(it.totalMl)} / ${nf.format(it.goalMl)} ml"
                                } ?: "",
                                fontSize = 12.sp,
                                color = SippColors.Muted
                            )
                        }
                        if (selectedDay?.reachedGoal == true) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SippColors.MintSoft
                            ) {
                                Text(
                                    text = "ครบเป้า ✓",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SippColors.MintDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Dashed goal line + bars
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                    ) {
                        val goalRatio = (selectedDay?.goalMl ?: 2000).toFloat() / maxBarValue.toFloat()

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val chartHeight = size.height - 28.dp.toPx()
                            val goalY = chartHeight * (1f - goalRatio.coerceIn(0f, 1f))
                            drawLine(
                                color = SippColors.Border,
                                start = Offset(0f, goalY),
                                end = Offset(size.width, goalY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            last7Days.forEachIndexed { index, summary ->
                                val isSelected = index == selectedIndex
                                val fraction = (summary.totalMl.toFloat() / maxBarValue.toFloat()).coerceIn(0f, 1f)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedIndex = index }
                                        .padding(horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(142.dp)
                                            .fillMaxWidth(),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val barWidth = 22.dp.toPx()
                                            val x = (size.width - barWidth) / 2f
                                            // Background rail
                                            drawRoundRect(
                                                color = SippColors.SurfaceAlt,
                                                topLeft = Offset(x, 0f),
                                                size = Size(barWidth, size.height),
                                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                            )
                                            // Active bar
                                            val barHeight = maxOf(
                                                if (summary.totalMl > 0) 10.dp.toPx() else 0f,
                                                size.height * fraction
                                            )
                                            if (barHeight > 0f) {
                                                val color = when {
                                                    summary.reachedGoal -> SippColors.Mint
                                                    isSelected -> SippColors.SkyDark
                                                    else -> SippColors.Sky.copy(alpha = 0.72f)
                                                }
                                                drawRoundRect(
                                                    color = color,
                                                    topLeft = Offset(x, size.height - barHeight),
                                                    size = Size(barWidth, barHeight),
                                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = thaiShortDay(summary.date),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) SippColors.Ink else SippColors.Muted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Breakdown List
        item {
            Text(
                text = "รายละเอียดรายวัน",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        itemsIndexed(last7Days.reversed()) { _, summary ->
            val pct = (summary.progress * 100).toInt()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SippColors.Surface,
                border = BorderStroke(1.dp, SippColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = thaiDateLabel(summary.date),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = SippColors.Ink
                            )
                            if (summary.reachedGoal) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(SippColors.MintSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = SippColors.MintDark,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${nf.format(summary.totalMl)} ml ($pct%)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (summary.reachedGoal) SippColors.MintDark else SippColors.InkSoft
                        )
                    }
                    LinearProgressIndicator(
                        progress = { summary.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (summary.reachedGoal) SippColors.Mint else SippColors.Sky,
                        trackColor = SippColors.SurfaceAlt,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatMetricCard(
    title: String,
    value: String,
    unit: String,
    bg: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 15.dp, horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = accent
            )
            Text(
                text = value,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = SippColors.Ink
            )
            Text(
                text = unit,
                fontSize = 11.sp,
                color = SippColors.InkSoft
            )
        }
    }
}

private fun thaiShortDay(date: LocalDate): String {
    if (date == LocalDate.now()) return "วันนี้"
    return when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "จ."
        DayOfWeek.TUESDAY -> "อ."
        DayOfWeek.WEDNESDAY -> "พ."
        DayOfWeek.THURSDAY -> "พฤ."
        DayOfWeek.FRIDAY -> "ศ."
        DayOfWeek.SATURDAY -> "ส."
        DayOfWeek.SUNDAY -> "อา."
    }
}

private fun thaiDateLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "วันนี้"
        today.minusDays(1) -> "เมื่อวาน"
        else -> date.format(DateTimeFormatter.ofPattern("d MMM", Locale("th", "TH")))
    }
}
