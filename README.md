<div align="center">

# CraveGuard

**Stop paying twice for food.**  
A minimal, UPI-safe Android app that breaks boredom food-delivery habits and late-night overeating—built specifically for **PG & hostel life**.

[![Release](https://img.shields.io/github/v/release/ashishreddy-15/crave-guard?style=flat-square&color=5E6AD2)](https://github.com/ashishreddy-15/crave-guard/releases/latest)
[![Platform](https://img.shields.io/badge/Android-8.0%2B-4CB782?style=flat-square&logo=android&logoColor=white)](https://github.com/ashishreddy-15/crave-guard/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](#tech-stack)
[![Offline](https://img.shields.io/badge/100%25%20Offline-Zero%20Tracking-181A20?style=flat-square)](#privacy--upi-safety)

[**Download Latest APK (1.4 MB)**](https://github.com/ashishreddy-15/crave-guard/releases/latest)

</div>

---

## Why This Exists

If you live in a PG, your rent already pays for **Breakfast, Lunch, and Dinner**.  
Yet sitting bored in your room at 5 PM or 11 PM makes opening **Swiggy, Zomato, Zepto, or Blinkit** pure thumb muscle memory—even when you aren't actually hungry.

Simple *"Are you sure?"* blockers stop working in 3 days because your thumb learns to tap **Yes** on autopilot.  
**CraveGuard** replaces willpower with smart friction, PG meal awareness, and a calm Linear-style dark UI—**without breaking your UPI apps**.

---

## What It Does

### 1. Pauses Food Apps Before Muscle Memory Wins
Whenever you tap **Zomato, Swiggy, Zepto, Zepto Cafe, Blinkit, Domino's, EatSure, BigBasket** (or any app you add), CraveGuard steps in immediately with your live weekly budget, PG meal status, and clean streak.

```mermaid
flowchart LR
    A[Tap Swiggy / Zomato / Zepto / Blinkit] --> B{Hybrid or Pure Food?}
    B -->|Hybrid| C[Essential Grocery Pass<br/>5m · rejects junk keywords]
    B -->|Food| D{Hard Lock Active?}
    D -->|PG Meal / Full Stomach / Night / ₹0 Left| E[Hard Block + 60s Urge-Surfing Reset]
    D -->|Within Budget & Open Hours| F[60s Reflection + Manual Phrase + Cap]
```

### 2. PG Mode & 2-Stage Meal Reminders
Never miss a paid PG mess window and get forced into ordering late:
- **Mess Open Alert** *(10 mins after meal starts)* — Tap **`Going / Ate`** or **`Snooze 20m`** right from the notification.
- **Last Call Alert** *(20 mins before mess closes)* — Fires **only** if you haven't marked the meal attended.
- **3-Hour Full Stomach Shield** — Marking a PG meal attended immediately hard-locks food delivery for 3 hours.
- **Night Hard-Lock (`9:30 PM – 7:30 AM`)** — Shuts down late-night boredom cravings completely.

### 3. Essential Groceries Without the Junk Loophole
Quick-commerce apps (**Zepto, Blinkit, Swiggy, BigBasket**) sell both milk and midnight ice cream:
- Need soap, milk, bananas, or roasted chana? Type 1–6 essentials to unlock a **5-minute Grocery Pass**.
- Snack, dessert, cold drink, and fast-food keywords (`chips, lays, coke, ice cream, maggi, biryani, pizza, burger`, etc.) are automatically rejected.

### 4. ₹300/Week Budget That Shrinks With You
- **Starts at ₹300/week** and **auto-tapers by `-₹50`** after every 2 clean weeks toward `₹0`.
- **Carry-Over Deficit:** Overspending this week automatically reduces next week's cap.
- **No Mid-Week Cheating:** You can lower your budget anytime, but **raising it is locked until Monday morning** (before any orders).

### 5. Anti-Abuse Emergency Pass *(Sick / PG Mess Closed Only)*
Designed so sick-you can get a real meal, while bored-you hates it:
1. **1 pass per rolling 30 days.**
2. **Mandatory 10-minute wait timer** before unlocking (kills instant dopamine cravings).
3. **₹220 plain-meal cap** (recovery food only—no binge/junk items).
4. **Counts against your weekly budget** (no free money).

### 6. Boredom "Urge-Surfing" Reset
When blocked, CraveGuard doesn't just nag—it breaks the room-boredom loop with a **60-second guided breathing timer**, a 1-tap physical pattern-interrupt (*glass of water, 2-min walk, 15 squats, or PG Safe-Stash*), and logs `₹300` & `~550 kcal` saved when you close the app.

---

## Privacy & UPI Safety

Most Android app-blockers use `AccessibilityService`, which causes **Google Pay, PhonePe, Paytm, and BHIM** to block UPI payments on sideloaded APKs.

**CraveGuard does NOT use `AccessibilityService`, `NotificationListenerService`, `READ_SMS`, or `QUERY_ALL_PACKAGES`.**
- Passes Google Play Protect's Enhanced Fraud Protection checks for direct browser installs from GitHub Releases.
- Uses Android's **Usage Access (`UsageStatsManager`)**—polling **only while your screen is on** (0% screen-off polling).
- Uses **Appear on Top** strictly to launch the pause screen (draws zero floating overlays over other apps).
- **100% offline**—Room + DataStore stay entirely on your device. No servers, no accounts, no analytics.

---

## Install & Setup (30 Seconds)

1. Download **`CraveGuard-v1.3.2.apk`** from [**Releases**](https://github.com/ashishreddy-15/crave-guard/releases/latest) and install it on your phone.
2. Open CraveGuard and finish the quick PG onboarding (set your mess timings and weekly cap).
3. Grant the two UPI-safe permissions when prompted:
   - **Usage Access** (`Settings → Apps → Special app access → Usage access → CraveGuard`)
   - **Appear on Top** (`Settings → Apps → Special app access → Display over other apps → CraveGuard`)
4. Allow **Notifications** for 2-stage PG meal reminders and post-session spend check-ins.

---

## Tech Stack

- **UI:** Kotlin + Jetpack Compose (Material 3 foundation with custom Linear-inspired dark-graphite components)
- **Persistence:** Room (SQLite via KSP) + Preferences DataStore
- **Background:** `UsageStatsManager` screen-aware Foreground Service + `AlarmManager` exact meal scheduler
- **Tests:** 21 JUnit4 unit tests covering budget tapering, cross-midnight locks, grocery validation, emergency cooldowns, app matching, and order parsing

---

## Build From Source

Requires **JDK 17 or 21** and **Android SDK 35**.

```bash
# Run all unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build signed release APK (reads local keystore.properties or RELEASE_* env vars)
./gradlew assembleRelease
```

Install over ADB:

```bash
adb install app/build/outputs/apk/release/app-release.apk
```
