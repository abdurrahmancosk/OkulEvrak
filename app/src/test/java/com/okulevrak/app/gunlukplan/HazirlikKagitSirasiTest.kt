package com.okulevrak.app.gunlukplan

import com.okulevrak.app.belge.DersKagitlari
import org.junit.Assert.assertEquals
import org.junit.Test

class HazirlikKagitSirasiTest {
    private fun k(kod: String, tur: String = "Çalışma kâğıdı") = DersKagitlari.Kayit(1, kod, kod, tur, "$kod-o", "$kod-a")
    private val liste = listOf(
        k("HAZ-T1-D01"), k("HAZ-T1-D02"), k("HAZ-T1-D02-QZ1", "Mini quiz"), k("HAZ-T2-D01"), k("HAZ-T1-D02-EA1", "Ek alıştırma"),
    )

    @Test fun dersSirasiTemaVeNoyaGore() {
        assertEquals(listOf(1 to 1, 1 to 2, 2 to 1), HazirlikKagitSirasi.dersler(liste))
    }

    @Test fun dersKagidiOnceEklerSonra() {
        assertEquals(listOf("HAZ-T1-D02", "HAZ-T1-D02-EA1", "HAZ-T1-D02-QZ1"), HazirlikKagitSirasi.kagitlar(liste, 2).map { it.kod })
        assertEquals(listOf("HAZ-T2-D01"), HazirlikKagitSirasi.kagitlar(liste, 3).map { it.kod })
        assertEquals(emptyList<String>(), HazirlikKagitSirasi.kagitlar(liste, 4).map { it.kod })
        assertEquals(emptyList<String>(), HazirlikKagitSirasi.kagitlar(liste, 0).map { it.kod })
    }
}
