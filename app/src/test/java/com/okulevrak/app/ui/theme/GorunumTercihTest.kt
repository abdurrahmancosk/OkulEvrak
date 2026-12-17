package com.okulevrak.app.ui.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GorunumTercihTest {
    @Test fun secimYoksaSeciliDegil() {
        val baglam = ApplicationProvider.getApplicationContext<Context>()
        baglam.getSharedPreferences("okulevrak", Context.MODE_PRIVATE).edit().clear().commit()
        GorunumTercihi.yukle(baglam)
        assertFalse(GorunumTercihi.secildi)
        assertNull(GorunumTercihi.renk())
        assertNull(GorunumTercihi.bicim())
    }

    @Test fun renkVeBicimYenidenAcilincaHatirlanir() {
        val baglam = ApplicationProvider.getApplicationContext<Context>()
        baglam.getSharedPreferences("okulevrak", Context.MODE_PRIVATE).edit().clear().commit()
        GorunumTercihi.yukle(baglam)
        GorunumTercihi.renkSec(baglam, "zumrut")
        assertFalse(GorunumTercihi.secildi)   // biçim de seçilmeden devam edilmez
        GorunumTercihi.bicimSec(baglam, "dogal")
        assertTrue(GorunumTercihi.secildi)
        GorunumTercihi.yukle(baglam)           // uygulama yeniden açıldı
        assertEquals("zumrut", GorunumTercihi.renk()?.id)
        assertEquals("dogal", GorunumTercihi.bicim()?.id)
    }

    @Test fun bilinmeyenKimlikYokSayilir() {
        val baglam = ApplicationProvider.getApplicationContext<Context>()
        baglam.getSharedPreferences("okulevrak", Context.MODE_PRIVATE).edit()
            .putString("gorunum.renk", "yok").putString("gorunum.bicim", "yok").commit()
        GorunumTercihi.yukle(baglam)
        assertFalse(GorunumTercihi.secildi)
    }

    @Test fun seceneklerSayisi() {
        assertEquals(14, RenkSecenekleri.TUMU.size)
        assertEquals(6, BicimSecenekleri.TUMU.size)
        assertEquals(RenkSecenekleri.TUMU.map { it.id }.distinct().size, RenkSecenekleri.TUMU.size)
    }
}
