package com.ashish.foodhabitcontroller.flavor

import android.content.Context

/**
 * Lite flavor: no NotificationListenerService is declared, so browser installs pass
 * Play Protect's Enhanced Fraud Protection. Auto order/UPI logging is unavailable.
 */
object AutoLogFeature {
    const val AVAILABLE: Boolean = false

    fun isEnabled(context: Context): Boolean = false

    fun openSettings(context: Context) = Unit
}
