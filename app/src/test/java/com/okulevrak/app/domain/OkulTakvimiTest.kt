package com.okulevrak.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class OkulTakvimiTest {
    private fun hafta(y: Int, a: Int, g: Int) =
        OkulTakvimi.okulHaftasi(TestVerisi.yil, TestVerisi.tatiller, LocalDate.of(y, a, g))

    @Test
    fun yillikPlandakiHaftaNumaralariylaUyumlu() {
        assertEquals(1, hafta(2026, 9, 14))
        assertEquals(3, hafta(2026, 10, 2))
        assertEquals(7, hafta(2026, 10, 29))   // kısmi tatil haftası sayılır
        assertEquals(9, hafta(2026, 11, 13))
        assertEquals(10, hafta(2026, 11, 23))  // ara tatil haftası atlanır
        assertEquals(11, hafta(2026, 12, 2))
        assertEquals(18, hafta(2027, 1, 22))
        assertEquals(19, hafta(2027, 2, 8))    // yarıyıl tatilinin iki haftası atlanır
        assertEquals(22, hafta(2027, 3, 5))
        assertEquals(23, hafta(2027, 3, 15))
        assertEquals(32, hafta(2027, 5, 20))
        assertEquals(37, hafta(2027, 6, 25))
    }

    @Test
    fun tatilHaftasiVeYilDisiNull() {
        assertNull(hafta(2026, 11, 18))
        assertNull(hafta(2027, 2, 1))
        assertNull(hafta(2026, 9, 11))
        assertNull(hafta(2027, 6, 28))
    }

    @Test
    fun yarimGunTatilSadeceOgledenSonrayiKapsar() {
        val t = TestVerisi.tatiller
        val gun = LocalDate.of(2026, 10, 28)
        assertNull(OkulTakvimi.dersTatilde(t, gun, 5))
        assertEquals("Cumhuriyet Bayramı arifesi", OkulTakvimi.dersTatilde(t, gun, 6)?.ad)
        assertNull(OkulTakvimi.tamGunTatil(t, gun))
    }
}
