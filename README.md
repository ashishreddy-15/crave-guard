# CraveGuard — PG Food & Spend Habit Controller (Android)

**CraveGuard** (`com.ashish.foodhabitcontroller`) is a 100% offline-first Android app designed to stop impulse food-delivery overspending and boredom-driven overeating—specifically tailored for **PG residents** whose rent already covers Breakfast, Lunch, and Dinner.

---

## Key Features

### 1. UPI-Safe Food & Quick-Commerce App Interception
- Monitors guarded apps locally via `AppUsageGuardService` (`UsageStatsManager` — **no Accessibility Service**, so Google Pay, PhonePe, Paytm, and banking apps continue to work normally):
  - **Pure Food Apps:** Zomato, Domino's Pizza, EatSure, McDonald's, KFC, Burger King, Magicpin, Pizza Hut.
  - **Hybrid Quick-Commerce Apps:** Swiggy, Blinkit, Zepto, Zepto Cafe, BigBasket (plus any installed app added in **Rules**).
- Launching a guarded app opens a full-screen intervention (`InterceptorActivity`) showing your remaining weekly budget, PG rent reminder, and current no-order streak.

### 2. Hard Block & PG Mode (No Autopilot Bypass)
Food ordering is automatically **Hard-Blocked** when any of these shields is active:
- **Night Hard-Lock:** `9:30 PM – 7:30 AM` (blocks late-night boredom cravings).
- **PG Meal Window Lock:** Blocks food apps `60 mins` before and during your configured PG Breakfast (`8:00–9:30 AM`), Lunch (`12:30–2:00 PM`), and Dinner (`8:00–9:30 PM`) windows.
- **Full Stomach Shield:** Tapping **`Mark Ate`** / **`Going / Ate`** on a PG meal locks food apps for **3 hours** (`180 mins`).
- **Post-Meal Boredom Shield:** Blocks food apps for **2 hours** (`120 mins`) after a PG meal window closes.
- **Budget Exhausted Lock:** Hard-blocks food once the weekly cap hits `₹0` remaining.

### 3. Food vs. Essential Grocery Enforcement (Live Cart Guard)
Opening **Swiggy, Blinkit, Zepto, or BigBasket** asks whether you need **Essential Grocery** or **Food**:
- **Essential Grocery Pass (5 mins):**
  - Requires typing 1–6 real essentials (`milk, bananas, soap`).
  - Rejects junk/snack/beverage keywords (`chips, lays, coke, ice cream, chocolate, maggi, biryani, pizza, burger`, etc.) and gibberish.
  - **Live Cart Guard:** Reads on-screen text during the session. Switching to Swiggy's restaurant Food tab or adding snack/junk items to your cart immediately revokes the pass, navigates to Home, logs a **Grocery Cheat**, and applies a **3-minute penalty wait** for the next 72 hours.

### 4. Anti-Abuse Emergency Pass (Sick / PG Mess Closed Only)
- **Rolling 30-Day Cooldown:** Maximum 1 Emergency Pass every 30 days.
- **Mandatory 10-Minute Delayed Unlock:** Submitting an Emergency request starts a 10-minute timer (notifying you when the 15-minute claim window opens) so boredom urges fade out.
- **₹220 Plain-Meal Cart Guard:** Caps orders at `₹220` and rejects binge/junk items (allowing simple mess-replacement meals like khichdi, idli, dosa, curd rice, dal-rice, soup).
- **No Free Money:** Emergency spend still counts toward your weekly budget and carries over any deficit.

### 5. ₹300 Weekly Budget + Auto Step-Down & Monday-Only Lock
- Starts at **₹300/week** with **Auto-Taper** (`-₹50` after every 2 consecutive clean weeks toward `₹0`).
- Overspend carries over as a deficit into the next week.
- Decreasing your budget is allowed anytime; **increasing is locked until Monday morning before any orders are placed**.

### 6. Automatic & Check-In Spend Tracking (100% Local)
- **Post-Session Check-In:** When a 5m Grocery or 10m Food pass ends without a logged order, CraveGuard sends a quick notification prompt to log `₹` spent.
- **Notification & UPI Listener (Optional):** `OrderNotificationListenerService` can parse food app confirmations and UPI/bank alerts locally (leave off if your bank/UPI app flags Notification Access on sideloaded apps).

### 7. 2-Stage PG Meal Push Notifications
- **Stage 1 ("Mess Open"):** Fires `10 mins` after Breakfast, Lunch, or Dinner starts with **`Going / Ate`** and **`Snooze 20m`** actions.
- **Stage 2 ("Last Call!"):** Fires `20 mins` before mess closes **only if** you have not marked that meal attended.

---

## Permissions Setup on First Launch

1. **Usage Access (`CraveGuard`):** Settings → Apps → Special app access → Usage access → **CraveGuard** → Allow.
2. **Appear on Top (`CraveGuard`):** Settings → Apps → Special app access → Display over other apps → **CraveGuard** → Allow (used only to launch the pause screen immediately when a guarded app opens).
3. **Post Notifications (Android 13+) & Exact Alarms:** Prompted during onboarding so PG meal alerts and session check-ins fire reliably.
4. **Notification Access (Optional):** Only enable if you want automatic order/UPI notification parsing and your banking app allows it.

---

## Build, Test & Install APK

Run unit tests:
```bash
./gradlew testDebugUnitTest
```

Build the debug APK:
```bash
./gradlew assembleDebug
```

The generated APK is located at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

Install onto a connected Android device over ADB:
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```
