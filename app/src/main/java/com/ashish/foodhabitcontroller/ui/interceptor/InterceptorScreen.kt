package com.ashish.foodhabitcontroller.ui.interceptor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashish.foodhabitcontroller.domain.model.EmergencyUnlockRequest
import com.ashish.foodhabitcontroller.domain.model.GuardedAppInfo
import com.ashish.foodhabitcontroller.domain.model.InterceptionState
import com.ashish.foodhabitcontroller.domain.rules.EmergencyPassManager
import com.ashish.foodhabitcontroller.domain.rules.GroceryItemValidator
import com.ashish.foodhabitcontroller.ui.components.LinearBadge
import com.ashish.foodhabitcontroller.ui.components.LinearGroupHeader
import com.ashish.foodhabitcontroller.ui.components.LinearPanel
import com.ashish.foodhabitcontroller.ui.components.LinearPrimaryButton
import com.ashish.foodhabitcontroller.ui.components.LinearRadarTimer
import com.ashish.foodhabitcontroller.ui.components.LinearScreenContainer
import com.ashish.foodhabitcontroller.ui.components.LinearSecondaryButton
import com.ashish.foodhabitcontroller.ui.components.LinearStatusIcon
import com.ashish.foodhabitcontroller.ui.components.LinearTextField
import com.ashish.foodhabitcontroller.ui.components.WorkflowState
import com.ashish.foodhabitcontroller.ui.theme.LinearColors
import kotlinx.coroutines.delay

