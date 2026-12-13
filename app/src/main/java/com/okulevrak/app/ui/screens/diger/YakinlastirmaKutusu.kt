package com.okulevrak.app.ui.screens.diger

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Yakınlaştırma durumu: ölçek (1–[EN_COK]) ve kayma. İçerik sol üst köşeden ölçeklenir;
 * kayma her zaman içeriği görünümün dışına çıkarmayacak biçimde sınırlanır.
 */
class YakinlastirmaDurumu {
    var olcek by mutableFloatStateOf(1f)
        private set
    var kayma by mutableStateOf(Offset.Zero)
        private set
    var gorunum by mutableStateOf(IntSize.Zero)
    var icerik by mutableStateOf(IntSize.Zero)
    internal var fling: Job? = null

    fun sinirla(o: Offset, s: Float = olcek): Offset {
        val gw = gorunum.width.toFloat(); val gh = gorunum.height.toFloat()
        val altX = minOf(0f, gw - icerik.width * s); val altY = minOf(0f, gh - icerik.height * s)
        return Offset(o.x.coerceIn(altX, 0f), o.y.coerceIn(altY, 0f))
    }

    /** [odak] noktası sabit kalacak biçimde ölçeği [carpan] kadar değiştirir, ardından [kaydir] kadar kaydırır. */
    fun donustur(odak: Offset, kaydir: Offset, carpan: Float) {
        val yeni = (olcek * carpan).coerceIn(1f, EN_COK)
        val oran = yeni / olcek
        kayma = sinirla(odak - (odak - kayma) * oran + kaydir, yeni)
        olcek = yeni
    }

    fun ayarla(o: Offset) { kayma = sinirla(o) }
    fun sifirla() { olcek = 1f; kayma = Offset.Zero }

    /** Ölçeği [hedef]e yumuşakça götürür; [odak] (yoksa görünüm ortası) sabit kalır. */
    suspend fun olcegeGit(hedef: Float, odak: Offset = Offset(gorunum.width / 2f, gorunum.height / 2f)) {
        val s0 = olcek; val o0 = kayma
        val h = hedef.coerceIn(1f, EN_COK)
        Animatable(0f).animateTo(1f, tween(260)) {
            val s = s0 + (h - s0) * value
            olcek = s
            kayma = sinirla(odak - (odak - o0) * (s / s0), s)
        }
    }

    /** İçerikte [y] (ölçeksiz piksel) konumunu görünümün üstüne getirir. */
    suspend fun ustuneGit(y: Float) {
        val o0 = kayma
        val hedef = sinirla(Offset(o0.x, -y * olcek))
        Animatable(0f).animateTo(1f, tween(280)) { kayma = Offset(o0.x + (hedef.x - o0.x) * value, o0.y + (hedef.y - o0.y) * value) }
    }

    companion object { const val EN_COK = 6f }
}

/**
 * İki parmakla yakınlaştırma (parmakların ortası sabit), tek parmakla kaydırma ve bırakınca sürtünmeli
 * devam, çift dokunmayla yaklaş/uzaklaş. Kalem olayları işlenmez; çizim katmanına bırakılır.
 */
@Composable
fun YakinlastirmaKutusu(durum: YakinlastirmaDurumu, modifier: Modifier = Modifier, icerik: @Composable () -> Unit) {
    val kapsam = rememberCoroutineScope()
    val yogunluk = LocalDensity.current
    Box(
        modifier.clipToBounds().onSizeChanged { durum.gorunum = it }
            .pointerInput(durum) {
                detectTapGestures(onDoubleTap = { p ->
                    durum.fling?.cancel()
                    kapsam.launch { durum.olcegeGit(if (durum.olcek > 1.05f) 1f else 2.5f, p) }
                })
            }
            .pointerInput(durum) {
                awaitEachGesture {
                    val ilk = awaitFirstDown(requireUnconsumed = false)
                    if (ilk.type != PointerType.Touch) return@awaitEachGesture
                    durum.fling?.cancel()
                    val takip = VelocityTracker()
                    var cokParmak = false
                    do {
                        val ev = awaitPointerEvent()
                        if (ev.changes.any { it.isConsumed }) return@awaitEachGesture   // kalem ya da çocuk işledi
                        if (ev.changes.count { it.pressed } > 1) cokParmak = true
                        val carpan = ev.calculateZoom(); val kaydir = ev.calculatePan()
                        if (carpan != 1f || kaydir != Offset.Zero) {
                            durum.donustur(ev.calculateCentroid(useCurrent = true), kaydir, carpan)
                            ev.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                        ev.changes.firstOrNull()?.let { takip.addPointerInputChange(it) }
                    } while (ev.changes.any { it.pressed })
                    if (!cokParmak) {
                        val v = takip.calculateVelocity()
                        val hiz = Offset(v.x, v.y)
                        if (hiz.getDistance() > 200f) {
                            durum.fling = kapsam.launch {
                                val a = Animatable(durum.kayma, Offset.VectorConverter)
                                a.updateBounds(durum.sinirla(Offset(-1e9f, -1e9f)), Offset.Zero)
                                a.animateDecay(hiz, splineBasedDecay<Offset>(yogunluk)) { durum.ayarla(value) }
                            }
                        }
                    }
                }
            },
    ) {
        Box(Modifier.wrapContentHeight(Alignment.Top, unbounded = true)) {
            Column(
                Modifier.fillMaxWidth().onSizeChanged { durum.icerik = it }.graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = durum.olcek; scaleY = durum.olcek
                    translationX = durum.kayma.x; translationY = durum.kayma.y
                },
            ) { icerik() }
        }
    }
}
