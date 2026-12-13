package com.okulevrak.app.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.okulevrak.app.ui.screens.diger.NotAraci
import com.okulevrak.app.ui.screens.diger.NotAyari
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NotAyariTercihTest {
    @Test fun ayarlarYenidenAcilincaHatirlanir() {
        val tercih = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("test-kalem", Context.MODE_PRIVATE)
        tercih.edit().clear().commit()
        val a = NotAyari(tercih)
        assertEquals(NotAraci.DOLMA, a.arac)
        a.arac = NotAraci.KALEM; a.renk = 0xFFFFD600.toInt(); a.kalinlik = 0.01f
        a.arac = NotAraci.FOSFORLU; a.renk = 0xFF76FF03.toInt()
        a.arac = NotAraci.CIZGI_LAZER; a.lazerSuresi = 1; a.kesikli = true; a.otomatikDuzelt = false
        a.metinBicimiKaydet(0.04f, true, false, 3)
        val b = NotAyari(tercih)   // uygulama yeniden açıldı
        assertEquals(NotAraci.CIZGI_LAZER, b.arac)
        assertEquals(0xFFFFD600.toInt(), b.kalemRengi)
        assertEquals(0xFF76FF03.toInt(), b.fosforRengi)
        assertEquals(1, b.lazerSuresi)
        assertTrue(b.kesikli)
        assertEquals(false, b.otomatikDuzelt)
        assertEquals(0.04f, b.metinBoyut)
        assertTrue(b.metinKalin)
    }
}
