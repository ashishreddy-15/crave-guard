package com.ashish.foodhabitcontroller.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ashish.foodhabitcontroller.domain.model.AppCategory
import com.ashish.foodhabitcontroller.domain.model.GuardedAppInfo
import com.ashish.foodhabitcontroller.domain.model.MealWindow
import com.ashish.foodhabitcontroller.flavor.AutoLogFeature
import com.ashish.foodhabitcontroller.ui.components.LinearBadge
import com.ashish.foodhabitcontroller.ui.components.LinearGroupHeader
import com.ashish.foodhabitcontroller.ui.components.LinearPanel
import com.ashish.foodhabitcontroller.ui.components.LinearPrimaryButton
import com.ashish.foodhabitcontroller.ui.components.LinearScreenContainer
import com.ashish.foodhabitcontroller.ui.components.LinearSecondaryButton
import com.ashish.foodhabitcontroller.ui.components.LinearStatusIcon
import com.ashish.foodhabitcontroller.ui.components.LinearSwitch
import com.ashish.foodhabitcontroller.ui.components.LinearTextField
import com.ashish.foodhabitcontroller.ui.components.PermissionHelpers
import com.ashish.foodhabitcontroller.ui.components.PermissionStatus
import com.ashish.foodhabitcontroller.ui.components.RestrictedSettingsGuide
import com.ashish.foodhabitcontroller.ui.components.WorkflowState
import com.ashish.foodhabitcontroller.ui.theme.LinearColors

