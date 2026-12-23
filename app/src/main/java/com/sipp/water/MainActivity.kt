package com.sipp.water

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sipp.water.ui.SettingsScreen
import com.sipp.water.ui.SippColors
import com.sipp.water.ui.SippTheme
import com.sipp.water.ui.StatsScreen
import com.sipp.water.ui.TodayScreen
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class SippTab(val label: String, val icon: ImageVector) {
    TODAY("วันนี้", Icons.Rounded.WaterDrop),
    STATS("สถิติ", Icons.Rounded.BarChart),
    SETTINGS("ตั้งค่า", Icons.Rounded.Tune)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.ensureChannels(this)

        val settings = WaterRepository.getSettings(this)
        if (settings.remindersEnabled && WaterRepository.getNextReminderMillis(this) == null) {
            ReminderScheduler.scheduleNextReminder(this, settings)
        }

        setContent {
            SippTheme {
                SippApp()
            }
        }
    }
}

@Composable
private fun SippApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(SippTab.TODAY) }
    var settings by remember { mutableStateOf(WaterRepository.getSettings(context)) }
    var todayLogs by remember { mutableStateOf(WaterRepository.getLogsForDate(context, LocalDate.now())) }
    var last7Days by remember { mutableStateOf(WaterRepository.getLast7Days(context)) }
    var streakDays by remember { mutableStateOf(WaterRepository.calculateStreak(context)) }
    var nextReminderMillis by remember { mutableStateOf(WaterRepository.getNextReminderMillis(context)) }
    var isSnoozed by remember { mutableStateOf(WaterRepository.isNextReminderSnoozed(context)) }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    fun refreshState() {
        settings = WaterRepository.getSettings(context)
        todayLogs = WaterRepository.getLogsForDate(context, LocalDate.now())
        last7Days = WaterRepository.getLast7Days(context)
        streakDays = WaterRepository.calculateStreak(context)
        nextReminderMillis = WaterRepository.getNextReminderMillis(context)
        isSnoozed = WaterRepository.isNextReminderSnoozed(context)
        hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            ReminderScheduler.scheduleNextReminder(context, settings)
            refreshState()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Refresh whenever the user returns from notification actions or background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val requestNotifPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val showToast: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(SippColors.Background)
            .statusBarsPadding(),
        containerColor = SippColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            SippBottomBar(
                currentTab = currentTab,
                onSelect = {
                    currentTab = it
                    refreshState()
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                SippTab.TODAY -> TodayScreen(
                    todayTotalMl = todayLogs.sumOf { it.amountMl },
                    todayLogs = todayLogs,
                    settings = settings,
                    streakDays = streakDays,
                    nextReminderMillis = nextReminderMillis,
                    isSnoozed = isSnoozed,
                    hasNotificationPermission = hasNotificationPermission,
                    onAddWater = { amount ->
                        WaterRepository.addLog(context, amountMl = amount, source = "app")
                        refreshState()
                        showToast("เพิ่มน้ำ +$amount ml แล้ว")
                    },
                    onUndo = {
                        val removed = WaterRepository.undoLastToday(context)
                        refreshState()
                        if (removed != null) {
                            showToast("ย้อนกลับรายการ +${removed.amountMl} ml แล้ว")
                        }
                    },
                    onDeleteLog = { id ->
                        WaterRepository.deleteLog(context, id)
                        refreshState()
                    },
                    onTestNotification = {
                        if (NotificationHelper.hasNotificationPermission(context)) {
                            NotificationHelper.showReminderNotification(context)
                            showToast("ส่งแจ้งเตือนทดสอบแล้ว ลองปัดลงเพื่อกด ✓ หรือ ✗")
                        } else {
                            requestNotifPermission()
                        }
                    },
                    onRequestPermission = requestNotifPermission
                )

                SippTab.STATS -> StatsScreen(
                    last7Days = last7Days,
                    streakDays = streakDays
                )

                SippTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    onUpdateSettings = { updated ->
                        val scheduleChanged =
                            updated.remindersEnabled != settings.remindersEnabled ||
                                updated.intervalMinutes != settings.intervalMinutes ||
                                updated.startHour != settings.startHour ||
                                updated.startMinute != settings.startMinute ||
                                updated.endHour != settings.endHour ||
                                updated.endMinute != settings.endMinute

                        WaterRepository.saveSettings(context, updated)
                        if (scheduleChanged) {
                            if (updated.remindersEnabled) {
                                ReminderScheduler.scheduleNextReminder(context, updated)
                            } else {
                                ReminderScheduler.cancelReminder(context)
                            }
                        }
                        refreshState()
                    },
                    onTestNotification = {
                        if (NotificationHelper.hasNotificationPermission(context)) {
                            NotificationHelper.showReminderNotification(context)
                            showToast("ส่งแจ้งเตือนทดสอบแล้ว ลองกด ✓ หรือ ✗ บนแจ้งเตือน")
                        } else {
                            requestNotifPermission()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SippBottomBar(
    currentTab: SippTab,
    onSelect: (SippTab) -> Unit
) {
    Surface(
        color = SippColors.Surface,
        border = BorderStroke(1.dp, SippColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SippTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) SippColors.SkySoft else Color.Transparent)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) SippColors.SkyDark else SippColors.Muted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) SippColors.SkyDark else SippColors.Muted
                        )
                    }
                }
            }
        }
    }
}
