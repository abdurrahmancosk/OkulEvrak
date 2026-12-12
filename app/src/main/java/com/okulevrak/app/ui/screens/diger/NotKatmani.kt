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
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.AutoFixNormal
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.okulevrak.app.kagitnotu.NotDurumu
import com.okulevrak.app.kagitnotu.Vurus
import com.okulevrak.app.kagitnotu.VurusTuru
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class NotAraci(val etiket: String) {
    KALEM("Tükenmez"), DOLMA("Dolma kalem"), FOSFORLU("Fosforlu"),
    SILGI("Silgi"), ALAN_SILGI("Alan silgisi"), KEMENT("Kement"),
    CIZGI("Düz çizgi"), DIKDORTGEN("Dikdörtgen"), ELIPS("Elips"), OK("Ok"), LAZER("Lazer"),
}

/** Kalem ayarları: araç, renk, kalınlık ve kement seçimi. */
class NotAyari {
    var arac by mutableStateOf(NotAraci.KALEM)
    private var kalemRenk by mutableIntStateOf(RENKLER[1])
    private var kalemKalinlik by mutableFloatStateOf(0.004f)
    private var fosforRenk by mutableIntStateOf(FOSFORLAR[0])
    private var fosforKalinlik by mutableFloatStateOf(0.004f)
    var renk: Int
        get() = if (arac == NotAraci.FOSFORLU) fosforRenk else kalemRenk
        set(v) { if (arac == NotAraci.FOSFORLU) fosforRenk = v else kalemRenk = v }
    var kalinlik: Float
        get() = if (arac == NotAraci.FOSFORLU) fosforKalinlik else kalemKalinlik
        set(v) { if (arac == NotAraci.FOSFORLU) fosforKalinlik = v else kalemKalinlik = v }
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

private fun DrawScope.vurusCiz(v: Vurus, soluk: Boolean = false) {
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
    if (v.nokta == 1) { drawCircle(renk.copy(alpha = a), v.kalinlik * g / 2, Offset(v.x[0] * g, v.y[0] * g)); return }
    val (alt, katsayi) = if (v.tur == VurusTuru.DOLMA) 0.25f to 1.5f else 0.8f to 0.4f
    for (i in 0 until v.nokta - 1) {
        val p = ((v.basinc[i] + v.basinc[i + 1]) / 2).coerceIn(0f, 1f)
        drawLine(renk.copy(alpha = a), Offset(v.x[i] * g, v.y[i] * g), Offset(v.x[i + 1] * g, v.y[i + 1] * g),
            strokeWidth = v.kalinlik * g * (alt + katsayi * p), cap = StrokeCap.Round)
    }
}

/** (a→b) sürüklemesinden şeklin çokgen noktaları (normalleştirilmiş). */
private fun sekilNoktalari(arac: NotAraci, a: Offset, b: Offset): List<Offset> = when (arac) {
    NotAraci.DIKDORTGEN -> listOf(a, Offset(b.x, a.y), b, Offset(a.x, b.y), a)
    NotAraci.ELIPS -> {
        val cx = (a.x + b.x) / 2; val cy = (a.y + b.y) / 2; val rx = abs(b.x - a.x) / 2; val ry = abs(b.y - a.y) / 2
        List(49) { i -> val t = i * 2 * Math.PI / 48; Offset(cx + rx * cos(t).toFloat(), cy + ry * sin(t).toFloat()) }
    }
    NotAraci.OK -> {
        val ang = atan2(b.y - a.y, b.x - a.x); val boy = 0.025f
        fun uc(d: Double) = Offset(b.x - boy * cos(ang + d).toFloat(), b.y - boy * sin(ang + d).toFloat())
        listOf(a, b, uc(0.45), b, uc(-0.45))
    }
    else -> listOf(a, b)
}

/**
 * Bir sayfanın üstüne oturan not katmanı. Yalnızca kalem (ve fare/silgi ucu) çizer; parmak olayları
 * tüketilmez, böylece sayfa parmakla kaydırılır ve yakınlaştırılır (avuç içi çizmez).
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun NotKatmani(sayfa: Int, durum: NotDurumu, ayar: NotAyari, onDegisti: () -> Unit, modifier: Modifier = Modifier) {
    var canli by remember(sayfa) { mutableStateOf<Vurus?>(null) }
    var silinecek by remember(sayfa) { mutableStateOf<Set<Int>>(emptySet()) }
    var silOnizleme by remember(sayfa) { mutableStateOf<List<Vurus>?>(null) }
    var kement by remember(sayfa) { mutableStateOf<List<Offset>>(emptyList()) }
    var tasima by remember(sayfa) { mutableStateOf<Offset?>(null) }
    var lazer by remember(sayfa) { mutableStateOf<List<Offset>>(emptyList()) }
    Canvas(
        modifier.fillMaxSize().pointerInput(sayfa, durum) {
            awaitEachGesture {
                val ilk = awaitFirstDown(requireUnconsumed = false)
                if (ilk.type == PointerType.Touch) return@awaitEachGesture
                ilk.consume()
                val g = size.width.toFloat()
                val arac = if (ilk.type == PointerType.Eraser) NotAraci.SILGI else ayar.arac
                val ilkN = Offset(ilk.position.x / g, ilk.position.y / g)
                val xs = ArrayList<Float>(); val ys = ArrayList<Float>(); val ps = ArrayList<Float>()
                var sil = emptySet<Int>()
                var calisan: List<Vurus> = durum.vuruslar(sayfa)
                val secimBox = if (ayar.secimSayfa == sayfa) kutu(durum.vuruslar(sayfa), ayar.secim) else null
                val tasiyor = arac == NotAraci.KEMENT && secimBox != null &&
                    ilkN.x in secimBox[0] - 0.015f..secimBox[2] + 0.015f && ilkN.y in secimBox[1] - 0.015f..secimBox[3] + 0.015f
                if (arac == NotAraci.KEMENT && !tasiyor) ayar.secimiTemizle()
                var tur = if (arac == NotAraci.FOSFORLU) VurusTuru.FOSFORLU else if (arac == NotAraci.DOLMA) VurusTuru.DOLMA else VurusTuru.KALEM

                fun hareket(o: Offset, p: Float) {
                    val n = Offset(o.x / g, o.y / g)
                    when (arac) {
                        NotAraci.SILGI -> { sil = sil + durum.silgiVurusu(sayfa, n.x, n.y, 0.012f); silinecek = sil }
                        NotAraci.ALAN_SILGI -> { calisan = NotDurumu.alanSil(calisan, n.x, n.y, 0.012f); silOnizleme = calisan }
                        NotAraci.KEMENT -> if (tasiyor) tasima = Offset(n.x - ilkN.x, n.y - ilkN.y) else kement = kement + n
                        NotAraci.LAZER -> lazer = (lazer + n).takeLast(25)
                        NotAraci.CIZGI, NotAraci.DIKDORTGEN, NotAraci.ELIPS, NotAraci.OK -> {
                            val nk = sekilNoktalari(arac, ilkN, n)
                            canli = Vurus(VurusTuru.KALEM, ayar.renk, ayar.kalinlik, FloatArray(nk.size) { nk[it].x }, FloatArray(nk.size) { nk[it].y }, FloatArray(nk.size) { 0.5f })
                        }
                        else -> {
                            xs.add(n.x); ys.add(n.y); ps.add(if (p <= 0f) 0.5f else p.coerceIn(0f, 1f))
                            canli = Vurus(tur, ayar.renk, ayar.kalinlik, xs.toFloatArray(), ys.toFloatArray(), ps.toFloatArray())
                        }
                    }
                }
                hareket(ilk.position, ilk.pressure)
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull { it.id == ilk.id } ?: break
                    if (!c.pressed) { c.consume(); break }
                    c.historical.forEach { hareket(it.position, c.pressure) }
                    hareket(c.position, c.pressure)
                    c.consume()
                }
                when (arac) {
                    NotAraci.SILGI -> { durum.sil(sayfa, sil); silinecek = emptySet() }
                    NotAraci.ALAN_SILGI -> { if (calisan !== durum.vuruslar(sayfa)) durum.topluDegistir(sayfa, calisan); silOnizleme = null }
                    NotAraci.KEMENT -> if (tasiyor) {
                        tasima?.let { durum.topluDegistir(sayfa, NotDurumu.tasi(durum.vuruslar(sayfa), ayar.secim, it.x, it.y)) }
                        tasima = null
                    } else {
                        val s = NotDurumu.kementSec(durum.vuruslar(sayfa), FloatArray(kement.size) { kement[it].x }, FloatArray(kement.size) { kement[it].y })
                        ayar.secim = s; ayar.secimSayfa = if (s.isEmpty()) -1 else sayfa
                        kement = emptyList()
                    }
                    NotAraci.LAZER -> lazer = emptyList()
                    else -> canli?.let { durum.ekle(sayfa, it) }
                }
                canli = null
                onDegisti()
            }
        },
    ) {
        val surum = durum.surum   // geri al/silme/ekleme sonrası yeniden çizim
        val liste = silOnizleme ?: durum.vuruslar(sayfa)
        val secili = if (ayar.secimSayfa == sayfa) ayar.secim else emptySet()
        val g = size.width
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
        canli?.let { vurusCiz(it) }
        if (kement.size > 1) drawPath(Path().apply { moveTo(kement[0].x * g, kement[0].y * g); kement.drop(1).forEach { lineTo(it.x * g, it.y * g) } },
            Color(0xFFFF9800), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
        lazer.forEachIndexed { i, o -> drawCircle(Color.Red.copy(alpha = (i + 1) / lazer.size.toFloat() * 0.7f), if (i == lazer.lastIndex) 16f else 7f, Offset(o.x * g, o.y * g)) }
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
private fun SimgeDugmesi(simge: androidx.compose.ui.graphics.vector.ImageVector, ad: String, secili: Boolean = false, etkin: Boolean = true, onTikla: () -> Unit) {
    val cs = androidx.compose.material3.MaterialTheme.colorScheme
    Box(Modifier.size(44.dp).clip(CircleShape).background(if (secili) cs.primaryContainer else Color.Transparent)
        .clickable(enabled = etkin, onClick = onTikla), contentAlignment = androidx.compose.ui.Alignment.Center) {
        androidx.compose.material3.Icon(simge, ad, tint = if (!etkin) cs.onSurface.copy(alpha = 0.3f) else if (secili) cs.onPrimaryContainer else cs.onSurface)
    }
}

/**
 * Notein tarzı yüzen araç çubuğu: yalnız simgeler; seçili araca yeniden dokununca ayar paleti açılır
 * (kalem: tür, kalınlık, renk; fosforlu: kalınlık, renk; silgi: tür; şekil: şekil, kalınlık, renk).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NotCubugu(ayar: NotAyari, durum: NotDurumu, kaydet: () -> Unit, onSifirla: () -> Unit, modifier: Modifier = Modifier) {
    @Suppress("UNUSED_EXPRESSION") durum.surum
    val cs = androidx.compose.material3.MaterialTheme.colorScheme
    var acik by remember { mutableStateOf<String?>(null) }
    fun grup(a: NotAraci) = when (a) {
        NotAraci.KALEM, NotAraci.DOLMA -> "kalem"; NotAraci.FOSFORLU -> "fosfor"; NotAraci.SILGI, NotAraci.ALAN_SILGI -> "silgi"
        NotAraci.KEMENT -> "kement"; NotAraci.LAZER -> "lazer"; else -> "sekil"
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
                SimgeDugmesi(Icons.Outlined.Edit, "Kalem", grup(ayar.arac) == "kalem") { sec("kalem", NotAraci.KALEM) }
                androidx.compose.material3.DropdownMenu(expanded = acik == "kalem", onDismissRequest = { acik = null }) {
                    androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 10.dp)) {
                        androidx.compose.material3.FilterChip(selected = ayar.arac == NotAraci.KALEM, onClick = { ayar.arac = NotAraci.KALEM },
                            label = { androidx.compose.material3.Text("Tükenmez") })
                        Box(Modifier.size(8.dp))
                        androidx.compose.material3.FilterChip(selected = ayar.arac == NotAraci.DOLMA, onClick = { ayar.arac = NotAraci.DOLMA },
                            label = { androidx.compose.material3.Text("Dolma kalem") })
                    }
                    AracAyarlari(ayar, NotAyari.RENKLER)
                }
            }
            Box {
                SimgeDugmesi(Icons.Outlined.Highlight, "Fosforlu kalem", grup(ayar.arac) == "fosfor") { sec("fosfor", NotAraci.FOSFORLU) }
                androidx.compose.material3.DropdownMenu(expanded = acik == "fosfor", onDismissRequest = { acik = null }) {
                    AracAyarlari(ayar, NotAyari.FOSFORLAR)
                }
            }
            Box {
                SimgeDugmesi(Icons.Outlined.AutoFixNormal, "Silgi", grup(ayar.arac) == "silgi") { sec("silgi", NotAraci.SILGI) }
                androidx.compose.material3.DropdownMenu(expanded = acik == "silgi", onDismissRequest = { acik = null }) {
                    androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 10.dp)) {
                        androidx.compose.material3.FilterChip(selected = ayar.arac == NotAraci.SILGI, onClick = { ayar.arac = NotAraci.SILGI },
                            label = { androidx.compose.material3.Text("Çizgi silgisi") })
                        Box(Modifier.size(8.dp))
                        androidx.compose.material3.FilterChip(selected = ayar.arac == NotAraci.ALAN_SILGI, onClick = { ayar.arac = NotAraci.ALAN_SILGI },
                            label = { androidx.compose.material3.Text("Alan silgisi") })
                    }
                }
            }
            SimgeDugmesi(Icons.Outlined.Gesture, "Kement (seç ve taşı)", grup(ayar.arac) == "kement") { sec("kement", NotAraci.KEMENT) }
            Box {
                SimgeDugmesi(Icons.Outlined.Category, "Şekiller", grup(ayar.arac) == "sekil") { sec("sekil", NotAraci.CIZGI) }
                androidx.compose.material3.DropdownMenu(expanded = acik == "sekil", onDismissRequest = { acik = null }) {
                    androidx.compose.foundation.layout.FlowRow(Modifier.padding(horizontal = 10.dp).width(260.dp)) {
                        listOf(NotAraci.CIZGI, NotAraci.DIKDORTGEN, NotAraci.ELIPS, NotAraci.OK).forEach { a ->
                            androidx.compose.material3.FilterChip(selected = ayar.arac == a, onClick = { ayar.arac = a },
                                label = { androidx.compose.material3.Text(a.etiket) }, modifier = Modifier.padding(end = 6.dp))
                        }
                    }
                    AracAyarlari(ayar, NotAyari.RENKLER)
                }
            }
            SimgeDugmesi(Icons.Outlined.TouchApp, "Lazer işaretçi", grup(ayar.arac) == "lazer") { sec("lazer", NotAraci.LAZER) }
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
