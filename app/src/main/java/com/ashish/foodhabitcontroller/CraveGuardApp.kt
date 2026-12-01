package com.ashish.foodhabitcontroller

import android.app.Application
import com.ashish.foodhabitcontroller.data.repository.HabitRepository
import com.ashish.foodhabitcontroller.service.AppUsageGuardService
import com.ashish.foodhabitcontroller.service.reminder.MealNotificationHelper
import com.ashish.foodhabitcontroller.service.reminder.MealReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CraveGuardApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val repository: HabitRepository by lazy {
        HabitRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        MealNotificationHelper.ensureChannels(this)
        applicationScope.launch {
            repository.ensureInitialized()
            val config = repository.configStore.getConfig()
            MealReminderScheduler.scheduleAllMealReminders(this@CraveGuardApp, config.mealWindows)
            AppUsageGuardService.startIfPermitted(this@CraveGuardApp)
        }
    }
}
