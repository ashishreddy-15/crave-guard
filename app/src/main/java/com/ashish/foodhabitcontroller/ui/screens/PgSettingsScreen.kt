package com.ashish.foodhabitcontroller.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ashish.foodhabitcontroller.domain.model.AppCategory
import com.ashish.foodhabitcontroller.domain.model.MealWindow
import com.ashish.foodhabitcontroller.domain.model.ThemeMode
import com.ashish.foodhabitcontroller.flavor.AutoLogFeature
import com.ashish.foodhabitcontroller.ui.InstalledAppItem
import com.ashish.foodhabitcontroller.ui.MainUiState
import com.ashish.foodhabitcontroller.ui.components.LinearBadge
import com.ashish.foodhabitcontroller.ui.components.LinearGroupHeader
import com.ashish.foodhabitcontroller.ui.components.LinearModal
import com.ashish.foodhabitcontroller.ui.components.LinearPanel
import com.ashish.foodhabitcontroller.ui.components.LinearPrimaryButton
import com.ashish.foodhabitcontroller.ui.components.LinearScreenContainer
import com.ashish.foodhabitcontroller.ui.components.LinearSecondaryButton
import com.ashish.foodhabitcontroller.ui.components.LinearSwitch
import com.ashish.foodhabitcontroller.ui.components.LinearTextField
import com.ashish.foodhabitcontroller.ui.theme.LinearColors

