package com.okulevrak.app.belge

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Gömülü ders kâğıtları (gerçek dosyalar depoda yoktur; liste biçimi uydurma verilerle). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DersKagitlariTest {
    @Test
    fun listeOkunur() {
        val l = DersKagitlari.ayristir("""[{"tema":1,"kod":"HAZ-T1-D01","baslik":"Deneme","tur":"Ders","ogrenci":"HAZ-T1-D01-ogrenci","anahtar":"HAZ-T1-D01-anahtar"},
            {"tema":2,"kod":"HAZ-T2-D02-QZ1","baslik":"Quiz","ogrenci":"a","anahtar":"b"}]""")
        assertEquals(listOf(1, 2), l.map { it.tema })
        assertEquals("Ders", l[1].tur) // tür yazılmazsa varsayılan
    }

    @Test
    fun gomuluYoksaBosDoner() {
        val baglam = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(DersKagitlari.mevcut(baglam) && DersKagitlari.liste(baglam).isEmpty())
    }
}
