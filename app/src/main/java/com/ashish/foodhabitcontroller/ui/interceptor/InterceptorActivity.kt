package com.ashish.foodhabitcontroller.ui.interceptor

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.ashish.foodhabitcontroller.CraveGuardApp
import com.ashish.foodhabitcontroller.domain.model.AppCategory
import com.ashish.foodhabitcontroller.domain.model.EmergencyUnlockRequest
import com.ashish.foodhabitcontroller.domain.model.GuardedAppInfo
import com.ashish.foodhabitcontroller.domain.model.HardBlockReason
import com.ashish.foodhabitcontroller.domain.model.InterceptionState
import com.ashish.foodhabitcontroller.domain.model.PassType
import com.ashish.foodhabitcontroller.domain.model.SessionPass
import com.ashish.foodhabitcontroller.domain.rules.BudgetManager
import com.ashish.foodhabitcontroller.domain.rules.EmergencyPassManager
import com.ashish.foodhabitcontroller.service.SessionRuntimeCoordinator
import com.ashish.foodhabitcontroller.service.reminder.MealReminderScheduler
import com.ashish.foodhabitcontroller.ui.components.PermissionHelpers
import com.ashish.foodhabitcontroller.ui.theme.CraveGuardTheme
import com.ashish.foodhabitcontroller.ui.theme.resolveDark
import kotlinx.coroutines.launch

class InterceptorActivity : ComponentActivity() {

    private val repo by lazy { (applicationContext as CraveGuardApp).repository }

    private var targetPkg: String = ""
    private var targetAppName: String = "Food App"
    private var cheatReason: String? = null
    private var isPreviewMode: Boolean = false

