package com.dautruong.rogue.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ArenaNavy = Color(0xFF0F172A)
val ArenaSlate = Color(0xFF1E293B)
val ArenaCyan = Color(0xFF22D3EE)
val ArenaGold = Color(0xFFFBBF24)
val ArenaCrimson = Color(0xFFEF4444)
val ArenaInk = Color(0xFFF8FAFC)
val ArenaMuted = Color(0xFF94A3B8)

private val PocketRogueColorScheme = darkColorScheme(
    primary = ArenaCyan,
    onPrimary = ArenaNavy,
    secondary = ArenaGold,
    onSecondary = ArenaNavy,
    tertiary = ArenaCrimson,
    background = ArenaNavy,
    onBackground = ArenaInk,
    surface = ArenaSlate,
    onSurface = ArenaInk,
    surfaceVariant = ArenaSlate,
    onSurfaceVariant = ArenaMuted
)

@Composable
fun PocketRogueTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PocketRogueColorScheme,
        content = content
    )
}
