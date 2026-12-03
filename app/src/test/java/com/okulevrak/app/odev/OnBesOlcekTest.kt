package com.okulevrak.app.odev

import com.okulevrak.app.data.model.OdevDurumu
import com.okulevrak.app.domain.OnBesOlcek
import com.okulevrak.app.domain.OnBesOlcek.P
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnBesOlcekTest {

    @Test
    fun olcekListeleriDosyayla_ayni_sayida() {
        assertEquals(20, OnBesOlcek.PROJE.size)
        assertEquals(20, OnBesOlcek.PERFORMANS.size)
        assertEquals("Ödevlerini zamanında hazırlayarak sunar.", OnBesOlcek.PERFORMANS[P.ODEV_ZAMANINDA].ad)
        assertEquals("Derslere zamanında girer.", OnBesOlcek.PERFORMANS[P.ZAMANINDA_GIRER].ad)
        assertEquals("Dersin akışını bozmaz.", OnBesOlcek.PERFORMANS[P.AKISI_BOZMAZ].ad)
        assertEquals("Derse hazırlıklı gelir.", OnBesOlcek.PERFORMANS[P.KITAP_HAZIRLIKLI].ad)
        assertEquals("Kendisine görüşü sorulduğunda konuşur.", OnBesOlcek.PERFORMANS[P.TAHTA_KONUSUR].ad)
        assertEquals("Gözlemlerinde mantıklı çıkarımlarda bulunur.", OnBesOlcek.PERFORMANS[P.CIKARIM].ad)
        assertEquals("İnceleme ve araştırma ödevlerini özenir.", OnBesOlcek.PERFORMANS[P.ARASTIRMA_OZEN].ad)
    }

    @Test
    fun puanToplamdir_ve_derece() {
        assertEquals(100, OnBesOlcek.puan(List(20) { 5 }))
        assertEquals(20, OnBesOlcek.puan(List(20) { 1 }))
        assertEquals("Pekiyi", OnBesOlcek.derece(85))
        assertEquals("Geçmez", OnBesOlcek.derece(49))
    }

    @Test
    fun dagitim_toplamaTamUyar() {
        for (t in 20..100) {
            val d = OnBesOlcek.dagit(t)
            assertTrue("toplam $t", d.hedefeUlasti)
            assertEquals(t, OnBesOlcek.puan(d.duzeyler))
            assertTrue(d.duzeyler.all { it in 1..5 })
        }
    }

    @Test
    fun dagitim_veriSabitTutar_digerleriToplamaGore() {
        val sabit = mapOf(P.ODEV_ZAMANINDA to 1, P.ARASTIRMA_OZEN to 1)
        val d = OnBesOlcek.dagit(80, sabit)
        assertTrue(d.hedefeUlasti)
        assertEquals(1, d.duzeyler[P.ODEV_ZAMANINDA])
        assertEquals(1, d.duzeyler[P.ARASTIRMA_OZEN])
        assertEquals(80, OnBesOlcek.puan(d.duzeyler))
    }

    @Test
    fun dagitim_ulasilamayanHedef_isaretlenir() {
        // Sabit 5'ler 20 ölçütte 100'den fazla katkı veremez; 20 sabit ölçütle toplam 100 (zorunlu)
        val sabit = (0 until 20).associateWith { 5 }
        val d = OnBesOlcek.dagit(50, sabit)
        assertEquals(100, OnBesOlcek.puan(d.duzeyler))
        assertFalse(d.hedefeUlasti)
    }

    @Test
    fun oranDuzeyi_esikler() {
        assertEquals(5, OnBesOlcek.oranDuzeyi(1.0))
        assertEquals(5, OnBesOlcek.oranDuzeyi(0.95))
        assertEquals(4, OnBesOlcek.oranDuzeyi(0.94))
        assertEquals(3, OnBesOlcek.oranDuzeyi(0.6))
        assertEquals(2, OnBesOlcek.oranDuzeyi(0.4))
        assertEquals(1, OnBesOlcek.oranDuzeyi(0.39))
    }

    @Test
    fun sayiDuzeyi_gecVeAkis() {
        assertEquals(5, OnBesOlcek.sayiDuzeyi(0))
        assertEquals(4, OnBesOlcek.sayiDuzeyi(1))
        assertEquals(3, OnBesOlcek.sayiDuzeyi(2))
        assertEquals(2, OnBesOlcek.sayiDuzeyi(4))
        assertEquals(1, OnBesOlcek.sayiDuzeyi(5))
    }

    @Test
    fun odevOrani_yarimVeKontrolYok() {
        val d = listOf(OdevDurumu.YAPTI, OdevDurumu.YARIM, OdevDurumu.YAPMADI, OdevDurumu.KONTROLDE_YOK)
        assertEquals(0.5, OnBesOlcek.odevOrani(d)!!, 0.001)
        assertEquals(null, OnBesOlcek.odevOrani(listOf(OdevDurumu.KONTROLDE_YOK)))
    }

    @Test
    fun performansSabitleri_veriHangiOlcutlere() {
        val s = OnBesOlcek.performansSabitleri(odevOrani = 1.0, kitapOrani = 0.5, tahtaOrani = 0.0)
        assertEquals(5, s[P.ODEV_ZAMANINDA]); assertEquals(5, s[P.ARASTIRMA_OZEN])
        assertEquals(2, s[P.KITAP_HAZIRLIKLI]); assertEquals(2, s[P.KITAP_YARDIMCI])
        assertEquals(1, s[P.TAHTA_KONUSUR]); assertEquals(1, s[P.TAHTA_OZGUN]); assertEquals(1, s[P.CIKARIM])
        val ders = OnBesOlcek.dersIciSabitleri(gecSayi = 3, akisSayi = 0)
        assertEquals(mapOf(P.ZAMANINDA_GIRER to 2, P.AKISI_BOZMAZ to 5), ders)
    }
}
