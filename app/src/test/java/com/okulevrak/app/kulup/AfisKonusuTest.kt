package com.okulevrak.app.kulup

import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull

class AfisKonusuTest {
    private val t = LocalDate.of(2026, 10, 29)

    @Test fun cumhuriyet() {
        val k = AfisKonusu.coz("Cumhuriyet Bayramı için pano ve dijital afiş hazırlanması", "", t, "Matematik Kulübü")
        assertEquals("29 EKİM", k.buyuk)
        assertEquals("CUMHURİYET BAYRAMI", k.baslik)
        assertEquals(true, k.altBaslik!!.contains("103. yılı"))
    }

    @Test fun nisan() {
        val k = AfisKonusu.coz("23 Nisan afişi", "", LocalDate.of(2026, 4, 23), "K")
        assertEquals("23 NİSAN", k.buyuk)
        assertEquals(true, k.altBaslik!!.startsWith("106."))
    }

    @Test fun medya() {
        val k = AfisKonusu.coz("Doğru kaynak nasıl bulunur afişi", "", t, "K")
        assertEquals(5, k.maddeler.size)
    }

    @Test fun genel() {
        val k = AfisKonusu.coz("Satranç turnuvası", "Sınıflar arası", t, "K")
        assertNull(k.buyuk)
        assertEquals(listOf("Sınıflar arası"), k.maddeler)
    }
}
