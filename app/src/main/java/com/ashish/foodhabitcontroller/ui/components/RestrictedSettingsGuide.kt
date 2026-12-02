package com.ashish.foodhabitcontroller.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.ashish.foodhabitcontroller.flavor.AutoLogFeature
import com.ashish.foodhabitcontroller.ui.theme.LinearColors

/**
 * Walks the user through Android 13+ "restricted settings" (Enhanced Confirmation Mode), which
 * locks Usage Access and Appear on Top for APKs installed from a browser or file manager.
 * Renders nothing unless a shield permission is missing and the lock is the likely cause.
 *
 * @param embedded render without its own panel, for use inside an existing card.
 */
@Composable
fun RestrictedSettingsGuide(
    permissions: PermissionStatus,
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    if (!permissions.likelyRestricted) return

    if (embedded) {
        RestrictedSettingsGuideContent(permissions = permissions, modifier = modifier)
    } else {
        LinearPanel(
            modifier = modifier,
            borderColor = LinearColors.StatusRed.copy(alpha = 0.35f),
            contentPadding = 14.dp
        ) {
            RestrictedSettingsGuideContent(permissions = permissions)
        }
    }
}

@Composable
private fun RestrictedSettingsGuideContent(
    permissions: PermissionStatus,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val usageMissing = !permissions.usageStatsEnabled
    val firstTarget = if (usageMissing) "Usage Access" else "Appear on Top"
    val openFirstTarget: () -> Unit = {
        if (usageMissing) {
            PermissionHelpers.openUsageAccessSettings(context)
        } else {
            PermissionHelpers.openOverlaySettings(context)
        }
    }
    val missing = listOfNotNull(
        "Usage Access".takeIf { !permissions.usageStatsEnabled },
        "Appear on Top".takeIf { !permissions.overlayEnabled }
    ).joinToString(" and ")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LinearStatusIcon(state = WorkflowState.CANCELED_OR_LOCKED)
            Text(
                text = "Android blocked these permissions",
                style = MaterialTheme.typography.titleMedium,
                color = LinearColors.TextPrimary
            )
        }
        Text(
            text = if (permissions.restrictedInstall) {
                "CraveGuard was installed from a browser, so Android 13+ marks Usage Access and " +
                    "Appear on Top as restricted settings. Unlock them once:"
            } else {
                "Android 13+ marks Usage Access and Appear on Top as restricted settings for apps " +
                    "installed from a browser. If the toggle was greyed out or denied, unlock it once:"
            },
            style = MaterialTheme.typography.bodySmall,
            color = LinearColors.TextSecondary
        )

        GuideStep(
            number = 1,
            text = "Tap \"Open $firstTarget\" and try the toggle once. Android only shows the " +
                "unlock option after this attempt."
        )
        GuideStep(
            number = 2,
            text = "Tap \"Open App info\" → ⋮ (top-right) → \"Allow restricted settings\" → " +
                "confirm with PIN or fingerprint."
        )
        GuideStep(
            number = 3,
            text = "Come back and enable $missing." +
                if (!permissions.overlayEnabled) " Appear on Top opens a list of apps: pick CraveGuard there." else ""
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LinearSecondaryButton(
                text = "Open $firstTarget",
                onClick = openFirstTarget,
                modifier = Modifier.weight(1f)
            )
            LinearPrimaryButton(
                text = "Open App info",
                accentStyle = true,
                onClick = { PermissionHelpers.openAppDetailsSettings(context) },
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = LinearColors.BorderSubtle)

        if (AutoLogFeature.AVAILABLE) {
            Text(
                text = "Still blocked? With USB debugging on, run this from a laptop:",
                style = MaterialTheme.typography.bodySmall,
                color = LinearColors.TextTertiary
            )
            Text(
                text = "adb shell appops set ${context.packageName} ACCESS_RESTRICTED_SETTINGS allow",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = LinearColors.TextSecondary
            )
        } else {
            Text(
                text = "Have a laptop? Install the full version over adb (scripts/install-full.sh) " +
                    "to skip this and unlock auto order logging.",
                style = MaterialTheme.typography.bodySmall,
                color = LinearColors.TextTertiary
            )
        }
    }
}

@Composable
private fun GuideStep(number: Int, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        LinearBadge(
            text = number.toString(),
            color = LinearColors.AccentIndigoBright,
            mono = true
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = LinearColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
