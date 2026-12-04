package com.ashish.foodhabitcontroller.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ashish.foodhabitcontroller.data.local.DetectionSource
import com.ashish.foodhabitcontroller.data.local.FoodOrderEntity
import com.ashish.foodhabitcontroller.domain.rules.CartAndOrderParser.OrderType
import com.ashish.foodhabitcontroller.ui.components.LinearBadge
import com.ashish.foodhabitcontroller.ui.components.LinearGroupHeader
import com.ashish.foodhabitcontroller.ui.components.LinearModal
import com.ashish.foodhabitcontroller.ui.components.LinearPanel
import com.ashish.foodhabitcontroller.ui.components.LinearPrimaryButton
import com.ashish.foodhabitcontroller.ui.components.LinearScreenContainer
import com.ashish.foodhabitcontroller.ui.components.LinearSecondaryButton
import com.ashish.foodhabitcontroller.ui.components.LinearStatusIcon
import com.ashish.foodhabitcontroller.ui.components.LinearTextField
import com.ashish.foodhabitcontroller.ui.components.WorkflowState
import com.ashish.foodhabitcontroller.ui.theme.LinearColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun OrdersLogScreen(
    orders: List<FoodOrderEntity>,
    onAddManualOrder: (appName: String, items: String, amount: Int, type: OrderType) -> Unit,
    onUpdateOrder: (FoodOrderEntity, Int, String) -> Unit,
    onDeleteOrder: (Long) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<FoodOrderEntity?>(null) }

    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("dd MMM · HH:mm").withZone(ZoneId.systemDefault())
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            val shape = RoundedCornerShape(8.dp)
            Surface(
                modifier = Modifier
                    .clip(shape)
                    .clickable { showAddDialog = true },
                shape = shape,
                color = LinearColors.ActionLight,
                border = BorderStroke(1.dp, LinearColors.BorderOnAction)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = LinearColors.ActionLightInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Log Order",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = LinearColors.ActionLightInk
                    )
                }
            }
        }
    ) { innerPadding ->
        LinearScreenContainer(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (orders.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(LinearColors.BgPanel)
                            .border(1.dp, LinearColors.BorderStrong, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = LinearColors.AccentIndigoBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No orders logged",
                        style = MaterialTheme.typography.headlineSmall,
                        color = LinearColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Auto-detected orders from Swiggy, Zomato, Zepto, Blinkit, and UPI alerts appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LinearColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        LinearGroupHeader(
                            title = "Order History",
                            meta = "${orders.size}"
                        )
                    }
                    items(orders, key = { it.id }) { order ->
                        val typeLabel = when (order.orderType) {
                            OrderType.ESSENTIAL_GROCERY -> "Grocery"
                            OrderType.GROCERY_CHEAT -> "Cheat"
                            OrderType.EMERGENCY_MEAL -> "Emergency"
                            OrderType.FOOD_DELIVERY -> "Food"
                        }
                        val typeColor = when (order.orderType) {
                            OrderType.ESSENTIAL_GROCERY -> LinearColors.StatusGreen
                            OrderType.EMERGENCY_MEAL -> LinearColors.StatusAmber
                            else -> LinearColors.StatusRed
                        }
                        val workflowState = when (order.orderType) {
                            OrderType.ESSENTIAL_GROCERY -> WorkflowState.COMPLETED
                            OrderType.EMERGENCY_MEAL -> WorkflowState.IN_PROGRESS
                            else -> WorkflowState.CANCELED_OR_LOCKED
                        }
                        val sourceLabel = when (order.detectionSource) {
                            DetectionSource.AUTO_SCREEN -> "SCREEN"
                            DetectionSource.AUTO_NOTIFICATION -> "UPI"
                            DetectionSource.MANUAL -> "MANUAL"
                        }

                        LinearPanel(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LinearStatusIcon(state = workflowState)
                                    Column {
                                        Text(
                                            text = order.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = LinearColors.TextPrimary
                                        )
                                        Text(
                                            text = dateFormatter.format(Instant.ofEpochMilli(order.timestampMs)),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = LinearColors.TextTertiary
                                        )
                                    }
                                }
                                Text(
                                    text = "₹${order.amountRupees}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = typeColor
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = order.itemsSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = LinearColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LinearBadge(text = typeLabel, color = typeColor)
                                    LinearBadge(text = sourceLabel, mono = true)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(LinearColors.BgElevated)
                                            .clickable { editingOrder = order },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit",
                                            tint = LinearColors.TextSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(LinearColors.BgElevated)
                                            .clickable { onDeleteOrder(order.id) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete",
                                            tint = LinearColors.TextSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(64.dp)) }
                }
            }
        }
    }

    if (showAddDialog) {
        OrderEditorModal(
            title = "Log Order",
            initialApp = "Zomato",
            initialItems = "",
            initialAmount = "",
            initialType = OrderType.FOOD_DELIVERY,
            allowTypeSelection = true,
            onDismiss = { showAddDialog = false },
            onSave = { appName, items, amt, type ->
                onAddManualOrder(appName, items, amt, type)
                showAddDialog = false
            }
        )
    }

    editingOrder?.let { target ->
        OrderEditorModal(
            title = "Edit ${target.appName}",
            initialApp = target.appName,
            initialItems = target.itemsSummary,
            initialAmount = target.amountRupees.toString(),
            initialType = target.orderType,
            allowTypeSelection = false,
            onDismiss = { editingOrder = null },
            onSave = { _, items, amt, _ ->
                onUpdateOrder(target, amt, items)
                editingOrder = null
            }
        )
    }
}

@Composable
private fun OrderEditorModal(
    title: String,
    initialApp: String,
    initialItems: String,
    initialAmount: String,
    initialType: OrderType,
    allowTypeSelection: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, OrderType) -> Unit
) {
    var appName by remember { mutableStateOf(initialApp) }
    var items by remember { mutableStateOf(initialItems) }
    var amount by remember { mutableStateOf(initialAmount) }
    var selectedType by remember { mutableStateOf(initialType) }

    LinearModal(title = title, onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (allowTypeSelection) {
                LinearTextField(
                    value = appName,
                    onValueChange = { appName = it },
                    label = "App / Source",
                    placeholder = "Zomato"
                )
            }
            LinearTextField(
                value = items,
                onValueChange = { items = it },
                label = "Items Ordered",
                placeholder = "Paneer Roll, Cold Coffee",
                singleLine = false
            )
            LinearTextField(
                value = amount,
                onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                label = "Amount (₹)",
                placeholder = "250",
                keyboardType = KeyboardType.Number
            )
            if (allowTypeSelection) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        OrderType.FOOD_DELIVERY to "Food",
                        OrderType.ESSENTIAL_GROCERY to "Grocery"
                    ).forEach { (type, label) ->
                        val active = selectedType == type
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
                                .clickable { selectedType = type }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearSecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                LinearPrimaryButton(
                    text = "Save",
                    accentStyle = true,
                    onClick = { onSave(appName, items, amount.toIntOrNull() ?: 0, selectedType) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
