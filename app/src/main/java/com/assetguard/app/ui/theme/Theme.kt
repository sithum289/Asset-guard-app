package com.assetguard.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AssetGuardColors = lightColorScheme(
    primary = Color(0xFF1F4F46),
    secondary = Color(0xFFB8872A),
    tertiary = Color(0xFF326B8C),
    surface = Color(0xFFF7F8F6),
    background = Color(0xFFFDFDFB)
)

@Composable
fun AssetGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AssetGuardColors,
        content = content
    )
}
