package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class FeatureGuide(
    val id: String,
    val title: String,
    val whatItDoes: String,
    val steps: List<String>,
)

/**
 * Static, zero-allocation plain-English "How to Use" guides shown when tapping (i).
 */
object SimpleGuides {

    val HIDDEN_VAULT = FeatureGuide(
        id = "hidden_vault",
        title = "Hidden Vault",
        whatItDoes = "A secret room where your hidden apps, private notes, and hidden alerts stay invisible from everyone else.",
        steps = listOf(
            "Type your secret code (default #786#) into the Search Bar to open the vault.",
            "Enter your Real PIN or touch your fingerprint to unlock.",
            "Manage hidden apps and disguises privately inside Phantom Control.",
        ),
    )

    val DECOY_PIN = FeatureGuide(
        id = "decoy_pin",
        title = "Decoy PIN (Fake Vault)",
        whatItDoes = "A second fake PIN that opens a harmless vault with basic tools and normal notes if someone forces you to unlock.",
        steps = listOf(
            "Set a Decoy PIN that is different from your Real PIN.",
            "Open the secret vault by typing your secret code in the Search Bar.",
            "Type the Decoy PIN to show only safe apps and everyday decoy notes.",
        ),
    )

    val APP_LOCKER = FeatureGuide(
        id = "app_locker",
        title = "App Locker",
        whatItDoes = "Puts a lock screen in front of selected apps so nobody can open them even from Recent Apps or notifications.",
        steps = listOf(
            "Turn on Accessibility Service and Display Over Other Apps in Setup.",
            "Tap 'Pick Locked Apps' or long-press any app and choose 'Lock App'.",
            "Unlock any locked app with your Real PIN or fingerprint.",
        ),
    )

    val FAKE_CRASH = FeatureGuide(
        id = "fake_crash",
        title = "Fake Crash Lock",
        whatItDoes = "Instead of showing a lock screen, locked apps show a fake Android message: '[App] keeps stopping'.",
        steps = listOf(
            "Turn on 'Fake Crash Lock' and lock the apps you want to disguise.",
            "If someone taps 'Close app', they go straight back to the Home screen.",
            "Secret unlock: long-press 'Close app' for 1.5 seconds OR triple-tap the title to show the real PIN pad.",
        ),
    )

    val RELOCK_TIMER = FeatureGuide(
        id = "relock_timer",
        title = "Re-Lock Timer",
        whatItDoes = "Chooses how quickly an unlocked app asks for your PIN again after you leave it.",
        steps = listOf(
            "Tap 'Re-Lock Timer' to pick Immediately, 30 Seconds, 1 Minute, or When Screen Turns Off.",
            "Pick 'Immediately' for top privacy or 'When Screen Turns Off' for smooth app switching.",
        ),
    )

    val SHAKE_TO_LOCK = FeatureGuide(
        id = "shake_to_lock",
        title = "Shake to Lock",
        whatItDoes = "Locks your phone instantly when you shake it twice. Automatically ignores shakes when your phone is in your pocket.",
        steps = listOf(
            "Turn on 'Shake to Lock' and choose Low, Medium, or High strength.",
            "Turn on 'Exit App First' if you want open chats to close before the screen locks.",
            "Shake your phone twice quickly to lock immediately (fingerprint unlock keeps working).",
        ),
    )

    val FLIP_TO_LOCK = FeatureGuide(
        id = "flip_to_lock",
        title = "Flip Face-Down to Lock",
        whatItDoes = "Locks your phone silently when you turn it face-down on a desk or table. Uses the same sensor as Shake to save battery.",
        steps = listOf(
            "Turn on 'Flip Face-Down to Lock' (make sure Accessibility Service is ON).",
            "Hold the phone face-up, then smoothly flip it face-down for half a second.",
            "Your phone closes the current app (if enabled) and locks right away.",
        ),
    )

    val INTRUDER_SELFIE = FeatureGuide(
        id = "intruder_selfie",
        title = "Intruder Selfie",
        whatItDoes = "Quietly snaps 1 small photo with the front camera when someone enters the wrong PIN 2 times in a row.",
        steps = listOf(
            "Grant the optional Camera permission in Setup.",
            "Turn on 'Intruder Selfie'. Camera stays completely off until 2 wrong PINs happen.",
            "Open 'Security Log' with your Real PIN to view or clear saved photos (keeps the latest 20).",
        ),
    )

    val GUEST_SHIELD = FeatureGuide(
        id = "guest_shield",
        title = "Guest Shield",
        whatItDoes = "Hides chosen private apps with 1 tap before you hand your phone to a friend or child.",
        steps = listOf(
            "Long-press any private app and tap 'Add to Guest Shield'.",
            "Tap the 'Guest Shield' tile in Phantom Control to turn it ON instantly (no PIN needed).",
            "Tap it again and enter your Real PIN or fingerprint to bring those apps back.",
        ),
    )

    val BLACKOUT_SCREEN = FeatureGuide(
        id = "blackout_screen",
        title = "Blackout Screen",
        whatItDoes = "Covers the whole screen in pure black so your phone looks turned off while music or videos keep running.",
        steps = listOf(
            "Tap the 'Blackout' tile in Phantom Control (or assign it to a swipe gesture).",
            "Single taps are blocked so accidental touches will not wake the display.",
            "Rapidly triple-tap anywhere on the black screen to come back.",
        ),
    )

