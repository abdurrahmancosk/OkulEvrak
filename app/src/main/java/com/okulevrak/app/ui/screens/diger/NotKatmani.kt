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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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

enum class NotAraci { KALEM, FOSFORLU, SILGI }

/** Kalem ayarları: araç, renk ve kalınlık (sayfa genişliğine oran). */
class NotAyari {
    var arac by mutableStateOf(NotAraci.KALEM)
    var renk by mutableIntStateOf(RENKLER[1])
    var kalinlik by mutableStateOf(KALINLIKLAR[1])

    companion object {
        val RENKLER = listOf(0xFF000000.toInt(), 0xFF1565C0.toInt(), 0xFFC62828.toInt(), 0xFF2E7D32.toInt())
        val KALINLIKLAR = listOf(0.0025f, 0.004f, 0.007f)
    }
}

private fun DrawScope.vurusCiz(v: Vurus, soluk: Boolean = false) {
    val g = size.width
    if (v.nokta == 0) return
    val renk = Color(v.renk)
    if (v.tur == VurusTuru.FOSFORLU) {
        val yol = Path().apply { moveTo(v.x[0] * g, v.y[0] * g); for (i in 1 until v.nokta) lineTo(v.x[i] * g, v.y[i] * g) }
        if (v.nokta == 1) drawCircle(renk.copy(alpha = 0.35f), v.kalinlik * g * 3, Offset(v.x[0] * g, v.y[0] * g))
        else drawPath(yol, renk.copy(alpha = if (soluk) 0.15f else 0.35f), style = Stroke(v.kalinlik * g * 6, cap = StrokeCap.Butt, join = StrokeJoin.Round))
        return
    }
    val a = if (soluk) 0.25f else 1f
    if (v.nokta == 1) { drawCircle(renk.copy(alpha = a), v.kalinlik * g / 2, Offset(v.x[0] * g, v.y[0] * g)); return }
    for (i in 0 until v.nokta - 1) {
        val p = (v.basinc[i] + v.basinc[i + 1]) / 2
        drawLine(renk.copy(alpha = a), Offset(v.x[i] * g, v.y[i] * g), Offset(v.x[i + 1] * g, v.y[i + 1] * g),
            strokeWidth = v.kalinlik * g * (0.55f + 0.9f * p.coerceIn(0f, 1f)), cap = StrokeCap.Round)
    }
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
    
    @Suppress("UNUSED_EXPRESSION") durum.surum
    Canvas(
        modifier.fillMaxSize().pointerInput(sayfa, durum) {
            awaitEachGesture {
                val ilk = awaitFirstDown(requireUnconsumed = false)
                if (ilk.type == PointerType.Touch) return@awaitEachGesture
                ilk.consume()
                val silgi = ayar.arac == NotAraci.SILGI || ilk.type == PointerType.Eraser
                val genislik = size.width.toFloat()
                val xs = ArrayList<Float>(); val ys = ArrayList<Float>(); val ps = ArrayList<Float>()
                var sil = emptySet<Int>()
                fun nokta(o: Offset, p: Float) {
                    val nx = o.x / genislik; val ny = o.y / genislik
                    if (silgi) { sil = sil + durum.silgiVurusu(sayfa, nx, ny, 0.012f); silinecek = sil }
                    else {
                        xs.add(nx); ys.add(ny); ps.add(if (p <= 0f) 0.5f else p.coerceIn(0f, 1f))
                        canli = Vurus(if (ayar.arac == NotAraci.FOSFORLU) VurusTuru.FOSFORLU else VurusTuru.KALEM, ayar.renk, ayar.kalinlik,
                            xs.toFloatArray(), ys.toFloatArray(), ps.toFloatArray())
                    }
                }
                nokta(ilk.position, ilk.pressure)
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull { it.id == ilk.id } ?: break
                    if (!c.pressed) { c.consume(); break }
                    c.historical.forEach { nokta(it.position, c.pressure) }
                    nokta(c.position, c.pressure)
                    c.consume()
                }
                if (silgi) { durum.sil(sayfa, sil); silinecek = emptySet() }
                else canli?.let { durum.ekle(sayfa, it) }
                canli = null
                onDegisti()
            }
        },
    ) {
        durum.vuruslar(sayfa).forEachIndexed { i, v -> vurusCiz(v, soluk = i in silinecek) }
        canli?.let { vurusCiz(it) }
    }
}

@Composable
fun RenkNoktasi(renk: Int, secili: Boolean, onTikla: () -> Unit) {
    Box(Modifier.padding(4.dp).size(30.dp).clip(CircleShape).background(Color(renk))
        .border(if (secili) 3.dp else 1.dp, if (secili) Color(0xFFFF9800) else Color.Gray, CircleShape).clickable(onClick = onTikla))
}
