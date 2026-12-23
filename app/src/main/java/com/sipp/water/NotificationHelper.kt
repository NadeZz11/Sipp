package com.sipp.water

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

object NotificationHelper {
    const val CHANNEL_REMINDER_ID = "sipp_water_reminders"
    const val CHANNEL_CONFIRM_ID = "sipp_water_confirmations"
    const val NOTIFICATION_REMINDER_ID = 2001
    const val NOTIFICATION_CONFIRM_ID = 2002

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDER_ID,
            "เตือนดื่มน้ำ",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "แจ้งเตือนตามรอบเวลา พร้อมปุ่ม ✓ ดื่มแล้ว และ ✗ เลื่อนเตือน"
            enableVibration(true)
            enableLights(true)
            lightColor = Color.parseColor("#7DB5E8")
        }

        val confirmChannel = NotificationChannel(
            CHANNEL_CONFIRM_ID,
            "สรุปการบันทึก",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "ยืนยันเงียบ ๆ เมื่อกดดื่มน้ำหรือเลื่อนเวลาจากแถบแจ้งเตือน"
            setShowBadge(false)
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(confirmChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showReminderNotification(context: Context) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val settings = WaterRepository.getSettings(context)
        val todayTotal = WaterRepository.getTotalForDate(context, LocalDate.now())
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val totalText = nf.format(todayTotal)
        val goalText = nf.format(settings.dailyGoalMl)
        val cupText = nf.format(settings.defaultCupMl)

        val openAppIntent = PendingIntent.getActivity(
            context,
            3000,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val drunkIntent = PendingIntent.getBroadcast(
            context,
            3001,
            Intent(context, WaterActionReceiver::class.java).apply {
                action = WaterActionReceiver.ACTION_MARK_DRUNK
                putExtra(WaterActionReceiver.EXTRA_AMOUNT_ML, settings.defaultCupMl)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            3002,
            Intent(context, WaterActionReceiver::class.java).apply {
                action = WaterActionReceiver.ACTION_SNOOZE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER_ID)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setColor(Color.parseColor("#7DB5E8"))
            .setContentTitle("ได้เวลาดื่มน้ำแล้ว 💧")
            .setContentText("วันนี้ $totalText / $goalText ml • กด ✓ เมื่อดื่ม +$cupText ml")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "วันนี้ดื่มไปแล้ว $totalText จากเป้า $goalText ml\nกด ✓ เพื่อบันทึก +$cupText ml หรือกด ✗ เพื่อเลื่อนเตือน ${settings.snoozeMinutes} นาที"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(
                R.drawable.ic_check_action,
                "✓ ดื่มแล้ว +${cupText}ml",
                drunkIntent
            )
            .addAction(
                R.drawable.ic_close_action,
                "✗ เลื่อน ${settings.snoozeMinutes} นาที",
                snoozeIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_REMINDER_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked right before posting
        }
    }

    fun showConfirmationNotification(context: Context, title: String, message: String) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openAppIntent = PendingIntent.getActivity(
            context,
            3003,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CONFIRM_ID)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setColor(Color.parseColor("#86C8B8"))
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setSilent(true)
            .setTimeoutAfter(4500L)
            .setContentIntent(openAppIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_CONFIRM_ID, notification)
        } catch (_: SecurityException) {
            // Ignore
        }
    }

    fun cancelReminderNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_REMINDER_ID)
    }
}
