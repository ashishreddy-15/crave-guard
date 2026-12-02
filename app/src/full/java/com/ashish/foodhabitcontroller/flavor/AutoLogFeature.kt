package com.ashish.foodhabitcontroller.flavor

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.ashish.foodhabitcontroller.service.OrderNotificationListenerService
import com.ashish.foodhabitcontroller.ui.components.PermissionHelpers

/**
 * Full flavor (adb-installed): auto order/UPI logging via OrderNotificationListenerService.
 * Contract must stay identical to the lite flavor's AutoLogFeature.
 */
object AutoLogFeature {
    const val AVAILABLE: Boolean = true

    fun isEnabled(context: Context): Boolean = OrderNotificationListenerService.isEnabled(context)

    fun openSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val component = ComponentName(context, OrderNotificationListenerService::class.java)
            val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    component.flattenToString()
                )
                .addFlags(PermissionHelpers.SETTINGS_INTENT_FLAGS)
            if (runCatching { context.startActivity(detail) }.isSuccess) return
        }
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    .addFlags(PermissionHelpers.SETTINGS_INTENT_FLAGS)
            )
        }
    }
}
