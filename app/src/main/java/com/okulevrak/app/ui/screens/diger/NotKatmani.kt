package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.AutoFixNormal
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.ArrowRightAlt
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.PanoramaFishEye
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ChangeHistory
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.drawText
import com.okulevrak.app.kagitnotu.Nesne
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.okulevrak.app.kagitnotu.Egri
import androidx.compose.ui.graphics.Brush
import com.okulevrak.app.kagitnotu.SekilTanima
import com.okulevrak.app.kagitnotu.NotDurumu
import com.okulevrak.app.kagitnotu.Vurus
import com.okulevrak.app.kagitnotu.VurusTuru
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val SEKIL_ARACLARI = setOf(NotAraci.CIZGI, NotAraci.DIKDORTGEN, NotAraci.ELIPS, NotAraci.OK, NotAraci.DAIRE,
    NotAraci.UCGEN, NotAraci.DIK_UCGEN, NotAraci.KOORDINAT, NotAraci.KOORDINAT_IZGARA, NotAraci.CIFT_OK, NotAraci.SAYI_DOGRUSU, NotAraci.IZGARA)

enum class NotAraci(val etiket: String) {
    KALEM("Tükenmez"), DOLMA("Dolma kalem"), FOSFORLU("Fosforlu"),
    SILGI("Çizgi silgisi"), ALAN_SILGI("Alan silgisi"), KEMENT_SILGI("Kement silgisi"), KEMENT("Kement"),
    CIZGI("Düz çizgi"), DIKDORTGEN("Dikdörtgen"), ELIPS("Elips"), OK("Ok"), LAZER("Nokta lazer"), CIZGI_LAZER("Çizgi lazer"),
    METIN("Metin kutusu"), RESIM("Resim"), SORU_SEC("Soru seç"),
    DAIRE("Daire"), UCGEN("Üçgen"), DIK_UCGEN("Dik üçgen"), KOORDINAT("Koordinat sistemi"), KOORDINAT_IZGARA("Koordinat (kareli)"), CIFT_OK("Çift yönlü ok"), SAYI_DOGRUSU("Sayı doğrusu"), IZGARA("Kareli ızgara"),
}

/**
 * Kalem ayarları: araç, renk, kalınlık, silgi, lazer ve metin kutusu tercihleri. [tercih] verilirse her değişiklik
 * hemen saklanır ve uygulama yeniden açıldığında aynı ayarlarla başlanır.
 */
class NotAyari(private val tercih: android.content.SharedPreferences? = null) {
    private fun k(ad: String, v: Int) = tercih?.getInt("kalem.$ad", v) ?: v
    private fun k(ad: String, v: Float) = tercih?.getFloat("kalem.$ad", v) ?: v
    private fun k(ad: String, v: Boolean) = tercih?.getBoolean("kalem.$ad", v) ?: v
    private fun s(ad: String, v: Int) { tercih?.edit()?.putInt("kalem.$ad", v)?.apply() }
    private fun s(ad: String, v: Float) { tercih?.edit()?.putFloat("kalem.$ad", v)?.apply() }
    private fun s(ad: String, v: Boolean) { tercih?.edit()?.putBoolean("kalem.$ad", v)?.apply() }

    private var aracDeger by mutableStateOf(
        NotAraci.entries.getOrNull(k("arac", NotAraci.DOLMA.ordinal))?.takeIf { it != NotAraci.RESIM && it != NotAraci.SORU_SEC } ?: NotAraci.DOLMA)
    var arac: NotAraci
        get() = aracDeger
        set(v) { aracDeger = v; s("arac", v.ordinal) }
    private var kalemRenk by mutableIntStateOf(k("kalemRenk", RENKLER[1]))
    val kalemRengi: Int get() = kalemRenk
    val fosforRengi: Int get() = fosforRenk
    private var kalemKalinlik by mutableFloatStateOf(k("kalemKalinlik", EN_INCE))
    private var fosforRenk by mutableIntStateOf(k("fosforRenk", FOSFORLAR[0]))
    private var fosforKalinlik by mutableFloatStateOf(k("fosforKalinlik", 0.004f))
    var renk: Int
        get() = if (arac == NotAraci.FOSFORLU) fosforRenk else kalemRenk
        set(v) { if (arac == NotAraci.FOSFORLU) { fosforRenk = v; s("fosforRenk", v) } else { kalemRenk = v; s("kalemRenk", v) } }
    private var kesikliDeger by mutableStateOf(k("kesikli", false))
    var kesikli: Boolean
        get() = kesikliDeger
        set(v) { kesikliDeger = v; s("kesikli", v) }
    /** Silgi yarıçapı (sayfa genişliğine oran) ve yalnız fosforluyu silme seçeneği. */
    private var silgiDeger by mutableFloatStateOf(k("silgiYaricap", 0.012f))
    var silgiYaricap: Float
        get() = silgiDeger
        set(v) { silgiDeger = v; s("silgiYaricap", v) }
    private var yalnizFosforDeger by mutableStateOf(k("yalnizFosforlu", false))
    var yalnizFosforlu: Boolean
        get() = yalnizFosforDeger
        set(v) { yalnizFosforDeger = v; s("yalnizFosforlu", v) }
    /** Çizgi lazerin ekranda kalma süresi (saniye). */
    private var lazerDeger by mutableIntStateOf(k("lazerSuresi", 3))
    var lazerSuresi: Int
        get() = lazerDeger
        set(v) { lazerDeger = v; s("lazerSuresi", v) }
    /** Kalemle çizilen düz ve kapalı şekilleri (çizgi, dikdörtgen, daire, elips, üçgen) temizleyerek düzeltme. */
    private var duzeltDeger by mutableStateOf(k("otomatikDuzelt", true))
    var otomatikDuzelt: Boolean
        get() = duzeltDeger
        set(v) { duzeltDeger = v; s("otomatikDuzelt", v) }
    var kalinlik: Float
        get() = if (arac == NotAraci.FOSFORLU) fosforKalinlik else kalemKalinlik
        set(v) { if (arac == NotAraci.FOSFORLU) { fosforKalinlik = v; s("fosforKalinlik", v) } else { kalemKalinlik = v; s("kalemKalinlik", v) } }

    /** Yeni metin kutusu için son kullanılan biçim. */
    var metinBoyut: Float = k("metinBoyut", 0.028f); private set
    var metinKalin: Boolean = k("metinKalin", false); private set
    var metinEgik: Boolean = k("metinEgik", false); private set
    var metinZemin: Int = k("metinZemin", 0); private set
    fun metinBicimiKaydet(boyut: Float, kalin: Boolean, egik: Boolean, zemin: Int) {
        metinBoyut = boyut; metinKalin = kalin; metinEgik = egik; metinZemin = zemin
        s("metinBoyut", boyut); s("metinKalin", kalin); s("metinEgik", egik); s("metinZemin", zemin)
    }
    var secimSayfa by mutableIntStateOf(-1)
    var secim by mutableStateOf<Set<Int>>(emptySet())
    fun secimiTemizle() { secim = emptySet(); secimSayfa = -1 }

