package com.okulevrak.app.zil

import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.Tatil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ZilPlaniTest {
    private val yil = EgitimYili(1, "2026-2027", LocalDate.of(2026, 9, 14), LocalDate.of(2027, 6, 25))
    /** 08:20'de başlayan 40 dakikalık dersler, 10 dakika teneffüs, 6. ders 13:10. */
    private val saatler = (1..8).map { no ->
        val bas = if (no <= 5) LocalTime.of(8, 20).plusMinutes((no - 1) * 50L) else LocalTime.of(13, 10).plusMinutes((no - 6) * 50L)
        DersSaati(1, no, bas, bas.plusMinutes(40))
    }
    private val tatiller = listOf(
        Tatil(1, 1, "Cumhuriyet Bayramı arifesi", LocalDate.of(2026, 10, 28), LocalDate.of(2026, 10, 28), ilkDersNo = 6),
        Tatil(2, 1, "Ara tatil", LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20), ilkDersNo = null),
    )
    private val acik = ZilAyarlari(acik = true, kapsam = ZilKapsami.TUM_DERSLER)
    private fun zamanlar(t: LocalDate, a: ZilAyarlari = acik, derslerim: Set<Int> = emptySet(), s: List<DersSaati> = saatler) =
        ZilPlani.zamanlar(t, yil, s, tatiller, derslerim, a)

    @Test
    fun okulGunundeHerDersinBaslangicVeBitisi() {
        val z = zamanlar(LocalDate.of(2026, 12, 2))
        assertEquals(16, z.size)
        assertEquals(LocalTime.of(8, 20), z.first().an.toLocalTime())
        assertTrue(z.first().baslangic)
        assertEquals(LocalTime.of(15, 30), z.last().an.toLocalTime())
        assertEquals("8. ders bitti", z.last().aciklama)
    }

    @Test
    fun haftaSonuTatilVeKapaliyken() {
        assertTrue(zamanlar(LocalDate.of(2026, 12, 5)).isEmpty()) // Cumartesi
        assertTrue(zamanlar(LocalDate.of(2026, 11, 18)).isEmpty()) // ara tatil
        assertTrue(zamanlar(LocalDate.of(2026, 12, 2), ZilAyarlari(acik = false)).isEmpty())
        assertTrue(zamanlar(LocalDate.of(2027, 7, 1)).isEmpty()) // ders yılı bitti
        // Yarım gün tatil: 6. dersten sonra zil yok
        val yarim = zamanlar(LocalDate.of(2026, 10, 28))
        assertEquals(10, yarim.size)
        assertEquals(LocalTime.of(12, 20), yarim.last().an.toLocalTime())
    }

    @Test
    fun secimlerUygulanir() {
        val t = LocalDate.of(2026, 12, 2)
        assertEquals(8, zamanlar(t, acik.copy(bitis = false)).size)
        val benim = zamanlar(t, acik.copy(kapsam = ZilKapsami.DERSLERIM), derslerim = setOf(2, 3, 7))
        assertEquals(listOf(2, 2, 3, 3, 7, 7), benim.map { it.dersNo })
        // Teneffüssüz ardışık dersler: bitiş ve başlangıç aynı anda, tek zil
        val bitisik = (1..3).map { DersSaati(1, it, LocalTime.of(9, 0).plusMinutes((it - 1) * 40L), LocalTime.of(9, 40).plusMinutes((it - 1) * 40L)) }
        assertEquals(4, zamanlar(t, s = bitisik).size)
    }

    @Test
    fun varsayilan_yalnizDerslerimdeCalar_ve_kisaCinleme() {
        val varsayilan = ZilAyarlari()
        assertEquals(ZilKapsami.DERSLERIM, varsayilan.kapsam)
        assertEquals(ZilSesi.CINLEME, varsayilan.ses)
        val dersi = zamanlar(LocalDate.of(2026, 12, 2), acik.copy(kapsam = varsayilan.kapsam), derslerim = setOf(2))
        assertTrue(dersi.isNotEmpty())
        assertTrue(dersi.all { it.dersNo == 2 })
    }
}
