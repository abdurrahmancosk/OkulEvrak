package com.okulevrak.app.belge

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.BelgeTuru
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Kişiye özel APK'ya gömülen okul belgeleri (gerçek belgeler depoda yoktur; liste biçimi uydurma verilerle). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class GomuluBelgelerTest {
    @Test
    fun listeOkunur() {
        val l = GomuluBelgeler.ayristir("""[{"dosya":"a.pdf","baslik":"Sene Başı Öğretmenler Kurulu","tur":"OGRETMENLER_KURULU","tarih":"2026-09-07"},
            {"dosya":"b.jpg","baslik":"Liste","tur":"BILINMEYEN","tarih":"2026-09-08"}]""")
        assertEquals(listOf(BelgeTuru.OGRETMENLER_KURULU, BelgeTuru.DIGER), l.map { it.tur })
        assertEquals(LocalDate.of(2026, 9, 7), l[0].tarih)
    }

    @Test
    fun belgelerBirKezEklenir() = runBlocking {
        val baglam = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(baglam, OkulEvrakDatabase::class.java).allowMainThreadQueries().build()
        val ilk = GomuluBelgeler.uygula(baglam, db) // gömülü belge yoksa 0
        assertEquals(ilk, db.belgeDao().belgeler().first().size)
        assertEquals(0, GomuluBelgeler.uygula(baglam, db))
        assertEquals(ilk, db.belgeDao().belgeler().first().size)
        db.close()
    }
}
