package com.okulevrak.app.kulup

import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Tatil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class KulupEtkinlikUreticiTest {
    private val yil = EgitimYili(1, "2026-2027", LocalDate.of(2026, 9, 14), LocalDate.of(2027, 6, 25))
    private val tatiller = listOf(
        Tatil(1, 1, "Ara tatil", LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20), null),
        Tatil(2, 1, "Yarıyıl tatili", LocalDate.of(2027, 1, 25), LocalDate.of(2027, 2, 5), null),
    )

    @Test
    fun planinHerCalismasiOkulGununeYerlesir() {
        val plan = KulupPlanUretici.uret("Medya ve Bilgi Okuryazarlığı Kulübü", 3).mapIndexed { i, s -> s.copy(id = i + 1L) }
        val e = KulupEtkinlikUretici.uret(3, plan, yil, tatiller, 21)
        assertEquals(plan.sumOf { it.etkinlik.lines().count { l -> l.isNotBlank() } }, e.size)
        assertTrue(e.all { it.tarih.dayOfWeek == DayOfWeek.THURSDAY })
        assertTrue(e.all { it.tarih in yil.baslangic..yil.bitis })
        assertTrue(e.none { it.tarih in LocalDate.of(2026, 11, 16)..LocalDate.of(2026, 11, 20) })
        assertTrue(e.all { it.planSatiriId != null && it.aciklama.isNotBlank() && it.katilimciSayisi in 19..21 })
        // Eylül çalışmaları 14 Eylül sonrası Perşembelere sırayla
        assertEquals(LocalDate.of(2026, 9, 17), e.first().tarih)
        assertTrue(e.first().aciklama.contains("kayıtları"))
        assertTrue(e.any { it.toplumHizmetiSaati == 2 && "Toplum hizmeti" in it.baslik })
        // Ay sırası korunur
        assertEquals(e.map { it.tarih }.sorted(), e.map { it.tarih })
        val pazartesi = KulupEtkinlikUretici.uret(3, plan, yil, tatiller, 21, DayOfWeek.MONDAY)
        assertTrue(pazartesi.all { it.tarih.dayOfWeek == DayOfWeek.MONDAY })
    }
}
