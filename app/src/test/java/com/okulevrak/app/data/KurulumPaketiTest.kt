package com.okulevrak.app.data

import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketHatasi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class KurulumPaketiTest {
    private val ornek = javaClass.getResource("/ornek-kurulum.json")!!.readText()

    @Test
    fun ornekPaketOkunur() {
        val p = KurulumPaketi.ayristir(ornek)
        assertEquals("2026-2027", p.yil.ad)
        assertEquals(8, p.tatiller.size)
        assertEquals(8, p.dersSaatleri.size)
        assertEquals("13:10", p.dersSaatleri[5].baslangic.toString())
        assertEquals(7, p.sinifDersleri.size)
        assertEquals(4, p.programlar.size)
        p.programlar.forEach { assertEquals(24, it.toplamSaat) }
        assertEquals(LocalDate.of(2026, 9, 14), p.programlar.first { it.tahmini }.baslangic)
        assertEquals("HZB", p.programlar.last().hucreler[3]!![6])
        assertEquals(6, p.tatiller.first().ilkDersNo)
        assertEquals("Bahçe", p.nobet!!.yerler.first())
    }

    @Test
    fun ozetKullaniciyaGosterilebilir() {
        val ozet = KurulumPaketi.ayristir(ornek).ozet().toMap()
        assertTrue(ozet.getValue("Ders programları").contains("121-2 14.09.2026 (tahmini)"))
        assertTrue(ozet.getValue("Nöbet").startsWith("Pazartesi"))
    }

    @Test
    fun pansiyonListeleriVeAyarlarOkunur() {
        val ek = ornek.trimEnd().removeSuffix("}") + """,
          "pansiyonListeleri": [{"ad": "Aralık listesi", "baslangic": "2026-12-01", "bitis": "2026-12-31",
            "nobetler": [{"tarih": "2026-12-03", "gorev": "Belletmen (Erkek)", "birlikte": "Ali VELİ"},
                         {"tarih": "2026-12-05"}]}],
          "ayarlar": {"bildirim.dersOncesi": "true", "zil.acik": "true", "baska.anahtar": "x"}
        }"""
        val p = KurulumPaketi.ayristir(ek)
        val l = p.pansiyonListeleri.single()
        assertEquals(LocalDate.of(2026, 12, 1), l.baslangic)
        assertEquals(listOf("Belletmen (Erkek)", "Pansiyon nöbeti"), l.nobetler.map { it.gorev })
        assertEquals("Ali VELİ", l.nobetler.first().birlikte)
        assertEquals(mapOf("bildirim.dersOncesi" to "true"), p.ayarlar) // "zil.acik" yok sayılır
        assertTrue(p.ozet().toMap().getValue("Pansiyon nöbeti").startsWith("Aralık listesi: 2 gün"))

        val disarida = ek.replace("\"2026-12-05\"", "\"2027-01-05\"")
        assertThrows(PaketHatasi::class.java) { KurulumPaketi.ayristir(disarida) }
    }

    @Test
    fun hataliPaketlerAnlasilirMesajVerir() {
        val e1 = assertThrows(PaketHatasi::class.java) { KurulumPaketi.ayristir("""{"tur":"baska"}""") }
        assertTrue(e1.message!!.contains("kurulum paketi değil"))
        assertThrows(PaketHatasi::class.java) { KurulumPaketi.ayristir("bozuk") }
        val bilinmeyen = ornek.replace("\"sinif\": \"9-C\"", "\"sinif\": \"9-Z\"")
        val e2 = assertThrows(PaketHatasi::class.java) { KurulumPaketi.ayristir(bilinmeyen) }
        assertTrue(e2.message!!.contains("9-Z"))
        val tarih = ornek.replace("\"2026-11-23\"", "\"23.11.2026\"")
        assertThrows(PaketHatasi::class.java) { KurulumPaketi.ayristir(tarih) }
    }
}
