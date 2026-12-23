package com.sipp.water

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

class WaterActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = WaterRepository.getSettings(context)
        val nf = NumberFormat.getIntegerInstance(Locale.US)

        when (intent.action) {
            ACTION_REMIND -> {
                NotificationHelper.showReminderNotification(context)
                // Schedule next regular cycle in case user swipes notification away without tapping buttons
                ReminderScheduler.scheduleNextReminder(context, settings)
            }

            ACTION_MARK_DRUNK -> {
                val amountMl = intent.getIntExtra(EXTRA_AMOUNT_ML, settings.defaultCupMl)
                WaterRepository.addLog(context, amountMl = amountMl, source = "notification")
                NotificationHelper.cancelReminderNotification(context)
                ReminderScheduler.scheduleNextReminder(context, settings)

                val newTotal = WaterRepository.getTotalForDate(context, LocalDate.now())
                val statusText = if (newTotal >= settings.dailyGoalMl) {
                    "รวม ${nf.format(newTotal)} ml • ครบเป้าวันนี้แล้ว! 🎉"
                } else {
                    "รวม ${nf.format(newTotal)} / ${nf.format(settings.dailyGoalMl)} ml"
                }
                NotificationHelper.showConfirmationNotification(
                    context = context,
                    title = "บันทึก +${nf.format(amountMl)} ml แล้ว ✓",
                    message = statusText
                )
            }

            ACTION_SNOOZE -> {
                NotificationHelper.cancelReminderNotification(context)
                ReminderScheduler.scheduleSnooze(context, settings)
                val nextText = ReminderScheduler.formatTriggerTime(
                    WaterRepository.getNextReminderMillis(context)
                ) ?: "อีก ${settings.snoozeMinutes} นาที"
                NotificationHelper.showConfirmationNotification(
                    context = context,
                    title = "เลื่อนการเตือนแล้ว",
                    message = "จะเตือนใหม่อีกครั้งเวลา $nextText"
                )
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.sipp.water.ACTION_REMIND"
        const val ACTION_MARK_DRUNK = "com.sipp.water.ACTION_MARK_DRUNK"
        const val ACTION_SNOOZE = "com.sipp.water.ACTION_SNOOZE"
        const val EXTRA_AMOUNT_ML = "extra_amount_ml"
    }
}
