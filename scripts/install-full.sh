#!/usr/bin/env bash
# Build the CraveGuard "full" flavor and install it over adb, then pre-grant the special
# permissions (Usage access, Display over other apps, notifications, exact alarms,
# full-screen intents, notification listener) so nothing has to be toggled by hand.
#
# Installing over adb also sidesteps Android's "Restricted settings" lock that applies to
# APKs sideloaded from a browser.
set -euo pipefail

PKG="com.ashish.foodhabitcontroller"
LISTENER="$PKG/$PKG.service.OrderNotificationListenerService"

usage() {
    cat <<EOF
Usage: $(basename "$0") [--debug] [--no-autolog] [--help]

Builds the full flavor of CraveGuard, installs it on the connected device with
'adb install -r', grants its permissions via appops/pm, and launches it.

Options:
  --debug        Build and install assembleFullDebug instead of assembleFullRelease.
  --no-autolog   Do not enable the order/UPI notification listener.
  -h, --help     Show this help and exit.

Environment:
  ANDROID_SERIAL     Target this device when more than one is connected.
  JAVA_HOME          JDK used by Gradle (17+). Falls back to .local-tools/jdk-21.
  GRADLE_USER_HOME   Gradle cache dir. Falls back to .local-tools/gradle-home if present.

Device setup: enable Developer options -> USB debugging, or Wireless debugging and run
  adb pair <ip>:<pair-port>   (once, with the pairing code)
  adb connect <ip>:<port>
EOF
}

BUILD_TYPE="release"
AUTOLOG=1
while [[ $# -gt 0 ]]; do
    case "$1" in
        --debug) BUILD_TYPE="debug" ;;
        --no-autolog) AUTOLOG=0 ;;
        -h|--help) usage; exit 0 ;;
        *) echo "Unknown option: $1" >&2; usage >&2; exit 2 ;;
    esac
    shift
done

die() { echo "ERROR: $*" >&2; exit 1; }
warn() { echo "WARNING: $*" >&2; }
info() { echo "==> $*"; }

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$ROOT"

# ---------------------------------------------------------------------------
# Preflight: adb + exactly one device (checked before the slow build)
# ---------------------------------------------------------------------------
ADB_HELP="Enable USB debugging and plug in the phone, or use Wireless debugging:
  adb pair <ip>:<pair-port>    # once, enter the pairing code shown on the phone
  adb connect <ip>:<port>
Set ANDROID_SERIAL=<serial> to pick a device when several are connected."

command -v adb >/dev/null 2>&1 || die "adb not found on PATH. Install Android platform-tools.
$ADB_HELP"

mapfile -t DEVICES < <(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }')
if [[ -n "${ANDROID_SERIAL:-}" ]]; then
    found=0
    for d in "${DEVICES[@]}"; do [[ "$d" == "$ANDROID_SERIAL" ]] && found=1; done
    [[ $found -eq 1 ]] || die "ANDROID_SERIAL=$ANDROID_SERIAL is not a connected, authorized device.
