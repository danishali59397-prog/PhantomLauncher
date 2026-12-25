package com.example.data

import androidx.compose.runtime.Immutable
import java.text.DecimalFormat
import kotlin.math.abs

@Immutable
enum class CommandActionType {
    LOCK_SCREEN,
    TOGGLE_FLASHLIGHT,
    BLACKOUT_SCREEN,
    PRIVACY_BLIND,
    TOGGLE_GUEST_SHIELD,
    OPEN_CONTROL_CENTER,
    OPEN_WIFI_SETTINGS,
    OPEN_BLUETOOTH_SETTINGS,
    WIPE_CLIPBOARD,
    DIAL_NUMBER,
}

@Immutable
sealed class CommandResult {
    data class MathOrUnit(
        val label: String,
        val value: String,
        val isUnitConversion: Boolean,
    ) : CommandResult()

    data class QuickAction(
        val type: CommandActionType,
        val title: String,
        val subtitle: String,
        val payload: String? = null,
    ) : CommandResult()
}

/**
 * Ultra-lightweight, zero-I/O offline command parser for the isolated Quick Search Bar.
 * Supports:
 *  - Live math calculator (+, -, *, /, %, parentheses)
 *  - Offline unit converter (km/mi/m/ft/cm/in, kg/lb/g/oz, c/f, l/gal, gb/mb/kb)
 *  - 1-tap stealth & system actions (lock, flash, blackout, blind, guest, wifi, bluetooth, wipe, control)
 *  - Safe phone dialer shortcut (ACTION_DIAL, no CALL_PHONE permission needed)
 */
object CommandBarEngine {

    private val FORMATTER = DecimalFormat("0.####")
    private val UNIT_REGEX = Regex(
        "^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([a-zA-Z°]+)\\s*(?:to|in|->|=)\\s*([a-zA-Z°]+)\\s*$",
        RegexOption.IGNORE_CASE,
    )
    private val PHONE_CLEAN_REGEX = Regex("^\\s*(?:call|dial)?\\s*([+0-9][0-9\\-\\s]{5,18})\\s*$", RegexOption.IGNORE_CASE)

    fun evaluate(rawInput: String, smartEnabled: Boolean = true): CommandResult? {
        val trimmed = rawInput.trim()
        if (trimmed.length < 2) return null

        // Always keep classic offline math available
        SmartMathParser.tryEvaluate(trimmed)?.let { math ->
            return CommandResult.MathOrUnit(
                label = "Math Answer",
                value = math,
                isUnitConversion = false,
            )
        }

        if (!smartEnabled) return null

        // 1. Offline Unit Converter
        parseUnitConversion(trimmed)?.let { return it }

        // 2. Quick Stealth / System Commands
        val lower = trimmed.lowercase()
        when (lower) {
            "lock", "sleep" -> return CommandResult.QuickAction(
                CommandActionType.LOCK_SCREEN,
                "Lock Screen",
                "Sleep phone right away",
            )
            "flash", "torch", "light", "flashlight" -> return CommandResult.QuickAction(
                CommandActionType.TOGGLE_FLASHLIGHT,
                "Flashlight",
                "Turn camera light on or off",
            )
            "blackout", "black", "screen off" -> return CommandResult.QuickAction(
                CommandActionType.BLACKOUT_SCREEN,
                "Blackout Screen",
                "Pure black screen (3-tap to wake)",
            )
            "blind", "curtain", "privacy", "peep", "shade" -> return CommandResult.QuickAction(
                CommandActionType.PRIVACY_BLIND,
                "Privacy Reading Blind",
                "Draggable slit filter over any app",
            )
            "guest", "shield", "guest shield" -> return CommandResult.QuickAction(
                CommandActionType.TOGGLE_GUEST_SHIELD,
                "Guest Shield",
                "Hide or restore guest apps",
            )
            "wipe", "clear clip", "clean clip", "clipboard" -> return CommandResult.QuickAction(
                CommandActionType.WIPE_CLIPBOARD,
                "Wipe Clipboard",
                "Erase copied text right now",
            )
            "wifi", "wi-fi" -> return CommandResult.QuickAction(
                CommandActionType.OPEN_WIFI_SETTINGS,
                "Wi-Fi Settings",
                "Open quick Wi-Fi controls",
            )
            "bt", "bluetooth" -> return CommandResult.QuickAction(
                CommandActionType.OPEN_BLUETOOTH_SETTINGS,
                "Bluetooth Settings",
                "Manage paired devices",
            )
            "control", "phantom", "phantom control" -> return CommandResult.QuickAction(
                CommandActionType.OPEN_CONTROL_CENTER,
                "Phantom Control",
                "Open launcher settings",
            )
        }

        // 3. Phone number dial shortcut (only if it has at least 7 digits or explicit call/dial)
        val phoneMatch = PHONE_CLEAN_REGEX.matchEntire(trimmed)
        if (phoneMatch != null) {
            val rawNum = phoneMatch.groupValues[1].trim()
            val digitsOnly = rawNum.count { it.isDigit() }
            val explicitCall = lower.startsWith("call ") || lower.startsWith("dial ")
            if ((explicitCall && digitsOnly >= 3) || digitsOnly >= 7) {
                return CommandResult.QuickAction(
                    type = CommandActionType.DIAL_NUMBER,
                    title = "Dial $rawNum",
                    subtitle = "Open Phone dialer",
                    payload = rawNum.replace(" ", "").replace("-", ""),
                )
            }
        }

        return null
    }

