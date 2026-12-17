package com.okulevrak.app.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/**
 * Kullanıcının seçtiği renk teması ve biçim. Varsayılan seçili değildir: ilk açılışta kullanıcı seçer
 * ([secildi]). Seçimler tercih dosyasında (`okulevrak`) saklanır; veritabanı şeması değişmez.
 */
object GorunumTercihi {
    private const val ANAHTAR_RENK = "gorunum.renk"
    private const val ANAHTAR_BICIM = "gorunum.bicim"

    var renkId by mutableStateOf<String?>(null)
        private set
    var bicimId by mutableStateOf<String?>(null)
        private set

    val secildi: Boolean get() = renkId != null && bicimId != null

    fun yukle(context: Context) {
        val t = context.getSharedPreferences("okulevrak", Context.MODE_PRIVATE)
        renkId = t.getString(ANAHTAR_RENK, null)?.takeIf { RenkSecenekleri.bul(it) != null }
        bicimId = t.getString(ANAHTAR_BICIM, null)?.takeIf { BicimSecenekleri.bul(it) != null }
    }

    fun renkSec(context: Context, id: String) {
        renkId = id
        context.getSharedPreferences("okulevrak", Context.MODE_PRIVATE).edit().putString(ANAHTAR_RENK, id).apply()
    }

    fun bicimSec(context: Context, id: String) {
        bicimId = id
        context.getSharedPreferences("okulevrak", Context.MODE_PRIVATE).edit().putString(ANAHTAR_BICIM, id).apply()
    }

    fun renk(): RenkSecenegi? = renkId?.let { RenkSecenekleri.bul(it) }
    fun bicim(): BicimSecenegi? = bicimId?.let { BicimSecenekleri.bul(it) }
}

/** Bir renk teması: açık temada dört ana renk ve iki zemin, koyu tema için ana ve zemin rengi üretilir. */
data class RenkSecenegi(
    val id: String,
    val ad: String,
    val ana: Color,
    val anaKap: Color,
    val vurgu: Color,
    val ikincil: Color,
    val zemin: Color,
    val yazi: Color,
)

