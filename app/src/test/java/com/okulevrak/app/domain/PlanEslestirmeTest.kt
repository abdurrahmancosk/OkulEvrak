package com.okulevrak.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PlanEslestirmeTest {
    private fun kod(tarih: LocalDate, no: Int, islenemeyenler: Set<PlanEslestirme.Ders> = emptySet()) =
        TestVerisi.gunProgrami(tarih, islenemeyenler).dersler.single { it.saat.no == no }.planSatiri?.ciktiKodu

    private val pzt30Kas = LocalDate.of(2026, 11, 30)

    @Test
    fun ikiAralikAltinciDersHzB() {
        assertEquals("H.2.1", kod(LocalDate.of(2026, 12, 2), 6))
        assertEquals("H.2.1", kod(LocalDate.of(2026, 12, 2), 3))
        assertEquals("MAT.U.1.2.2", kod(LocalDate.of(2026, 12, 2), 2)) // 11-A, haftada 1 saat
        assertNull(kod(LocalDate.of(2026, 12, 2), 7)) // 12-B'ye plan bağlı değil
    }

    @Test
    fun bolunmusHaftaDerslereSirayslaDagitilir() {
        // 121-4'te 9-C: Pzt 1-2, Prş 5-6, Cum 4-5 → 4 saat 9.2.2, 2 saat 9.2.3
        assertEquals("9.2.2", kod(pzt30Kas, 1))
        assertEquals("9.2.2", kod(pzt30Kas, 2))
        assertEquals("9.2.2", kod(pzt30Kas.plusDays(3), 5))
        assertEquals("9.2.2", kod(pzt30Kas.plusDays(3), 6))
        assertEquals("9.2.3", kod(pzt30Kas.plusDays(4), 4))
        assertEquals("9.2.3", kod(pzt30Kas.plusDays(4), 5))
    }

    @Test
    fun tatildekiDersSayilmaz() {
        // 7. hafta (26-30 Ekim, 121-3): 9-C Pzt 1-2, Prş 3-4 (29 Ekim tatil), Cum 7-8
        val pzt = LocalDate.of(2026, 10, 26)
        assertEquals("9.1.4", kod(pzt, 1))
        assertEquals("9.1.4", kod(pzt, 2))
        assertEquals("9.2.1", kod(pzt.plusDays(4), 7)) // Perşembe tatil olduğundan cuma dersleri bir sonraki konuya geçer
        assertEquals(GunProgrami.Durum.TATIL, TestVerisi.gunProgrami(pzt.plusDays(3)).durum)
        assertEquals("9.2.1", kod(pzt.plusDays(4), 8))
    }

    @Test
    fun islenemeyenDersKaydirir() {
        val isl = setOf(PlanEslestirme.Ders(pzt30Kas, 1))
        // Pazartesi 1. ders işlenemedi → 2. ders ilk yuvayı alır, cuma 4. ders hâlâ 9.2.2 olur
        assertEquals("9.2.2", kod(pzt30Kas, 2, isl))
        assertEquals("9.2.2", kod(pzt30Kas.plusDays(4), 4, isl))
        assertEquals("9.2.3", kod(pzt30Kas.plusDays(4), 5, isl))
    }

    @Test
    fun araTatilHaftasindaPlanYok() {
        val g = TestVerisi.gunProgrami(LocalDate.of(2026, 11, 18))
        assertEquals(GunProgrami.Durum.TATIL, g.durum)
    }
}
