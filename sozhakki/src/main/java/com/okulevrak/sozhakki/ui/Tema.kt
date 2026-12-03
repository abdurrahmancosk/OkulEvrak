package com.okulevrak.sozhakki.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** OkulEvrak ile aynı palet: lacivert ana renk, turuncu ve yeşil-mavi. */
private val Renkler = lightColorScheme(
    primary = Color(0xFF24478F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF0B1E47),
    secondary = Color(0xFFA35600),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE0C2),
    onSecondaryContainer = Color(0xFF331A00),
    tertiary = Color(0xFF00796B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC6EFE6),
    onTertiaryContainer = Color(0xFF00201B),
    background = Color(0xFFF4F6FB),
    onBackground = Color(0xFF1A1C22),
    surface = Color(0xFFF4F6FB),
    onSurface = Color(0xFF1A1C22),
    surfaceVariant = Color(0xFFE0E5F0),
    onSurfaceVariant = Color(0xFF4A5060),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFE),
    surfaceContainer = Color(0xFFEEF1F8),
    surfaceContainerHigh = Color(0xFFE9EDF6),
    surfaceContainerHighest = Color(0xFFE3E8F3),
    outline = Color(0xFF7A8193),
    outlineVariant = Color(0xFFCAD1E0),
)

val Arti = Color(0xFF2E7D32)
val Eksi = Color(0xFFC62828)

@Composable
fun SozHakkiTema(icerik: @Composable () -> Unit) = MaterialTheme(colorScheme = Renkler, content = icerik)
