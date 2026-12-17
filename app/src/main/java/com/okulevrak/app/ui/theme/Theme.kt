package com.okulevrak.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * OkulEvrak renkleri: uygulama simgesindeki lacivert ana renk, simgedeki turkuaz üçüncül, turuncu ikincil renk.
 * Telefonun duvar kağıdından türeyen (dinamik) renkler kullanılmaz; uygulama her telefonda aynı görünür.
 */
private val Acik = lightColorScheme(
    primary = Color(0xFF203866),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3ECE8),
    onPrimaryContainer = Color(0xFF053B3A),
    inversePrimary = Color(0xFF8FC7C1),
    secondary = Color(0xFFB45F0B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBE1C4),
    onSecondaryContainer = Color(0xFF3A1C00),
    tertiary = Color(0xFF075C5E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC9EEEA),
    onTertiaryContainer = Color(0xFF00302F),
    background = Color(0xFFF4F8F8),
    onBackground = Color(0xFF17202B),
    surface = Color(0xFFF4F8F8),
    onSurface = Color(0xFF17202B),
    surfaceVariant = Color(0xFFDCE8E7),
    onSurfaceVariant = Color(0xFF424D57),
    surfaceTint = Color(0xFF203866),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFE),
    surfaceContainer = Color(0xFFEEF1F8),
    surfaceContainerHigh = Color(0xFFE9EDF6),
    surfaceContainerHighest = Color(0xFFE3E8F3),
    surfaceBright = Color(0xFFF4F6FB),
    surfaceDim = Color(0xFFD9DEEA),
    outline = Color(0xFF7A8193),
    outlineVariant = Color(0xFFCAD1E0),
)

private val Koyu = darkColorScheme(
    primary = Color(0xFF8FD0CA),
    onPrimary = Color(0xFF003A38),
    primaryContainer = Color(0xFF0B4F4D),
    onPrimaryContainer = Color(0xFFD3ECE8),
    inversePrimary = Color(0xFF203866),
    secondary = Color(0xFFF4A34E),
    onSecondary = Color(0xFF3A1C00),
    secondaryContainer = Color(0xFF6A3B00),
    onSecondaryContainer = Color(0xFFFBE1C4),
    tertiary = Color(0xFF7CCFC7),
    onTertiary = Color(0xFF003730),
    tertiaryContainer = Color(0xFF075C5E),
    onTertiaryContainer = Color(0xFFC9EEEA),
    background = Color(0xFF0E1620),
    onBackground = Color(0xFFE2EAEE),
    surface = Color(0xFF0E1620),
    onSurface = Color(0xFFE2EAEE),
    surfaceVariant = Color(0xFF424858),
    onSurfaceVariant = Color(0xFFC2C7D6),
    surfaceTint = Color(0xFFB1C5FF),
    surfaceContainerLowest = Color(0xFF0C0F15),
    surfaceContainerLow = Color(0xFF191C24),
    surfaceContainer = Color(0xFF1D2029),
    surfaceContainerHigh = Color(0xFF272A34),
    surfaceContainerHighest = Color(0xFF32353F),
    surfaceBright = Color(0xFF373A44),
    surfaceDim = Color(0xFF11141B),
    outline = Color(0xFF8C92A2),
    outlineVariant = Color(0xFF424858),
)

private val Sekiller = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Bir sınıfa ya da bölüme verilen renk çifti: koyu vurgu ve açık zemin. */
@Immutable
data class RenkCifti(val vurgu: Color, val zemin: Color, val zeminUstu: Color)

