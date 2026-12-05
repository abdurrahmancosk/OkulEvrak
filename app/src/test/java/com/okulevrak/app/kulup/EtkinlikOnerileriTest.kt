package com.okulevrak.app.kulup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EtkinlikOnerileriTest {

    @Test
    fun afisGeren_baslik_urunTuru() {
        assertEquals(UrunTuru.AFIS, EtkinlikOnerileri.urunTuru("Matematik AFİŞİ hazırlama"))
        assertEquals(UrunTuru.AFIS, EtkinlikOnerileri.urunTuru("Kulüp posteri"))
        assertNull(EtkinlikOnerileri.urunTuru("Kitap okuma saati"))
    }

    @Test
    fun alternatifler_mevcutuCikarir_dijitalVeDolu() {
        val plan = listOf("Sayılar tarihi konferansı", "Matematik günü afişi")
        val o = EtkinlikOnerileri.alternatifler(plan, "sayılar tarihi konferansı")
        assertFalse(o.any { it.baslik.equals("sayılar tarihi konferansı", ignoreCase = true) })
        assertTrue(o.size <= 8)
        // Plandaki afiş etkinliği ve dijital öneriler listede olur
        assertTrue(o.any { it.baslik == "Matematik günü afişi" && it.urun == UrunTuru.AFIS })
        assertTrue(o.any { it.urun == null })
    }
}