    companion object {
        val RENKLER = listOf(0xFF000000.toInt(), 0xFF1565C0.toInt(), 0xFFC62828.toInt(), 0xFF2E7D32.toInt(),
            0xFFEF6C00.toInt(), 0xFF6A1B9A.toInt(), 0xFF00838F.toInt(), 0xFFFFD600.toInt())
        val FOSFORLAR = listOf(0xFFFFD600.toInt(), 0xFF76FF03.toInt(), 0xFFFF4081.toInt(), 0xFF40C4FF.toInt(), 0xFFFF9100.toInt())
        const val EN_INCE = 0.0015f
        const val EN_KALIN = 0.014f
    }
}

/** Lazer ışığı çizgisi: dış hale (geniş, silik katmanlar), kırmızı gövde ve parlak ince çekirdek. */
internal fun DrawScope.lazerCizgisiCiz(noktalar: List<Offset>, g: Float, alfa: Float = 1f) {
    if (noktalar.size < 2) return
    val yol = Path().apply { moveTo(noktalar[0].x * g, noktalar[0].y * g); noktalar.drop(1).forEach { lineTo(it.x * g, it.y * g) } }
    val uc = androidx.compose.ui.graphics.StrokeCap.Round
    val birlesim = androidx.compose.ui.graphics.StrokeJoin.Round
    drawPath(yol, Color(0xFFFF1A1A).copy(alpha = 0.10f * alfa), style = Stroke(width = 30f, cap = uc, join = birlesim))
    drawPath(yol, Color(0xFFFF2A2A).copy(alpha = 0.22f * alfa), style = Stroke(width = 16f, cap = uc, join = birlesim))
    drawPath(yol, Color(0xFFFF4040).copy(alpha = 0.75f * alfa), style = Stroke(width = 6f, cap = uc, join = birlesim))
    drawPath(yol, Color(0xFFFFE6E6).copy(alpha = 0.95f * alfa), style = Stroke(width = 2f, cap = uc, join = birlesim))
}

/** Lazer noktası: parlak beyaz merkez, kırmızı gövde ve yumuşak dış hale (radyal geçişler). */
internal fun DrawScope.lazerNoktasiCiz(merkez: Offset, boy: Float, alfa: Float) {
    val hale = boy * 2.6f
    drawCircle(
        Brush.radialGradient(
            colorStops = arrayOf(0f to Color(0xFFFF2020).copy(alpha = 0.55f * alfa), 0.4f to Color(0xFFFF2020).copy(alpha = 0.2f * alfa), 1f to Color.Transparent),
            center = merkez, radius = hale),
        radius = hale, center = merkez)
    drawCircle(
        Brush.radialGradient(
            colorStops = arrayOf(0f to Color(0xFFFFF8F8).copy(alpha = alfa), 0.45f to Color(0xFFFF3030).copy(alpha = 0.95f * alfa), 1f to Color.Transparent),
            center = merkez, radius = boy),
        radius = boy, center = merkez)
}

internal fun DrawScope.vurusCiz(v: Vurus, soluk: Boolean = false) {
    val g = size.width
    if (v.nokta == 0) return
    val renk = Color(v.renk)
    if (v.tur == VurusTuru.FOSFORLU) {
        val a = if (soluk) 0.15f else 0.35f
        if (v.nokta == 1) { drawCircle(renk.copy(alpha = a), v.kalinlik * g * 3, Offset(v.x[0] * g, v.y[0] * g)); return }
        val yol = Path().apply { moveTo(v.x[0] * g, v.y[0] * g); for (i in 1 until v.nokta) lineTo(v.x[i] * g, v.y[i] * g) }
        drawPath(yol, renk.copy(alpha = a), style = Stroke(v.kalinlik * g * 6, cap = StrokeCap.Butt, join = StrokeJoin.Round))
        return
    }
    val a = if (soluk) 0.25f else 1f
    if (v.serbest) {
        val k = Egri.kontur(v, g)
        if (k.size >= 6) {
            val yol = Path().apply { moveTo(k[0], k[1]); var i = 2; while (i < k.size - 1) { lineTo(k[i], k[i + 1]); i += 2 }; close() }
            drawPath(yol, renk.copy(alpha = a))
        }
        return
    }
    if (v.kesik && v.nokta > 1) {
        val w = v.kalinlik * g
        val yol = Path().apply { moveTo(v.x[0] * g, v.y[0] * g); for (i in 1 until v.nokta) lineTo(v.x[i] * g, v.y[i] * g) }
        drawPath(yol, renk.copy(alpha = a), style = Stroke(w, cap = StrokeCap.Butt, join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 5 + 6f, w * 3 + 6f))))
        return
    }
    if (v.nokta == 1) { drawCircle(renk.copy(alpha = a), v.kalinlik * g / 2, Offset(v.x[0] * g, v.y[0] * g)); return }
    val (alt, katsayi) = if (v.tur == VurusTuru.DOLMA) 0.25f to 1.5f else 0.8f to 0.4f
    for (i in 0 until v.nokta - 1) {
        val p = ((v.basinc[i] + v.basinc[i + 1]) / 2).coerceIn(0f, 1f)
        drawLine(renk.copy(alpha = a), Offset(v.x[i] * g, v.y[i] * g), Offset(v.x[i + 1] * g, v.y[i + 1] * g),
            strokeWidth = v.kalinlik * g * (alt + katsayi * p), cap = StrokeCap.Round)
    }
}

/** (a→b) sürüklemesinden şeklin çokgenleri (normalleştirilmiş; her biri ayrı vuruş). */
/** [parcalar]'ın [inceBaslangic] sırasından sonrakiler ince çizilir (çentikler gibi). */
private class SekilSonucu(val parcalar: List<List<Offset>>, val inceBaslangic: Int = Int.MAX_VALUE, val izgaraBaslangic: Int = Int.MAX_VALUE)

