package com.ashish.foodhabitcontroller.service.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.ashish.foodhabitcontroller.CraveGuardApp
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import com.ashish.foodhabitcontroller.service.reminder.MealNotificationHelper.ReminderStage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MealAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as CraveGuardApp
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_TRIGGER_MEAL_REMINDER -> {
                        val slotName = intent.getStringExtra(EXTRA_MEAL_SLOT) ?: return@launch
                        val stageName = intent.getStringExtra(EXTRA_REMINDER_STAGE) ?: ReminderStage.STAGE_OPEN.name
                        val slot = runCatching { MealSlot.valueOf(slotName) }.getOrNull() ?: return@launch
                        val stage = runCatching { ReminderStage.valueOf(stageName) }.getOrDefault(ReminderStage.STAGE_OPEN)

                        val config = app.repository.configStore.getConfig()
                        val window = config.mealWindows.firstOrNull { it.slot == slot }
                        val label = intent.getStringExtra(EXTRA_WINDOW_LABEL) ?: window?.formatWindow().orEmpty()

                        if (window != null && window.remindersEnabled) {
                            val alreadyAttended = app.repository.isMealAttendedToday(slot)
                            if (!(stage == ReminderStage.STAGE_LAST_CALL && alreadyAttended)) {
                                MealNotificationHelper.showMealReminder(context, slot, stage, label)
                            }
                            // Schedule tomorrow's alarm for this stage
                            MealReminderScheduler.scheduleStageAlarm(context, window, stage)
                        }
                    }

                    ACTION_MARK_ATTENDED -> {
                        val slotName = intent.getStringExtra(EXTRA_MEAL_SLOT) ?: return@launch
                        val slot = runCatching { MealSlot.valueOf(slotName) }.getOrNull() ?: return@launch
                        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1000 + slot.ordinal)

                        app.repository.markMealAttended(slot)
                        NotificationManagerCompat.from(context).cancel(notifId)
                        MealNotificationHelper.showMealConfirmedNotification(context, slot)
                    }

                    ACTION_SNOOZE_REMINDER -> {
                        val slotName = intent.getStringExtra(EXTRA_MEAL_SLOT) ?: return@launch
                        val slot = runCatching { MealSlot.valueOf(slotName) }.getOrNull() ?: return@launch
                        val label = intent.getStringExtra(EXTRA_WINDOW_LABEL) ?: ""
                        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1000 + slot.ordinal)

                        NotificationManagerCompat.from(context).cancel(notifId)
                        MealReminderScheduler.scheduleSnoozeAlarm(context, slot, label)
                    }

                    ACTION_EMERGENCY_PASS_READY -> {
                        MealNotificationHelper.showEmergencyReadyNotification(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_MEAL_REMINDER = "com.ashish.foodhabitcontroller.ACTION_TRIGGER_MEAL_REMINDER"
        const val ACTION_MARK_ATTENDED = "com.ashish.foodhabitcontroller.ACTION_MARK_ATTENDED"
        const val ACTION_SNOOZE_REMINDER = "com.ashish.foodhabitcontroller.ACTION_SNOOZE_REMINDER"
        const val ACTION_EMERGENCY_PASS_READY = "com.ashish.foodhabitcontroller.ACTION_EMERGENCY_PASS_READY"

        const val EXTRA_MEAL_SLOT = "extra_meal_slot"
        const val EXTRA_REMINDER_STAGE = "extra_reminder_stage"
        const val EXTRA_WINDOW_LABEL = "extra_window_label"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