object RenkSecenekleri {
    val TUMU: List<RenkSecenegi> = listOf(
        RenkSecenegi("lacivert", "Lacivert Okul", Color(0xFF24478F), Color(0xFFDCE5FF), Color(0xFFA35600), Color(0xFF00796B), Color(0xFFF4F6FB), Color(0xFF1A1C22)),
        RenkSecenegi("zumrut", "Zümrüt Kampüs", Color(0xFF1B5E4B), Color(0xFFD5EBE2), Color(0xFFC98A1B), Color(0xFF2F6F9F), Color(0xFFF3F7F4), Color(0xFF1A2A24)),
        RenkSecenegi("murekkep", "Mürekkep ve Kâğıt", Color(0xFF3B3A6B), Color(0xFFF1E9D8), Color(0xFFB5473A), Color(0xFF4E7D5B), Color(0xFFFBF7EF), Color(0xFF26233A)),
        RenkSecenegi("gece", "Gece Mavisi", Color(0xFF7FA7FF), Color(0xFF2A3550), Color(0xFFFFB36B), Color(0xFF6FD3C0), Color(0xFF0F1420), Color(0xFFE2E4EC)),
        RenkSecenegi("kum", "Kum ve Deniz", Color(0xFF1F6F78), Color(0xFFD8EEEF), Color(0xFFE0A44B), Color(0xFFE4855A), Color(0xFFFAF5EA), Color(0xFF1E2A2C)),
        RenkSecenegi("bordo", "Bordo Klasik", Color(0xFF6E1E2E), Color(0xFFF4DCE0), Color(0xFFB8862B), Color(0xFF4F5B6B), Color(0xFFFBF7F4), Color(0xFF2A1A1D)),
        RenkSecenegi("pastel", "Pastel Sınıf", Color(0xFF8E7CC3), Color(0xFFEDE7FA), Color(0xFFF6B8C9), Color(0xFF9BD8C4), Color(0xFFFFF9FB), Color(0xFF3A3350)),
        RenkSecenegi("adacayi", "Adaçayı", Color(0xFF5B6B55), Color(0xFFE1E8DA), Color(0xFFC0704A), Color(0xFF8A9A7B), Color(0xFFF3F4EE), Color(0xFF2B2F28)),
        RenkSecenegi("gokyuzu", "Gökyüzü Minimal", Color(0xFF3A7BD5), Color(0xFFE3EEFB), Color(0xFF8FB8E8), Color(0xFF9AA5B5), Color(0xFFFFFFFF), Color(0xFF1B2433)),
        RenkSecenegi("kontrast", "Yüksek Kontrast", Color(0xFF000000), Color(0xFFFFE600), Color(0xFF000000), Color(0xFF0057B8), Color(0xFFFFFFFF), Color(0xFF000000)),
        RenkSecenegi("mor", "Mor Akademi", Color(0xFF4B2A8A), Color(0xFFE6DDF8), Color(0xFFA6D83A), Color(0xFFF28B3C), Color(0xFFF7F5FC), Color(0xFF1E1733)),
        RenkSecenegi("grafit", "Grafit Ofis", Color(0xFF33373D), Color(0xFFE2E4E8), Color(0xFFE8A317), Color(0xFF5F8F9E), Color(0xFFF2F2F2), Color(0xFF1C1E22)),
        RenkSecenegi("okyanus", "Okyanus Cam", Color(0xFF0E7C86), Color(0xFFCFEFF0), Color(0xFFFF8C69), Color(0xFF5AA9E6), Color(0xFFEEF8F8), Color(0xFF0B3B40)),
        RenkSecenegi("gunes", "Güneş Sarısı", Color(0xFFF2B705), Color(0xFFFFF0B3), Color(0xFF1D1D1B), Color(0xFFE4572E), Color(0xFFFFFBEA), Color(0xFF1D1D1B)),
    )

    fun bul(id: String): RenkSecenegi? = TUMU.firstOrNull { it.id == id }
}

/** Bir biçim: köşe yuvarlaklıkları ve yazı ailesi. Kartlar ve düğmeler bu köşeleri kullanır. */
data class BicimSecenegi(
    val id: String,
    val ad: String,
    val kose: List<Float>,
    val yazi: FontFamily,
)

object BicimSecenekleri {
    val TUMU: List<BicimSecenegi> = listOf(
        BicimSecenegi("yumusak", "Yumuşak", listOf(6f, 12f, 16f, 22f, 28f), FontFamily.SansSerif),
        BicimSecenegi("keskin", "Keskin", listOf(0f, 2f, 4f, 6f, 8f), FontFamily.SansSerif),
        BicimSecenegi("cerceveli", "Çerçeveli", listOf(4f, 6f, 8f, 10f, 12f), FontFamily.SansSerif),
        BicimSecenegi("defter", "Kâğıt Defteri", listOf(2f, 4f, 4f, 6f, 8f), FontFamily.Serif),
        BicimSecenegi("cam", "Cam ve Gradyan", listOf(16f, 24f, 28f, 32f, 36f), FontFamily.SansSerif),
        BicimSecenegi("dogal", "Doğal Yapraklar", listOf(8f, 20f, 28f, 36f, 8f), FontFamily.SansSerif),
    )

    fun bul(id: String): BicimSecenegi? = TUMU.firstOrNull { it.id == id }
}

/** Renk teması ve biçimden Material renk şeması. */
internal object GorunumUretici {
    private fun koyu(c: Color, f: Float) = lerp(c, Color.Black, f)
    private fun acik(c: Color, f: Float) = lerp(c, Color.White, f)
    fun koyuRenk(c: Color, f: Float) = koyu(c, f)