@Composable
fun OnboardingScreen(
    guardedApps: List<GuardedAppInfo>,
    permissions: PermissionStatus,
    onRefreshPermissions: () -> Unit,
    onToggleApp: (String, Boolean) -> Unit,
    onComplete: (
        weeklyBudget: Int,
        autoTaper: Boolean,
        mealWindows: List<MealWindow>,
        nightLockEnabled: Boolean,
        nightStartH: Int,
        nightStartM: Int,
        nightEndH: Int,
        nightEndM: Int
    ) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    var step by remember { mutableIntStateOf(0) }
    var budgetText by remember { mutableStateOf("300") }
    var autoTaper by remember { mutableStateOf(true) }
    var mealWindows by remember { mutableStateOf(MealWindow.DEFAULT_WINDOWS) }
    var nightLockEnabled by remember { mutableStateOf(true) }

    LinearScreenContainer(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 2dp razor-thin segmented progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(
                                    if (idx <= step) LinearColors.AccentIndigo
                                    else LinearColors.BorderStrong
                                )
                        )
                    }
                }

                LinearBadge(
                    text = "STEP 0${step + 1} / 04",
                    color = LinearColors.AccentIndigoBright,
                    mono = true
                )

                when (step) {
                    0 -> {
                        Text(
                            text = "Stop paying twice for food",
                            style = MaterialTheme.typography.headlineSmall,
                            color = LinearColors.TextPrimary
                        )
                        Text(
                            text = "Your PG rent already covers daily meals. CraveGuard enforces meal locks, night lock, and a weekly cap so room boredom stops draining your wallet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LinearColors.TextSecondary
                        )

                        LinearPanel(contentPadding = 16.dp) {
                            LinearTextField(
                                value = budgetText,
                                onValueChange = { budgetText = it.filter { ch -> ch.isDigit() } },
                                label = "Weekly Food Delivery Cap (₹)",
                                placeholder = "300",
                                keyboardType = KeyboardType.Number
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Recommended start: ₹300/week. Mid-week increases are locked.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LinearColors.TextTertiary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto Step-Down Taper",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = LinearColors.TextPrimary
                                    )
                                    Text(
                                        text = "Drop ₹50 every 2 clean weeks toward ₹0",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LinearColors.TextSecondary
                                    )
                                }
                                LinearSwitch(checked = autoTaper, onCheckedChange = { autoTaper = it })
                            }
                        }
                    }

                    1 -> {
                        Text(
                            text = "PG mess schedule",
                            style = MaterialTheme.typography.headlineSmall,
                            color = LinearColors.TextPrimary
                        )
                        Text(
                            text = "Two-stage notifications fire when mess opens and 20 mins before closing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LinearColors.TextSecondary
                        )

                        LinearPanel(contentPadding = 0.dp) {
                            mealWindows.forEachIndexed { idx, window ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = window.slot.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = LinearColors.TextPrimary
                                        )
                                        Text(
                                            text = window.formatWindow(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = LinearColors.TextTertiary
                                        )
                                    }
                                    LinearSwitch(
                                        checked = window.remindersEnabled,
                                        onCheckedChange = { checked ->
                                            mealWindows = mealWindows.toMutableList().also {
                                                it[idx] = window.copy(remindersEnabled = checked)
                                            }
                                        }
                                    )
                                }
                                if (idx < mealWindows.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                                }
                            }
                        }

                        LinearPanel(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Night Hard-Lock",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = LinearColors.TextPrimary
                                    )
                                    Text(
                                        text = "21:30 – 07:30 · strictly blocks late-night orders",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LinearColors.TextSecondary
                                    )
                                }
                                LinearSwitch(checked = nightLockEnabled, onCheckedChange = { nightLockEnabled = it })
                            }
                        }
                    }

                    2 -> {
                        Text(
                            text = "Guarded apps",
                            style = MaterialTheme.typography.headlineSmall,
                            color = LinearColors.TextPrimary
                        )
                        Text(
                            text = "Hybrid apps allow 5-min essential grocery passes while locking out food & snacks.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LinearColors.TextSecondary
                        )

                        LinearPanel(contentPadding = 0.dp) {
                            guardedApps.forEachIndexed { idx, appInfo ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = appInfo.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = LinearColors.TextPrimary
                                        )
                                        LinearBadge(
                                            text = if (appInfo.category == AppCategory.HYBRID_GROCERY) "Hybrid · Grocery" else "Pure Food",
                                            color = if (appInfo.category == AppCategory.HYBRID_GROCERY) {
                                                LinearColors.AccentIndigoBright
                                            } else {
                                                LinearColors.TextSecondary
                                            },
                                            mono = true
                                        )
                                    }
                                    LinearSwitch(
                                        checked = appInfo.isEnabled,
                                        onCheckedChange = { onToggleApp(appInfo.packageName, it) }
                                    )
                                }
                                if (idx < guardedApps.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                                }
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = "Local shield access",
                            style = MaterialTheme.typography.headlineSmall,
                            color = LinearColors.TextPrimary
                        )
                        Text(
                            text = "100% offline on-device processing. Enable these system permissions to run the shield.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LinearColors.TextSecondary
                        )

                        RestrictedSettingsGuide(permissions = permissions)

                        LinearGroupHeader(title = "Permissions")

                        PermissionSetupPanel(
                            title = "1. Usage Access (UPI-Safe Guard)",
                            subtitle = "Detects Swiggy, Zomato, Zepto & Blinkit launches without Accessibility.",
                            granted = permissions.usageStatsEnabled,
                            blocked = permissions.usageLikelyRestricted,
                            actionLabel = "Open Usage Access",
                            onAction = { PermissionHelpers.openUsageAccessSettings(context) }
                        )

                        PermissionSetupPanel(
                            title = "2. Appear on Top (Instant Pause)",
                            subtitle = "Allows launching the pause screen immediately when a food app opens. Settings shows a list: pick CraveGuard.",
                            granted = permissions.overlayEnabled,
                            blocked = permissions.overlayLikelyRestricted,
                            actionLabel = "Allow Appear on Top",
                            onAction = { PermissionHelpers.openOverlaySettings(context) }
                        )

                        PermissionSetupPanel(
                            title = "3. PG Meal Alerts",
                            subtitle = "Delivers 2-stage Breakfast, Lunch & Dinner reminders and session check-ins.",
                            granted = permissions.postNotificationsGranted,
                            actionLabel = "Allow Notifications",
                            onAction = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    PermissionHelpers.openNotificationSettings(context)
                                }
                            }
                        )

                        if (AutoLogFeature.AVAILABLE) {
                            PermissionSetupPanel(
                                title = "4. Auto Order Logging (Full)",
                                subtitle = "Parses Swiggy, Zomato & UPI payment alerts on-device to log ₹ spent. Turn it off any time in Rules.",
                                granted = permissions.autoLogEnabled,
                                actionLabel = "Allow Notification Access",
                                onAction = { AutoLogFeature.openSettings(context) }
                            )
                        }

                        if (!permissions.fullScreenIntentAllowed) {
                            PermissionSetupPanel(
                                title = "Full-Screen Pause (Optional)",
                                subtitle = "Lets the fallback pause screen pop up instantly if Appear on Top is unavailable.",
                                granted = false,
                                actionLabel = "Allow Full-Screen Alerts",
                                onAction = { PermissionHelpers.openFullScreenIntentSettings(context) }
                            )
                        }

                        if (!permissions.exactAlarmsAllowed) {
                            PermissionSetupPanel(
                                title = "Exact Alarms (Optional)",
                                subtitle = "Keeps PG meal reminders punctual in Doze mode.",
                                granted = false,
                                actionLabel = "Allow Exact Alarms",
                                onAction = { PermissionHelpers.openExactAlarmSettings(context) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val launchWithoutShield = step == 3 && !permissions.shieldActive
            if (launchWithoutShield) {
                Text(
                    text = "Food apps won't be intercepted until ${permissions.missingShieldPhrase} granted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LinearColors.StatusAmber
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    LinearSecondaryButton(
                        text = "Back",
                        onClick = { step-- },
                        modifier = Modifier.weight(1f)
                    )
                }
                LinearPrimaryButton(
                    text = when {
                        step < 3 -> "Continue"
                        launchWithoutShield -> "Launch without shield"
                        else -> "Launch CraveGuard"
                    },
                    accentStyle = step == 3,
                    onClick = {
                        if (step < 3) {
                            step++
                        } else {
                            val parsedBudget = budgetText.toIntOrNull() ?: 300
                            onComplete(parsedBudget, autoTaper, mealWindows, nightLockEnabled, 21, 30, 7, 30)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PermissionSetupPanel(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    blocked: Boolean = false
) {
    LinearPanel(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                LinearStatusIcon(
                    state = when {
                        granted -> WorkflowState.COMPLETED
                        blocked -> WorkflowState.CANCELED_OR_LOCKED
                        else -> WorkflowState.PENDING
                    }
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = LinearColors.TextPrimary
                )
            }
            LinearBadge(
                text = when {
                    granted -> "Active"
                    blocked -> "Blocked"
                    else -> "Pending"
                },
                color = when {
                    granted -> LinearColors.StatusGreen
                    blocked -> LinearColors.StatusRed
                    else -> LinearColors.StatusAmber
                }
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = LinearColors.TextSecondary
        )
        if (!granted) {
            Spacer(modifier = Modifier.height(10.dp))
            LinearSecondaryButton(text = actionLabel, onClick = onAction)
        }
    }
}
