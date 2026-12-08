package com.okulevrak.app.odev

import com.okulevrak.app.data.model.OdevDurumu
import com.okulevrak.app.domain.OnBesOlcek
import com.okulevrak.app.domain.OnBesOlcek.Kaynak
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnBesOlcekTest {

    @Test
    fun olcekListeleriDosyayla_ayni_sayida() {
        assertEquals(20, OnBesOlcek.PROJE.size)
        assertEquals(20, OnBesOlcek.PERFORMANS.size)
        assertEquals("Ödevlerini zamanında hazırlayarak sunar.", OnBesOlcek.PERFORMANS[19].ad)
        assertEquals("Derslere zamanında girer.", OnBesOlcek.PERFORMANS[17].ad)
        assertEquals("Dersin akışını bozmaz.", OnBesOlcek.PERFORMANS[18].ad)
        assertEquals("Derse hazırlıklı gelir.", OnBesOlcek.PERFORMANS[4].ad)
        assertEquals("Kendisine görüşü sorulduğunda konuşur.", OnBesOlcek.PERFORMANS[6].ad)
    }

    @Test
    fun birinciPerformans_ucKaynakYuzde50_30_20() {
        val d = OnBesOlcek.BIRINCI_PERFORMANS
        assertEquals(10, d.getValue(Kaynak.TAHTA).size)
        assertEquals(6, d.getValue(Kaynak.ODEV).size)
        assertEquals(4, d.getValue(Kaynak.KITAP).size)
        assertEquals((0 until 20).toList(), d.values.flatten().sorted())
    }

    @Test
    fun ikinciPerformans_yarisiSinav_yarisiDavranis_besTurEsitAgirlik() {
        assertEquals(100, OnBesOlcek.SINAV_EN_COK + OnBesOlcek.DAVRANIS_EN_COK)
        assertEquals(5, OnBesOlcek.OLUMSUZ_TURLER.size)
        assertEquals(10, OnBesOlcek.TUR_PUANI)
        // Hiç olumsuz kayıt yok: 50 puan cepte
        assertEquals(50, OnBesOlcek.davranisPuani(listOf(0, 0, 0, 0, 0)))
        // Her kayıt kendi türünden 2 puan düşürür; bir tür en çok 10 puan götürür
        assertEquals(8, OnBesOlcek.turPuani(1))
        assertEquals(0, OnBesOlcek.turPuani(5))
        assertEquals(0, OnBesOlcek.turPuani(9))
        assertEquals(50 - 2 - 6 - 10, OnBesOlcek.davranisPuani(listOf(1, 3, 7, 0, 0)))
        assertEquals(0, OnBesOlcek.davranisPuani(listOf(5, 5, 5, 5, 5)))
    }

    @Test
    fun sinavPuani_ortalama_yuvarlanir_ve_bosNull() {
        assertNull(OnBesOlcek.sinavPuani(emptyList()))
        assertEquals(41, OnBesOlcek.sinavPuani(listOf(40, 42)))
        assertEquals(46, OnBesOlcek.sinavPuani(listOf(45, 47, 46)))
        assertEquals(50, OnBesOlcek.sinavPuani(listOf(50, 99)))  // sınav puanı 50'yi aşamaz
    }

    @Test
    fun puanToplamdir_ve_derece() {
        assertEquals(100, OnBesOlcek.puan(List(20) { 5 }))
        assertEquals(20, OnBesOlcek.puan(List(20) { 1 }))
        assertEquals("Pekiyi", OnBesOlcek.derece(85))
        assertEquals("Geçmez", OnBesOlcek.derece(49))
    }

    @Test
    fun duzeyler_kaynakDuzeyiBagliOlcutlereYazilir_eksikOrta() {
        val d = OnBesOlcek.duzeyler(mapOf(Kaynak.KITAP to 5), OnBesOlcek.BIRINCI_PERFORMANS)
        assertEquals(listOf(0, 1, 3, 4), OnBesOlcek.BIRINCI_PERFORMANS.getValue(Kaynak.KITAP).filter { d[it] == 5 }.sorted())
        assertEquals(5 * 4 + 3 * 16, OnBesOlcek.puan(d))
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
    fun odevOrani_yarimVeKontrolYok() {
        val d = listOf(OdevDurumu.YAPTI, OdevDurumu.YARIM, OdevDurumu.YAPMADI, OdevDurumu.KONTROLDE_YOK)
        assertEquals(0.5, OnBesOlcek.odevOrani(d)!!, 0.001)
        assertNull(OnBesOlcek.odevOrani(listOf(OdevDurumu.KONTROLDE_YOK)))
    }

    @Test
    fun tahtaOrani_ozgunSoruEkPuan_paydayiBuyutmez() {
        assertEquals(5.0 / 6.0, OnBesOlcek.tahtaOrani(listOf(3, 2))!!, 0.001)
        assertEquals(1.0, OnBesOlcek.tahtaOrani(listOf(2), ozgunSayisi = 1)!!, 0.001)
        assertEquals(1.0, OnBesOlcek.tahtaOrani(listOf(2), ozgunSayisi = 5)!!, 0.001)
        assertEquals(0.5, OnBesOlcek.tahtaOrani(listOf(0, 3), ozgunSayisi = 0)!!, 0.001)
        assertEquals(1.0, OnBesOlcek.tahtaOrani(listOf(0, 3), ozgunSayisi = 1)!!, 0.001)
        assertNull(OnBesOlcek.tahtaOrani(emptyList(), ozgunSayisi = 2))
    }
}