private fun sekilNoktalari(arac: NotAraci, a: Offset, b: Offset): SekilSonucu {
    val x0 = minOf(a.x, b.x); val x1 = maxOf(a.x, b.x); val y0 = minOf(a.y, b.y); val y1 = maxOf(a.y, b.y)
    fun ok(bas: Offset, uc: Offset, boy: Float = 0.02f): List<Offset> {
        val ang = atan2(uc.y - bas.y, uc.x - bas.x)
        fun k(d: Double) = Offset(uc.x - boy * cos(ang + d).toFloat(), uc.y - boy * sin(ang + d).toFloat())
        return listOf(k(0.45), uc, k(-0.45))
    }
    if (arac == NotAraci.KOORDINAT || arac == NotAraci.KOORDINAT_IZGARA || arac == NotAraci.SAYI_DOGRUSU) return eksenSekli(arac, a, b, x0, x1, y0, y1, ::ok)
    return SekilSonucu(when (arac) {
        NotAraci.DIKDORTGEN -> listOf(listOf(a, Offset(b.x, a.y), b, Offset(a.x, b.y), a))
        NotAraci.ELIPS -> {
            val cx = (a.x + b.x) / 2; val cy = (a.y + b.y) / 2; val rx = abs(b.x - a.x) / 2; val ry = abs(b.y - a.y) / 2
            listOf(List(49) { i -> val t = i * 2 * Math.PI / 48; Offset(cx + rx * cos(t).toFloat(), cy + ry * sin(t).toFloat()) })
        }
        NotAraci.DAIRE -> {
            val r = hypot(b.x - a.x, b.y - a.y)
            listOf(List(49) { i -> val t = i * 2 * Math.PI / 48; Offset(a.x + r * cos(t).toFloat(), a.y + r * sin(t).toFloat()) })
        }
        NotAraci.UCGEN -> listOf(listOf(Offset((x0 + x1) / 2, y0), Offset(x1, y1), Offset(x0, y1), Offset((x0 + x1) / 2, y0)))
        NotAraci.DIK_UCGEN -> listOf(listOf(Offset(x0, y0), Offset(x0, y1), Offset(x1, y1), Offset(x0, y0)))
        NotAraci.OK -> listOf(listOf(a, b), ok(a, b))
        NotAraci.CIFT_OK -> listOf(listOf(a, b), ok(a, b), ok(b, a))
        NotAraci.IZGARA -> {
            val adim = 0.03f
            val l = ArrayList<List<Offset>>()
            var u = x0; while (u <= x1) { l.add(listOf(Offset(u, y0), Offset(u, y1))); u += adim }
            var w = y0; while (w <= y1) { l.add(listOf(Offset(x0, w), Offset(x1, w))); w += adim }
            l
        }
        else -> listOf(listOf(a, b))
    })
}

private fun eksenSekli(arac: NotAraci, a: Offset, b: Offset, x0: Float, x1: Float, y0: Float, y1: Float,
                        ok: (Offset, Offset, Float) -> List<Offset>): SekilSonucu {
    val koordinat = arac == NotAraci.KOORDINAT || arac == NotAraci.KOORDINAT_IZGARA
    val adim = if (koordinat) 0.03f else 0.04f
    val t = 0.0035f   // çentik yarı uzunluğu: yalnız belli olacak kadar kısa
    val cizgiler = ArrayList<List<Offset>>()
    val isaretler = ArrayList<List<Offset>>()
    val izgara = ArrayList<List<Offset>>()
    if (koordinat) {
        val cx = (x0 + x1) / 2; val cy = (y0 + y1) / 2
        cizgiler += listOf(listOf(Offset(x0, cy), Offset(x1, cy)), listOf(Offset(cx, y1), Offset(cx, y0)),
            ok(Offset(x0, cy), Offset(x1, cy), 0.02f), ok(Offset(cx, y1), Offset(cx, y0), 0.02f))
        var u = cx + adim; while (u < x1 - 0.02f) { isaretler.add(listOf(Offset(u, cy - t), Offset(u, cy + t))); u += adim }
        u = cx - adim; while (u > x0 + 0.01f) { isaretler.add(listOf(Offset(u, cy - t), Offset(u, cy + t))); u -= adim }
        var w = cy + adim; while (w < y1 - 0.01f) { isaretler.add(listOf(Offset(cx - t, w), Offset(cx + t, w))); w += adim }
        w = cy - adim; while (w > y0 + 0.02f) { isaretler.add(listOf(Offset(cx - t, w), Offset(cx + t, w))); w -= adim }
        if (arac == NotAraci.KOORDINAT_IZGARA) {
            // Birim kareler: eksenlere paralel, soluk ve kesikli çizgiler (eksenlerin üstüne gelmez)
            var gx = cx + adim; while (gx < x1 - 0.005f) { izgara.add(listOf(Offset(gx, y0), Offset(gx, y1))); gx += adim }
            gx = cx - adim; while (gx > x0 + 0.005f) { izgara.add(listOf(Offset(gx, y0), Offset(gx, y1))); gx -= adim }
            var gy = cy + adim; while (gy < y1 - 0.005f) { izgara.add(listOf(Offset(x0, gy), Offset(x1, gy))); gy += adim }
            gy = cy - adim; while (gy > y0 + 0.005f) { izgara.add(listOf(Offset(x0, gy), Offset(x1, gy))); gy -= adim }
        }
    } else {
        val cy = a.y
        cizgiler += listOf(listOf(Offset(x0, cy), Offset(x1, cy)), ok(Offset(x0, cy), Offset(x1, cy), 0.02f), ok(Offset(x1, cy), Offset(x0, cy), 0.02f))
        var u = x0 + adim; while (u < x1 - 0.02f) { isaretler.add(listOf(Offset(u, cy - t), Offset(u, cy + t))); u += adim }
    }
    return SekilSonucu(cizgiler + isaretler + izgara, cizgiler.size, cizgiler.size + isaretler.size)
}