    fun acikSema(r: RenkSecenegi) = lightColorScheme(
        primary = r.ana, onPrimary = Color.White,
        primaryContainer = r.anaKap, onPrimaryContainer = koyu(r.ana, 0.35f),
        inversePrimary = acik(r.ana, 0.5f),
        secondary = r.vurgu, onSecondary = if (r.vurgu.luminance() > 0.5f) Color.Black else Color.White,
        secondaryContainer = acik(r.vurgu, 0.7f), onSecondaryContainer = koyu(r.vurgu, 0.5f),
        tertiary = r.ikincil, onTertiary = if (r.ikincil.luminance() > 0.5f) Color.Black else Color.White,
        tertiaryContainer = acik(r.ikincil, 0.7f), onTertiaryContainer = koyu(r.ikincil, 0.5f),
        background = r.zemin, onBackground = r.yazi,
        surface = r.zemin, onSurface = r.yazi,
        surfaceVariant = lerp(r.zemin, r.ana, 0.08f), onSurfaceVariant = lerp(r.yazi, r.zemin, 0.3f),
        outline = lerp(r.yazi, r.zemin, 0.5f), outlineVariant = lerp(r.zemin, r.ana, 0.2f),
        surfaceContainerLow = lerp(r.zemin, Color.White, 0.5f),
        surfaceContainer = lerp(r.zemin, r.ana, 0.04f),
        surfaceContainerHigh = lerp(r.zemin, r.ana, 0.07f),
        surfaceContainerHighest = lerp(r.zemin, r.ana, 0.1f),
        surfaceTint = r.ana,
    )

    fun koyuSema(r: RenkSecenegi) = darkColorScheme(
        primary = acik(r.ana, 0.45f), onPrimary = koyu(r.ana, 0.55f),
        primaryContainer = lerp(r.zemin.let { koyu(it, 0.1f) }, r.ana, 0.35f), onPrimaryContainer = acik(r.ana, 0.6f),
        inversePrimary = r.ana,
        secondary = acik(r.vurgu, 0.2f), onSecondary = koyu(r.vurgu, 0.6f),
        secondaryContainer = koyu(r.vurgu, 0.45f), onSecondaryContainer = acik(r.vurgu, 0.6f),
        tertiary = acik(r.ikincil, 0.25f), onTertiary = koyu(r.ikincil, 0.6f),
        tertiaryContainer = koyu(r.ikincil, 0.45f), onTertiaryContainer = acik(r.ikincil, 0.6f),
        background = koyu(r.zemin, 0.2f), onBackground = Color(0xFFE2E4EC),
        surface = koyu(r.zemin, 0.2f), onSurface = Color(0xFFE2E4EC),
        surfaceVariant = lerp(koyu(r.zemin, 0.1f), r.ana, 0.2f), onSurfaceVariant = Color(0xFFC2C7D6),
        outline = Color(0xFF8C92A2), outlineVariant = lerp(koyu(r.zemin, 0.1f), r.ana, 0.25f),
        surfaceContainerLow = koyu(r.zemin, 0.15f),
        surfaceContainer = lerp(koyu(r.zemin, 0.12f), r.ana, 0.06f),
        surfaceContainerHigh = lerp(koyu(r.zemin, 0.1f), r.ana, 0.1f),
        surfaceContainerHighest = lerp(koyu(r.zemin, 0.08f), r.ana, 0.14f),
        surfaceTint = acik(r.ana, 0.45f),
    )

    fun sekiller(b: BicimSecenegi) = Shapes(
        extraSmall = RoundedCornerShape(b.kose[0].dp),
        small = RoundedCornerShape(b.kose[1].dp),
        medium = RoundedCornerShape(b.kose[2].dp),
        large = RoundedCornerShape(b.kose[3].dp),
        extraLarge = RoundedCornerShape(b.kose[4].dp),
    )
}
