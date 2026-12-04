package com.ashish.foodhabitcontroller

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashish.foodhabitcontroller.domain.model.ThemeMode
import com.ashish.foodhabitcontroller.ui.MainViewModel
import com.ashish.foodhabitcontroller.ui.components.LinearBadge
import com.ashish.foodhabitcontroller.ui.screens.DashboardScreen
import com.ashish.foodhabitcontroller.ui.screens.InsightsScreen
import com.ashish.foodhabitcontroller.ui.screens.OnboardingScreen
import com.ashish.foodhabitcontroller.ui.screens.OrdersLogScreen
import com.ashish.foodhabitcontroller.ui.screens.PgSettingsScreen
import com.ashish.foodhabitcontroller.ui.theme.CraveGuardTheme
import com.ashish.foodhabitcontroller.ui.theme.LinearColors
import com.ashish.foodhabitcontroller.ui.theme.resolveDark

private data class LinearDockTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = themeMode.resolveDark()
            // Re-applied whenever the resolved theme changes so status/nav bar icons stay legible.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT
                    ) { darkTheme }
                )
                onDispose { }
            }
            CraveGuardTheme(themeMode = themeMode) {
                CraveGuardRoot(
                    viewModel = viewModel,
                    themeMode = themeMode,
                    onThemeModeChange = { viewModel.setThemeMode(it) }
                )
            }
        }
    }
}

@Composable
private fun CraveGuardRoot(
    viewModel: MainViewModel,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    if (state.isLoading) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = LinearColors.BgCanvas
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = LinearColors.AccentIndigoBright
                )
            }
        }
        return
    }

    if (!state.config.onboardingCompleted) {
        OnboardingScreen(
            guardedApps = state.guardedApps,
            permissions = state.permissions,
            onRefreshPermissions = { viewModel.refreshPermissions() },
            onToggleApp = { pkg, enabled -> viewModel.setAppEnabled(pkg, enabled) },
            onComplete = { budget, taper, windows, nightLock, sH, sM, eH, eM ->
                viewModel.completeOnboarding(budget, taper, windows, nightLock, sH, sM, eH, eM)
            }
        )
        return
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        LinearDockTab("Overview", Icons.Filled.Home, Icons.Outlined.Home),
        LinearDockTab("Orders", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
        LinearDockTab("Insights", Icons.Filled.BarChart, Icons.Outlined.BarChart),
        LinearDockTab("Rules", Icons.Filled.Settings, Icons.Outlined.Settings)
    )

    Scaffold(
        containerColor = LinearColors.BgCanvas,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LinearColors.BgCanvas)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(48.dp)
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(LinearColors.AccentIndigo)
                        )
                        Text(
                            text = "CraveGuard",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.3).sp
                            ),
                            color = LinearColors.TextPrimary
                        )
                        Text(
                            text = "/",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LinearColors.TextTertiary
                        )
                        Text(
                            text = tabs[selectedTab].label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = LinearColors.TextSecondary
                        )
                    }

                    if (state.permissions.shieldActive) {
                        LinearBadge(
                            text = "Protected",
                            color = LinearColors.StatusGreen,
                            showDot = true
                        )
                    } else {
                        LinearBadge(
                            text = "Shield OFF",
                            color = LinearColors.StatusRed,
                            showDot = true,
                            modifier = Modifier.clickable { selectedTab = 0 }
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            LinearBottomDock(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    state = state,
                    onMarkMealAttended = { viewModel.markMealAttended(it) },
                    onToggleSafeStash = { viewModel.toggleSafeStashItem(it) },
                    onPreviewShield = { pkg, name -> viewModel.launchShieldPreview(pkg, name) },
                    onSendTestNotification = { slot, stage -> viewModel.sendTestMealReminder(slot, stage) }
                )
                1 -> OrdersLogScreen(
                    orders = state.orders,
                    onAddManualOrder = { app, items, amt, type ->
                        viewModel.recordManualOrder(app, items, amt, type)
                    },
                    onUpdateOrder = { order, amt, items -> viewModel.updateOrder(order, amt, items) },
                    onDeleteOrder = { viewModel.deleteOrder(it) }
                )
                2 -> InsightsScreen(state = state)
                else -> PgSettingsScreen(
                    state = state,
                    installedApps = installedApps,
                    onUpdateBudget = { viewModel.updateBudget(it) },
                    onUpdateAutoTaper = { viewModel.updateAutoTaper(it) },
                    onUpdateMealWindow = { viewModel.updateMealWindow(it) },
                    onUpdateNightLock = { enabled, sH, sM, eH, eM ->
                        viewModel.updateNightLock(enabled, sH, sM, eH, eM)
                    },
                    onToggleApp = { pkg, enabled -> viewModel.setAppEnabled(pkg, enabled) },
                    onLoadInstalledApps = { viewModel.loadInstalledApps() },
                    onAddCustomApp = { pkg, name, cat -> viewModel.addCustomGuardedApp(pkg, name, cat) },
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange
                )
            }
        }
    }
}

@Composable
private fun LinearBottomDock(
    tabs: List<LinearDockTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LinearColors.BgDock)
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, tab ->
                val selected = idx == selectedIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clickable { onSelect(idx) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp))
                            .background(
                                if (selected) LinearColors.AccentIndigo
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) LinearColors.TextPrimary else LinearColors.TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                letterSpacing = 0.1.sp
                            ),
                            color = if (selected) LinearColors.TextPrimary else LinearColors.TextTertiary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
