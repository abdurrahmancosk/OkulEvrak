package com.okulevrak.sozhakki

import com.okulevrak.sozhakki.alan.DersKurali
import com.okulevrak.sozhakki.alan.SozSecici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random

class SozSeciciTest {
    private val r = Random(42)

    @Test
    fun herkesParmakKaldirincaFarkHicbirZaman2yiAsmaz() {
        val sayilar = (1L..25L).associateWith { 0 }.toMutableMap()
        var son: Long? = null
        repeat(400) {
            val s = SozSecici.sec(sayilar, son, r)!!
            assertNotEquals("üst üste aynı öğrenci", son, s)
            sayilar[s] = sayilar[s]!! + 1
            son = s
            assertTrue("fark ${sayilar.values.max() - sayilar.values.min()}", sayilar.values.max() - sayilar.values.min() <= SozSecici.FARK)
        }
        assertEquals(400, sayilar.values.sum())
        assertTrue(sayilar.values.all { it in 15..17 })
    }

    @Test
    fun parmakKaldiranlarArasindaSecilenEnAzdanEnCok1Onde() {
        val sayilar = (1L..25L).associateWith { 0 }.toMutableMap()
        var son: Long? = null
        repeat(600) {
            val parmak = sayilar.keys.filter { r.nextInt(3) == 0 }.ifEmpty { listOf(sayilar.keys.random(r)) }
            val aday = parmak.associateWith { sayilar[it]!! }
            val s = SozSecici.sec(aday, son, r)!!
            assertTrue(s in parmak)
            // söz aldıktan sonra parmak kaldıranların en azından en çok 2 önde
            assertTrue(sayilar[s]!! + 1 - aday.values.min() <= SozSecici.FARK)
            sayilar[s] = sayilar[s]!! + 1
            son = s
        }
    }

    @Test
    fun secimTahminEdilemez() {
        // 3 öğrenci eşit sayıdaysa her biri seçilebilir
        val secilenler = (1..200).map { SozSecici.sec(mapOf(1L to 4, 2L to 4, 3L to 5), null, r) }.toSet()
        assertEquals(setOf(1L, 2L, 3L), secilenler)
        // 2 geride olan varken öndekiler seçilmez
        assertEquals(listOf(1L), SozSecici.adaylar(mapOf(1L to 3, 2L to 5, 3L to 6), null))
    }

    @Test
    fun tekParmakKaldiranAzOnceSozAlsaDaSecilir() {
        assertEquals(listOf(7L), SozSecici.adaylar(mapOf(7L to 3), 7L))
    }

    @Test
    fun dogrudanSozUyarisi() {
        assertFalse(SozSecici.uyarilmali(4, listOf(3, 5)))   // 4+1-3 = 2
        assertTrue(SozSecici.uyarilmali(5, listOf(3, 5)))    // 5+1-3 = 3
        assertEquals(2, SozSecici.onde(5, listOf(3, 5)))
        assertFalse(SozSecici.uyarilmali(9, emptyList()))
    }

    @Test
    fun dersSuresi() {
        val z = ZoneId.of("Europe/Istanbul")
        fun t(s: String) = LocalDateTime.parse(s).atZone(z).toInstant().toEpochMilli()
        val bas = t("2026-12-03T09:00")
        assertTrue(DersKurali.suruyor(bas, t("2026-12-03T09:30"), false, t("2026-12-03T10:20"), z))  // blok ders
        assertFalse(DersKurali.suruyor(bas, t("2026-12-03T09:30"), false, t("2026-12-03T10:31"), z)) // 1 saat boş
        assertFalse(DersKurali.suruyor(bas, t("2026-12-03T09:30"), true, t("2026-12-03T09:31"), z))  // bitirildi
        assertFalse(DersKurali.suruyor(t("2026-12-03T23:50"), t("2026-12-03T23:55"), false, t("2026-12-04T00:05"), z)) // gün değişti
    }
}
