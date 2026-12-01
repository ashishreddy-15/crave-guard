package com.ashish.foodhabitcontroller.service.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import com.ashish.foodhabitcontroller.domain.model.MealWindow
import com.ashish.foodhabitcontroller.service.reminder.MealNotificationHelper.ReminderStage
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object MealReminderScheduler {

    fun scheduleAllMealReminders(context: Context, windows: List<MealWindow>) {
        for (window in windows) {
            if (!window.remindersEnabled) {
                cancelMealSlot(context, window.slot)
                continue
            }
            scheduleStageAlarm(context, window, ReminderStage.STAGE_OPEN)
            scheduleStageAlarm(context, window, ReminderStage.STAGE_LAST_CALL)
        }
    }

    fun scheduleStageAlarm(
        context: Context,
        window: MealWindow,
        stage: ReminderStage
    ) {
        val startMinutes = window.startTotalMinutes
        val endMinutes = window.endTotalMinutes
        val duration = (endMinutes - startMinutes).coerceAtLeast(20)

        val targetMinuteOfDay = when (stage) {
            ReminderStage.STAGE_OPEN -> (startMinutes + 10).coerceAtMost(endMinutes - 5)
            ReminderStage.STAGE_LAST_CALL -> if (duration >= 30) endMinutes - 20 else startMinutes + (duration / 2)
        }.coerceIn(0, 1439)

        val now = LocalDateTime.now()
        val targetTime = LocalTime.of(targetMinuteOfDay / 60, targetMinuteOfDay % 60)
        var triggerDateTime = LocalDateTime.of(LocalDate.now(), targetTime)
        if (!triggerDateTime.isAfter(now.plusSeconds(5))) {
            triggerDateTime = triggerDateTime.plusDays(1)
        }

        val triggerAtMs = triggerDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val requestCode = requestCodeFor(window.slot, stage)

        val intent = Intent(context, MealAlarmReceiver::class.java).apply {
            action = MealAlarmReceiver.ACTION_TRIGGER_MEAL_REMINDER
            putExtra(MealAlarmReceiver.EXTRA_MEAL_SLOT, window.slot.name)
            putExtra(MealAlarmReceiver.EXTRA_REMINDER_STAGE, stage.name)
            putExtra(MealAlarmReceiver.EXTRA_WINDOW_LABEL, window.formatWindow())
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactOrInexact(context, triggerAtMs, pendingIntent)
    }

    fun scheduleSnoozeAlarm(context: Context, slot: MealSlot, windowLabel: String) {
        val triggerAtMs = System.currentTimeMillis() + 20 * 60_000L
        val intent = Intent(context, MealAlarmReceiver::class.java).apply {
            action = MealAlarmReceiver.ACTION_TRIGGER_MEAL_REMINDER
            putExtra(MealAlarmReceiver.EXTRA_MEAL_SLOT, slot.name)
            putExtra(MealAlarmReceiver.EXTRA_REMINDER_STAGE, ReminderStage.STAGE_LAST_CALL.name)
            putExtra(MealAlarmReceiver.EXTRA_WINDOW_LABEL, windowLabel)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            700 + slot.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrInexact(context, triggerAtMs, pendingIntent)
    }

    fun scheduleEmergencyReadyAlarm(context: Context, unlockReadyAtMs: Long) {
        val intent = Intent(context, MealAlarmReceiver::class.java).apply {
            action = MealAlarmReceiver.ACTION_EMERGENCY_PASS_READY
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            901,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrInexact(context, unlockReadyAtMs, pendingIntent)
    }

    fun cancelMealSlot(context: Context, slot: MealSlot) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (stage in ReminderStage.entries) {
            val intent = Intent(context, MealAlarmReceiver::class.java).apply {
                action = MealAlarmReceiver.ACTION_TRIGGER_MEAL_REMINDER
            }
            val pi = PendingIntent.getBroadcast(
                context,
                requestCodeFor(slot, stage),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
            }
        }
    }

    private fun scheduleExactOrInexact(context: Context, triggerAtMs: Long, pendingIntent: PendingIntent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    private fun requestCodeFor(slot: MealSlot, stage: ReminderStage): Int {
        return 100 + slot.ordinal * 10 + stage.ordinal
    }
}
