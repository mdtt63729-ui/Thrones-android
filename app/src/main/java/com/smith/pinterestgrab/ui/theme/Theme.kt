@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.smith.pinterestgrab.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightScheme = lightColorScheme(
    primary = Color(0xFF485839), onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EBC2), onPrimaryContainer = Color(0xFF14230B),
    background = Color(0xFFFAFAF6), surface = Color(0xFFFAFAF6),
    surfaceContainer = Color(0xFFF0F0EB), surfaceContainerHigh = Color(0xFFE8E9E3)
)
private val DarkScheme = darkColorScheme(
    primary = Color(0xFFD5EBC2), onPrimary = Color(0xFF243318),
    primaryContainer = Color(0xFF38492B), onPrimaryContainer = Color(0xFFE1F6CE),
    background = Color.Black, surface = Color.Black,
    surfaceContainerLow = Color(0xFF171815), surfaceContainer = Color(0xFF232420),
    surfaceContainerHigh = Color(0xFF2E302B), surfaceVariant = Color(0xFF30322D)
)
private val AppTypography = Typography()
private val AppShapes = Shapes()

@Composable
fun PinterestGrabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkScheme
        else -> LightScheme
    }
    androidx.compose.material3.MaterialExpressiveTheme(
        colorScheme = scheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
