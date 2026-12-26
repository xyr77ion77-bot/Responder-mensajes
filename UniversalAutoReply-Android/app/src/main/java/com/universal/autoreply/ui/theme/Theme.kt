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
    val Blurple = Color(0xFF5865F2)
    val BlurpleHover = Color(0xFF4752C4)
    val RailDark = Color(0xFF1E1F22)
    val SidebarDark = Color(0xFF2B2D31)
    val ChatDark = Color(0xFF313338)
    val UserPanelDark = Color(0xFF232428)
    val DividerDark = Color(0xFF3F4147)
    val TextPrimary = Color(0xFFF2F3F5)
    val TextBodyDark = Color(0xFFDBDEE1)
    val TextMuted = Color(0xFFB5BAC1)
    val OnlineGreen = Color(0xFF23A55A)
    val IdleYellow = Color(0xFFF0B232)
    val DangerRed = Color(0xFFF23F43)
}

@Composable
fun NexoBotTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accent: AccentTheme = AccentTheme.BLURPLE,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val blurple = DiscordColors.Blurple

    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = blurple,
            onPrimary = Color.White,
            primaryContainer = DiscordColors.BlurpleHover.copy(alpha = 0.35f),
            onPrimaryContainer = Color.White,
            secondary = blurple,
            onSecondary = Color.White,
            secondaryContainer = DiscordColors.ChatDark,
            onSecondaryContainer = DiscordColors.TextPrimary,
            background = DiscordColors.ChatDark,
            onBackground = DiscordColors.TextBodyDark,
            surface = DiscordColors.SidebarDark,
            onSurface = DiscordColors.TextPrimary,
            surfaceVariant = DiscordColors.RailDark,
            onSurfaceVariant = DiscordColors.TextMuted,
            surfaceContainerLowest = DiscordColors.RailDark,
            surfaceContainerLow = DiscordColors.SidebarDark,
            surfaceContainer = DiscordColors.SidebarDark,
            surfaceContainerHigh = DiscordColors.ChatDark,
            surfaceContainerHighest = Color(0xFF383A40),
            outline = DiscordColors.DividerDark,
            outlineVariant = DiscordColors.DividerDark
        )
    } else {
        lightColorScheme(
            primary = blurple,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE0E3FF),
            onPrimaryContainer = Color(0xFF1E1F22),
            secondary = blurple,
            onSecondary = Color.White,
            background = Color(0xFFFFFFFF),
            onBackground = Color(0xFF313338),
            surface = Color(0xFFF2F3F5),
            onSurface = Color(0xFF060607),
            surfaceVariant = Color(0xFFE3E5E8),
            onSurfaceVariant = Color(0xFF4E5058),
            outline = Color(0xFFD1D5DB),
            outlineVariant = Color(0xFFE5E7EB)
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
