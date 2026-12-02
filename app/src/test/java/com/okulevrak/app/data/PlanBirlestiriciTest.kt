package com.okulevrak.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketYukleyici
import com.okulevrak.app.data.paket.PlanBirlestirici
import com.okulevrak.app.testKatalogu
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Eski (plansız) paketle kurulmuş verilere, diğer verilere dokunmadan plan eklenmesi. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PlanBirlestiriciTest {
    private lateinit var db: OkulEvrakDatabase
    private val metin by lazy { javaClass.getResource("/ornek-kurulum.json")!!.readText() }

    @Before
    fun kur() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), OkulEvrakDatabase::class.java)
            .allowMainThreadQueries().build()
    }

    @After
    fun kapat() = db.close()

    @Test
    fun plansizKurulumaPlanlarEklenir() = runBlocking {
        // 0.2.x durumu: planlar olmadan içe aktarılmış paket
        val plansiz = KurulumPaketi.ayristir(metin).let { p ->
            p.copy(yillikPlanlar = emptyList(), sinifDersleri = p.sinifDersleri.map { it.copy(plan = null) }, profil = null)
        }
        val yilId = PaketYukleyici(db, testKatalogu).yukle(plansiz)
        assertEquals(0, db.planDao().planlar(yilId).first().size)
        val surumOncesi = db.programDao().surumleriGetir(yilId).size

        val birlestirici = PlanBirlestirici(db, testKatalogu)
        assertEquals(PlanBirlestirici.Sonuc(baglanan = 6, eslesen = 6), birlestirici.birlestir(KurulumPaketi.ayristir(metin)))
        // ikinci kez: değişiklik yok
        assertEquals(PlanBirlestirici.Sonuc(baglanan = 0, eslesen = 6), birlestirici.birlestir(KurulumPaketi.ayristir(metin)))

        val depo = Depo(db, testKatalogu)
        val g = depo.gunProgrami(LocalDate.of(2026, 12, 2)).first()
        assertEquals("MAT.U.1.2.1", g.dersler.single { it.saat.no == 2 }.planSatiri?.ciktiKodu) // 11-A paketteki plan
        assertEquals("H.2.1", g.dersler.single { it.saat.no == 6 }.planSatiri?.ciktiKodu)
        assertNull(db.sinifDersDao().ayrintilariGetir(yilId).single { it.dersKod == "MTU" }.yillikPlanId)
        assertEquals(surumOncesi, db.programDao().surumleriGetir(yilId).size)
    }
}
