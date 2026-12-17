package com.okulevrak.app.kagitnotu

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.graphics.Canvas

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotPdfTest {
    private fun sayfa() = Bitmap.createBitmap(600, 850, Bitmap.Config.ARGB_8888)

    @Test
    fun cozumSayfalariSoruSayfasindanSonraGelir() {
        val d = NotDurumu()
        d.ekle(0, Vurus(VurusTuru.KALEM, 0xFF000000.toInt(), 0.004f, floatArrayOf(0.1f, 0.5f), floatArrayOf(0.1f, 0.5f), floatArrayOf(0.5f, 0.5f), true))
        d.nesneEkle(1, Nesne.Metin(0.1f, 0.1f, "not\nikinci satır", 0.03f, 0xFF1565C0.toInt()))
        val c = Cozum(1, 0, 0.05f, 0.1f, 0.9f, 0.2f, 0, 0.7f)
        c.durum.ekle(0, Vurus(VurusTuru.DOLMA, 1, 0.004f, floatArrayOf(0.1f, 0.4f), floatArrayOf(0.1f, 0.3f), floatArrayOf(0.2f, 0.9f)))
        d.cozumEkle(c)
        d.cozumEkle(Cozum(2, 1, 0.1f, 0.1f, 0.5f, 0.1f, 1, 1.4f))
        d.bosSayfaEkle(1)
        val boyutlar = ArrayList<Pair<Int, Int>>()
        val sayi = NotPdf.sayfalariCiz(listOf(sayfa(), sayfa()), d,
            { g, y -> boyutlar.add(g to y); Canvas(Bitmap.createBitmap(g, y, Bitmap.Config.ARGB_8888)) }, {})
        assertEquals(5, sayi)            // 2 sayfa + 2 çözüm sayfası + 1 boş sayfa
        // Sıra: sayfa 1, sayfa 1'in çözümü, sayfa 2, sayfa 2'nin çözümü (çözüm sayfaları A4 genişliğinde, içeriğe göre yüksek)
        assertTrue(boyutlar[1].second != boyutlar[0].second && boyutlar[3].second != boyutlar[2].second)
        assertEquals(842, boyutlar[4].second)   // boş sayfa A4
        assertTrue(boyutlar.all { it.first == 595 })
    }
}