/**
 * Bir sayfanın üstüne oturan not katmanı. Yalnızca kalem (ve fare/silgi ucu) çizer; parmak olayları
 * tüketilmez, böylece sayfa parmakla kaydırılır ve yakınlaştırılır (avuç içi çizmez).
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun NotKatmani(
    sayfa: Int, durum: NotDurumu, ayar: NotAyari, onDegisti: () -> Unit, modifier: Modifier = Modifier,
    /** Metin aracıyla dokunuş: (sayfa, x, y, var olan metnin sırası ya da -1). */
    onMetin: (Int, Float, Float, Int) -> Unit = { _, _, _, _ -> },
    onResim: (Int, Float, Float, Int) -> Unit = { _, _, _, _ -> },
    /** Soru seç aracıyla çizilen dikdörtgen: (sayfa, x, y, genişlik, yükseklik). */
    onSoru: (Int, Float, Float, Float, Float) -> Unit = { _, _, _, _, _ -> },
) {
    val olcer = androidx.compose.ui.text.rememberTextMeasurer()
    val bitmapler = remember { java.util.WeakHashMap<ByteArray, androidx.compose.ui.graphics.ImageBitmap>() }
    fun bitmap(r: Nesne.Resim) = bitmapler.getOrPut(r.veri) {
        android.graphics.BitmapFactory.decodeByteArray(r.veri, 0, r.veri.size).asImageBitmap()
    }
    var nesneTasima by remember(sayfa) { mutableStateOf<Pair<Int, Offset>?>(null) }
    var metinGenisligi by remember(sayfa) { mutableStateOf<Pair<Int, Float>?>(null) }
    var resimBoyu by remember(sayfa) { mutableStateOf<Pair<Int, Float>?>(null) }
    var soruKutusu by remember(sayfa) { mutableStateOf<Pair<Offset, Offset>?>(null) }
    val soruCb by androidx.compose.runtime.rememberUpdatedState(onSoru)
    val metinCb by androidx.compose.runtime.rememberUpdatedState(onMetin)
    val resimCb by androidx.compose.runtime.rememberUpdatedState(onResim)
    var canli by remember(sayfa) { mutableStateOf<List<Vurus>>(emptyList()) }
    var silinecek by remember(sayfa) { mutableStateOf<Set<Int>>(emptySet()) }
    var silOnizleme by remember(sayfa) { mutableStateOf<List<Vurus>?>(null) }
    var kement by remember(sayfa) { mutableStateOf<List<Offset>>(emptyList()) }
    var tasima by remember(sayfa) { mutableStateOf<Offset?>(null) }
    var lazer by remember(sayfa) { mutableStateOf<List<Offset>>(emptyList()) }
    var cizgiLazer by remember(sayfa) { mutableStateOf<List<Offset>>(emptyList()) }
    var lazerSayac by remember(sayfa) { mutableIntStateOf(0) }
    // Çizgi lazer bırakıldıktan sonra seçilen süre kadar görünür, sonra silinir
    LaunchedEffect(lazerSayac) { if (lazerSayac > 0) { delay(ayar.lazerSuresi * 1000L); cizgiLazer = emptyList() } }
    var silgiImleci by remember(sayfa) { mutableStateOf<Offset?>(null) }
    Canvas(
        modifier.fillMaxSize().pointerInput(sayfa, durum) {
            awaitEachGesture {
                val ilk = awaitFirstDown(requireUnconsumed = false)
                if (ilk.type == PointerType.Touch) return@awaitEachGesture
                ilk.consume()
                val g = size.width.toFloat()
                val arac = if (ilk.type == PointerType.Eraser) (if (ayar.arac == NotAraci.ALAN_SILGI) NotAraci.ALAN_SILGI else NotAraci.SILGI) else ayar.arac
                val ilkN = Offset(ilk.position.x / g, ilk.position.y / g)
                if (arac == NotAraci.SORU_SEC) {
                    var son = ilkN
                    soruKutusu = ilkN to ilkN
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.id == ilk.id } ?: break
                        if (!c.pressed) { c.consume(); break }
                        son = Offset(c.position.x / g, c.position.y / g)
                        soruKutusu = ilkN to son
                        c.consume()
                    }
                    soruKutusu = null
                    val x0 = minOf(ilkN.x, son.x).coerceIn(0f, 1f); val x1 = maxOf(ilkN.x, son.x).coerceIn(0f, 1f)
                    val y0 = minOf(ilkN.y, son.y).coerceAtLeast(0f); val y1 = maxOf(ilkN.y, son.y)
                    if (x1 - x0 > 0.05f && y1 - y0 > 0.03f) soruCb(sayfa, x0, y0, x1 - x0, y1 - y0)
                    return@awaitEachGesture
                }
                if (arac == NotAraci.METIN || arac == NotAraci.RESIM) {
                    fun boyut(n: Nesne): Pair<Float, Float> = when (n) {
                        is Nesne.Metin -> metinYerlesimi(olcer, n, g, this).let { (if (n.genislik > 0f) n.genislik else it.size.width / g) to it.size.height / g }
                        is Nesne.Resim -> n.genislik to n.genislik * n.oran
                    }
                    val liste = durum.nesneler(sayfa)
                    val vurulan = liste.indices.reversed().firstOrNull { i ->
                        val n = liste[i]
                        val turuUygun = (arac == NotAraci.METIN && n is Nesne.Metin) || (arac == NotAraci.RESIM && n is Nesne.Resim)
                        val (w, h) = boyut(n)
                        turuUygun && ilkN.x in n.x - 0.01f..n.x + w + 0.01f && ilkN.y in n.y - 0.01f..n.y + h + 0.01f
                    } ?: -1
                    // Sağ kenardaki turuncu tutamaç: metnin genişliğini (satır kaydırmayı) ayarlar
                    val tutamac = if (arac != NotAraci.METIN) -1 else liste.indices.reversed().firstOrNull { i ->
                        val n = liste[i]
                        if (n !is Nesne.Metin) false else {
                            val (w, h) = boyut(n)
                            ilkN.x in n.x + w - 0.012f..n.x + w + 0.03f && ilkN.y in n.y - 0.01f..n.y + h + 0.01f
                        }
                    } ?: -1
                    // Resmin sağ alt köşesindeki tutamaç: resmin genişliğini değiştirir (oran korunur)
                    val resimTutamac = if (arac != NotAraci.RESIM) -1 else liste.indices.reversed().firstOrNull { i ->
                        val n = liste[i]
                        if (n !is Nesne.Resim) false else {
                            val (w, h) = boyut(n)
                            ilkN.x in n.x + w - 0.03f..n.x + w + 0.02f && ilkN.y in n.y + h - 0.03f..n.y + h + 0.02f
                        }
                    } ?: -1
                    var son = ilkN
                    var tasindi = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.id == ilk.id } ?: break
                        if (!c.pressed) { c.consume(); break }
                        son = Offset(c.position.x / g, c.position.y / g)
                        if (tutamac >= 0) {
                            if (hypot(son.x - ilkN.x, son.y - ilkN.y) > 0.01f) { tasindi = true }
                            if (tasindi) metinGenisligi = tutamac to (son.x - liste[tutamac].x).coerceIn(0.06f, 1f - liste[tutamac].x)
                        } else if (resimTutamac >= 0) {
                            if (hypot(son.x - ilkN.x, son.y - ilkN.y) > 0.01f) { tasindi = true }
                            if (tasindi) resimBoyu = resimTutamac to (son.x - liste[resimTutamac].x).coerceIn(0.05f, 1.2f)
                        } else {
                            if (vurulan >= 0 && hypot(son.x - ilkN.x, son.y - ilkN.y) > 0.01f) { tasindi = true }
                            if (tasindi) nesneTasima = vurulan to Offset(son.x - ilkN.x, son.y - ilkN.y)
                        }
                        c.consume()
                    }
                    if (tutamac >= 0) {
                        metinGenisligi?.let { (i, w) -> durum.nesneDegistir(sayfa, i, (liste[i] as Nesne.Metin).degisik(genislik = w)) }
                        metinGenisligi = null
                    } else if (resimTutamac >= 0 && tasindi) {
                        resimBoyu?.let { (i, w) -> durum.nesneDegistir(sayfa, i, (liste[i] as Nesne.Resim).boyutlu(w)) }
                        resimBoyu = null
                    } else if (tasindi) {
                        val d = Offset(son.x - ilkN.x, son.y - ilkN.y)
                        durum.nesneDegistir(sayfa, vurulan, liste[vurulan].tasinmis(d.x, d.y))
                        nesneTasima = null
                    } else if (hypot(son.x - ilkN.x, son.y - ilkN.y) <= 0.01f) {
                        if (arac == NotAraci.METIN) metinCb(sayfa, ilkN.x, ilkN.y, vurulan) else resimCb(sayfa, ilkN.x, ilkN.y, vurulan)
                    }
                    onDegisti()
                    return@awaitEachGesture
                }
                val xs = ArrayList<Float>(); val ys = ArrayList<Float>(); val ps = ArrayList<Float>()
                var sil = emptySet<Int>()
                val uygun: (Vurus) -> Boolean = { !ayar.yalnizFosforlu || it.tur == VurusTuru.FOSFORLU }
                val yaricap = ayar.silgiYaricap
                var calisan: List<Vurus> = durum.vuruslar(sayfa)
                val secimBox = if (ayar.secimSayfa == sayfa) kutu(durum.vuruslar(sayfa), ayar.secim) else null
                val sekilAraci = arac in SEKIL_ARACLARI
                // Kement: seçim kutusunun içinden sürükleyince taşır. Şekil araçları: seçili şeklin çizgisinin üstünden başlayınca taşır.
                val tasiyor = secimBox != null && (
                    (arac == NotAraci.KEMENT && ilkN.x in secimBox[0] - 0.015f..secimBox[2] + 0.015f && ilkN.y in secimBox[1] - 0.015f..secimBox[3] + 0.015f) ||
                    (sekilAraci && ayar.secim.any { durum.vuruslar(sayfa).getOrNull(it)?.yakin(ilkN.x, ilkN.y, 0.012f) == true }))
                if ((arac == NotAraci.KEMENT || sekilAraci) && !tasiyor) ayar.secimiTemizle()
                val grupNo = (durum.vuruslar(sayfa).maxOfOrNull { it.grup } ?: 0) + 1
                var tur = if (arac == NotAraci.FOSFORLU) VurusTuru.FOSFORLU else if (arac == NotAraci.DOLMA) VurusTuru.DOLMA else VurusTuru.KALEM

                fun hareket(o: Offset, p: Float) {
                    val n = Offset(o.x / g, o.y / g)
                    if (tasiyor) { tasima = Offset(n.x - ilkN.x, n.y - ilkN.y); return }
                    when (arac) {
                        NotAraci.SILGI -> { sil = sil + durum.silgiVurusu(sayfa, n.x, n.y, yaricap, uygun); silinecek = sil; silgiImleci = n }
                        NotAraci.ALAN_SILGI -> { calisan = NotDurumu.alanSil(calisan, n.x, n.y, yaricap, uygun); silOnizleme = calisan; silgiImleci = n }
                        NotAraci.KEMENT_SILGI -> kement = kement + n
                        NotAraci.KEMENT -> kement = kement + n
                        NotAraci.LAZER -> lazer = (lazer + n).takeLast(25)
                        NotAraci.CIZGI_LAZER -> cizgiLazer = cizgiLazer + n
                        NotAraci.CIZGI, NotAraci.DIKDORTGEN, NotAraci.ELIPS, NotAraci.OK, NotAraci.DAIRE, NotAraci.UCGEN, NotAraci.DIK_UCGEN,
                        NotAraci.KOORDINAT, NotAraci.KOORDINAT_IZGARA, NotAraci.CIFT_OK, NotAraci.SAYI_DOGRUSU, NotAraci.IZGARA -> {
                            val sonuc = sekilNoktalari(arac, ilkN, n)
                            canli = sonuc.parcalar.mapIndexed { sira, nk ->
                                val izgara = sira >= sonuc.izgaraBaslangic
                                val ince = arac == NotAraci.IZGARA || izgara || sira >= sonuc.inceBaslangic
                                // Birim kareler soluk (yarı saydam) ve kesikli çizilir
                                val renk = if (izgara) (ayar.renk and 0x00FFFFFF) or (0x73 shl 24) else ayar.renk
                                Vurus(VurusTuru.KALEM, renk, if (ince) ayar.kalinlik * 0.4f else ayar.kalinlik,
                                    FloatArray(nk.size) { nk[it].x }, FloatArray(nk.size) { nk[it].y }, FloatArray(nk.size) { 0.5f },
                                    izgara || (ayar.kesikli && !ince), grupNo)
                            }
                        }
                        else -> {
                            xs.add(n.x); ys.add(n.y); ps.add(if (p <= 0f) 0.5f else p.coerceIn(0f, 1f))
                            canli = listOf(Vurus(tur, ayar.renk, ayar.kalinlik, xs.toFloatArray(), ys.toFloatArray(), ps.toFloatArray()))
                        }
                    }
                }
                if (arac == NotAraci.CIZGI_LAZER) cizgiLazer = emptyList()
                hareket(ilk.position, ilk.pressure)
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull { it.id == ilk.id } ?: break
                    if (!c.pressed) { c.consume(); break }
                    c.historical.forEach { hareket(it.position, c.pressure) }
                    hareket(c.position, c.pressure)
                    c.consume()
                }
                if (tasiyor) {
                    tasima?.let { durum.topluDegistir(sayfa, NotDurumu.tasi(durum.vuruslar(sayfa), ayar.secim, it.x, it.y)) }
                    tasima = null
                } else when (arac) {
                    NotAraci.SILGI -> { durum.sil(sayfa, sil); silinecek = emptySet() }
                    NotAraci.ALAN_SILGI -> { if (calisan !== durum.vuruslar(sayfa)) durum.topluDegistir(sayfa, calisan); silOnizleme = null }
                    NotAraci.KEMENT -> {
                        val yol = kement
                        val tikla = yol.size < 3 || yol.zipWithNext().sumOf { (a, b) -> hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()) } < 0.015
                        val s = if (tikla) {
                            // Dokunuş: dokunulan şekli (aynı gruptaki bütün vuruşlar) seç
                            val l = durum.vuruslar(sayfa)
                            val i = l.indices.reversed().firstOrNull { l[it].yakin(ilkN.x, ilkN.y, 0.012f) }
                            if (i == null) emptySet() else l.indices.filter { it == i || (l[i].grup != 0 && l[it].grup == l[i].grup) }.toSet()
                        } else NotDurumu.kementSec(durum.vuruslar(sayfa), FloatArray(kement.size) { kement[it].x }, FloatArray(kement.size) { kement[it].y })
                        ayar.secim = s; ayar.secimSayfa = if (s.isEmpty()) -1 else sayfa
                        kement = emptyList()
                    }
                    NotAraci.KEMENT_SILGI -> {
                        val l = durum.vuruslar(sayfa)
                        val ici = NotDurumu.kementSec(l, FloatArray(kement.size) { kement[it].x }, FloatArray(kement.size) { kement[it].y })
                        durum.sil(sayfa, ici.filter { uygun(l[it]) }.toSet())
                        kement = emptyList()
                    }
                    NotAraci.LAZER -> lazer = emptyList()
                    NotAraci.CIZGI_LAZER -> lazerSayac++
                    else -> {
                        if (!sekilAraci && ayar.secimSayfa == sayfa) ayar.secimiTemizle()
                        val onceki = durum.vuruslar(sayfa).size
                        // Kalem şekli kapalı ya da düzse temiz şekle çevrilir (kalem bırakıldığında)
                        val eklenecek = if (ayar.otomatikDuzelt && !sekilAraci && canli.size == 1 && canli[0].tur != VurusTuru.FOSFORLU)
                            SekilTanima.duzelt(canli[0], grupNo)?.let { listOf(it) } ?: canli else canli
                        durum.ekleCok(sayfa, eklenecek)
                        // Çizilen şekil kendiliğinden seçilir: çizgisinin üstünden sürüklenerek taşınabilir
                        if (sekilAraci && canli.isNotEmpty()) { ayar.secim = (onceki until onceki + canli.size).toSet(); ayar.secimSayfa = sayfa }
                    }
                }
                canli = emptyList(); silgiImleci = null
                onDegisti()
            }
        },
    ) {
        val surum = durum.surum   // geri al/silme/ekleme sonrası yeniden çizim
        val liste = silOnizleme ?: durum.vuruslar(sayfa)
        val secili = if (ayar.secimSayfa == sayfa) ayar.secim else emptySet()
        val g = size.width
        durum.cozumler(sayfa).forEach { c ->
            drawRect(Color(0xFFEF6C00), Offset(c.x * g, c.y * g), Size(c.w * g, c.h * g),
                style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f))))
        }
        soruKutusu?.let { (a, b) ->
            drawRect(Color(0x22EF6C00), Offset(minOf(a.x, b.x) * g, minOf(a.y, b.y) * g), Size(abs(b.x - a.x) * g, abs(b.y - a.y) * g))
            drawRect(Color(0xFFEF6C00), Offset(minOf(a.x, b.x) * g, minOf(a.y, b.y) * g), Size(abs(b.x - a.x) * g, abs(b.y - a.y) * g), style = Stroke(3f))
        }
        durum.nesneler(sayfa).forEachIndexed { i, n ->
            val kayik = nesneTasima?.takeIf { it.first == i }?.second ?: Offset.Zero
            val ox = (n.x + kayik.x) * g; val oy = (n.y + kayik.y) * g
            when (n) {
                is Nesne.Metin -> {
                    val gecici = metinGenisligi?.takeIf { it.first == i }?.second
                    val m = if (gecici != null) n.degisik(genislik = gecici) else n
                    val yer = metinYerlesimi(olcer, m, g, this)
                    val en = if (m.genislik > 0f) m.genislik * g else yer.size.width.toFloat()
                    if (m.zemin != 0) {
                        val pay = m.boyut * g * 0.25f
                        drawRoundRect(Color(m.zemin), Offset(ox - pay, oy - pay), Size(en + 2 * pay, yer.size.height + 2 * pay),
                            androidx.compose.ui.geometry.CornerRadius(pay, pay))
                    }
                    drawText(yer, topLeft = Offset(ox, oy))
                    if (ayar.arac == NotAraci.METIN) {   // kutu ve genişlik tutamacı
                        drawRect(Color(0x55EF6C00), Offset(ox, oy), Size(en, yer.size.height.toFloat()), style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
                        drawCircle(Color(0xFFEF6C00), 9f, Offset(ox + en, oy + yer.size.height / 2f))
                    }
                }
                is Nesne.Resim -> {
                    val w = resimBoyu?.takeIf { it.first == i }?.second ?: n.genislik
                    val h = w * n.oran
                    drawImage(bitmap(n), dstOffset = androidx.compose.ui.unit.IntOffset(ox.toInt(), oy.toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize((w * g).toInt(), (h * g).toInt()),
                        filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
                    if (ayar.arac == NotAraci.RESIM) {   // seçili düzenleme: çerçeve ve sağ alt köşe tutamacı
                        drawRect(Color(0xFFFF9800), Offset(ox, oy), Size(w * g, h * g), style = Stroke(3f))
                        drawCircle(Color(0xFFFF9800), 9f, Offset(ox + w * g, oy + h * g))
                    }
                }
            }
        }
        liste.forEachIndexed { i, v ->
            if (i in secili && tasima != null) return@forEachIndexed
            vurusCiz(v, soluk = i in silinecek)
        }
        if (secili.isNotEmpty()) {
            val t = tasima ?: Offset.Zero
            liste.forEachIndexed { i, v -> if (i in secili && tasima != null) {
                vurusCiz(NotDurumu.tasi(listOf(v), setOf(0), t.x, t.y)[0])
            } }
            val b = kutu(liste, secili)
            if (b != null) drawRect(Color(0xFFFF9800), Offset((b[0] + t.x) * g - 8f, (b[1] + t.y) * g - 8f),
                Size((b[2] - b[0]) * g + 16f, (b[3] - b[1]) * g + 16f), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))))
        }
        canli.forEach { vurusCiz(it) }
        silgiImleci?.let { drawCircle(Color(0x66000000), ayar.silgiYaricap * g, Offset(it.x * g, it.y * g), style = Stroke(2.5f)) }
        if (kement.size > 1) drawPath(Path().apply { moveTo(kement[0].x * g, kement[0].y * g); kement.drop(1).forEach { lineTo(it.x * g, it.y * g) } },
            Color(0xFFFF9800), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
        if (cizgiLazer.size > 1) lazerCizgisiCiz(cizgiLazer, g)
        lazer.forEachIndexed { i, o -> lazerNoktasiCiz(Offset(o.x * g, o.y * g), if (i == lazer.lastIndex) 9f else 5f, (i + 1) / lazer.size.toFloat()) }
        if (surum < 0) return@Canvas
    }
}

