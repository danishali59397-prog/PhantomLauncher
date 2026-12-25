package com.example.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClockStyleOption
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.PhantomAmber
import com.example.ui.theme.PhantomAmberDim
import com.example.ui.theme.phantomGlassSurface
import com.example.ui.theme.ultraAmbientBlur
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Isolated Clock composable driven strictly by ACTION_TIME_TICK (1 update/minute).
 * Supports 4 luxury clock styles, optional Battery % + Date pill, ambient glow in Ultra mode,
 * and secret long-press shortcut to open Phantom Control Center directly.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockWidget(
    guestShieldActive: Boolean,
    clockStyle: ClockStyleOption = ClockStyleOption.MINIMAL_DIGITAL,
    showClockMeta: Boolean = true,
    onOpenControlCenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    val haptics = LocalHapticFeedback.current

    var timeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context).first) }
    var isCharging by remember { mutableStateOf(readBatteryPercent(context).second) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                timeMillis = System.currentTimeMillis()
                val bat = readBatteryPercent(context)
                batteryPct = bat.first
                isCharging = bat.second
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        context.registerReceiver(receiver, filter)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val minuteBucket = timeMillis / 60_000L
    val hourText = remember(minuteBucket) {
        SimpleDateFormat("HH", Locale.getDefault()).format(Date(timeMillis))
    }
    val minText = remember(minuteBucket) {
        SimpleDateFormat("mm", Locale.getDefault()).format(Date(timeMillis))
    }
    val dateText = remember(minuteBucket) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(timeMillis)).uppercase(Locale.getDefault())
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = { },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenControlCenter()
                },
            )
            .testTag("home_clock_widget"),
    ) {
        // Subtle ambient theme glow strictly in Ultra mode
        if (isUltra) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .ultraAmbientBlur(isUltra = true, radiusPx = 36f)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(palette.ambientGlow, palette.bg.copy(alpha = 0f)),
                        ),
                    ),
            )
        }

        Column(
            horizontalAlignment = if (clockStyle == ClockStyleOption.VERTICAL_CYBER) {
                Alignment.CenterHorizontally
            } else {
                Alignment.Start
            },
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
            when (clockStyle) {
                ClockStyleOption.MINIMAL_DIGITAL -> {
                    Text(
                        text = "$hourText:$minText",
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Light),
                        color = palette.textPrimary,
                    )
                }

                ClockStyleOption.LUXURY_THIN -> {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = hourText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 64.sp,
                                fontWeight = FontWeight.ExtraLight,
                                letterSpacing = 4.sp,
                            ),
                            color = palette.textPrimary,
                        )
                        Text(
                            text = " : ",
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraLight),
                            color = palette.accent,
                        )
                        Text(
                            text = minText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 64.sp,
                                fontWeight = FontWeight.ExtraLight,
                                letterSpacing = 4.sp,
                            ),
                            color = palette.accentBright,
                        )
                    }
                }

                ClockStyleOption.BOLD_SPLIT_TILE -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(hourText to palette.textPrimary, minText to palette.accent).forEach { (digits, color) ->
                            Box(
                                modifier = Modifier
                                    .phantomGlassSurface(
                                        shape = RoundedCornerShape(18.dp),
                                        palette = palette,
                                        isUltra = isUltra,
                                    )
                                    .padding(horizontal = 18.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = digits,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 48.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = color,
                                )
                            }
                        }
                    }
                }

                ClockStyleOption.VERTICAL_CYBER -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = hourText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 66.sp,
                                lineHeight = 62.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 8.sp,
                            ),
                            color = palette.textPrimary,
                        )
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                        Text(
                            text = minText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 66.sp,
                                lineHeight = 64.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = 8.sp,
                            ),
                            color = palette.accent,
                        )
                    }
                }
            }

            if (showClockMeta || guestShieldActive) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (showClockMeta) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(palette.surface.copy(alpha = 0.65f))
                                .border(1.dp, palette.borderSubtle, RoundedCornerShape(99.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = "Battery $batteryPct percent",
                                tint = palette.accent,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "$batteryPct%",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary,
                            )
                        }
                    }

                    if (guestShieldActive) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(PhantomAmberDim)
                                .border(1.dp, PhantomAmber.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                                .clickable { onOpenControlCenter() }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Guest Shield active",
                                tint = PhantomAmber,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "GUEST",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhantomAmber,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun readBatteryPercent(context: Context): Pair<Int, Boolean> {
    return runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        pct to charging
    }.getOrDefault(100 to false)
}
