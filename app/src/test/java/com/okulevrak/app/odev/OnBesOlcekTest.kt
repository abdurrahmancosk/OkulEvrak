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
    fun ikinciPerformans_besKaynakEsitPay() {
        val d = OnBesOlcek.IKINCI_PERFORMANS
        assertEquals(5, d.size)
        d.values.forEach { assertEquals(4, it.size) }
        assertEquals((0 until 20).toList(), d.values.flatten().sorted())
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
