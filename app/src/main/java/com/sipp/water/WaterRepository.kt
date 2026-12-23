package com.sipp.water

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

data class WaterLog(
    val id: String,
    val amountMl: Int,
    val timestampMillis: Long,
    val source: String // "app" or "notification"
) {
    fun formattedTime(): String {
        val localTime = Instant.ofEpochMilli(timestampMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
        return localTime.format(DateTimeFormatter.ofPattern("HH:mm"))
    }
}

data class DailySummary(
    val date: LocalDate,
    val totalMl: Int,
    val goalMl: Int
) {
    val progress: Float
        get() = if (goalMl <= 0) 0f else (totalMl.toFloat() / goalMl.toFloat())
    val reachedGoal: Boolean
        get() = totalMl >= goalMl && goalMl > 0
}

data class WaterSettings(
    val dailyGoalMl: Int = 2000,
    val defaultCupMl: Int = 250,
    val intervalMinutes: Int = 60,
    val snoozeMinutes: Int = 15,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val endHour: Int = 22,
    val endMinute: Int = 0,
    val remindersEnabled: Boolean = true,
    val weightKg: Int = 60
) {
    val startTime: LocalTime get() = LocalTime.of(startHour, startMinute)
    val endTime: LocalTime get() = LocalTime.of(endHour, endMinute)
}

object WaterRepository {
    private const val PREFS_NAME = "sipp_water_prefs"
    private const val KEY_LOGS = "water_logs_json"
    private const val KEY_SETTINGS = "water_settings_json"
    private const val KEY_NEXT_REMINDER = "next_reminder_millis"
    private const val KEY_IS_SNOOZED = "is_snoozed"

    private fun prefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getSettings(context: Context): WaterSettings {
        val raw = prefs(context).getString(KEY_SETTINGS, null) ?: return WaterSettings()
        return try {
            val obj = JSONObject(raw)
            WaterSettings(
                dailyGoalMl = obj.optInt("dailyGoalMl", 2000).coerceIn(500, 6000),
                defaultCupMl = obj.optInt("defaultCupMl", 250).coerceIn(50, 1000),
                intervalMinutes = obj.optInt("intervalMinutes", 60).coerceIn(15, 240),
                snoozeMinutes = obj.optInt("snoozeMinutes", 15).coerceIn(5, 60),
                startHour = obj.optInt("startHour", 8).coerceIn(0, 23),
                startMinute = obj.optInt("startMinute", 0).coerceIn(0, 59),
                endHour = obj.optInt("endHour", 22).coerceIn(0, 23),
                endMinute = obj.optInt("endMinute", 0).coerceIn(0, 59),
                remindersEnabled = obj.optBoolean("remindersEnabled", true),
                weightKg = obj.optInt("weightKg", 60).coerceIn(25, 200)
            )
        } catch (_: Exception) {
            WaterSettings()
        }
    }

    fun saveSettings(context: Context, settings: WaterSettings) {
        val obj = JSONObject().apply {
            put("dailyGoalMl", settings.dailyGoalMl)
            put("defaultCupMl", settings.defaultCupMl)
            put("intervalMinutes", settings.intervalMinutes)
            put("snoozeMinutes", settings.snoozeMinutes)
            put("startHour", settings.startHour)
            put("startMinute", settings.startMinute)
            put("endHour", settings.endHour)
            put("endMinute", settings.endMinute)
            put("remindersEnabled", settings.remindersEnabled)
            put("weightKg", settings.weightKg)
        }
        prefs(context).edit().putString(KEY_SETTINGS, obj.toString()).apply()
    }

    fun getAllLogs(context: Context): List<WaterLog> {
        val raw = prefs(context).getString(KEY_LOGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        WaterLog(
                            id = obj.getString("id"),
                            amountMl = obj.getInt("amountMl"),
                            timestampMillis = obj.getLong("timestampMillis"),
                            source = obj.optString("source", "app")
                        )
                    )
                }
            }.sortedByDescending { it.timestampMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveLogs(context: Context, logs: List<WaterLog>) {
        // Keep last 90 days so preferences stay compact and fast forever
        val cutoff = LocalDate.now().minusDays(90)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val trimmed = logs.filter { it.timestampMillis >= cutoff }
        val arr = JSONArray()
        trimmed.forEach { log ->
            arr.put(
                JSONObject().apply {
                    put("id", log.id)
                    put("amountMl", log.amountMl)
                    put("timestampMillis", log.timestampMillis)
                    put("source", log.source)
                }
            )
        }
        prefs(context).edit().putString(KEY_LOGS, arr.toString()).apply()
    }

    fun addLog(
        context: Context,
        amountMl: Int,
        source: String = "app",
        timestampMillis: Long = System.currentTimeMillis()
    ): WaterLog {
        val log = WaterLog(
            id = UUID.randomUUID().toString(),
            amountMl = amountMl,
            timestampMillis = timestampMillis,
            source = source
        )
        val updated = listOf(log) + getAllLogs(context)
        saveLogs(context, updated)
        return log
    }

    fun deleteLog(context: Context, logId: String) {
        val updated = getAllLogs(context).filterNot { it.id == logId }
        saveLogs(context, updated)
    }

    fun undoLastToday(context: Context): WaterLog? {
        val todayLogs = getLogsForDate(context, LocalDate.now())
        val latest = todayLogs.firstOrNull() ?: return null
        deleteLog(context, latest.id)
        return latest
    }

    fun getLogsForDate(context: Context, date: LocalDate): List<WaterLog> {
        val zone = ZoneId.systemDefault()
        return getAllLogs(context).filter { log ->
            Instant.ofEpochMilli(log.timestampMillis).atZone(zone).toLocalDate() == date
        }
    }

    fun getTotalForDate(context: Context, date: LocalDate): Int {
        return getLogsForDate(context, date).sumOf { it.amountMl }
    }

    fun getLast7Days(context: Context): List<DailySummary> {
        val goal = getSettings(context).dailyGoalMl
        val allLogs = getAllLogs(context)
        val zone = ZoneId.systemDefault()
        val grouped = allLogs.groupBy {
            Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate()
        }
        val today = LocalDate.now()
        return (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            DailySummary(
                date = date,
                totalMl = grouped[date]?.sumOf { it.amountMl } ?: 0,
                goalMl = goal
            )
        }
    }

    fun calculateStreak(context: Context): Int {
        val goal = getSettings(context).dailyGoalMl
        if (goal <= 0) return 0
        val allLogs = getAllLogs(context)
        val zone = ZoneId.systemDefault()
        val totalsByDate = allLogs.groupBy {
            Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate()
        }.mapValues { entry -> entry.value.sumOf { it.amountMl } }

        val today = LocalDate.now()
        var streak = 0
        // If today hasn't reached the goal yet, don't break streak until yesterday misses
        var cursor = if ((totalsByDate[today] ?: 0) >= goal) today else today.minusDays(1)
        while ((totalsByDate[cursor] ?: 0) >= goal) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun setNextReminder(context: Context, triggerAtMillis: Long, isSnoozed: Boolean) {
        prefs(context).edit()
            .putLong(KEY_NEXT_REMINDER, triggerAtMillis)
            .putBoolean(KEY_IS_SNOOZED, isSnoozed)
            .apply()
    }

    fun clearNextReminder(context: Context) {
        prefs(context).edit()
            .remove(KEY_NEXT_REMINDER)
            .putBoolean(KEY_IS_SNOOZED, false)
            .apply()
    }

    fun getNextReminderMillis(context: Context): Long? {
        val value = prefs(context).getLong(KEY_NEXT_REMINDER, -1L)
        return if (value > 0L) value else null
    }

    fun isNextReminderSnoozed(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_IS_SNOOZED, false)
    }
}
