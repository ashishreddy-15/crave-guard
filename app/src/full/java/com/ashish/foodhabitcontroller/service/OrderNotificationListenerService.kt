package com.ashish.foodhabitcontroller.service

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.ashish.foodhabitcontroller.CraveGuardApp
import com.ashish.foodhabitcontroller.data.local.DetectionSource
import com.ashish.foodhabitcontroller.domain.rules.CartAndOrderParser
import com.ashish.foodhabitcontroller.service.reminder.MealNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Listens locally to food delivery and UPI/bank notifications to automatically detect
 * completed orders, item summaries, and ₹ amounts spent.
 */
class OrderNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == applicationContext.packageName) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()

        if (title.isBlank() && text.isBlank()) return

        val app = applicationContext as CraveGuardApp
        serviceScope.launch {
            val hasRecentSession = app.repository.hasRecentFoodSession()
            val parsed = CartAndOrderParser.parseNotification(
                packageName = pkg,
                title = title,
                text = text,
                hasRecentFoodSession = hasRecentSession
            ) ?: return@launch

            val cartItems = SessionRuntimeCoordinator.recentItemsForApp(parsed.sourceAppName)
            val summary = parsed.itemsSummary
                ?: cartItems
                ?: "Auto-detected via ${if (parsed.isFromPaymentApp) "UPI/Payment" else parsed.sourceAppName}"

            app.repository.recordAutoOrder(
                packageName = parsed.packageName,
                appName = parsed.sourceAppName,
                itemsSummary = summary,
                amountRupees = parsed.amountRupees,
                source = DetectionSource.AUTO_NOTIFICATION
            )

            MealNotificationHelper.showAutoOrderLoggedNotification(
                this@OrderNotificationListenerService,
                parsed.sourceAppName,
                parsed.amountRupees,
                summary
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            return NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }
    }
}