@Immutable
class OkulRenkleri(
    /** Üst çubuğun geçişli zemini. */
    val baslik: Brush,
    val baslikUstu: Color,
    /** Sınıflar ve menü simgeleri için ayırt edici renkler. */
    val palet: List<RenkCifti>,
) {
    /**
     * Aynı sınıf her ekranda aynı rengi alır. Renk düzey (HZ, 9, 10, 11, 12) ve şube harfinden hesaplanır;
     * böylece aynı düzeyin şubeleri (HZ-A, HZ-B, HZ-C) hep farklı renkte olur.
     */
    fun sinif(ad: String): RenkCifti {
        val m = Regex("""^\s*(HZ|HAZ\w*|\d{1,2})\W*([A-ZÇĞIİÖŞÜ])?""", RegexOption.IGNORE_CASE).find(ad.uppercase(java.util.Locale.forLanguageTag("tr")))
        if (m != null) {
            // Düzeylerin başlangıç renkleri, bir okulda birlikte görülen sınıflar çakışmayacak biçimde aralıklı
            val duzey = when (m.groupValues[1].toIntOrNull()) { null -> 0; 9 -> 3; 10 -> 5; 11 -> 6; 12 -> 2; else -> 4 }
            val sube = m.groupValues[2].firstOrNull()?.let { "ABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ".indexOf(it).coerceAtLeast(0) } ?: 0
            return palet[Math.floorMod(duzey + sube, palet.size)]
        }
        var h = 0
        ad.uppercase().forEach { h = h * 31 + it.code }
        return palet[Math.floorMod(h, palet.size)]
    }

    fun sira(i: Int): RenkCifti = palet[Math.floorMod(i, palet.size)]
}

private val AcikPalet = listOf(
    RenkCifti(Color(0xFF203866), Color(0xFFDCE4F2), Color(0xFF0C1A33)), // lacivert
    RenkCifti(Color(0xFF075C5E), Color(0xFFCDEBEA), Color(0xFF00302F)), // turkuaz
    RenkCifti(Color(0xFFD9720E), Color(0xFFFBE1C4), Color(0xFF3A1C00)), // turuncu
    RenkCifti(Color(0xFF8E44AD), Color(0xFFF0DEF8), Color(0xFF34104A)), // mor
    RenkCifti(Color(0xFFC2185B), Color(0xFFFDDDE8), Color(0xFF47001F)), // gül
    RenkCifti(Color(0xFF2E7D32), Color(0xFFD7F0D8), Color(0xFF07320A)), // yeşil
    RenkCifti(Color(0xFF9A7400), Color(0xFFFBEBB5), Color(0xFF332600)), // kehribar
    RenkCifti(Color(0xFF4F6B7A), Color(0xFFDCE6EC), Color(0xFF132630)), // gri-mavi
)

private val KoyuPalet = listOf(
    RenkCifti(Color(0xFF9DB8FF), Color(0xFF233A6E), Color(0xFFDDE7FF)),
    RenkCifti(Color(0xFF6FD6C6), Color(0xFF0D4740), Color(0xFFCDF1EA)),
    RenkCifti(Color(0xFFFFB46B), Color(0xFF5A3305), Color(0xFFFFE5CC)),
    RenkCifti(Color(0xFFD7A6EE), Color(0xFF4A2160), Color(0xFFF0DEF8)),
    RenkCifti(Color(0xFFFF8FB5), Color(0xFF5F1532), Color(0xFFFDDDE8)),
    RenkCifti(Color(0xFF8FD694), Color(0xFF1E4A21), Color(0xFFD7F0D8)),
    RenkCifti(Color(0xFFE9C55A), Color(0xFF4D3B00), Color(0xFFFBEBB5)),
    RenkCifti(Color(0xFFA9C2CF), Color(0xFF2E4350), Color(0xFFDCE6EC)),
)

private val AcikOkul = OkulRenkleri(
    baslik = Brush.linearGradient(listOf(Color(0xFF075C5E), Color(0xFF203866))),
    baslikUstu = Color.White,
    palet = AcikPalet,
)

private val KoyuOkul = OkulRenkleri(
    baslik = Brush.linearGradient(listOf(Color(0xFF06302F), Color(0xFF14284D))),
    baslikUstu = Color(0xFFE8EDFF),
    palet = KoyuPalet,
)

val LocalOkulRenkleri = staticCompositionLocalOf { AcikOkul }

/** Tema dışı uygulama renklerine kısa erişim: `OkulTema.renkler.sinif("9-A")`. */
object OkulTema {
    val renkler: OkulRenkleri
        @Composable @ReadOnlyComposable get() = LocalOkulRenkleri.current
}

@Composable
fun OkulEvrakTheme(content: @Composable () -> Unit) {
    val koyu = isSystemInDarkTheme()
    androidx.compose.runtime.CompositionLocalProvider(LocalOkulRenkleri provides if (koyu) KoyuOkul else AcikOkul) {
        MaterialTheme(colorScheme = if (koyu) Koyu else Acik, shapes = Sekiller, content = content)
    }
}
