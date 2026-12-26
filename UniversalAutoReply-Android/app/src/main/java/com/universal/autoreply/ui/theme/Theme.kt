package com.universal.autoreply.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.universal.autoreply.core.model.AccentTheme

object DiscordColors {
    val RailDark = Color(0xFF1E1F22)
    val SidebarDark = Color(0xFF2B2D31)
    val ChatDark = Color(0xFF313338)
    val DividerDark = Color(0xFF3F4147)
    val TextPrimary = Color(0xFFF2F3F5)
    val TextMuted = Color(0xFFB5BAC1)
    val OnlineGreen = Color(0xFF23A55A)
    val DangerRed = Color(0xFFDA373C)
}

@Composable
fun NexoBotTheme(
    accent: AccentTheme = AccentTheme.CYAN,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val accentColor = Color(accent.hex)

    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color(0xFF111214),
            primaryContainer = DiscordColors.ChatDark,
            onPrimaryContainer = accentColor,
            secondary = accentColor,
            background = DiscordColors.RailDark,
            surface = DiscordColors.SidebarDark,
            surfaceVariant = DiscordColors.ChatDark,
            onBackground = DiscordColors.TextPrimary,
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
            background = Color(0xFFF2F3F5),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFEBEDEF),
            onBackground = Color(0xFF1E1F22),
            onSurface = Color(0xFF1E1F22),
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
