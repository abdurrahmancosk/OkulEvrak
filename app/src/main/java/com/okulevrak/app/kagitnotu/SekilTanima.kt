package com.okulevrak.app.kagitnotu

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Kalemle çizilen kapalı ya da düz vuruşları temiz şekle çevirir (Notein'deki otomatik düzeltme).
 *
 * Tanınan şekiller: düz çizgi, dikdörtgen, daire, elips, üçgen ve dörtgen. Koordinatlar sayfa genişliğine
 * oranlı olduğu için (x ve y aynı birimde) mesafeler her iki eksende de eşit ölçülür.
 * Tanınmayan vuruşlar (serbest yazı, açık eğriler, karalama) olduğu gibi bırakılır: [duzelt] null döner.
 */
object SekilTanima {
    /** Düz çizgi: bütün noktalar uç noktalar arasındaki doğruya bu orandan yakın (sayfa genişliğinin oranı). */
    private const val DOGRU_SAPMA = 0.022f
    /** Kapalı kabul edilmek için: uçların birbirine uzaklığı yolun uzunluğunun bu oranından az olmalı. */
    private const val KAPALI_ORAN = 0.2f
    private const val ASGARI_NOKTA = 8
    private const val ASGARI_UZUNLUK = 0.05f
    private const val ASGARI_BOYUT = 0.04f

    fun duzelt(v: Vurus, grup: Int): Vurus? {
        val n = v.nokta
        if (n < ASGARI_NOKTA) return null
        val xs = v.x.toList(); val ys = v.y.toList()
        val uzunluk = (1 until n).sumOf { dist(xs[it - 1], ys[it - 1], xs[it], ys[it]).toDouble() }.toFloat()
        if (uzunluk < ASGARI_UZUNLUK) return null
        val minX = xs.min(); val maxX = xs.max(); val minY = ys.min(); val maxY = ys.max()
        val w = maxX - minX; val h = maxY - minY
        val uclar = dist(xs[0], ys[0], xs[n - 1], ys[n - 1])

        // 1) Düz çizgi: açık, neredeyse doğru bir vuruş
        if (uclar > 0.8f * uzunluk && (0 until n).maxOf { segmentSapma(xs[it], ys[it], xs[0], ys[0], xs[n - 1], ys[n - 1]) } <= DOGRU_SAPMA) {
            return kur(v, grup, listOf(xs[0] to ys[0], xs[n - 1] to ys[n - 1]), kapali = false)
        }

        // Aşağıdakiler yalnızca kapalı vuruşlar için
        if (uclar > KAPALI_ORAN * uzunluk || w < ASGARI_BOYUT || h < ASGARI_BOYUT) return null

        // 2) Dikdörtgen (eksene paralel): noktalar kenarlara yakın ve her köşenin yakınında nokta var
        val kenar = (0 until n).map { kenarUzaklik(xs[it], ys[it], minX, minY, maxX, maxY) }
        val kose = listOf(minX to minY, maxX to minY, maxX to maxY, minX to maxY)
        val koseleriKapsiyor = kose.all { (kx, ky) -> (0 until n).any { hypot(xs[it] - kx, ys[it] - ky) < 0.12f * min(w, h) + 0.01f } }
        if (kenar.average() < 0.03 && kenar.max() < 0.07f && koseleriKapsiyor) {
            return kur(v, grup, listOf(minX to minY, maxX to minY, maxX to maxY, minX to maxY), kapali = true)
        }

        // 3) Elips / daire: noktalar bounding box'ın içine oturan bir elipse yakın
        val cx = (minX + maxX) / 2; val cy = (minY + maxY) / 2
        val rx = w / 2; val ry = h / 2
        val hata = (0 until n).map { abs(sqrt(((xs[it] - cx) / rx).let { a -> a * a } + ((ys[it] - cy) / ry).let { b -> b * b }) - 1f) }
        if (hata.average() < 0.1 && hata.max() < 0.3f) {
            val daire = w / h in 0.8f..1.25f
            val noktalar = (0 until 48).map { i ->
                val t = 2 * PI * i / 48
                if (daire) {
                    val r = (rx + ry) / 2
                    (cx + r * cos(t).toFloat()) to (cy + r * sin(t).toFloat())
                } else (cx + rx * cos(t).toFloat()) to (cy + ry * sin(t).toFloat())
            }
            return kur(v, grup, noktalar, kapali = true)
        }

        // 4) Üçgen ya da dörtgen (eğik kenarlar): Douglas–Peucker ile köşe sayısı 3 veya 4 ise
        for (eps in listOf(0.025f, 0.035f, 0.05f)) {
            val kose = kosetler(xs, ys, eps)
            if (kose.size == 3 || kose.size == 4) return kur(v, grup, kose, kapali = true)
        }
        return null
    }

    private fun kur(v: Vurus, grup: Int, noktalar: List<Pair<Float, Float>>, kapali: Boolean): Vurus {
        val liste = if (kapali) noktalar + noktalar.first() else noktalar
        return Vurus(v.tur, v.renk, v.kalinlik,
            FloatArray(liste.size) { liste[it].first }, FloatArray(liste.size) { liste[it].second },
            FloatArray(liste.size) { 0.5f }, kesik = false, grup = grup)
    }

    /** Kapalı vuruşun köşeleri: açık polyline gibi sadeleştirilir, son nokta ilkine yakınsa atılır. */
    private fun kosetler(xs: List<Float>, ys: List<Float>, eps: Float): List<Pair<Float, Float>> {
        val nokta = xs.indices.map { xs[it] to ys[it] }
        val tut = BooleanArray(nokta.size); tut[0] = true; tut[nokta.lastIndex] = true
        fun dp(a: Int, b: Int) {
            var enUzak = -1; var enUzakD = 0f
            for (i in a + 1 until b) {
                val d = segmentSapma(nokta[i].first, nokta[i].second, nokta[a].first, nokta[a].second, nokta[b].first, nokta[b].second)
                if (d > enUzakD) { enUzakD = d; enUzak = i }
            }
            if (enUzak >= 0 && enUzakD > eps) { tut[enUzak] = true; dp(a, enUzak); dp(enUzak, b) }
        }
        dp(0, nokta.lastIndex)
        var sec = nokta.indices.filter { tut[it] }.map { nokta[it] }
        if (sec.size > 1 && dist(sec.first().first, sec.first().second, sec.last().first, sec.last().second) < 0.03f) sec = sec.dropLast(1)
        return sec
    }

    private fun dist(ax: Float, ay: Float, bx: Float, by: Float): Float = hypot(bx - ax, by - ay)

    /** Noktanın [a]–[b] doğru parçasına (uç noktaları dahil) uzaklığı. */
    private fun segmentSapma(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = bx - ax; val dy = by - ay
        val k = if (dx == 0f && dy == 0f) 0f else ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)
        val t = k.coerceIn(0f, 1f)
        return dist(px, py, ax + t * dx, ay + t * dy)
    }

    /** Noktanın dikdörtgen KENARINA uzaklığı (içeride ya da dışarıda). */
    private fun kenarUzaklik(px: Float, py: Float, minX: Float, minY: Float, maxX: Float, maxY: Float): Float {
        val icerde = px in minX..maxX && py in minY..maxY
        if (!icerde) {
            val dx = max(max(minX - px, 0f), px - maxX)
            val dy = max(max(minY - py, 0f), py - maxY)
            return hypot(dx, dy)
        }
        return min(min(px - minX, maxX - px), min(py - minY, maxY - py))
    }
}
