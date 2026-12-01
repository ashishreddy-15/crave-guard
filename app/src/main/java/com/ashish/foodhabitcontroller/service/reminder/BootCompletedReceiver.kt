package com.ashish.foodhabitcontroller.service.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ashish.foodhabitcontroller.CraveGuardApp
import com.ashish.foodhabitcontroller.service.AppUsageGuardService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val app = context.applicationContext as CraveGuardApp
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val config = app.repository.configStore.getConfig()
                MealReminderScheduler.scheduleAllMealReminders(context, config.mealWindows)
                AppUsageGuardService.startIfPermitted(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
