package com.okulevrak.app.kagitnotu

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Serbest çizgilerin (tükenmez, dolma kalem) kalem izi: ham kalem noktaları Catmull-Rom eğrisiyle yumuşatılır,
 * basınç ve çizim hızına göre kalınlık değişir, uçlar sivrilir; sonuç tek bir dolu çokgendir (köşesiz, tırtıksız).
 * Saf Kotlin; Compose ve Android tuvali aynı çokgeni çizer.
 */
object Egri {
    /** [alt], [katsayi]: kalınlık = taban × (alt + katsayi × basınç). [sivri]: uç sivriliği (0: yok). [hiz]: hızla incelme (0: yok). */
    class Kalem(val alt: Float, val katsayi: Float, val sivri: Float, val hiz: Float)

    val TUKENMEZ = Kalem(0.8f, 0.4f, 0f, 0f)
    val DOLMA = Kalem(0.25f, 1.55f, 1f, 1f)

    fun kalem(tur: VurusTuru) = if (tur == VurusTuru.DOLMA) DOLMA else TUKENMEZ

    /** Vuruşun dolu çokgeni (x0, y0, x1, y1, … px); [g]: çizim alanı genişliği. */
    fun kontur(v: Vurus, g: Float): FloatArray {
        v.onbellek?.let { if (v.onbellekG == g) return it }
        val k = hesapla(v, g, kalem(v.tur))
        v.onbellek = k; v.onbellekG = g
        return k
    }

    internal fun hesapla(v: Vurus, g: Float, kalem: Kalem): FloatArray {
        val taban = v.kalinlik * g
        // Çok yakın noktaları ele
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>(); val ps = ArrayList<Float>(); val ara = ArrayList<Float>()
        for (i in 0 until v.nokta) {
            val x = v.x[i] * g; val y = v.y[i] * g
            if (xs.isNotEmpty()) {
                val d = hypot(x - xs.last(), y - ys.last())
                if (d < 0.35f && i != v.nokta - 1) continue
                if (d < 0.01f) continue
                ara.add(d)
            } else ara.add(0f)
            xs.add(x); ys.add(y); ps.add(v.basinc[i].coerceIn(0f, 1f).let { if (it == 0f) 0.5f else it })
        }
        val m = xs.size
        if (m == 0) return FloatArray(0)
        if (m == 1) return daire(xs[0], ys[0], max(0.4f, taban * (kalem.alt + kalem.katsayi * ps[0]) / 2))

        // Basınç ve aralığı (hız göstergesi) iki yönlü yumuşat
        val pu = yumusat(ps); val hu = yumusat(ara)
        val genislik = FloatArray(m) { i ->
            val hizCarpani = 1f - kalem.hiz * 0.35f * ((hu[i] - 3f) / 18f).coerceIn(0f, 1f)
            max(0.35f, taban * (kalem.alt + kalem.katsayi * pu[i]) * hizCarpani)
        }

        // Catmull-Rom ile sık örnekleme
        val sx = ArrayList<Float>(); val sy = ArrayList<Float>(); val sw = ArrayList<Float>()
        for (i in 0 until m - 1) {
            val x0 = xs[max(i - 1, 0)]; val y0 = ys[max(i - 1, 0)]
            val x1 = xs[i]; val y1 = ys[i]; val x2 = xs[i + 1]; val y2 = ys[i + 1]
            val x3 = xs[min(i + 2, m - 1)]; val y3 = ys[min(i + 2, m - 1)]
            val adim = ceil(hypot(x2 - x1, y2 - y1) / 1.5f).toInt().coerceIn(1, 16)
            for (s in 0 until adim) {
                val t = s / adim.toFloat()
                sx.add(cr(x0, x1, x2, x3, t)); sy.add(cr(y0, y1, y2, y3, t))
                val u = t * t * (3 - 2 * t)
                sw.add(genislik[i] + (genislik[i + 1] - genislik[i]) * u)
            }
        }
        sx.add(xs.last()); sy.add(ys.last()); sw.add(genislik.last())

        // Uçları sivrilt
        val n = sx.size
        if (kalem.sivri > 0f) {
            val cum = FloatArray(n)
            for (i in 1 until n) cum[i] = cum[i - 1] + hypot(sx[i] - sx[i - 1], sy[i] - sy[i - 1])
            val toplam = cum[n - 1]
            val sivriUzun = min(toplam * 0.4f, taban * 5f * kalem.sivri).coerceAtLeast(0.01f)
            for (i in 0 until n) {
                val f = (min(cum[i], toplam - cum[i]) / sivriUzun).coerceIn(0f, 1f)
                sw[i] = max(0.35f, sw[i] * (0.22f + 0.78f * f * f * (3 - 2 * f)))
            }
        }

        // Çokgen: sol kenar ileri, uç yuvarlağı, sağ kenar geri, baş yuvarlağı
        val tx = FloatArray(n); val ty = FloatArray(n)
        for (i in 0 until n) {
            val a = max(i - 1, 0); val b = min(i + 1, n - 1)
            val dx = sx[b] - sx[a]; val dy = sy[b] - sy[a]
            val l = hypot(dx, dy).coerceAtLeast(1e-6f)
            tx[i] = dx / l; ty[i] = dy / l
        }
        val cikis = ArrayList<Float>(n * 4 + 40)
        for (i in 0 until n) { cikis.add(sx[i] - ty[i] * sw[i] / 2); cikis.add(sy[i] + tx[i] * sw[i] / 2) }
        yuvarlak(cikis, sx[n - 1], sy[n - 1], sw[n - 1] / 2, atan2(ty[n - 1], tx[n - 1]) + (PI / 2).toFloat(), -1)
        for (i in n - 1 downTo 0) { cikis.add(sx[i] + ty[i] * sw[i] / 2); cikis.add(sy[i] - tx[i] * sw[i] / 2) }
        yuvarlak(cikis, sx[0], sy[0], sw[0] / 2, atan2(ty[0], tx[0]) - (PI / 2).toFloat(), -1)
        return cikis.toFloatArray()
    }

    /** [bas] açısından başlayıp yarım tur ([yon] -1: azalan açı) yay noktaları ekler. */
    private fun yuvarlak(c: ArrayList<Float>, cx: Float, cy: Float, r: Float, bas: Float, yon: Int) {
        for (k in 1..5) {
            val a = bas + yon * (PI.toFloat() * k / 6f)
            c.add(cx + r * cos(a)); c.add(cy + r * sin(a))
        }
    }

    private fun daire(cx: Float, cy: Float, r: Float): FloatArray =
        FloatArray(32) { i -> val a = (i / 2) * 2 * PI.toFloat() / 16f; if (i % 2 == 0) cx + r * cos(a) else cy + r * sin(a) }

    private fun cr(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
        val t2 = t * t; val t3 = t2 * t
        return 0.5f * (2 * p1 + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3)
    }

    private fun yumusat(d: List<Float>): FloatArray {
        val n = d.size
        val ileri = FloatArray(n); val geri = FloatArray(n)
        ileri[0] = d[0]; for (i in 1 until n) ileri[i] = ileri[i - 1] + 0.4f * (d[i] - ileri[i - 1])
        geri[n - 1] = d[n - 1]; for (i in n - 2 downTo 0) geri[i] = geri[i + 1] + 0.4f * (d[i] - geri[i + 1])
        return FloatArray(n) { (ileri[it] + geri[it]) / 2 }
    }
}
