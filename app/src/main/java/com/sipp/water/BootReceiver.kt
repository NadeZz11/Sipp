package com.sipp.water

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val settings = WaterRepository.getSettings(context)
            if (settings.remindersEnabled) {
                ReminderScheduler.scheduleNextReminder(context, settings)
            }
        }
    }
}