@Composable
fun PgSettingsScreen(
    state: MainUiState,
    installedApps: List<InstalledAppItem>,
    onUpdateBudget: (Int) -> Unit,
    onUpdateAutoTaper: (Boolean) -> Unit,
    onUpdateMealWindow: (MealWindow) -> Unit,
    onUpdateNightLock: (Boolean, Int, Int, Int, Int) -> Unit,
    onToggleApp: (String, Boolean) -> Unit,
    onLoadInstalledApps: () -> Unit,
    onAddCustomApp: (String, String, AppCategory) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    var budgetInput by remember(state.config.baseWeeklyBudgetRupees) {
        mutableStateOf(state.config.baseWeeklyBudgetRupees.toString())
    }
    var editingWindow by remember { mutableStateOf<MealWindow?>(null) }
    var showAddAppDialog by remember { mutableStateOf(false) }

    LinearScreenContainer(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LinearGroupHeader(title = "Budget & Taper")

            LinearPanel(contentPadding = 16.dp) {
                Text(
                    text = "Decreasing works anytime. Upward edits are locked until Monday before any orders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LinearColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    LinearTextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it.filter { ch -> ch.isDigit() } },
                        label = "Weekly Cap (₹)",
                        placeholder = "300",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    LinearPrimaryButton(
                        text = "Save",
                        onClick = { onUpdateBudget(budgetInput.toIntOrNull() ?: 300) }
                    )
                }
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
                            text = "Auto-Taper",
                            style = MaterialTheme.typography.titleMedium,
                            color = LinearColors.TextPrimary
                        )
                        Text(
                            text = "Step down ₹50 after every 2 clean weeks",
                            style = MaterialTheme.typography.bodySmall,
                            color = LinearColors.TextSecondary
                        )
                    }
                    LinearSwitch(
                        checked = state.config.autoTaperEnabled,
                        onCheckedChange = onUpdateAutoTaper
                    )
                }
            }

            LinearGroupHeader(title = "PG Meal Schedule")

            LinearPanel(contentPadding = 0.dp) {
                state.config.mealWindows.forEachIndexed { idx, window ->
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LinearSecondaryButton(
                                text = "Edit",
                                onClick = { editingWindow = window }
                            )
                            LinearSwitch(
                                checked = window.remindersEnabled,
                                onCheckedChange = { onUpdateMealWindow(window.copy(remindersEnabled = it)) }
                            )
                        }
                    }
                    if (idx < state.config.mealWindows.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                    }
                }
            }

            LinearGroupHeader(title = "Night Hard-Lock")

            LinearPanel(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Late-Night Food Lock",
                            style = MaterialTheme.typography.titleMedium,
                            color = LinearColors.TextPrimary
                        )
                        Text(
                            text = "${MealWindow.formatTime(state.config.nightLockStartHour, state.config.nightLockStartMinute)} – ${MealWindow.formatTime(state.config.nightLockEndHour, state.config.nightLockEndMinute)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = LinearColors.TextTertiary
                        )
                    }
                    LinearSwitch(
                        checked = state.config.nightLockEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateNightLock(
                                enabled,
                                state.config.nightLockStartHour,
                                state.config.nightLockStartMinute,
                                state.config.nightLockEndHour,
                                state.config.nightLockEndMinute
                            )
                        }
                    )
                }
            }

            LinearGroupHeader(
                title = "Guarded Apps",
                meta = "${state.guardedApps.count { it.isEnabled }}/${state.guardedApps.size}",
                action = {
                    LinearSecondaryButton(
                        text = "+ Add app",
                        onClick = {
                            onLoadInstalledApps()
                            showAddAppDialog = true
                        }
                    )
                }
            )

            LinearPanel(contentPadding = 0.dp) {
                state.guardedApps.forEachIndexed { idx, appInfo ->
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
                    if (idx < state.guardedApps.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                    }
                }
            }

            if (AutoLogFeature.AVAILABLE) {
                LinearGroupHeader(title = "Auto Order Logging")

                LinearPanel(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Swiggy, Zomato & UPI Alerts",
                                style = MaterialTheme.typography.titleMedium,
                                color = LinearColors.TextPrimary
                            )
                            Text(
                                text = "Reads order & payment notifications on-device to log ₹ spent automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LinearColors.TextSecondary
                            )
                        }
                        LinearBadge(
                            text = if (state.permissions.autoLogEnabled) "Active" else "Off",
                            color = if (state.permissions.autoLogEnabled) {
                                LinearColors.StatusGreen
                            } else {
                                LinearColors.TextSecondary
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearSecondaryButton(
                        text = if (state.permissions.autoLogEnabled) "Turn off in Settings" else "Enable Notification Access",
                        onClick = { AutoLogFeature.openSettings(context) }
                    )
                }
            }

            LinearGroupHeader(title = "Appearance")

            LinearPanel(contentPadding = 14.dp) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleMedium,
                    color = LinearColors.TextPrimary
                )
                Text(
                    text = "System follows your phone's dark mode setting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LinearColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to "System",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.DARK to "Dark"
                    ).forEach { (mode, label) ->
                        val active = themeMode == mode
                        val shape = RoundedCornerShape(6.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .background(
                                    if (active) LinearColors.AccentIndigo.copy(alpha = 0.2f) else LinearColors.BgInput
                                )
                                .border(
                                    1.dp,
                                    if (active) LinearColors.AccentIndigo else LinearColors.BorderStrong,
                                    shape
                                )
                                .clickable { onThemeModeChange(mode) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) LinearColors.AccentIndigoBright else LinearColors.TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    editingWindow?.let { target ->
        MealWindowEditModal(
            window = target,
            onDismiss = { editingWindow = null },
            onSave = { updated ->
                onUpdateMealWindow(updated)
                editingWindow = null
            }
        )
    }

    if (showAddAppDialog) {
        AddInstalledAppModal(
            installedApps = installedApps,
            onDismiss = { showAddAppDialog = false },
            onSelect = { item, cat ->
                onAddCustomApp(item.packageName, item.appName, cat)
                showAddAppDialog = false
            }
        )
    }
}

@Composable
private fun MealWindowEditModal(
    window: MealWindow,
    onDismiss: () -> Unit,
    onSave: (MealWindow) -> Unit
) {
    var startH by remember { mutableIntStateOf(window.startHour) }
    var startM by remember { mutableIntStateOf(window.startMinute) }
    var endH by remember { mutableIntStateOf(window.endHour) }
    var endM by remember { mutableIntStateOf(window.endMinute) }

    LinearModal(title = "Edit ${window.slot.displayName}", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "24-hour format (HH / MM)",
                style = MaterialTheme.typography.bodySmall,
                color = LinearColors.TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearTextField(
                    value = startH.toString(),
                    onValueChange = { startH = (it.toIntOrNull() ?: 0).coerceIn(0, 23) },
                    label = "Start H",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                LinearTextField(
                    value = startM.toString(),
                    onValueChange = { startM = (it.toIntOrNull() ?: 0).coerceIn(0, 59) },
                    label = "Start M",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearTextField(
                    value = endH.toString(),
                    onValueChange = { endH = (it.toIntOrNull() ?: 0).coerceIn(0, 23) },
                    label = "End H",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                LinearTextField(
                    value = endM.toString(),
                    onValueChange = { endM = (it.toIntOrNull() ?: 0).coerceIn(0, 59) },
                    label = "End M",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearSecondaryButton("Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                LinearPrimaryButton(
                    text = "Save",
                    accentStyle = true,
                    onClick = {
                        onSave(window.copy(startHour = startH, startMinute = startM, endHour = endH, endMinute = endM))
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AddInstalledAppModal(
    installedApps: List<InstalledAppItem>,
    onDismiss: () -> Unit,
    onSelect: (InstalledAppItem, AppCategory) -> Unit
) {
    var category by remember { mutableStateOf(AppCategory.PURE_FOOD) }
    var search by remember { mutableStateOf("") }
    val filtered = installedApps.filter {
        search.isBlank() || it.appName.contains(search, ignoreCase = true)
    }

    LinearModal(title = "Add Installed App", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    AppCategory.PURE_FOOD to "Pure Food",
                    AppCategory.HYBRID_GROCERY to "Hybrid Grocery"
                ).forEach { (cat, label) ->
                    val active = category == cat
                    val shape = RoundedCornerShape(6.dp)
                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(if (active) LinearColors.AccentIndigo.copy(alpha = 0.2f) else LinearColors.BgInput)
                            .border(
                                1.dp,
                                if (active) LinearColors.AccentIndigo else LinearColors.BorderStrong,
                                shape
                            )
                            .clickable { category = cat }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) LinearColors.AccentIndigoBright else LinearColors.TextSecondary
                        )
                    }
                }
            }

            LinearTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = "Search installed apps..."
            )

            LazyColumn(modifier = Modifier.height(220.dp)) {
                items(filtered, key = { it.packageName }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(item, category) }
                            .padding(vertical = 9.dp)
                    ) {
                        Text(
                            text = item.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = LinearColors.TextPrimary
                        )
                        Text(
                            text = item.packageName,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = LinearColors.TextTertiary
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                }
            }

            LinearSecondaryButton(
                text = "Close",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
