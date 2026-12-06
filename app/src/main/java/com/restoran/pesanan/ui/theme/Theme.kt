package com.restoran.pesanan.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BrandPrimary = Color(0xFFB84A27)
val BrandOnPrimary = Color(0xFFFFFFFF)
val BrandPrimaryContainer = Color(0xFFFFDBD0)
val BrandOnPrimaryContainer = Color(0xFF3E0F00)
val BrandSecondary = Color(0xFF6B5B53)
val BrandBackground = Color(0xFFFAF8F6)
val BrandSurface = Color(0xFFFFFFFF)
val BrandSurfaceVariant = Color(0xFFF3ECE8)

val StatusBaruBg = Color(0xFFE3F2FD)
val StatusBaruFg = Color(0xFF0D47A1)
val StatusDiprosesBg = Color(0xFFFFF3E0)
val StatusDiprosesFg = Color(0xFFE65100)
val StatusSelesaiBg = Color(0xFFE8F5E9)
val StatusSelesaiFg = Color(0xFF1B5E20)
val StatusDibatalkanBg = Color(0xFFFFEBEE)
val StatusDibatalkanFg = Color(0xFFB71C1C)

private val LightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = BrandOnPrimary,
    primaryContainer = BrandPrimaryContainer,
    onPrimaryContainer = BrandOnPrimaryContainer,
    secondary = BrandSecondary,
    background = BrandBackground,
    surface = BrandSurface,
    surfaceVariant = BrandSurfaceVariant
)

@Composable
fun RestoranTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