@Composable
fun InterceptorScreen(
    state: InterceptionState,
    weeklyFoodSpent: Int,
    effectiveBudget: Int,
    noOrderStreakDays: Int,
    cheatBannerMessage: String?,
    isPreviewMode: Boolean,
    onBackExit: () -> Unit,
    onChooseFoodInHybrid: (GuardedAppInfo) -> Unit,
    onGrantGroceryPass: (List<String>) -> Unit,
    onGrantSoftFoodPass: (Int) -> Unit,
    onDeflectUrge: (reasonLabel: String, urgeSurfed: Boolean, actionChosen: String?) -> Unit,
    onStartEmergencyDelay: (String) -> Unit,
    onClaimEmergencyPass: (EmergencyUnlockRequest, GuardedAppInfo) -> Unit
) {
    BackHandler { onBackExit() }

    val appName = when (state) {
        is InterceptionState.HybridTriageRequired -> state.app.appName
        is InterceptionState.FoodHardBlocked -> state.app.appName
        is InterceptionState.FoodSoftFrictionRequired -> state.app.appName
        is InterceptionState.AllowedByActivePass -> state.pass.appName
    }
    val remaining = (effectiveBudget - weeklyFoodSpent).coerceAtLeast(0)
    val glowColor = if (state is InterceptionState.FoodHardBlocked || cheatBannerMessage != null) {
        LinearColors.StatusRed
    } else {
        LinearColors.AccentIndigo
    }

    LinearScreenContainer(
        modifier = Modifier.fillMaxSize(),
        glowColor = glowColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Linear status & telemetry line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearBadge(
                    text = "${appName.uppercase()} // INTERCEPTED",
                    color = if (state is InterceptionState.FoodHardBlocked) LinearColors.StatusRed else LinearColors.AccentIndigoBright,
                    showDot = true,
                    mono = true
                )
                Text(
                    text = "₹$remaining / ₹$effectiveBudget · ${noOrderStreakDays}d",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = LinearColors.TextSecondary
                )
            }

            if (isPreviewMode) {
                LinearBadge(text = "PREVIEW SIMULATION", color = LinearColors.TextSecondary, mono = true)
            }

            if (cheatBannerMessage != null) {
                LinearPanel(
                    borderColor = LinearColors.StatusRed.copy(alpha = 0.45f),
                    contentPadding = 14.dp
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Warning,
                            contentDescription = null,
                            tint = LinearColors.StatusRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = cheatBannerMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LinearColors.StatusRed
                        )
                    }
                }
            }

            Text(
                text = "PG breakfast, lunch & dinner are already covered in your rent.",
                style = MaterialTheme.typography.bodySmall,
                color = LinearColors.TextSecondary
            )

            HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)

            when (state) {
                is InterceptionState.HybridTriageRequired -> {
                    HybridTriageSection(
                        state = state,
                        onChooseFood = { onChooseFoodInHybrid(state.app) },
                        onGrantGroceryPass = onGrantGroceryPass,
                        onExitHome = { onDeflectUrge("HYBRID_BACK_HOME", false, null) }
                    )
                }

                is InterceptionState.FoodHardBlocked -> {
                    HardBlockUrgeSurfingSection(
                        state = state,
                        onDeflectUrge = onDeflectUrge,
                        onStartEmergencyDelay = onStartEmergencyDelay,
                        onClaimEmergencyPass = { req -> onClaimEmergencyPass(req, state.app) }
                    )
                }

                is InterceptionState.FoodSoftFrictionRequired -> {
                    SoftFrictionSection(
                        state = state,
                        onDeflectUrge = onDeflectUrge,
                        onGrantSoftFoodPass = onGrantSoftFoodPass
                    )
                }

                is InterceptionState.AllowedByActivePass -> {
                    LinearPrimaryButton(
                        text = "Session Active — Return",
                        onClick = onBackExit,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun HybridTriageSection(
    state: InterceptionState.HybridTriageRequired,
    onChooseFood: () -> Unit,
    onGrantGroceryPass: (List<String>) -> Unit,
    onExitHome: () -> Unit
) {
    var groceryModeOpen by remember { mutableStateOf(false) }
    var groceryInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var penaltySecondsLeft by remember(state.groceryPenaltyWaitSeconds) {
        mutableIntStateOf(state.groceryPenaltyWaitSeconds)
    }

    LaunchedEffect(groceryModeOpen, penaltySecondsLeft) {
        if (groceryModeOpen && penaltySecondsLeft > 0) {
            delay(1000L)
            penaltySecondsLeft--
        }
    }

    Text(
        text = "Select intent for ${state.app.appName}",
        style = MaterialTheme.typography.headlineSmall,
        color = LinearColors.TextPrimary
    )

    LinearPanel(contentPadding = 0.dp) {
        CommandPaletteRow(
            shortcut = "G",
            workflowState = if (groceryModeOpen) WorkflowState.IN_PROGRESS else WorkflowState.PENDING,
            title = "Essential Groceries",
            subtitle = "5m cart-guarded pass · non-snack items only",
            badgeText = if (groceryModeOpen) "Open" else null,
            badgeColor = LinearColors.AccentIndigoBright,
            onClick = { groceryModeOpen = true }
        )
        HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
        CommandPaletteRow(
            shortcut = "F",
            workflowState = if (state.foodBlockReason != null) WorkflowState.CANCELED_OR_LOCKED else WorkflowState.IN_PROGRESS,
            title = "Order Food or Snacks",
            subtitle = state.foodBlockReason?.title ?: "60s reflection check",
            badgeText = if (state.foodBlockReason != null) "Locked" else null,
            badgeColor = LinearColors.StatusRed,
            onClick = onChooseFood
        )
    }

    AnimatedVisibility(visible = groceryModeOpen) {
        LinearPanel(contentPadding = 16.dp) {
            LinearGroupHeader(title = "5-Min Grocery Pass")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Type exact essentials (milk, bananas, soap). Junk, cold drinks & restaurant tabs trigger Live Cart Guard.",
                style = MaterialTheme.typography.bodySmall,
                color = LinearColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            LinearTextField(
                value = groceryInput,
                onValueChange = {
                    groceryInput = it
                    validationError = null
                },
                label = "Shopping list (comma separated)",
                placeholder = "milk, bananas, soap"
            )
            validationError?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = LinearColors.StatusRed
                )
            }
            if (penaltySecondsLeft > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearBadge(
                    text = "Cheat penalty wait: ${penaltySecondsLeft}s",
                    color = LinearColors.StatusRed,
                    mono = true
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearPrimaryButton(
                text = if (penaltySecondsLeft > 0) "Wait ${penaltySecondsLeft}s" else "Start 5-Min Grocery Pass",
                accentStyle = true,
                enabled = penaltySecondsLeft == 0,
                onClick = {
                    when (val res = GroceryItemValidator.validateGroceryList(groceryInput)) {
                        is GroceryItemValidator.GroceryValidationResult.Valid -> onGrantGroceryPass(res.items)
                        is GroceryItemValidator.GroceryValidationResult.Rejected -> validationError = res.reason
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    LinearSecondaryButton(
        text = "Close & return home",
        onClick = onExitHome,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun CommandPaletteRow(
    shortcut: String,
    workflowState: WorkflowState,
    title: String,
    subtitle: String,
    badgeText: String?,
    badgeColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LinearStatusIcon(state = workflowState)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = LinearColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LinearColors.TextSecondary)
        }
        if (badgeText != null) {
            LinearBadge(text = badgeText, color = badgeColor)
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(LinearColors.BgInput)
                    .border(1.dp, LinearColors.BorderSubtle, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = shortcut,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = LinearColors.TextTertiary
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = LinearColors.TextTertiary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun HardBlockUrgeSurfingSection(
    state: InterceptionState.FoodHardBlocked,
    onDeflectUrge: (String, Boolean, String?) -> Unit,
    onStartEmergencyDelay: (String) -> Unit,
    onClaimEmergencyPass: (EmergencyUnlockRequest) -> Unit
) {
    var showEmergencyBox by remember { mutableStateOf(state.pendingEmergencyRequest != null) }
    var emergencyReason by remember { mutableStateOf("PG Mess Closed") }
    var honestyInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LinearBadge(
            text = state.primaryReason.title,
            color = LinearColors.StatusRed,
            showDot = true
        )
        Text(
            text = state.detailMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = LinearColors.TextSecondary
        )
        if (state.allReasons.size > 1) {
            Text(
                text = "Active locks: ${state.allReasons.drop(1).joinToString(" · ") { it.title }}",
                style = MaterialTheme.typography.labelSmall,
                color = LinearColors.TextTertiary
            )
        }
    }

    UrgeSurfingResetCard(
        appName = state.app.appName,
        onUrgeDefeated = { chosenAction ->
            onDeflectUrge(state.primaryReason.name, true, chosenAction)
        }
    )

    LinearPanel(contentPadding = 12.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showEmergencyBox = !showEmergencyBox },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "> Emergency Override",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = LinearColors.TextSecondary
            )
            Icon(
                imageVector = if (showEmergencyBox) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = LinearColors.TextTertiary
            )
        }

        AnimatedVisibility(visible = showEmergencyBox) {
            EmergencyPassPanel(
                state = state,
                emergencyReason = emergencyReason,
                onReasonChange = { emergencyReason = it },
                honestyInput = honestyInput,
                onHonestyInputChange = { honestyInput = it },
                onStartDelay = { onStartEmergencyDelay(emergencyReason) },
                onClaim = onClaimEmergencyPass
            )
        }
    }
}

@Composable
private fun EmergencyPassPanel(
    state: InterceptionState.FoodHardBlocked,
    emergencyReason: String,
    onReasonChange: (String) -> Unit,
    honestyInput: String,
    onHonestyInputChange: (String) -> Unit,
    onStartDelay: () -> Unit,
    onClaim: (EmergencyUnlockRequest) -> Unit
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.pendingEmergencyRequest) {
        while (state.pendingEmergencyRequest != null) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    Column(
        modifier = Modifier.padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "1 / 30 days · 10m wait timer · ₹220 plain recovery cap · deducts from weekly budget.",
            style = MaterialTheme.typography.bodySmall,
            color = LinearColors.TextSecondary
        )

        val pending = state.pendingEmergencyRequest
        when {
            pending != null && pending.isWaiting(nowMs) -> {
                val secsLeft = ((pending.unlockReadyAtMs - nowMs) / 1000L).coerceAtLeast(0L)
                val mins = secsLeft / 60
                val secs = secsLeft % 60
                LinearBadge(
                    text = "TIMER ${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}",
                    color = LinearColors.AccentIndigoBright,
                    showDot = true,
                    mono = true
                )
                Text(
                    text = "You'll be notified when the 15-min claim window opens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LinearColors.TextSecondary
                )
            }

            pending != null && pending.isClaimable(nowMs) -> {
                LinearPrimaryButton(
                    text = "Claim ₹220 Plain-Meal Pass",
                    accentStyle = true,
                    onClick = { onClaim(pending) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            !state.emergencyEligible -> {
                LinearBadge(
                    text = "Cooldown: ${state.daysUntilEmergencyEligible}d left",
                    color = LinearColors.StatusRed,
                    mono = true
                )
            }

            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PG Mess Closed", "Sick / Fever").forEach { reason ->
                        val selected = emergencyReason == reason
                        val shape = RoundedCornerShape(6.dp)
                        Box(
                            modifier = Modifier
                                .clip(shape)
                                .background(if (selected) LinearColors.AccentIndigo.copy(alpha = 0.2f) else LinearColors.BgInput)
                                .border(
                                    1.dp,
                                    if (selected) LinearColors.AccentIndigo else LinearColors.BorderStrong,
                                    shape
                                )
                                .clickable { onReasonChange(reason) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) LinearColors.AccentIndigoBright else LinearColors.TextSecondary
                            )
                        }
                    }
                }
                Text(
                    text = "Type: \"${EmergencyPassManager.REQUIRED_HONESTY_PHRASE}\"",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = LinearColors.TextSecondary
                )
                LinearTextField(
                    value = honestyInput,
                    onValueChange = { next ->
                        if (next.length - honestyInput.length <= 2) {
                            onHonestyInputChange(next)
                        }
                    },
                    placeholder = EmergencyPassManager.REQUIRED_HONESTY_PHRASE
                )
                val phraseMatches = honestyInput.trim()
                    .equals(EmergencyPassManager.REQUIRED_HONESTY_PHRASE, ignoreCase = true)
                LinearPrimaryButton(
                    text = "Start 10-Min Wait Timer",
                    accentStyle = true,
                    enabled = phraseMatches,
                    onClick = onStartDelay,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SoftFrictionSection(
    state: InterceptionState.FoodSoftFrictionRequired,
    onDeflectUrge: (String, Boolean, String?) -> Unit,
    onGrantSoftFoodPass: (Int) -> Unit
) {
    var intentChoice by remember { mutableStateOf<String?>(null) }
    var secondsLeft by remember { mutableIntStateOf(state.cooldownSeconds) }
    var phraseInput by remember { mutableStateOf("") }
    var capRupees by remember {
        mutableIntStateOf(state.effectiveBudgetRemaining.coerceAtMost(200).coerceAtLeast(50))
    }

    LaunchedEffect(intentChoice, secondsLeft) {
        if (intentChoice == "GENUINE" && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    when (intentChoice) {
        null -> {
            Text(
                text = "Why are you opening ${state.app.appName}?",
                style = MaterialTheme.typography.headlineSmall,
                color = LinearColors.TextPrimary
            )
            LinearPanel(contentPadding = 0.dp) {
                CommandPaletteRow(
                    shortcut = "1",
                    workflowState = WorkflowState.COMPLETED,
                    title = "Bored in PG Room / Craving",
                    subtitle = "Run 60s urge-surfing reset instead",
                    badgeText = "Recommended",
                    badgeColor = LinearColors.StatusGreen,
                    onClick = { intentChoice = "BORED" }
                )
                HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                CommandPaletteRow(
                    shortcut = "2",
                    workflowState = WorkflowState.IN_PROGRESS,
                    title = "Missed PG Meal / Genuine Need",
                    subtitle = "60s reflection + spend cap commitment",
                    badgeText = null,
                    badgeColor = LinearColors.TextSecondary,
                    onClick = { intentChoice = "GENUINE" }
                )
            }
        }

        "BORED" -> {
            UrgeSurfingResetCard(
                appName = state.app.appName,
                onUrgeDefeated = { action -> onDeflectUrge("BOREDOM_CRUSHED", true, action) }
            )
        }

        else -> {
            val maxCap = state.effectiveBudgetRemaining.coerceAtLeast(50)
            LinearPanel(contentPadding = 16.dp) {
                LinearGroupHeader(
                    title = "Reflection Check",
                    action = {
                        LinearBadge(
                            text = if (secondsLeft > 0) "${secondsLeft}s" else "Ready",
                            color = if (secondsLeft > 0) LinearColors.AccentIndigoBright else LinearColors.StatusGreen,
                            showDot = secondsLeft > 0,
                            mono = true
                        )
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SPEND CAP",
                            style = MaterialTheme.typography.labelSmall,
                            color = LinearColors.TextTertiary
                        )
                        Text(
                            text = "₹$capRupees",
                            style = MaterialTheme.typography.titleLarge,
                            color = LinearColors.TextPrimary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearSecondaryButton(
                            text = "- ₹25",
                            enabled = capRupees > 50,
                            onClick = { capRupees = (capRupees - 25).coerceAtLeast(50) }
                        )
                        LinearSecondaryButton(
                            text = "+ ₹25",
                            enabled = capRupees < maxCap,
                            onClick = { capRupees = (capRupees + 25).coerceAtMost(maxCap) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Type manually (paste disabled):",
                    style = MaterialTheme.typography.labelSmall,
                    color = LinearColors.TextTertiary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.commitmentPhrase,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = LinearColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearTextField(
                    value = phraseInput,
                    onValueChange = { next ->
                        if (next.length - phraseInput.length <= 2) {
                            phraseInput = next
                        }
                    },
                    placeholder = "Enter exact commitment phrase..."
                )
                Spacer(modifier = Modifier.height(14.dp))

                val matches = phraseInput.trim().equals(state.commitmentPhrase, ignoreCase = true)
                LinearPrimaryButton(
                    text = "Unlock ${state.app.appName} (10m)",
                    accentStyle = true,
                    enabled = secondsLeft == 0 && matches,
                    onClick = { onGrantSoftFoodPass(capRupees) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearSecondaryButton(
                    text = "Close & Keep ₹$capRupees",
                    onClick = { onDeflectUrge("SOFT_FRICTION_BACKED_OUT", true, "Skipped order") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun UrgeSurfingResetCard(
    appName: String,
    onUrgeDefeated: (String) -> Unit
) {
    val actions = listOf(
        "Drink 1 glass of water",
        "Step outside room (2m)",
        "15 squats / pushups",
        "Eat PG Safe-Stash"
    )
    var selectedAction by remember { mutableStateOf(actions.first()) }
    var breathSeconds by remember { mutableIntStateOf(60) }

    LaunchedEffect(Unit) {
        while (breathSeconds > 0) {
            delay(1000L)
            breathSeconds--
        }
    }

    val breathPhase = when ((60 - breathSeconds) % 14) {
        in 0..3 -> "Inhale slowly · 4s"
        in 4..7 -> "Hold calm · 4s"
        else -> "Exhale & let the urge pass · 6s"
    }

    LinearPanel(contentPadding = 16.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LinearGroupHeader(title = "Urge-Surfing Reset")

            LinearRadarTimer(
                secondsRemaining = breathSeconds,
                phaseLabel = breathPhase
            )

            Text(
                text = "Pick one pattern-interrupt:",
                style = MaterialTheme.typography.bodySmall,
                color = LinearColors.TextSecondary
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                actions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { action ->
                            val selected = selectedAction == action
                            val shape = RoundedCornerShape(8.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(if (selected) LinearColors.BgElevated else LinearColors.BgInput)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) LinearColors.AccentIndigo else LinearColors.BorderSubtle,
                                        shape = shape
                                    )
                                    .clickable { selectedAction = action }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                LinearStatusIcon(
                                    state = if (selected) WorkflowState.COMPLETED else WorkflowState.PENDING
                                )
                                Text(
                                    text = action,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) LinearColors.TextPrimary else LinearColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            LinearPrimaryButton(
                text = "Close $appName · Save ₹300",
                onClick = { onUrgeDefeated(selectedAction) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
