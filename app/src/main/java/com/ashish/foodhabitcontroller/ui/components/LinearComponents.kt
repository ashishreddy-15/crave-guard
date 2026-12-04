package com.ashish.foodhabitcontroller.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ashish.foodhabitcontroller.ui.theme.LinearColors
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class WorkflowState {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    CANCELED_OR_LOCKED
}

@Composable
fun LinearScreenContainer(
    modifier: Modifier = Modifier,
    glowColor: Color = LinearColors.AccentIndigo,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(LinearColors.BgCanvas)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.09f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

@Composable
fun LinearPanel(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 16.dp,
    borderColor: Color = LinearColors.BorderSubtle,
    cornerRadius: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(LinearColors.BgPanelTop, LinearColors.BgPanel)
                )
            )
            .border(1.dp, borderColor, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LinearGroupHeader(
    title: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp
                ),
                color = LinearColors.TextSecondary
            )
            if (meta != null) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.2.sp
                    ),
                    color = LinearColors.TextTertiary
                )
            }
        }
        if (action != null) {
            action()
        }
    }
}

@Composable
fun LinearBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LinearColors.TextSecondary,
    showDot: Boolean = false,
    mono: Boolean = false
) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.12f))
            .border(0.5.dp, color.copy(alpha = 0.28f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.1.sp
            ),
            color = color
        )
    }
}

@Composable
fun LinearStatusIcon(
    state: WorkflowState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(15.dp)) {
        val strokePx = 1.6.dp.toPx()
        val radius = (size.minDimension - strokePx) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        when (state) {
            WorkflowState.PENDING -> {
                drawCircle(
                    color = LinearColors.TextTertiary,
                    radius = radius,
                    style = Stroke(
                        width = strokePx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                    )
                )
            }

            WorkflowState.IN_PROGRESS -> {
                drawCircle(
                    color = LinearColors.StatusAmber,
                    radius = radius,
                    style = Stroke(width = strokePx)
                )
                val innerRadius = radius * 0.62f
                drawArc(
                    color = LinearColors.StatusAmber,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                    size = Size(innerRadius * 2f, innerRadius * 2f)
                )
            }

            WorkflowState.COMPLETED -> {
                drawCircle(
                    color = LinearColors.StatusGreen,
                    radius = size.minDimension / 2f
                )
                val check = Path().apply {
                    moveTo(size.width * 0.28f, size.height * 0.52f)
                    lineTo(size.width * 0.44f, size.height * 0.68f)
                    lineTo(size.width * 0.74f, size.height * 0.35f)
                }
                drawPath(
                    path = check,
                    color = LinearColors.OnStatus,
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            WorkflowState.CANCELED_OR_LOCKED -> {
                drawCircle(
                    color = LinearColors.StatusRed,
                    radius = radius,
                    style = Stroke(width = strokePx)
                )
                drawLine(
                    color = LinearColors.StatusRed,
                    start = Offset(size.width * 0.30f, size.height * 0.70f),
                    end = Offset(size.width * 0.70f, size.height * 0.30f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun LinearPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentStyle: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(8.dp)
    val bgColor = when {
        !enabled -> LinearColors.BgDisabled
        accentStyle -> LinearColors.AccentIndigo
        else -> LinearColors.ActionLight
    }
    val fgColor = when {
        !enabled -> LinearColors.TextTertiary
        accentStyle -> LinearColors.OnAccent
        else -> LinearColors.ActionLightInk
    }
    val border = when {
        !enabled -> BorderStroke(1.dp, LinearColors.BorderSubtle)
        accentStyle -> BorderStroke(1.dp, LinearColors.AccentIndigoBright)
        else -> BorderStroke(1.dp, LinearColors.BorderOnAction)
    }

    Surface(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = bgColor,
        border = border
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = fgColor
            )
        }
    }
}

@Composable
fun LinearSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = LinearColors.BgElevated,
        border = BorderStroke(1.dp, if (enabled) LinearColors.BorderStrong else LinearColors.BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) LinearColors.TextPrimary else LinearColors.TextTertiary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = if (enabled) LinearColors.TextPrimary else LinearColors.TextTertiary
            )
        }
    }
}

@Composable
fun LinearSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) LinearColors.AccentIndigo else LinearColors.BgInput,
        animationSpec = tween(180),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 16.dp else 2.dp,
        animationSpec = tween(180),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .size(width = 36.dp, height = 20.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = 1.dp,
                color = if (checked) LinearColors.AccentIndigoBright else LinearColors.BorderStrong,
                shape = CircleShape
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(14.dp)
                .clip(CircleShape)
                .background(if (checked) LinearColors.OnAccent else LinearColors.TextSecondary)
        )
    }
}

@Composable
fun LinearTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) LinearColors.AccentIndigo else LinearColors.BorderStrong,
        animationSpec = tween(150),
        label = "inputBorder"
    )
    val shape = RoundedCornerShape(8.dp)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LinearColors.TextSecondary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(LinearColors.BgInput)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LinearColors.TextTertiary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                interactionSource = interactionSource,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = LinearColors.TextPrimary),
                cursorBrush = SolidColor(LinearColors.AccentIndigoBright),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun LinearSegmentedMeter(
    remainingFraction: Float,
    activeColor: Color,
    modifier: Modifier = Modifier,
    segments: Int = 24
) {
    val clamped = remainingFraction.coerceIn(0f, 1f)
    val activeCount = (clamped * segments).roundToInt().coerceIn(0, segments)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (i in 0 until segments) {
            val isActive = i < activeCount
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(if (isActive) activeColor else LinearColors.MeterTrack)
            )
        }
    }
}

@Composable
fun LinearModal(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        LinearPanel(
            cornerRadius = 12.dp,
            borderColor = LinearColors.BorderStrong,
            contentPadding = 18.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = LinearColors.TextPrimary
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(LinearColors.BgElevated)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = LinearColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
fun LinearRadarTimer(
    secondsRemaining: Int,
    phaseLabel: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "linearRadar")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radarPulse"
    )

    val mins = secondsRemaining / 60
    val secs = secondsRemaining % 60
    val formatted = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(134.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(134.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f

                // Outer radial ticks
                for (i in 0 until 12) {
                    val angle = Math.toRadians(i * 30.0)
                    val inner = maxR - 7.dp.toPx()
                    val outer = maxR - 2.dp.toPx()
                    drawLine(
                        color = LinearColors.BorderStrong,
                        start = Offset(
                            center.x + (inner * cos(angle)).toFloat(),
                            center.y + (inner * sin(angle)).toFloat()
                        ),
                        end = Offset(
                            center.x + (outer * cos(angle)).toFloat(),
                            center.y + (outer * sin(angle)).toFloat()
                        ),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Concentric precision rings
                drawCircle(
                    color = LinearColors.BorderStrong,
                    radius = maxR - 12.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = LinearColors.AccentIndigo.copy(alpha = 0.14f),
                    radius = (maxR - 14.dp.toPx()) * pulse
                )
                drawCircle(
                    color = LinearColors.AccentIndigoBright.copy(alpha = 0.45f),
                    radius = (maxR - 22.dp.toPx()) * pulse,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            Text(
                text = formatted,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = LinearColors.TextPrimary
            )
        }
        Text(
            text = phaseLabel,
            style = MaterialTheme.typography.labelMedium,
            color = LinearColors.AccentIndigoBright
        )
    }
}