    private var uiInterceptionState by mutableStateOf<InterceptionState?>(null)
    private var weeklyFoodSpent by mutableIntStateOf(0)
    private var effectiveBudget by mutableIntStateOf(300)
    private var noOrderStreakDays by mutableIntStateOf(1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readExtras(intent)
        loadState()

        setContent {
            val initialThemeMode = remember { repo.configStore.readThemeModeBlocking() }
            val themeMode by repo.configStore.themeModeFlow.collectAsState(initial = initialThemeMode)
            val darkTheme = themeMode.resolveDark()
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
                val state = uiInterceptionState
                if (state == null) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp)
                        }
                    }
                } else {
                    InterceptorScreen(
                        state = state,
                        weeklyFoodSpent = weeklyFoodSpent,
                        effectiveBudget = effectiveBudget,
                        noOrderStreakDays = noOrderStreakDays,
                        cheatBannerMessage = cheatReason,
                        isPreviewMode = isPreviewMode,
                        onBackExit = { exitWithoutOpeningTarget() },
                        onChooseFoodInHybrid = { appInfo ->
                            lifecycleScope.launch {
                                uiInterceptionState = repo.evaluateFoodIntent(appInfo)
                            }
                        },
                        onGrantGroceryPass = { items ->
                            lifecycleScope.launch {
                                val nowMs = System.currentTimeMillis()
                                val pass = SessionPass(
                                    packageName = targetPkg,
                                    appName = targetAppName,
                                    passType = PassType.GROCERY_PASS,
                                    allowedGroceryItems = items,
                                    startedAtMs = nowMs,
                                    expiresAtMs = nowMs + 5 * 60_000L
                                )
                                repo.grantSessionPass(pass, "GROCERY_PASS: ${items.joinToString()}")
                                openTargetAppOrFinish()
                            }
                        },
                        onGrantSoftFoodPass = { capRupees ->
                            lifecycleScope.launch {
                                val nowMs = System.currentTimeMillis()
                                val pass = SessionPass(
                                    packageName = targetPkg,
                                    appName = targetAppName,
                                    passType = PassType.FOOD_ALLOWED,
                                    maxSpendCapRupees = capRupees,
                                    startedAtMs = nowMs,
                                    expiresAtMs = nowMs + 10 * 60_000L
                                )
                                repo.grantSessionPass(pass, "SOFT_UNLOCK_CAP_₹$capRupees")
                                openTargetAppOrFinish()
                            }
                        },
                        onDeflectUrge = { reasonLabel, urgeSurfed, actionChosen ->
                            lifecycleScope.launch {
                                repo.recordDeflection(
                                    packageName = targetPkg,
                                    appName = targetAppName,
                                    blockReason = reasonLabel,
                                    urgeSurfed = urgeSurfed,
                                    urgeActionChosen = actionChosen
                                )
                                exitWithoutOpeningTarget()
                            }
                        },
                        onStartEmergencyDelay = { reason ->
                            lifecycleScope.launch {
                                val req = repo.startEmergencyDelayRequest(reason)
                                MealReminderScheduler.scheduleEmergencyReadyAlarm(this@InterceptorActivity, req.unlockReadyAtMs)
                                loadState()
                            }
                        },
                        onClaimEmergencyPass = { req, appInfo ->
                            lifecycleScope.launch {
                                val pass = EmergencyPassManager.claimSessionPass(
                                    request = req,
                                    packageName = appInfo.packageName,
                                    appName = appInfo.appName,
                                    nowMs = System.currentTimeMillis()
                                )
                                if (pass != null) {
                                    repo.grantSessionPass(pass, "EMERGENCY_PASS: ${req.reason}")
                                    openTargetAppOrFinish()
                                } else {
                                    Toast.makeText(
                                        this@InterceptorActivity,
                                        "Emergency wait timer not ready or expired.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    loadState()
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExtras(intent)
        loadState()
    }

    private fun readExtras(intent: Intent) {
        targetPkg = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        targetAppName = intent.getStringExtra(EXTRA_APP_NAME) ?: "Food App"
        cheatReason = intent.getStringExtra(EXTRA_CHEAT_REASON)
        isPreviewMode = intent.getBooleanExtra(EXTRA_PREVIEW_MODE, false)
    }

    private fun loadState() {
        lifecycleScope.launch {
            repo.ensureInitialized()
            val config = repo.performWeekRolloverIfNeeded()
            weeklyFoodSpent = repo.getCurrentWeekFoodSpendRupees(config)
            effectiveBudget = BudgetManager.effectiveWeeklyBudget(config)
            val firstDay = repo.configStore.getFirstLaunchEpochDay()
            // Read current orders snapshot cleanly via database or evaluateLaunch
            noOrderStreakDays = if (weeklyFoodSpent == 0) {
                (java.time.LocalDate.now().toEpochDay() - firstDay).toInt().coerceAtLeast(1)
            } else {
                0
            }

            if (cheatReason != null) {
                val appInfo = repo.getGuardedApp(targetPkg)
                    ?: GuardedAppInfo(targetPkg, targetAppName, AppCategory.HYBRID_GROCERY)
                val nowMs = System.currentTimeMillis()
                val elig = EmergencyPassManager.canRequestEmergencyPass(config.lastEmergencyPassUsedAtMs, nowMs)
                uiInterceptionState = InterceptionState.FoodHardBlocked(
                    app = appInfo,
                    primaryReason = HardBlockReason.GROCERY_CHEAT_CAUGHT,
                    allReasons = listOf(HardBlockReason.GROCERY_CHEAT_CAUGHT),
                    detailMessage = cheatReason!!,
                    emergencyEligible = elig.isEligible,
                    daysUntilEmergencyEligible = elig.daysRemaining,
                    pendingEmergencyRequest = repo.configStore.getPendingEmergency()?.takeUnless { it.isExpired(nowMs) }
                )
            } else {
                uiInterceptionState = repo.evaluateLaunch(targetPkg)
                    ?: repo.evaluateFoodIntent(GuardedAppInfo(targetPkg, targetAppName, AppCategory.PURE_FOOD))
            }
        }
    }

    private fun openTargetAppOrFinish() {
        val launchIntent = packageManager.getLaunchIntentForPackage(targetPkg)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
        } else if (isPreviewMode) {
            Toast.makeText(
                this,
                "Preview Pass granted for $targetAppName (app not installed on this device).",
                Toast.LENGTH_LONG
            ).show()
        }
        finish()
    }

    private fun exitWithoutOpeningTarget() {
        SessionRuntimeCoordinator.clearLastInterceptedPackage()
        if (!isPreviewMode) {
            PermissionHelpers.navigateToHomeLauncher(this)
        }
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_CHEAT_REASON = "extra_cheat_reason"
        const val EXTRA_PREVIEW_MODE = "extra_preview_mode"
    }
}