/** Seçili vuruşların sınırı: minX, minY, maxX, maxY (normalleştirilmiş). */
private fun kutu(liste: List<Vurus>, secim: Set<Int>): FloatArray? {
    var a = Float.MAX_VALUE; var b = Float.MAX_VALUE; var c = -Float.MAX_VALUE; var d = -Float.MAX_VALUE; var var1 = false
    secim.forEach { i -> liste.getOrNull(i)?.let { v -> for (k in 0 until v.nokta) { var1 = true
        a = minOf(a, v.x[k]); c = maxOf(c, v.x[k]); b = minOf(b, v.y[k]); d = maxOf(d, v.y[k]) } } }
    return if (var1) floatArrayOf(a, b, c, d) else null
}

@Composable
fun RenkNoktasi(renk: Int, secili: Boolean, onTikla: () -> Unit) {
    Box(Modifier.padding(4.dp).size(30.dp).clip(CircleShape).background(Color(renk))
        .border(if (secili) 3.dp else 1.dp, if (secili) Color(0xFFFF9800) else Color.Gray, CircleShape).clickable(onClick = onTikla))
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AracAyarlari(ayar: NotAyari, renkler: List<Int>, kalinlikGoster: Boolean = true) {
    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp).width(260.dp)) {
        if (kalinlikGoster) {
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                androidx.compose.material3.Slider(value = ayar.kalinlik, onValueChange = { ayar.kalinlik = it },
                    valueRange = NotAyari.EN_INCE..NotAyari.EN_KALIN, modifier = Modifier.weight(1f))
                Box(Modifier.padding(start = 8.dp).size(28.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    val d = (4 + (ayar.kalinlik - NotAyari.EN_INCE) / (NotAyari.EN_KALIN - NotAyari.EN_INCE) * 20).dp
                    Box(Modifier.size(d).clip(CircleShape).background(Color(ayar.renk)))
                }
            }
        }
        androidx.compose.foundation.layout.FlowRow { renkler.forEach { r -> RenkNoktasi(r, ayar.renk == r) { ayar.renk = r } } }
    }
}

