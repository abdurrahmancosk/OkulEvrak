package com.okulevrak.app.domain

import com.okulevrak.app.data.model.DersOturumu
import com.okulevrak.app.data.model.OturumDurumu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DefterTakibiTest {
    private val ikiAralik = LocalDate.of(2026, 12, 2)
    private val simdi = LocalDateTime.of(2026, 12, 2, 13, 20)

    private fun veri(oturumlar: List<DersOturumu> = emptyList()) = with(TestVerisi) {
        DefterTakibi.Veri(yil, saatler, surumler, tatiller, sinifDersler, hucreler, planSatirlari, oturumlar)
    }

    private fun oturum(t: LocalDate, no: Int, yazildi: Boolean = false, durum: OturumDurumu = OturumDurumu.PLANLI) =
        DersOturumu(tarih = t, dersSaatiNo = no, sinifDersId = 0, planSatiriId = null, durum = durum, defterYazildi = yazildi)

    @Test
    fun yalnizcaBitmisDerslerListelenir() {
        val l = DefterTakibi.gecmisDersler(veri(), simdi)
        assertEquals(listOf(5, 4, 3, 2), l.filter { it.tarih == ikiAralik }.map { it.ders.saat.no })
        assertEquals(ikiAralik to 5, l.first().tarih to l.first().ders.saat.no)
        assertTrue(l.none { it.tarih == LocalDate.of(2026, 11, 18) }) // ara tatil
        val yirmiSekizEkim = l.filter { it.tarih == LocalDate.of(2026, 10, 28) }.map { it.ders.saat.no }
        assertEquals(listOf(5, 4, 3), yirmiSekizEkim) // 6-8 yarım gün tatil
        assertEquals(LocalDate.of(2026, 9, 14), l.last().tarih)
    }

    @Test
    fun yazilanVeIslenemeyenlerBosluktaGorunmez() {
        val v = veri(listOf(oturum(ikiAralik, 5, yazildi = true), oturum(ikiAralik, 4, durum = OturumDurumu.ISLENEMEDI)))
        val l = DefterTakibi.yazilmayanlar(v, simdi).filter { it.tarih == ikiAralik }.map { it.ders.saat.no }
        assertEquals(listOf(3, 2), l)
    }

    @Test
    fun tarihKadarYazildiKesimi() {
        val l = DefterTakibi.yazilmayanlar(veri(), simdi, tamamTarihi = LocalDate.of(2026, 12, 1))
        assertTrue(l.all { it.tarih == ikiAralik })
        assertEquals(4, l.size)
    }

    @Test
    fun islenemeyenDersinPlaniYokSonrakiAlir() {
        val pzt = LocalDate.of(2026, 11, 30)
        val g = TestVerisi.gunProgrami(pzt).let {
            GunProgramiHesap.hesapla(pzt, TestVerisi.yil, TestVerisi.saatler, TestVerisi.surumler, TestVerisi.tatiller,
                TestVerisi.sinifDersler, TestVerisi.hucreler, TestVerisi.planSatirlari,
                oturumlar = listOf(oturum(pzt, 1, durum = OturumDurumu.ISLENEMEDI)))
        }
        val bir = g.dersler.single { it.saat.no == 1 }
        assertTrue(bir.islenemedi)
        assertNull(bir.planSatiri)
        assertEquals("9.2.2", g.dersler.single { it.saat.no == 2 }.planSatiri?.ciktiKodu)
    }
}
