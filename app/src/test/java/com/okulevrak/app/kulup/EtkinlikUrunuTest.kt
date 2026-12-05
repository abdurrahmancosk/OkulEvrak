package com.okulevrak.app.kulup

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.model.KulupEtkinlik
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * PDF yazıcısı Robolectric'te çalışmadığı için (PdfDocument kapalı görünür) burada yalnızca çizim ve dosya adı
 * kuralı sınanır. PDF üretimi cihazda denenir.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EtkinlikUrunuTest {

    private val etkinlik = KulupEtkinlik(id = 7, kulupId = 1, tarih = LocalDate.of(2026, 12, 10),
        baslik = "Matematik günü afişi", aciklama = "Matematik ünlüleri okul panosunda.")

    @Test
    fun afisiCiz_hatasizCizer() {
        val b = Bitmap.createBitmap(EtkinlikUrunu.GENISLIK, EtkinlikUrunu.YUKSEKLIK, Bitmap.Config.ARGB_8888)
        EtkinlikUrunu.afisiCiz(Canvas(b), "Matematik", etkinlik)
        assertEquals(EtkinlikUrunu.GENISLIK, b.width)
    }

    @Test
    fun afisiCiz_bosAciklamaVeBaslikta_hatasiz() {
        val b = Bitmap.createBitmap(EtkinlikUrunu.GENISLIK, EtkinlikUrunu.YUKSEKLIK, Bitmap.Config.ARGB_8888)
        EtkinlikUrunu.afisiCiz(Canvas(b), "", etkinlik.copy(baslik = "", aciklama = ""))
    }

    @Test
    fun dosyaAdi_guvenli() {
        assertEquals("Afis_Matematik_günü_afişi.pdf", UrunDeposu.dosyaAdi("Matematik günü afişi"))
    }
}
