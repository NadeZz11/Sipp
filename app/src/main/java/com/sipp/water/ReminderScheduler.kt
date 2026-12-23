package com.sipp.water

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object ReminderScheduler {
    private const val REQUEST_CODE_REMIND = 1001

    private fun remindPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WaterActionReceiver::class.java).apply {
            action = WaterActionReceiver.ACTION_REMIND
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REMIND,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleNextReminder(context: Context, settings: WaterSettings = WaterRepository.getSettings(context)) {
        if (!settings.remindersEnabled) {
            cancelReminder(context)
            return
        }
        val nextTrigger = computeNextTriggerMillis(settings)
        scheduleAlarmAt(context, nextTrigger, isSnoozed = false)
    }

    fun scheduleSnooze(context: Context, settings: WaterSettings = WaterRepository.getSettings(context)) {
        val triggerAt = System.currentTimeMillis() + settings.snoozeMinutes * 60_000L
        scheduleAlarmAt(context, triggerAt, isSnoozed = true)
    }

    fun cancelReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(remindPendingIntent(context))
        WaterRepository.clearNextReminder(context)
    }

    private fun scheduleAlarmAt(context: Context, triggerAtMillis: Long, isSnoozed: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = remindPendingIntent(context)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
        WaterRepository.setNextReminder(context, triggerAtMillis, isSnoozed)
    }

    private fun computeNextTriggerMillis(settings: WaterSettings): Long {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        var candidate = now.plusMinutes(settings.intervalMinutes.toLong())

        val start = settings.startTime
        val end = settings.endTime

        val candidateTime = candidate.toLocalTime()
        if (start <= end) {
            // Normal daytime schedule (e.g., 08:00 - 22:00)
            candidate = when {
                candidateTime.isBefore(start) -> LocalDateTime.of(candidate.toLocalDate(), start)
                candidateTime.isAfter(end) -> LocalDateTime.of(candidate.toLocalDate().plusDays(1), start)
                else -> candidate
            }
        } else {
            // Overnight schedule (e.g., 20:00 - 06:00)
            val isOutside = candidateTime.isAfter(end) && candidateTime.isBefore(start)
            if (isOutside) {
                candidate = LocalDateTime.of(candidate.toLocalDate(), start)
            }
        }

        // Guarantee trigger is in the future
        if (!candidate.isAfter(now)) {
            candidate = now.plusMinutes(settings.intervalMinutes.toLong())
        }

        return candidate.atZone(zone).toInstant().toEpochMilli()
    }

    fun formatTriggerTime(millis: Long?): String? {
        if (millis == null || millis <= 0L) return null
        val triggerDateTime = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        val now = LocalDateTime.now(ZoneId.systemDefault())
        val timeText = triggerDateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        return when {
            triggerDateTime.toLocalDate() == now.toLocalDate() -> timeText
            triggerDateTime.toLocalDate() == now.toLocalDate().plusDays(1) -> "พรุ่งนี้ $timeText"
            else -> triggerDateTime.format(DateTimeFormatter.ofPattern("d MMM HH:mm"))
        }
    }

    fun formatTime(time: LocalTime): String {
        return time.format(DateTimeFormatter.ofPattern("HH:mm"))
    }
}
