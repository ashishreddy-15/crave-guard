package com.ashish.foodhabitcontroller.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashish.foodhabitcontroller.domain.rules.CartAndOrderParser.OrderType
import com.ashish.foodhabitcontroller.ui.MainUiState
import com.ashish.foodhabitcontroller.ui.components.LinearBadge
import com.ashish.foodhabitcontroller.ui.components.LinearGroupHeader
import com.ashish.foodhabitcontroller.ui.components.LinearPanel
import com.ashish.foodhabitcontroller.ui.components.LinearScreenContainer
import com.ashish.foodhabitcontroller.ui.theme.LinearColors

@Composable
fun InsightsScreen(state: MainUiState) {
    val foodOrdersCount = state.orders.count { it.orderType != OrderType.ESSENTIAL_GROCERY }
    val estimatedCaloriesAvoided = state.totalUrgesDefeated * 550
    val maxBucket = (state.peakHourBuckets.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

    LinearScreenContainer(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LinearGroupHeader(title = "Habit Telemetry")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryCard(
                    label = "MONEY SAVED",
                    value = "₹${state.totalSavedRupees}",
                    sub = "${state.totalUrgesDefeated} deflected",
                    modifier = Modifier.weight(1f)
                )
                TelemetryCard(
                    label = "KCAL AVOIDED",
                    value = "$estimatedCaloriesAvoided",
                    sub = "~550 / urge",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryCard(
                    label = "PG MEALS",
                    value = "${state.totalMealAttendanceCount}",
                    sub = "B / L / D logged",
                    modifier = Modifier.weight(1f)
                )
                TelemetryCard(
                    label = "CLEAN STREAK",
                    value = "${state.noOrderDaysStreak}d",
                    sub = "$foodOrdersCount food orders",
                    modifier = Modifier.weight(1f)
                )
            }

            LinearGroupHeader(
                title = "Craving Distribution",
                meta = "BY HOUR"
            )

            LinearPanel(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.peakHourBuckets.forEach { bucket ->
                        val fraction = (bucket.count.toFloat() / maxBucket.toFloat()).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = bucket.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = LinearColors.TextSecondary,
                                modifier = Modifier.weight(0.26f)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(0.60f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(LinearColors.BgInput)
                            ) {
                                if (fraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(LinearColors.AccentIndigoBright)
                                    )
                                }
                            }
                            Text(
                                text = "${bucket.count}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = LinearColors.TextPrimary,
                                modifier = Modifier.weight(0.14f)
                            )
                        }
                    }
                }
            }

            LinearGroupHeader(title = "PG Meal Correlation")

            LinearPanel(
                borderColor = LinearColors.AccentIndigo.copy(alpha = 0.35f),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.ordersWithMissedPgMeal} of $foodOrdersCount food orders",
                        style = MaterialTheme.typography.titleMedium,
                        color = LinearColors.TextPrimary
                    )
                    LinearBadge(
                        text = "MISSED MEAL LINK",
                        color = LinearColors.AccentIndigoBright,
                        mono = true
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "occurred on days before any PG meal was marked attended. Responding to the 2-stage PG reminders prevents late double-spend orders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LinearColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun TelemetryCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    LinearPanel(modifier = modifier, contentPadding = 14.dp) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.8.sp
            ),
            color = LinearColors.TextTertiary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium
            ),
            color = LinearColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall,
            color = LinearColors.TextSecondary
        )
    }
}