    val HOME_GESTURES = FeatureGuide(
        id = "home_gestures",
        title = "Home Gestures",
        whatItDoes = "Hidden shortcuts on empty Home screen space so you can lock, toggle flashlight, or launch secret apps fast.",
        steps = listOf(
            "Double-tap empty space on Home to lock the phone screen.",
            "Tap 'Swipe Left' or 'Swipe Right' here to pick Flashlight, Blackout, Guest Shield, Notifications, or any app.",
            "You can even assign a hidden app to open secretly with a single swipe.",
        ),
    )

    val HIDE_NOTIFICATIONS = FeatureGuide(
        id = "hide_notifications",
        title = "Hide Notifications",
        whatItDoes = "Stops private messages from popping up on your screen and saves them privately inside the Hidden Vault.",
        steps = listOf(
            "Tap 'Allow Notification Access' in Setup and turn on PhantomLauncher.",
            "Choose 'Total Silence' (hides completely) or 'Discreet Decoy' (shows 'Background sync complete').",
            "Open Hidden Vault -> 'Vault Alerts' tab to read hidden messages (keeps latest 50).",
        ),
    )

    val SECRET_NOTES = FeatureGuide(
        id = "secret_notes",
        title = "Secret Notes",
        whatItDoes = "A locked notepad inside your Hidden Vault saved with strong encryption on your phone.",
        steps = listOf(
            "Open Hidden Vault by typing your secret code (default #786#) in the Search Bar.",
            "Tap the 'Secret Notes' tab and press '+' to write a private note.",
            "Using the Decoy PIN shows separate harmless everyday notes instead.",
        ),
    )

    val ANTI_TAMPER = FeatureGuide(
        id = "anti_tamper",
        title = "Anti-Tamper Protection",
        whatItDoes = "Blocks strangers from uninstalling PhantomLauncher or turning off its lock protection.",
        steps = listOf(
            "Set a Real PIN and turn on Accessibility Service first.",
            "Turn on 'Anti-Tamper Protection'.",
            "Now opening PhantomLauncher's App Info, Uninstall screen, or Accessibility settings asks for your Real PIN.",
        ),
    )

    val VISUAL_CUSTOMIZATION = FeatureGuide(
        id = "visual_customization",
        title = "Look & Icons",
        whatItDoes = "Changes how your Home screen and App Drawer look while keeping scrolling super fast on budget phones.",
        steps = listOf(
            "Pick 4 or 5 columns, icon shape (Circle, Squircle, Rounded), and icon size.",
            "Turn on 'Hide Home Labels' for a clean minimal screen.",
            "Turn on 'Top 5 Frequent Apps' to jump into your most-used apps faster.",
        ),
    )

    val BACKUP_RESTORE = FeatureGuide(
        id = "backup_restore",
        title = "Backup & Restore",
        whatItDoes = "Saves your hidden lists, custom app names, gestures, layout, and secret notes into one locked .phantom file.",
        steps = listOf(
            "Tap 'Save Backup', type a password (4+ characters), and choose where to save the file.",
            "To restore on a new phone, tap 'Restore Backup', type that same password, and pick the file.",
            "Keep your password safe—without it, no one can open the backup.",
        ),
    )

    val APP_UPDATES = FeatureGuide(
        id = "app_updates",
        title = "App Updates",
        whatItDoes = "Checks GitHub for newer versions of PhantomLauncher and installs them right on top of your app without uninstalling.",
        steps = listOf(
            "PhantomLauncher checks quietly every 12 hours when online, or tap 'Check for Updates' anytime.",
            "If an update is ready, tap 'Download & Install' and watch the progress bar.",
            "If Android asks, allow 'Install unknown apps' for PhantomLauncher once.",
        ),
    )

    val PERFORMANCE_MODE = FeatureGuide(
        id = "performance_mode",
        title = "Performance Mode (4GB/8GB)",
        whatItDoes = "Automatically picks the best speed and visual effects for your phone's memory so it always feels fast and smooth.",
        steps = listOf(
            "Leave on 'Auto (Best)' to let PhantomLauncher pick Lite for 4GB phones and Ultra for 6GB+ phones.",
            "Every feature works in Lite mode using crisp faux-glass cards with zero lag.",
            "Pick 'Ultra' only if you want full glass blur and glow effects.",
        ),
    )

    val ICON_STYLES = FeatureGuide(
        id = "icon_styles",
        title = "App Icon Styles",
        whatItDoes = "Changes every app icon into a matching luxury look without downloading any extra icon packs.",
        steps = listOf(
            "Choose Original, Metallic, Mono Theme, or Glass Badge.",
            "Icons are styled once and saved safely so scrolling stays super fast.",
            "Turn on 'Text-Only Home' to hide all icons on your Home screen for a sleek minimalist look.",
        ),
    )

