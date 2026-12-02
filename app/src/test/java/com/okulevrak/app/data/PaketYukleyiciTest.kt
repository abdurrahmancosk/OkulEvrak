package com.okulevrak.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketYukleyici
import com.okulevrak.app.domain.GunProgrami
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PaketYukleyiciTest {
    private lateinit var db: OkulEvrakDatabase
    private val paket by lazy { KurulumPaketi.ayristir(javaClass.getResource("/ornek-kurulum.json")!!.readText()) }

    @Before
    fun kur() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), OkulEvrakDatabase::class.java)
            .allowMainThreadQueries().build()
    }

    @After
    fun kapat() = db.close()

    @Test
    fun paketYuklenirVeBugunEkraniDogruDersiGosterir() = runBlocking {
        PaketYukleyici(db).yukle(paket)
        val depo = Depo(db)

        val g = depo.gunProgrami(LocalDate.of(2026, 12, 2)).first()
        assertEquals(GunProgrami.Durum.NORMAL, g.durum)
        assertEquals(11, g.okulHaftasi)
        assertEquals("HZ-B", g.dersler.single { it.saat.no == 6 }.sinifDers.sinifAd)

        assertEquals("Bahçe", depo.nobetYeri(LocalDate.of(2026, 12, 7)).first())
        assertEquals("Giriş kat", depo.nobetYeri(LocalDate.of(2026, 12, 14)).first())
        assertEquals("Örnek Sosyal Bilimler Lisesi", db.profilDao().getir()!!.okulAdi)
    }

    @Test
    fun ikinciKezYuklemekKopyaOlusturmaz() = runBlocking {
        PaketYukleyici(db).yukle(paket)
        val yilId = PaketYukleyici(db).yukle(paket)
        assertEquals(4, db.programDao().surumleriGetir(yilId).size)
        assertEquals(7, db.sinifDersDao().ayrintilariGetir(yilId).size)
        assertEquals(5, db.dersDao().tumunuGetir().size)
        assertEquals(8, db.tatilDao().tatillerGetir(yilId).size)
        assertEquals(1, db.yilDao().sayi())
    }
}
