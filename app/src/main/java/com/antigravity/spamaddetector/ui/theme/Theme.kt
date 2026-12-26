package com.antigravity.spamaddetector.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val RiskHighColor = Color(0xFFD32F2F)
val RiskHighContainer = Color(0xFFFFEBEE)
val RiskMediumColor = Color(0xFFEF6C00)
val RiskMediumContainer = Color(0xFFFFF3E0)
val RiskLowColor = Color(0xFF1976D2)
val RiskLowContainer = Color(0xFFE3F2FD)
val RiskSafeColor = Color(0xFF2E7D32)
val RiskSafeContainer = Color(0xFFE8F5E9)

private val LightColors = lightColorScheme(
    primary = Color(0xFF00695C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2DFDB),
    onPrimaryContainer = Color(0xFF00251A),
    secondary = Color(0xFF37474F),
    onSecondary = Color.White,
    surface = Color(0xFFF8FAFA),
    background = Color(0xFFF3F6F6)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DB6AC),
    onPrimary = Color(0xFF00332C),
    primaryContainer = Color(0xFF004D40),
    onPrimaryContainer = Color(0xFFB2DFDB),
    secondary = Color(0xFF90A4AE),
    onSecondary = Color(0xFF1C262B)
)

@Composable
fun SpamAdDetectorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