$(adb devices)
$ADB_HELP"
elif [[ ${#DEVICES[@]} -eq 0 ]]; then
    die "No authorized adb device found (check the phone for an 'Allow USB debugging' prompt).
$(adb devices)
$ADB_HELP"
elif [[ ${#DEVICES[@]} -gt 1 ]]; then
    die "More than one device connected: ${DEVICES[*]}
Set ANDROID_SERIAL to choose one, e.g. ANDROID_SERIAL=${DEVICES[0]} $0"
else
    export ANDROID_SERIAL="${DEVICES[0]}"
fi
info "Target device: $ANDROID_SERIAL"

# ---------------------------------------------------------------------------
# Toolchain: Gradle 9.3.1 / AGP 9.1.0 requires JDK 17+ (supports 17, 21, 25)
# ---------------------------------------------------------------------------
jdk_major() {
    local home="$1" ver=""
    if [[ -f "$home/release" ]]; then
        ver="$(sed -n 's/^JAVA_VERSION="\([0-9]*\).*/\1/p' "$home/release")"
    fi
    if [[ -z "$ver" && -x "$home/bin/java" ]]; then
        ver="$("$home/bin/java" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n1)"
    fi
    echo "$ver"
}

LOCAL_JDK="$ROOT/.local-tools/jdk-21"
if [[ -d "$LOCAL_JDK" ]]; then
    current_major=""
    [[ -n "${JAVA_HOME:-}" ]] && current_major="$(jdk_major "$JAVA_HOME")"
    if [[ -z "$current_major" || "$current_major" -lt 17 ]]; then
        export JAVA_HOME="$LOCAL_JDK"
        info "Using JAVA_HOME=$JAVA_HOME"
    fi
fi
if [[ -z "${GRADLE_USER_HOME:-}" && -d "$ROOT/.local-tools/gradle-home" ]]; then
    export GRADLE_USER_HOME="$ROOT/.local-tools/gradle-home"
    info "Using GRADLE_USER_HOME=$GRADLE_USER_HOME"
fi

# ---------------------------------------------------------------------------
# Build
# ---------------------------------------------------------------------------
if [[ "$BUILD_TYPE" == "debug" ]]; then
    TASK=":app:assembleFullDebug"
else
    TASK=":app:assembleFullRelease"
fi
info "Building $TASK"
./gradlew "$TASK"

APK_DIR="$ROOT/app/build/outputs/apk/full/$BUILD_TYPE"
[[ -d "$APK_DIR" ]] || die "Build output directory not found: $APK_DIR"
mapfile -t APKS < <(find "$APK_DIR" -maxdepth 1 -type f -name '*.apk' | sort)
if [[ ${#APKS[@]} -eq 0 ]]; then
    die "No APK found in $APK_DIR"
elif [[ ${#APKS[@]} -gt 1 ]]; then
    die "Expected exactly one APK in $APK_DIR but found ${#APKS[@]}:
$(printf '  %s\n' "${APKS[@]}")
Remove the stale ones (or run ./gradlew clean) and retry."
fi
APK="${APKS[0]}"
if [[ "$APK" == *-unsigned.apk ]]; then
    die "$APK is unsigned, so adb cannot install it.
Set storePassword, keyAlias, and keyPassword in the root keystore.properties,
or set RELEASE_STORE_PASSWORD/RELEASE_KEY_ALIAS/RELEASE_KEY_PASSWORD.
The default keystore is .local-tools/release/craveguard-release.jks. To use
another file, set storeFile or RELEASE_STORE_FILE."
fi
info "APK: ${APK#"$ROOT"/}"

# ---------------------------------------------------------------------------
# Install (never auto-uninstall: that would wipe the app's data)
# ---------------------------------------------------------------------------
info "Installing (adb install -r)"
set +e
INSTALL_OUT="$(adb install -r "$APK" 2>&1)"
INSTALL_RC=$?
set -e
echo "$INSTALL_OUT"
if [[ $INSTALL_RC -ne 0 ]] || ! grep -q '^Success' <<<"$INSTALL_OUT"; then
    if grep -qE 'INSTALL_FAILED_UPDATE_INCOMPATIBLE|signatures do not match|INSTALL_FAILED_SHARED_USER_INCOMPATIBLE' <<<"$INSTALL_OUT"; then
        die "The installed CraveGuard is signed with a different key than this APK
(e.g. a debug build over a release build, or vice versa).
Android cannot update across signing keys. To proceed, uninstall it first.
THIS DELETES ALL CRAVEGUARD DATA on the phone:
  adb uninstall $PKG
then re-run this script."
    elif grep -q 'INSTALL_FAILED_VERSION_DOWNGRADE' <<<"$INSTALL_OUT"; then
        die "The phone has a newer versionCode installed than this APK.
Bump versionCode in app/build.gradle.kts, or uninstall first (this deletes app data):
  adb uninstall $PKG"
    fi
    die "adb install failed (exit $INSTALL_RC)."
fi

# ---------------------------------------------------------------------------
# Grant permissions (each failure is a warning, not fatal)
# ---------------------------------------------------------------------------
FAILED=()
grant() {
    local label="$1"; shift
    if adb shell "$@" >/dev/null 2>&1; then
        echo "  [ok]   $label"
    else
        echo "  [fail] $label"
        warn "could not grant $label (adb shell $*)"
        FAILED+=("$label")
    fi
}

info "Granting permissions"
# Same as App info -> ⋮ -> "Allow restricted settings": keeps the Settings toggles usable
# even if an earlier browser install left the package marked as a downloaded file.
grant "Allow restricted settings"  appops set "$PKG" ACCESS_RESTRICTED_SETTINGS allow
grant "Usage access"              appops set "$PKG" GET_USAGE_STATS allow
grant "Display over other apps"    appops set "$PKG" SYSTEM_ALERT_WINDOW allow
grant "Post notifications"         pm grant "$PKG" android.permission.POST_NOTIFICATIONS
grant "Exact alarms"               appops set "$PKG" SCHEDULE_EXACT_ALARM allow
# Android 14+ keeps a uid-level USE_FULL_SCREEN_INTENT mode that overrides the package mode
# (seen as "Uid mode: deny" on Android 17), so set both.
grant "Full-screen intents (uid)"  appops set --uid "$PKG" USE_FULL_SCREEN_INTENT allow
grant "Full-screen intents"        appops set "$PKG" USE_FULL_SCREEN_INTENT allow
if [[ $AUTOLOG -eq 1 ]]; then
    grant "Order/UPI notification listener" cmd notification allow_listener "$LISTENER"
else
    echo "  [skip] Order/UPI notification listener (--no-autolog)"
fi

# ---------------------------------------------------------------------------
# Verify + summary + launch
# ---------------------------------------------------------------------------
info "Verifying"
USAGE_STATE="$(adb shell appops get "$PKG" GET_USAGE_STATS 2>/dev/null | tr -d '\r' || true)"
OVERLAY_STATE="$(adb shell appops get "$PKG" SYSTEM_ALERT_WINDOW 2>/dev/null | tr -d '\r' || true)"
echo "  GET_USAGE_STATS:     ${USAGE_STATE:-<unknown>}"
echo "  SYSTEM_ALERT_WINDOW: ${OVERLAY_STATE:-<unknown>}"
if [[ $AUTOLOG -eq 1 ]]; then
    # 'cmd notification list_listeners' does not exist on Android 17; read the secure setting.
    if adb shell settings get secure enabled_notification_listeners 2>/dev/null | tr -d '\r' | grep -q "$PKG/"; then
        echo "  Notification listener: enabled"
    else
        echo "  Notification listener: not confirmed (enable it from the app if needed)"
    fi
fi

echo
echo "Summary"
echo "  Device:  $ANDROID_SERIAL"
echo "  Build:   full $BUILD_TYPE"
echo "  APK:     ${APK#"$ROOT"/}"
if [[ ${#FAILED[@]} -eq 0 ]]; then
    echo "  Grants:  all OK"
else
    echo "  Grants:  ${#FAILED[@]} failed -> ${FAILED[*]}"
    echo "           Grant these from inside the app (Settings / onboarding)."
fi
grep -q 'allow' <<<"$USAGE_STATE" || warn "Usage access does not read as 'allow'; CraveGuard cannot detect app launches without it."
grep -q 'allow' <<<"$OVERLAY_STATE" || warn "Display over other apps does not read as 'allow'; the block screen cannot appear without it."

info "Launching CraveGuard"
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 \
    || warn "Could not launch the app automatically; open CraveGuard on the phone."
echo "Done."