    private fun parseUnitConversion(input: String): CommandResult.MathOrUnit? {
        val m = UNIT_REGEX.matchEntire(input) ?: return null
        val amount = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = normalizeUnit(m.groupValues[2]) ?: return null
        val to = normalizeUnit(m.groupValues[3]) ?: return null
        if (from == to) return null

        val converted = convertValue(amount, from, to) ?: return null
        val prettyVal = FORMATTER.format(if (abs(converted) < 1e-9) 0.0 else converted)
        return CommandResult.MathOrUnit(
            label = "${FORMATTER.format(amount)} $from → $to",
            value = "$prettyVal $to",
            isUnitConversion = true,
        )
    }

    private fun normalizeUnit(raw: String): String? = when (raw.lowercase().removePrefix("°")) {
        "km", "kilometer", "kilometers" -> "km"
        "mi", "mile", "miles" -> "mi"
        "m", "meter", "meters" -> "m"
        "ft", "foot", "feet" -> "ft"
        "cm", "centimeter", "centimeters" -> "cm"
        "in", "inch", "inches" -> "in"
        "kg", "kilo", "kilogram", "kilograms" -> "kg"
        "lb", "lbs", "pound", "pounds" -> "lb"
        "g", "gram", "grams" -> "g"
        "oz", "ounce", "ounces" -> "oz"
        "c", "celsius" -> "°C"
        "f", "fahrenheit" -> "°F"
        "l", "liter", "liters", "litre", "litres" -> "L"
        "gal", "gallon", "gallons" -> "gal"
        "gb", "gigabyte", "gigabytes" -> "GB"
        "mb", "megabyte", "megabytes" -> "MB"
        "kb", "kilobyte", "kilobytes" -> "KB"
        else -> null
    }

    private fun convertValue(value: Double, from: String, to: String): Double? {
        // Temperature special cases
        if (from == "°C" && to == "°F") return value * 9.0 / 5.0 + 32.0
        if (from == "°F" && to == "°C") return (value - 32.0) * 5.0 / 9.0

        // Length (base: meters)
        val lengthToM = mapOf(
            "m" to 1.0,
            "km" to 1000.0,
            "cm" to 0.01,
            "mi" to 1609.344,
            "ft" to 0.3048,
            "in" to 0.0254,
        )
        if (from in lengthToM && to in lengthToM) {
            return value * lengthToM.getValue(from) / lengthToM.getValue(to)
        }

        // Weight (base: grams)
        val massToG = mapOf(
            "g" to 1.0,
            "kg" to 1000.0,
            "lb" to 453.59237,
            "oz" to 28.349523125,
        )
        if (from in massToG && to in massToG) {
            return value * massToG.getValue(from) / massToG.getValue(to)
        }

        // Volume (base: liters)
        val volToL = mapOf(
            "L" to 1.0,
            "gal" to 3.785411784,
        )
        if (from in volToL && to in volToL) {
            return value * volToL.getValue(from) / volToL.getValue(to)
        }

        // Data size (base: KB, binary 1024)
        val dataToKb = mapOf(
            "KB" to 1.0,
            "MB" to 1024.0,
            "GB" to 1_048_576.0,
        )
        if (from in dataToKb && to in dataToKb) {
            return value * dataToKb.getValue(from) / dataToKb.getValue(to)
        }

        return null
    }
}
