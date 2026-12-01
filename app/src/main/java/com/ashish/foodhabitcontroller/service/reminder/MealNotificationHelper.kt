package com.ashish.foodhabitcontroller.service.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ashish.foodhabitcontroller.MainActivity
import com.ashish.foodhabitcontroller.R
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import com.ashish.foodhabitcontroller.ui.interceptor.InterceptorActivity

object MealNotificationHelper {

    const val CHANNEL_MEAL_REMINDERS = "pg_meal_reminders"
    const val CHANNEL_EMERGENCY_PASS = "emergency_pass_alerts"
    const val CHANNEL_ORDER_ALERTS = "order_tracking_alerts"
    const val CHANNEL_SHIELD_MONITOR = "shield_monitor_status"

    enum class ReminderStage {
        STAGE_OPEN,
        STAGE_LAST_CALL
    }

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val mealChannel = NotificationChannel(
            CHANNEL_MEAL_REMINDERS,
            "PG Meal Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Two-stage reminders so you never miss PG breakfast, lunch, or dinner."
            enableVibration(true)
        }

        val emergencyChannel = NotificationChannel(
            CHANNEL_EMERGENCY_PASS,
            "Emergency & Shield Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High-priority alerts for Emergency Pass unlock and app pause prompts."
            enableVibration(true)
        }

        val orderChannel = NotificationChannel(
            CHANNEL_ORDER_ALERTS,
            "Order & Session Check-Ins",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Order logs and post-session spend check-in prompts."
        }

        val shieldChannel = NotificationChannel(
            CHANNEL_SHIELD_MONITOR,
            "Background Shield Status",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Silent ongoing indicator while UPI-safe app usage guard is active."
            setShowBadge(false)
        }

        manager.createNotificationChannels(
            listOf(mealChannel, emergencyChannel, orderChannel, shieldChannel)
        )
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun buildShieldMonitorNotification(context: Context): Notification {
        ensureChannels(context)
        val openAppIntent = PendingIntent.getActivity(
            context,
            8001,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_SHIELD_MONITOR)
            .setSmallIcon(R.drawable.ic_shield_meal)
            .setContentTitle("CraveGuard Shield Active")
            .setContentText("UPI-safe app usage guard is running")
            .setSilent(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(openAppIntent)
            .build()
    }

    fun showFallbackInterceptionNotification(
        context: Context,
        packageName: String,
        appName: String
    ) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return
        val interceptorIntent = Intent(context, InterceptorActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(InterceptorActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(InterceptorActivity.EXTRA_APP_NAME, appName)
        }
        val fullScreenPending = PendingIntent.getActivity(
            context,
            8100,
            interceptorIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_EMERGENCY_PASS)
            .setSmallIcon(R.drawable.ic_shield_meal)
            .setContentTitle("Paused before opening $appName")
            .setContentText("Tap to review your PG schedule and weekly budget.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(8100, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showSessionEndedCheckInNotification(context: Context, appName: String) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return
        val openAppIntent = PendingIntent.getActivity(
            context,
            8200,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ORDER_ALERTS)
            .setSmallIcon(R.drawable.ic_shield_meal)
            .setContentTitle("$appName session ended")
            .setContentText("Did you place an order? Tap to log ₹ spent and keep your budget accurate.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(8200, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showMealReminder(
        context: Context,
        slot: MealSlot,
        stage: ReminderStage,
        windowLabel: String
    ) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val notificationId = 1000 + slot.ordinal
        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val ateIntent = PendingIntent.getBroadcast(
            context,
            2000 + slot.ordinal,
            Intent(context, MealAlarmReceiver::class.java).apply {
                action = MealAlarmReceiver.ACTION_MARK_ATTENDED
                putExtra(MealAlarmReceiver.EXTRA_MEAL_SLOT, slot.name)
                putExtra(MealAlarmReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            3000 + slot.ordinal,
            Intent(context, MealAlarmReceiver::class.java).apply {
                action = MealAlarmReceiver.ACTION_SNOOZE_REMINDER
                putExtra(MealAlarmReceiver.EXTRA_MEAL_SLOT, slot.name)
                putExtra(MealAlarmReceiver.EXTRA_WINDOW_LABEL, windowLabel)
                putExtra(MealAlarmReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, body) = when (stage) {
            ReminderStage.STAGE_OPEN ->
                "PG ${slot.displayName} is open ($windowLabel)" to
                    "Go eat fresh PG food now & keep ₹300 in your pocket!"
            ReminderStage.STAGE_LAST_CALL ->
                "Last Call! PG ${slot.displayName} closes in 20 mins" to
                    "Don't miss this meal and end up ordering on Zomato/Swiggy later."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_MEAL_REMINDERS)
            .setSmallIcon(R.drawable.ic_shield_meal)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .addAction(0, "Going / Ate", ateIntent)
            .addAction(0, "Snooze 20m", snoozeIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showMealConfirmedNotification(context: Context, slot: MealSlot) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_MEAL_REMINDERS)
            .setSmallIcon(R.drawable.ic_shield_meal)
            .setContentTitle("PG ${slot.displayName} logged!")
            .setContentText("3-Hour Full Stomach Shield is now active to block boredom cravings.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(1050 + slot.ordinal, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showEmergencyReadyNotification(context: Context) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return
        val openAppIntent = PendingIntent.getActivity(
            context,
            4001,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_EMERGENCY_PASS)
            .setSmallIcon(R.drawable.ic_shield_meal)
            .setContentTitle("Emergency Pass Wait Complete")
            .setContentText("Your 15-minute claim window is open (₹220 plain meal cap). Open the food app to claim.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(4001, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showAutoOrderLoggedNotification(
        context: Context,
        appName: String,
        amountRupees: Int,
        itemsSummary: String
    ) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ORDER_ALERTS)
            .setSmallIcon(R.drawable.ic_shield_meal)
            .setContentTitle("Logged ₹$amountRupees on $appName")
            .setContentText(itemsSummary)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % 10000).toInt() + 5000, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showGroceryCheatNotification(context: Context, appName: String, reason: String) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ORDER_ALERTS)
            .setSmallIcon(R.drawable.ic_shield_meal)
            .setContentTitle("$appName Grocery Pass Revoked")
            .setContentText(reason)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(6001, notification)
        } catch (_: SecurityException) {
        }
    }
}