@Composable
private fun SimgeDugmesi(simge: androidx.compose.ui.graphics.vector.ImageVector, ad: String, secili: Boolean = false, etkin: Boolean = true, renk: Int? = null, onTikla: () -> Unit) {
    val cs = androidx.compose.material3.MaterialTheme.colorScheme
    Box(Modifier.size(44.dp).clip(CircleShape).background(if (secili) cs.primaryContainer else Color.Transparent)
        .clickable(enabled = etkin, onClick = onTikla), contentAlignment = androidx.compose.ui.Alignment.Center) {
        androidx.compose.material3.Icon(simge, ad, tint = if (!etkin) cs.onSurface.copy(alpha = 0.3f) else if (secili) cs.onPrimaryContainer else cs.onSurface)
        if (renk != null) Box(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = 3.dp).size(18.dp, 4.dp).clip(CircleShape).background(Color(renk)))
    }
}

/**
 * Notein tarzı yüzen araç çubuğu: yalnız simgeler; seçili araca yeniden dokununca ayar paleti açılır
 * (kalem: tür, kalınlık, renk; fosforlu: kalınlık, renk; silgi: tür; şekil: şekil, kalınlık, renk).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NotCubugu(ayar: NotAyari, durum: NotDurumu, kaydet: () -> Unit, onSifirla: () -> Unit, modifier: Modifier = Modifier, onResimEkle: (() -> Unit)? = null) {
    @Suppress("UNUSED_EXPRESSION") durum.surum
    val cs = androidx.compose.material3.MaterialTheme.colorScheme
    var acik by remember { mutableStateOf<String?>(null) }
    fun grup(a: NotAraci) = when (a) {
        NotAraci.KALEM, NotAraci.DOLMA -> "kalem"; NotAraci.FOSFORLU -> "fosfor"; NotAraci.SILGI, NotAraci.ALAN_SILGI, NotAraci.KEMENT_SILGI -> "silgi"
        NotAraci.KEMENT -> "kement"; NotAraci.LAZER, NotAraci.CIZGI_LAZER -> "lazer"; NotAraci.METIN -> "metin"; NotAraci.SORU_SEC -> "soru"; NotAraci.RESIM -> "resim"; else -> "sekil"
    }
    fun sec(g: String, varsayilan: NotAraci) {
        if (grup(ayar.arac) == g) acik = if (acik == g) null else g
        else { ayar.arac = varsayilan; acik = null }
    }
    androidx.compose.material3.Surface(modifier, shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        color = cs.surface.copy(alpha = 0.96f), shadowElevation = 8.dp, tonalElevation = 2.dp) {
        androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            SimgeDugmesi(Icons.Outlined.Undo, "Geri al", etkin = durum.geriAlinabilir) { durum.geriAl(); ayar.secimiTemizle(); kaydet() }
            SimgeDugmesi(Icons.Outlined.Redo, "Yinele", etkin = durum.yinelenebilir) { durum.yinele(); ayar.secimiTemizle(); kaydet() }
            Box(Modifier.padding(horizontal = 6.dp).size(1.dp, 28.dp).background(cs.outlineVariant))
            Box {
                SimgeDugmesi(Icons.Outlined.Edit, "Kalem", grup(ayar.arac) == "kalem", renk = ayar.kalemRengi) { sec("kalem", NotAraci.KALEM) }
                androidx.compose.material3.DropdownMenu(expanded = acik == "kalem", onDismissRequest = { acik = null }) {
                    androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 10.dp)) {
                        androidx.compose.material3.FilterChip(selected = ayar.arac == NotAraci.KALEM, onClick = { ayar.arac = NotAraci.KALEM },
                            label = { androidx.compose.material3.Text("Tükenmez") })
                        Box(Modifier.size(8.dp))
                        androidx.compose.material3.FilterChip(selected = ayar.arac == NotAraci.DOLMA, onClick = { ayar.arac = NotAraci.DOLMA },
                            label = { androidx.compose.material3.Text("Dolma kalem") })
                    }
                    AracAyarlari(ayar, NotAyari.RENKLER)
                    androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.Text("Şekilleri düzelt", Modifier.weight(1f))
                        androidx.compose.material3.Switch(checked = ayar.otomatikDuzelt, onCheckedChange = { ayar.otomatikDuzelt = it })
                    }
                }
            }
            Box {
                SimgeDugmesi(Icons.Outlined.Highlight, "Fosforlu kalem", grup(ayar.arac) == "fosfor", renk = ayar.fosforRengi) { sec("fosfor", NotAraci.FOSFORLU) }
                androidx.compose.material3.DropdownMenu(expanded = acik == "fosfor", onDismissRequest = { acik = null }) {
                    AracAyarlari(ayar, NotAyari.FOSFORLAR)
                }
            }
            Box {
                SimgeDugmesi(Icons.Outlined.AutoFixNormal, "Silgi", grup(ayar.arac) == "silgi") { sec("silgi", NotAraci.SILGI) }
                androidx.compose.material3.DropdownMenu(expanded = acik == "silgi", onDismissRequest = { acik = null }) {
                    androidx.compose.foundation.layout.FlowRow(Modifier.padding(horizontal = 10.dp).width(280.dp), maxItemsInEachRow = 2) {
                        listOf(NotAraci.SILGI to "Bütün çizgiyi sil", NotAraci.ALAN_SILGI to "Dokunduğun yeri sil", NotAraci.KEMENT_SILGI to "Çevreleyip sil").forEach { (a, aciklama) ->
                            androidx.compose.foundation.layout.Column(Modifier.width(130.dp).padding(end = 6.dp, bottom = 6.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .background(if (ayar.arac == a) cs.primaryContainer else Color.Transparent)
                                .clickable { ayar.arac = a }.padding(8.dp)) {
                                androidx.compose.material3.Text(a.etiket, style = androidx.compose.material3.MaterialTheme.typography.titleSmall)
                                androidx.compose.material3.Text(aciklama, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.Text("Silgi boyutu", Modifier.padding(end = 8.dp), style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
                        androidx.compose.material3.Slider(value = ayar.silgiYaricap, onValueChange = { ayar.silgiYaricap = it },
                            valueRange = 0.004f..0.04f, modifier = Modifier.width(150.dp))
                    }
                    androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.Text("Yalnız fosforluyu sil", Modifier.weight(1f))
                        androidx.compose.material3.Switch(checked = ayar.yalnizFosforlu, onCheckedChange = { ayar.yalnizFosforlu = it })
                    }
                }
            }
            SimgeDugmesi(Icons.Outlined.Gesture, "Kement (seç ve taşı)", grup(ayar.arac) == "kement") { sec("kement", NotAraci.KEMENT) }
            Box {
                SimgeDugmesi(Icons.Outlined.Category, "Şekiller", grup(ayar.arac) == "sekil") { sec("sekil", NotAraci.CIZGI) }
                androidx.compose.material3.DropdownMenu(expanded = acik == "sekil", onDismissRequest = { acik = null }) {
                    androidx.compose.foundation.layout.FlowRow(Modifier.padding(horizontal = 8.dp).width(300.dp), maxItemsInEachRow = 4) {
                        listOf(
                            NotAraci.CIZGI to Icons.Outlined.HorizontalRule, NotAraci.OK to Icons.Outlined.ArrowRightAlt,
                            NotAraci.CIFT_OK to Icons.Outlined.SwapHoriz,
                            NotAraci.DIKDORTGEN to Icons.Outlined.CropSquare, NotAraci.ELIPS to Icons.Outlined.PanoramaFishEye,
                            NotAraci.DAIRE to Icons.Outlined.RadioButtonUnchecked, NotAraci.UCGEN to Icons.Outlined.ChangeHistory,
                            NotAraci.DIK_UCGEN to Icons.Outlined.Landscape, NotAraci.KOORDINAT to Icons.Outlined.Timeline,
                            NotAraci.KOORDINAT_IZGARA to Icons.Outlined.GridOn,
                            NotAraci.SAYI_DOGRUSU to Icons.Outlined.Straighten, NotAraci.IZGARA to Icons.Outlined.GridOn,
                        ).forEach { (a, simge) ->
                            androidx.compose.foundation.layout.Column(Modifier.width(70.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .background(if (ayar.arac == a) cs.primaryContainer else Color.Transparent).clickable { ayar.arac = a }.padding(vertical = 6.dp),
                                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                androidx.compose.material3.Icon(simge, a.etiket)
                                androidx.compose.material3.Text(a.etiket, style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                    androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.Text("Kesikli çizgi", Modifier.weight(1f))
                        androidx.compose.material3.Switch(checked = ayar.kesikli, onCheckedChange = { ayar.kesikli = it })
                    }
                    AracAyarlari(ayar, NotAyari.RENKLER)
                }
            }
            SimgeDugmesi(Icons.Outlined.TextFields, "Metin kutusu", ayar.arac == NotAraci.METIN, renk = ayar.kalemRengi) { ayar.arac = NotAraci.METIN; acik = null }
            SimgeDugmesi(Icons.Outlined.Image, "Resim ekle", ayar.arac == NotAraci.RESIM) { ayar.arac = NotAraci.RESIM; acik = null; onResimEkle?.invoke() }
            SimgeDugmesi(Icons.Outlined.CropFree, "Soru seç (çözüm penceresi)", ayar.arac == NotAraci.SORU_SEC) { ayar.arac = NotAraci.SORU_SEC; acik = null }
            Box {
                SimgeDugmesi(Icons.Outlined.TouchApp, "Lazer işaretçi", grup(ayar.arac) == "lazer") { sec("lazer", NotAraci.LAZER) }
                androidx.compose.material3.DropdownMenu(expanded = acik == "lazer", onDismissRequest = { acik = null }) {
                    androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 10.dp)) {
                        androidx.compose.material3.FilterChip(selected = ayar.arac == NotAraci.LAZER, onClick = { ayar.arac = NotAraci.LAZER },
                            label = { androidx.compose.material3.Text("Nokta") })
                        Box(Modifier.size(8.dp))
                        androidx.compose.material3.FilterChip(selected = ayar.arac == NotAraci.CIZGI_LAZER, onClick = { ayar.arac = NotAraci.CIZGI_LAZER },
                            label = { androidx.compose.material3.Text("Çizgi") })
                    }
                    if (ayar.arac == NotAraci.CIZGI_LAZER) androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.Text("Görünme süresi", Modifier.padding(end = 8.dp), style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
                        listOf(1, 3).forEach { sn ->
                            androidx.compose.material3.FilterChip(selected = ayar.lazerSuresi == sn, onClick = { ayar.lazerSuresi = sn },
                                label = { androidx.compose.material3.Text("$sn sn") }, modifier = Modifier.padding(end = 6.dp))
                        }
                    }
                }
            }
            Box(Modifier.padding(horizontal = 6.dp).size(1.dp, 28.dp).background(cs.outlineVariant))
            if (ayar.secim.isNotEmpty()) SimgeDugmesi(Icons.Outlined.Delete, "Seçiliyi sil") {
                durum.sil(ayar.secimSayfa, ayar.secim); ayar.secimiTemizle(); kaydet()
            }
            Box {
                SimgeDugmesi(Icons.Outlined.MoreVert, "Diğer") { acik = if (acik == "daha") null else "daha" }
                androidx.compose.material3.DropdownMenu(expanded = acik == "daha", onDismissRequest = { acik = null }) {
                    androidx.compose.material3.DropdownMenuItem(text = { androidx.compose.material3.Text("Bu kâğıdın notlarını sil") },
                        enabled = !durum.bos, onClick = { acik = null; onSifirla() })
                }
            }
        }
    }
}

/** Metin kutusunun yerleşimi: kalın/eğik, [Nesne.Metin.genislik] varsa o genişlikte satır kaydırma. */
internal fun metinYerlesimi(olcer: androidx.compose.ui.text.TextMeasurer, n: Nesne.Metin, g: Float, yogunluk: androidx.compose.ui.unit.Density): androidx.compose.ui.text.TextLayoutResult =
    olcer.measure(
        androidx.compose.ui.text.AnnotatedString(n.metin),
        androidx.compose.ui.text.TextStyle(
            color = Color(n.renk), fontSize = with(yogunluk) { (n.boyut * g).toSp() },
            fontWeight = if (n.kalin) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal,
            fontStyle = if (n.egik) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
        ),
        constraints = if (n.genislik > 0f) androidx.compose.ui.unit.Constraints(maxWidth = (n.genislik * g).toInt().coerceAtLeast(1)) else androidx.compose.ui.unit.Constraints(),
    )
