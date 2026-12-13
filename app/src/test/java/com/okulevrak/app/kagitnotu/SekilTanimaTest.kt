package com.okulevrak.app.kagitnotu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class SekilTanimaTest {
    private fun vurus(noktalar: List<Pair<Float, Float>>) = Vurus(
        VurusTuru.KALEM, 0xFF000000.toInt(), 0.002f,
        FloatArray(noktalar.size) { noktalar[it].first }, FloatArray(noktalar.size) { noktalar[it].second },
        FloatArray(noktalar.size) { 0.5f },
    )

    /** İki nokta arasında [k] adım; el titremesi gibi küçük bir sapma eklenir. */
    private fun cizgi(ax: Float, ay: Float, bx: Float, by: Float, k: Int, titre: Float = 0.003f): List<Pair<Float, Float>> =
        (0 until k).map { i ->
            val t = i / (k - 1).toFloat()
            val sapma = if (i % 2 == 0) titre else -titre
            (ax + (bx - ax) * t + sapma) to (ay + (by - ay) * t - sapma)
        }

    @Test
    fun duzCizgiIkiUcaIndirgenir() {
        val v = vurus(cizgi(0.1f, 0.2f, 0.8f, 0.5f, 25))
        val s = SekilTanima.duzelt(v, grup = 7)
        assertNotNull(s)
        assertEquals(2, s!!.nokta)
        assertEquals(7, s.grup)
        assertEquals(0.1f, s.x[0], 0.005f)
        assertEquals(0.8f, s.x[1], 0.005f)
    }

    @Test
    fun dikdortgenKoselerleKapanir() {
        val k = 10
        val nokta = cizgi(0.2f, 0.2f, 0.6f, 0.2f, k) + cizgi(0.6f, 0.2f, 0.6f, 0.5f, k).drop(1) +
            cizgi(0.6f, 0.5f, 0.2f, 0.5f, k).drop(1) + cizgi(0.2f, 0.5f, 0.2f, 0.2f, k).drop(1)
        val s = SekilTanima.duzelt(vurus(nokta), grup = 1)
        assertNotNull(s)
        assertEquals(5, s!!.nokta)
        assertEquals(s.x[0], s.x[4], 0.0001f)
        assertEquals(s.y[0], s.y[4], 0.0001f)
        val sonuc = (0 until 4).map { s.x[it] to s.y[it] }.toSet()
        assertTrue(sonuc.contains(0.2f to 0.2f) || sonuc.any { (x, y) -> hypot(x - 0.2f, y - 0.2f) < 0.01f })
    }

    @Test
    fun daireMerkezVeYaricapiKorur() {
        val nokta = (0..40).map { i ->
            val t = 2 * PI * i / 40
            (0.5 + 0.2 * cos(t)).toFloat() + 0.004f * sin(3 * t).toFloat() to (0.5 + 0.2 * sin(t)).toFloat()
        }
        val s = SekilTanima.duzelt(vurus(nokta), grup = 2)
        assertNotNull(s)
        assertTrue(s!!.nokta > 40)
        for (i in 0 until s.nokta) assertEquals(0.2f, hypot(s.x[i] - 0.5f, s.y[i] - 0.5f), 0.01f)
    }

    @Test
    fun ucgenKoseleriKorunur() {
        val a = 0.2f to 0.6f; val b = 0.6f to 0.6f; val c = 0.4f to 0.2f
        val k = 12
        val nokta = cizgi(a.first, a.second, b.first, b.second, k) + cizgi(b.first, b.second, c.first, c.second, k).drop(1) +
            cizgi(c.first, c.second, a.first, a.second, k).drop(1)
        val s = SekilTanima.duzelt(vurus(nokta), grup = 3)
        assertNotNull(s)
        assertEquals(4, s!!.nokta)
    }

    @Test
    fun acikYayVeAzNoktaDegistirilmez() {
        val yay = (0..30).map { i -> val t = PI * i / 30; (0.5 + 0.2 * cos(t)).toFloat() to (0.5 + 0.2 * sin(t)).toFloat() }
        assertNull(SekilTanima.duzelt(vurus(yay), grup = 1))
        assertNull(SekilTanima.duzelt(vurus(cizgi(0.1f, 0.1f, 0.3f, 0.3f, 4)), grup = 1))
    }
}