    val THEMES_CLOCKS = FeatureGuide(
        id = "themes_clocks",
        title = "Themes & Clocks",
        whatItDoes = "Instantly switches colors and Home screen clock styles to match your mood or wallpaper—no restart needed.",
        steps = listOf(
            "Tap any of the 6 themes (Obsidian, Royal Gold, Emerald, Crimson, Arctic, or Wallpaper).",
            "Pick your favorite clock style and toggle the date & battery pill.",
            "Tip: Open the App Drawer and tap the PhantomLauncher icon anytime to open Phantom Control.",
        ),
    )

    val WALLPAPER_DIMMER = FeatureGuide(
        id = "wallpaper_dimmer",
        title = "Wallpaper Dimmer",
        whatItDoes = "Darkens bright wallpaper photos so your clock and app names stay easy to read and save battery on OLED screens.",
        steps = listOf(
            "Slide right to make the background darker (0% is original brightness, 85% is deep dark).",
            "Works on any photo or live wallpaper you already have set.",
        ),
    )

    val EDGE_PANEL = FeatureGuide(
        id = "edge_panel",
        title = "Edge Quick Panel",
        whatItDoes = "An invisible side handle you can swipe from inside ANY app to jump to your top 4 apps, lock the screen, or turn on Guest Shield.",
        steps = listOf(
            "Turn on 'Edge Quick Panel' and allow 'Show Lock Screen on Apps' in Setup.",
            "Pick Left or Right edge and adjust the handle height.",
            "Swipe inward from that edge anytime to open quick tools in one hand.",
        ),
    )

    val AUTO_STEALTH_SCHEDULE = FeatureGuide(
        id = "auto_stealth_schedule",
        title = "Auto-Stealth Schedule",
        whatItDoes = "Automatically turns on Guest Shield during chosen work or family hours, or switches to a calm dark look at night.",
        steps = listOf(
            "Turn on 'Auto-Stealth Schedule' and pick your start and end time.",
            "Choose whether to turn Guest Shield ON, switch to calm Obsidian at night, or both.",
            "You can still unlock Guest Shield anytime with your Real PIN.",
        ),
    )

    val FOCUS_SHIELD = FeatureGuide(
        id = "focus_shield",
        title = "Focus Time Limit",
        whatItDoes = "Helps you stay focused by setting a daily minute limit (15, 30, or 60 minutes) for distracting apps.",
        steps = listOf(
            "Tap 'Pick Focus Apps' and choose 15m, 30m, or 60m per day.",
            "Once your time runs out, a calm limit screen appears.",
            "Counts reset automatically every midnight. Enter your Real PIN if you need extra time urgently.",
        ),
    )

    val SMART_COMMAND_BAR = FeatureGuide(
        id = "smart_command_bar",
        title = "Smart Search Bar",
        whatItDoes = "Turns your Home & Drawer search bar into a fast offline helper for math, unit conversions, dialing numbers, and 1-tap phone shortcuts.",
        steps = listOf(
            "Try math like '125*8' or unit conversion like '10km to mi' or '72f to c', then tap the answer to copy it.",
            "Type shortcuts like 'lock', 'flash', 'blackout', 'blind', 'guest', 'wipe', 'wifi', or 'bt' for 1-tap actions.",
            "Type any phone number (or 'call 0300...') to jump straight to the dialer.",
        ),
    )

    val CLIPBOARD_GUARD = FeatureGuide(
        id = "clipboard_guard",
        title = "Clipboard Auto-Clear",
        whatItDoes = "Automatically wipes copied passwords, OTP codes, bank numbers, and secret notes after a short timer so other apps cannot keep reading them.",
        steps = listOf(
            "Pick 30s, 60s, or 2 min (or turn Off if you prefer manual clearing).",
            "Whenever you copy a note or text while using PhantomLauncher, a quiet countdown starts and erases the clipboard when it hits zero.",
            "Tap 'Wipe Now' anytime—or type 'wipe' in the Search Bar—to erase your clipboard immediately.",
        ),
    )

    val PRIVACY_BLIND = FeatureGuide(
        id = "privacy_blind",
        title = "Privacy Reading Blind",
        whatItDoes = "Acts like a software privacy screen filter over ANY app, covering the top and bottom in dark shade while letting you read and tap right through the clear middle window.",
        steps = listOf(
            "Allow 'Show Lock Screen on Apps' in Setup, then tap 'Privacy Blind' here, in the Edge Panel, or type 'blind' in Search.",
            "Drag the 'DRAG BLIND' pill up or down to move the clear reading window over whatever you are reading.",
            "Tap Size (S/M/L), Dark (83%/93%/100%), or ✕ anytime to adjust or close it.",
        ),
    )

    val FREEFORM_WINDOW = FeatureGuide(
        id = "freeform_window",
        title = "Floating Window (Native Android)",
        whatItDoes = "Opens any app inside Android's real built-in floating popup window on top of other apps — no fake overlay shortcuts or extra background services.",
        steps = listOf(
            "Tap 'Open Developer Options' below (or go to Settings → System → Developer options).",
            "Turn ON 'Force activities to be resizable' and 'Enable freeform windows'.",
            "Restart your phone once. Now long-press any app and tap 'Open in Window'.",
        ),
    )
}

