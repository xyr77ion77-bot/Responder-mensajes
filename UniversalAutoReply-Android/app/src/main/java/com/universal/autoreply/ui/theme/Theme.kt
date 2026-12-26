package com.universal.autoreply.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.universal.autoreply.core.model.AccentTheme
import com.universal.autoreply.core.model.ThemeMode

object DiscordColors {
    val RailDark = Color(0xFF1E1F22)
    val SidebarDark = Color(0xFF2B2D31)
    val ChatDark = Color(0xFF313338)
    val UserPanelDark = Color(0xFF232428)
    val DividerDark = Color(0xFF3F4147)
    val TextPrimary = Color(0xFFF2F3F5)
    val TextMuted = Color(0xFF949BA4)
    val OnlineGreen = Color(0xFF23A55A)
    val IdleYellow = Color(0xFFF0B232)
    val DangerRed = Color(0xFFF23F43)
}

@Composable
fun NexoBotTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accent: AccentTheme = AccentTheme.EMERALD,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val accentColor = Color(accent.hex)

    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color(0xFF111214),
            primaryContainer = DiscordColors.ChatDark,
            onPrimaryContainer = accentColor,
            secondary = accentColor,
            background = DiscordColors.ChatDark,
            surface = DiscordColors.SidebarDark,
            surfaceVariant = DiscordColors.RailDark,
            onBackground = Color(0xFFDBDEE1),
            onSurface = DiscordColors.TextPrimary,
            onSurfaceVariant = DiscordColors.TextMuted,
            outline = DiscordColors.DividerDark,
            outlineVariant = DiscordColors.DividerDark
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color(0xFF111214),
            primaryContainer = Color(0xFFE3E5E8),
            onPrimaryContainer = Color(0xFF060607),
            secondary = accentColor,
            background = Color(0xFFFFFFFF),
            surface = Color(0xFFF2F3F5),
            surfaceVariant = Color(0xFFE3E5E8),
            onBackground = Color(0xFF313338),
            onSurface = Color(0xFF060607),
            onSurfaceVariant = Color(0xFF5C5E66),
            outline = Color(0xFFD1D5DB),
            outlineVariant = Color(0xFFE5E7EB)
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
