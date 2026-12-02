package com.okulevrak.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketYukleyici
import com.okulevrak.app.testKatalogu
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DepoDefterTest {
    private lateinit var db: OkulEvrakDatabase
    private lateinit var depo: Depo
    private val gun = LocalDate.of(2026, 12, 2)
    private val simdi = LocalDateTime.of(2026, 12, 2, 16, 0)

    @Before
    fun kur() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), OkulEvrakDatabase::class.java)
            .allowMainThreadQueries().build()
        PaketYukleyici(db, testKatalogu).yukle(KurulumPaketi.ayristir(javaClass.getResource("/ornek-kurulum.json")!!.readText()))
        depo = Depo(db, testKatalogu)
    }

    @After
    fun kapat() = db.close()

    private suspend fun ders(no: Int) = depo.gunProgrami(gun).first().dersler.single { it.saat.no == no }

    @Test
    fun yazildiIsaretlenirVeBosluktanKalkar() = runBlocking {
        val once = depo.defterBosluklari { simdi }.first().count { it.tarih == gun }
        assertEquals(7, once)
        depo.defterYazildi(gun, ders(6), true)
        assertTrue(ders(6).yazildi)
        assertEquals("H.2.1", ders(6).oturum?.let { o -> db.planDao().satirlar(ders(6).sinifDers.yillikPlanId!!).first().first { it.id == o.planSatiriId }.ciktiKodu })
        assertEquals(6, depo.defterBosluklari { simdi }.first().count { it.tarih == gun })
        depo.defterYazildi(gun, ders(6), false)
        assertFalse(ders(6).yazildi)
    }

    @Test
    fun islenemediVeTarihKadarYazildi() = runBlocking {
        depo.islenemedi(gun, ders(3), true, "Deneme sınavı")
        val d3 = ders(3)
        assertTrue(d3.islenemedi)
        assertEquals("Deneme sınavı", d3.oturum?.not)
        assertEquals(6, depo.defterBosluklari { simdi }.first().count { it.tarih == gun })
        depo.islenemedi(gun, ders(3), false)
        assertFalse(ders(3).islenemedi)

        depo.defterTamamTarihiAyarla(LocalDate.of(2026, 12, 1))
        val kalan = depo.defterBosluklari { simdi }.first()
        assertTrue(kalan.all { it.tarih == gun })
        depo.defterTamamTarihiAyarla(null)
        assertTrue(depo.defterBosluklari { simdi }.first().size > 100)
    }
}
