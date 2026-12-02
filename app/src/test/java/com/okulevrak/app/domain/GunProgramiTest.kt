package com.okulevrak.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GunProgramiTest {

    @Test
    fun ikiAralikCarsambaAltinciDersHzB() {
        val g = TestVerisi.gunProgrami(LocalDate.of(2026, 12, 2))
        assertEquals(GunProgrami.Durum.NORMAL, g.durum)
        assertEquals("121-4", g.surum?.belgeNo)
        assertEquals(11, g.okulHaftasi)
        val altinci = g.dersler.single { it.saat.no == 6 }
        assertEquals("HZ-B", altinci.sinifDers.sinifAd)
        assertEquals("13:10", altinci.saat.baslangic.toString())
        assertEquals(listOf(2, 3, 4, 5, 6, 7, 8), g.dersler.map { it.saat.no })
        assertEquals("11-A", g.dersler.first().sinifDers.sinifAd)
    }

    @Test
    fun araTatildeDersYok() {
        val g = TestVerisi.gunProgrami(LocalDate.of(2026, 11, 18))
        assertEquals(GunProgrami.Durum.TATIL, g.durum)
        assertEquals("1. dönem ara tatili", g.tatil?.ad)
        assertTrue(g.dersler.isEmpty())
    }

    @Test
    fun yirmiSekizEkimOgledenSonraTatil() {
        val g = TestVerisi.gunProgrami(LocalDate.of(2026, 10, 28)) // Çarşamba, 121-3
        assertEquals(GunProgrami.Durum.NORMAL, g.durum)
        val tatilde = g.dersler.filter { it.tatil != null }.map { it.saat.no }
        assertEquals(listOf(6, 7, 8), tatilde)
        assertNull(g.dersler.single { it.saat.no == 5 }.tatil)
    }

    @Test
    fun ilkIkiHaftaTahminiProgram() {
        val g = TestVerisi.gunProgrami(LocalDate.of(2026, 9, 16))
        assertEquals(1L, g.surum?.id)
        assertTrue(g.surum!!.tahmini)
        assertEquals(6, g.dersler.size)
    }

    @Test
    fun saliVeHaftaSonu() {
        assertTrue(TestVerisi.gunProgrami(LocalDate.of(2026, 9, 15)).dersler.isEmpty())
        assertEquals(GunProgrami.Durum.HAFTA_SONU, TestVerisi.gunProgrami(LocalDate.of(2026, 12, 5)).durum)
    }

    @Test
    fun surumGecisleri() {
        assertEquals(2L, TestVerisi.gunProgrami(LocalDate.of(2026, 10, 9)).surum?.id)
        assertEquals(3L, TestVerisi.gunProgrami(LocalDate.of(2026, 10, 12)).surum?.id)
        assertEquals(3L, TestVerisi.gunProgrami(LocalDate.of(2026, 11, 13)).surum?.id)
        assertEquals(4L, TestVerisi.gunProgrami(LocalDate.of(2026, 11, 23)).surum?.id)
        val araliklar = ProgramZamani.araliklar(TestVerisi.surumler)
        assertEquals(LocalDate.of(2026, 9, 27), araliklar[0].bitis)
        assertEquals(LocalDate.of(2026, 11, 22), araliklar[2].bitis)
        assertNull(araliklar[3].bitis)
    }

    @Test
    fun yilDisi() {
        assertEquals(GunProgrami.Durum.DERS_YILI_DISINDA, TestVerisi.gunProgrami(LocalDate.of(2027, 7, 1)).durum)
        assertNotNull(TestVerisi.gunProgrami(LocalDate.of(2027, 6, 25)).surum)
    }

    @Test
    fun haftalikToplam24Saat() {
        for (surum in TestVerisi.surumler) {
            assertEquals(24, TestVerisi.hucreler.count { it.surumId == surum.id })
        }
    }
}
