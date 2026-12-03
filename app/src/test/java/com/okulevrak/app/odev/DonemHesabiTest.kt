package com.okulevrak.app.odev

import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.KitapDurumu
import com.okulevrak.app.data.model.TahtaSonucu
import com.okulevrak.app.domain.DonemHesabi
import com.okulevrak.app.domain.OnBesOlcek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DonemHesabiTest {
    private val yil = EgitimYili(ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7), bitis = LocalDate.of(2027, 6, 18))

    @Test
    fun donemSinirlari() {
        assertEquals(LocalDate.of(2026, 9, 7), DonemHesabi.donemAraligi(yil, 1).start)
        assertEquals(LocalDate.of(2027, 1, 31), DonemHesabi.donemAraligi(yil, 1).endInclusive)
        assertEquals(LocalDate.of(2027, 2, 1), DonemHesabi.donemAraligi(yil, 2).start)
        assertEquals(LocalDate.of(2027, 6, 18), DonemHesabi.donemAraligi(yil, 2).endInclusive)
    }

    @Test
    fun kitapOrani_okulda_yok_sayilmaz() {
        assertEquals(0.5, DonemHesabi.kitapOrani(listOf(KitapDurumu.GETIRDI, KitapDurumu.GETIRMEDI, KitapDurumu.OKULDA_YOK))!!, 0.001)
        assertNull(DonemHesabi.kitapOrani(listOf(KitapDurumu.OKULDA_YOK)))
    }

    @Test
    fun tahtaOrani_atlaVeDersteYokSayilmaz() {
        // çözdü (3) + kısmen (1) → 4 / 6 ; atla ve derste yok listeye girmez
        val o = DonemHesabi.tahtaOrani(listOf(TahtaSonucu.COZDU, TahtaSonucu.KISMEN, TahtaSonucu.ATLANDI, TahtaSonucu.DERSTE_YOK))!!
        assertEquals(4.0 / 6.0, o, 0.001)
        assertNull(DonemHesabi.tahtaOrani(listOf(TahtaSonucu.ATLANDI)))
    }

    @Test
    fun toplamGirilmezseVeriDisiOlcutlerOrta() {
        val d = DonemHesabi.hesapla(null, mapOf(19 to 5))
        assertEquals(5, d.duzeyler[19])
        assertEquals(3, d.duzeyler[0])
        assertEquals(60 - 3 + 5, OnBesOlcek.puan(d.duzeyler))
    }

    @Test
    fun toplamGirilirseVeriSabitKalir() {
        val d = DonemHesabi.hesapla(80, mapOf(17 to 2, 18 to 2))
        assertTrue(d.hedefeUlasti)
        assertEquals(2, d.duzeyler[17])
        assertEquals(80, OnBesOlcek.puan(d.duzeyler))
    }
}
