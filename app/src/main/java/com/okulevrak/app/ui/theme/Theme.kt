package com.okulevrak.app.ui.theme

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

private val Lacivert = Color(0xFF1F3A68)
private val Turuncu = Color(0xFFE07A1F)

private val Acik = lightColorScheme(primary = Lacivert, secondary = Turuncu)
private val Koyu = darkColorScheme(primary = Color(0xFFAFC6FF), secondary = Color(0xFFFFB77C))

@Composable
fun OkulEvrakTheme(content: @Composable () -> Unit) {
    val koyu = isSystemInDarkTheme()
    val renkler = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val c = LocalContext.current
            if (koyu) dynamicDarkColorScheme(c) else dynamicLightColorScheme(c)
        }
        koyu -> Koyu
        else -> Acik
    }
    MaterialTheme(colorScheme = renkler, content = content)
}
