package com.ashish.foodhabitcontroller.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import com.ashish.foodhabitcontroller.service.reminder.MealNotificationHelper
import com.ashish.foodhabitcontroller.ui.MainUiState
import com.ashish.foodhabitcontroller.ui.components.LinearBadge
import com.ashish.foodhabitcontroller.ui.components.LinearGroupHeader
import com.ashish.foodhabitcontroller.ui.components.LinearPanel
import com.ashish.foodhabitcontroller.ui.components.LinearScreenContainer
import com.ashish.foodhabitcontroller.ui.components.LinearSecondaryButton
import com.ashish.foodhabitcontroller.ui.components.LinearSegmentedMeter
import com.ashish.foodhabitcontroller.ui.components.LinearStatusIcon
import com.ashish.foodhabitcontroller.ui.components.PermissionHelpers
import com.ashish.foodhabitcontroller.ui.components.RestrictedSettingsGuide
import com.ashish.foodhabitcontroller.ui.components.WorkflowState
import com.ashish.foodhabitcontroller.ui.theme.LinearColors
import java.time.LocalTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: MainUiState,
    onMarkMealAttended: (MealSlot) -> Unit,
    onToggleSafeStash: (String) -> Unit,
    onPreviewShield: (String, String) -> Unit,
    onSendTestNotification: (MealSlot, MealNotificationHelper.ReminderStage) -> Unit
) {
    val context = LocalContext.current
    var showSimulator by remember { mutableStateOf(false) }

    val remainingFraction = when {
        state.effectiveWeeklyBudget <= 0 -> if (state.weeklyFoodSpent == 0) 1f else 0f
        else -> (state.remainingBudget.toFloat() / state.effectiveWeeklyBudget.toFloat()).coerceIn(0f, 1f)
    }
    val meterColor = when {
        state.remainingBudget <= 0 && state.effectiveWeeklyBudget > 0 -> LinearColors.StatusRed
        remainingFraction < 0.40f -> LinearColors.StatusAmber
        else -> LinearColors.StatusGreen
    }

    val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }

    LinearScreenContainer(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!state.permissions.shieldActive) {
                LinearPanel(
                    borderColor = LinearColors.StatusRed.copy(alpha = 0.45f),
                    contentPadding = 14.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearStatusIcon(state = WorkflowState.CANCELED_OR_LOCKED)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Shield is OFF",
                                style = MaterialTheme.typography.titleMedium,
                                color = LinearColors.StatusRed
                            )
                            Text(
                                text = "Food apps won't be intercepted until ${state.permissions.missingShieldPhrase} enabled.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LinearColors.TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.permissions.likelyRestricted) {
                        HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                        Spacer(modifier = Modifier.height(12.dp))
                        RestrictedSettingsGuide(permissions = state.permissions, embedded = true)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!state.permissions.usageStatsEnabled) {
                                LinearSecondaryButton(
                                    text = "Usage Access",
                                    onClick = { PermissionHelpers.openUsageAccessSettings(context) }
                                )
                            }
                            if (!state.permissions.overlayEnabled) {
                                LinearSecondaryButton(
                                    text = "Appear on Top",
                                    onClick = { PermissionHelpers.openOverlaySettings(context) }
                                )
                            }
                        }
                    }
                }
            } else if (!state.permissions.postNotificationsGranted) {
                LinearPanel(
                    borderColor = LinearColors.StatusAmber.copy(alpha = 0.35f),
                    contentPadding = 14.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearStatusIcon(state = WorkflowState.IN_PROGRESS)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Meal alerts off",
                                style = MaterialTheme.typography.titleMedium,
                                color = LinearColors.TextPrimary
                            )
                            Text(
                                text = "Shield is on, but PG meal reminders and check-ins can't be delivered.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LinearColors.TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearSecondaryButton(
                        text = "Allow Notifications",
                        onClick = { PermissionHelpers.openNotificationSettings(context) }
                    )
                }
            }

            // Weekly Cycle Panel
            LinearPanel(contentPadding = 16.dp) {
                LinearGroupHeader(
                    title = "Weekly Cycle",
                    meta = "CAP ₹${state.effectiveWeeklyBudget}"
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "₹${state.remainingBudget}",
                            style = MaterialTheme.typography.displaySmall,
                            color = LinearColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "remaining",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LinearColors.TextSecondary,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    Text(
                        text = "₹${state.weeklyFoodSpent} spent",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = LinearColors.TextTertiary,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LinearSegmentedMeter(
                    remainingFraction = remainingFraction,
                    activeColor = meterColor
                )

                if ((state.config.autoTaperEnabled && state.config.baseWeeklyBudgetRupees > 0) ||
                    state.config.carryOverDeficitRupees > 0
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.config.autoTaperEnabled && state.config.baseWeeklyBudgetRupees > 0) {
                            val nextTarget = (state.config.baseWeeklyBudgetRupees - state.config.taperStepRupees)
                                .coerceAtLeast(0)
                            LinearBadge(
                                text = "Taper ${state.config.consecutiveCleanWeeks}/2 → ₹$nextTarget",
                                color = LinearColors.AccentIndigoBright,
                                mono = true
                            )
                        }
                        if (state.config.carryOverDeficitRupees > 0) {
                            LinearBadge(
                                text = "-₹${state.config.carryOverDeficitRupees} carry-over",
                                color = LinearColors.StatusRed,
                                mono = true
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CycleStatCell(
                        label = "SAVED",
                        value = "₹${state.totalSavedRupees}",
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.height(28.dp),
                        thickness = 0.5.dp,
                        color = LinearColors.BorderSubtle
                    )
                    CycleStatCell(
                        label = "STREAK",
                        value = "${state.noOrderDaysStreak}d",
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.height(28.dp),
                        thickness = 0.5.dp,
                        color = LinearColors.BorderSubtle
                    )
                    CycleStatCell(
                        label = "SURFED",
                        value = "${state.totalUrgesDefeated}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // PG Mess Schedule (Linear Issue List style)
            LinearGroupHeader(
                title = "PG Mess Schedule",
                action = if (state.fullStomachShieldRemainingMinutes > 0) {
                    {
                        LinearBadge(
                            text = "Shield ${state.fullStomachShieldRemainingMinutes}m",
                            color = LinearColors.StatusGreen,
                            showDot = true,
                            mono = true
                        )
                    }
                } else null
            )

            LinearPanel(contentPadding = 0.dp) {
                state.config.mealWindows.forEachIndexed { idx, window ->
                    val attended = state.todayAttendance[window.slot] != null
                    val inWindow = nowMinutes in window.startTotalMinutes..window.endTotalMinutes
                    val workflowState = when {
                        attended -> WorkflowState.COMPLETED
                        inWindow -> WorkflowState.IN_PROGRESS
                        else -> WorkflowState.PENDING
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LinearStatusIcon(state = workflowState)
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
                        }

                        if (attended) {
                            LinearBadge(
                                text = "Attended",
                                color = LinearColors.StatusGreen
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(LinearColors.BgElevated)
                                    .border(1.dp, LinearColors.BorderStrong, RoundedCornerShape(6.dp))
                                    .clickable { onMarkMealAttended(window.slot) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Mark ate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LinearColors.TextPrimary
                                )
                            }
                        }
                    }

                    if (idx < state.config.mealWindows.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = LinearColors.BorderSubtle
                        )
                    }
                }
            }

            // Room Safe-Stash
            LinearGroupHeader(
                title = "Room Safe-Stash",
                meta = "${state.config.checkedSafeStashItems.size}/${state.config.safeStashItems.size}"
            )

            LinearPanel(contentPadding = 14.dp) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.config.safeStashItems.forEach { item ->
                        val checked = item in state.config.checkedSafeStashItems
                        val shape = RoundedCornerShape(6.dp)
                        Row(
                            modifier = Modifier
                                .clip(shape)
                                .background(
                                    if (checked) LinearColors.BgElevated else LinearColors.BgInput
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (checked) LinearColors.BorderStrong else LinearColors.BorderSubtle,
                                    shape = shape
                                )
                                .clickable { onToggleSafeStash(item) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            LinearStatusIcon(
                                state = if (checked) WorkflowState.COMPLETED else WorkflowState.PENDING
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (checked) LinearColors.TextPrimary else LinearColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Collapsible Simulator Command Bar
            LinearPanel(contentPadding = 12.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSimulator = !showSimulator },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "> Simulator",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = LinearColors.TextSecondary
                    )
                    Icon(
                        imageVector = if (showSimulator) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = LinearColors.TextTertiary
                    )
                }

                AnimatedVisibility(visible = showSimulator) {
                    FlowRow(
                        modifier = Modifier.padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearSecondaryButton("Zomato", onClick = { onPreviewShield("com.application.zomato", "Zomato") })
                        LinearSecondaryButton("Swiggy", onClick = { onPreviewShield("in.swiggy.android", "Swiggy") })
                        LinearSecondaryButton("Zepto", onClick = { onPreviewShield("com.zeptoconsumerapp", "Zepto") })
                        LinearSecondaryButton(
                            text = "Ping Dinner",
                            leadingIcon = Icons.Outlined.NotificationsActive,
                            onClick = {
                                onSendTestNotification(MealSlot.DINNER, MealNotificationHelper.ReminderStage.STAGE_OPEN)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun CycleStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
            color = LinearColors.TextPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.8.sp
            ),
            color = LinearColors.TextTertiary
        )
    }
}
