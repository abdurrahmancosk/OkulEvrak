package com.okulevrak.app.odev

import com.okulevrak.app.data.model.KitapDurumu
import com.okulevrak.app.data.model.TahtaSonucu
import com.okulevrak.app.domain.DonemHesabi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DonemHesabiTest {

    @Test
    fun kitapOrani_okulda_yok_sayilmaz() {
        assertEquals(0.5, DonemHesabi.kitapOrani(listOf(KitapDurumu.GETIRDI, KitapDurumu.GETIRMEDI, KitapDurumu.OKULDA_YOK))!!, 0.001)
        assertNull(DonemHesabi.kitapOrani(listOf(KitapDurumu.OKULDA_YOK)))
    }

    @Test
    fun tahtaOrani_atlaVeDersteYokSayilmaz() {
        val o = DonemHesabi.tahtaOrani(listOf(TahtaSonucu.COZDU, TahtaSonucu.KISMEN, TahtaSonucu.ATLANDI, TahtaSonucu.DERSTE_YOK))!!
        assertEquals(4.0 / 6.0, o, 0.001)
        assertNull(DonemHesabi.tahtaOrani(listOf(TahtaSonucu.ATLANDI)))
    }
}
