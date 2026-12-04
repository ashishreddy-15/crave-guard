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
**CraveGuard** replaces willpower with smart friction, PG meal awareness, and a calm Linear-style UI (light, dark, or follow-system)—**without breaking your UPI apps**.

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

**CraveGuard never uses `AccessibilityService`, `READ_SMS`, or `QUERY_ALL_PACKAGES`, in either build.**
- Uses Android's **Usage Access (`UsageStatsManager`)**—polling **only while your screen is on** (0% screen-off polling).
- Uses **Appear on Top** strictly to launch the pause screen (draws zero floating overlays over other apps).
- **100% offline**—Room + DataStore stay entirely on your device. No servers, no accounts, no analytics.

CraveGuard ships in two flavors (same package, same signing key):

| | **Lite** (GitHub Releases, browser install) | **Full** (built locally, installed over adb) |
|---|---|---|
| `NotificationListenerService` | None | Optional order/UPI auto-logger |
| Order logging | Manual check-ins after each session | Auto-logs delivery orders & UPI ₹ amounts from notifications, read locally on-device |
| Play Protect (browser install) | Passes Enhanced Fraud Protection | Not applicable: adb installs skip that check |

The lite APK deliberately omits the notification listener: Play Protect's Enhanced Fraud Protection blocks browser installs of any APK that declares one.

---

## Install & Setup

Both flavors use the same package name and signing key, so either one installs over the other **and keeps your data**. Installing **lite from the browser over full** puts the app back under Android's Restricted Settings, so you'll need to repeat the lite unlock steps below.

### Option A: Lite (browser install, ~2 minutes)

1. Download **`CraveGuard-lite-v1.4.0.apk`** from [**Releases**](https://github.com/ashishreddy-15/crave-guard/releases/latest) and install it on your phone.
2. Open CraveGuard and finish the quick PG onboarding (set your mess timings and weekly cap).
3. **Unlock Restricted Settings (Android 13+, always on Android 17).** Browser-installed apps can't be granted Usage access or Display over other apps until you allow it:
   1. Open **Usage access → CraveGuard** and tap the toggle once. Android shows a "Restricted setting" dialog; dismiss it.
   2. Go to **App info → CraveGuard → ⋮ (top-right) → Allow restricted settings**, then authenticate.
   3. Return and enable **Usage access** and **Display over other apps**.

   The app walks you through these steps during onboarding.
4. Grant the two UPI-safe permissions if you haven't already:
   - **Usage Access** (`Settings → Apps → Special app access → Usage access → CraveGuard`)
   - **Appear on Top** (`Settings → Apps → Special app access → Display over other apps → CraveGuard`)
5. Allow **Notifications** for 2-stage PG meal reminders and post-session spend check-ins.

### Option B: Full (adb install, one command)

1. On the phone, enable **Developer options → USB debugging** (plug in a cable), or **Wireless debugging** (`adb pair <ip>:<port>` once, then `adb connect <ip>:<port>`).
2. From the repo root, run:

   ```bash
   ./scripts/install-full.sh            # release build (needs keystore.properties)
   ./scripts/install-full.sh --debug    # debug build
   ./scripts/install-full.sh --no-autolog   # skip enabling the order/UPI listener
   ```

That's it. The script builds the full APK, runs `adb install -r`, grants Allow restricted settings, Usage access, Display over other apps, notifications, exact alarms, full-screen intents, and the order/UPI notification listener through `appops`/`pm`, then launches the app. You don't need the lite unlock steps: the restricted-settings lock survives an adb reinstall over an old browser install (verified on Android 17), so the script lifts it directly with `appops set … ACCESS_RESTRICTED_SETTINGS allow`. If the phone already has a build signed with a different key, the script stops and tells you to uninstall first; it never uninstalls for you, because that would wipe your data.

---

## Tech Stack

- **UI:** Kotlin + Jetpack Compose (Material 3 foundation with custom Linear-inspired components with dark-graphite and light themes)
- **Persistence:** Room (SQLite via KSP) + Preferences DataStore
- **Background:** `UsageStatsManager` screen-aware Foreground Service + `AlarmManager` exact meal scheduler
- **Tests:** 21 JUnit4 unit tests covering budget tapering, cross-midnight locks, grocery validation, emergency cooldowns, app matching, and order parsing

---

## Build From Source

Requires **JDK 17 or 21** and **Android SDK 35**. Gradle 8.11.1 won't run on newer JDKs (e.g. 25). If your system JDK is newer, point `JAVA_HOME` at a 17/21 JDK, such as the repo-local one in `.local-tools/jdk-21` (`scripts/install-full.sh` does this automatically):

```bash
export JAVA_HOME=.local-tools/jdk-21   # or any JDK 17/21

# Run all unit tests
./gradlew testLiteDebugUnitTest testFullDebugUnitTest

# Build release APKs (signed if local keystore.properties or RELEASE_* env vars are present)
./gradlew assembleLiteRelease   # -> app/build/outputs/apk/lite/release/  (published as CraveGuard-lite-v1.4.0.apk)
./gradlew assembleFullRelease   # -> app/build/outputs/apk/full/release/

# Debug builds
./gradlew assembleLiteDebug assembleFullDebug
```

Install the full flavor over ADB (build + install + permission grants):

```bash
./scripts/install-full.sh
```
