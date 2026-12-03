package com.okulevrak.app.data

import com.okulevrak.app.testKatalogu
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
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * Depoya konmayan (kişisel) bir kurulum paketini doğrular:
 * `OKULEVRAK_PAKET=/yol/paket.json ./gradlew testDebugUnitTest --tests '*HariciPaketTest*'`
 * Ortam değişkeni yoksa test atlanır.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HariciPaketTest {
    @Test
    fun hariciPaketYuklenir() = runBlocking {
        val yol = System.getenv("OKULEVRAK_PAKET")
        assumeTrue("OKULEVRAK_PAKET tanımlı değil", !yol.isNullOrBlank())
        val paket = KurulumPaketi.ayristir(File(yol!!).readText())
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), OkulEvrakDatabase::class.java).build()
        try {
            PaketYukleyici(db, testKatalogu).yukle(paket)
            paket.ozet().forEach { (k, v) -> println("$k: $v") }
            val g = Depo(db, testKatalogu).gunProgrami(LocalDate.of(2026, 12, 2)).first()
            assertEquals(GunProgrami.Durum.NORMAL, g.durum)
            // Sınıf listeleri: her öğrenci kendi sınıfına eklenmiş olmalı (adlar yazdırılmaz)
            val siniflar = db.sinifDao().tumu().first()
            val beklenen = paket.sinifOgrencileri.groupingBy { it.sinif }.eachCount()
            beklenen.forEach { (sinif, n) ->
                val s = siniflar.first { it.ad == sinif }
                assertEquals("$sinif öğrenci sayısı", n, db.odevDao().ogrencileriGetir(s.id).size)
            }
            println("Sınıf listeleri: " + beklenen)
            println("2 Aralık 2026: " + g.dersler.joinToString { "${it.saat.no}.${it.sinifDers.sinifAd}=${it.planSatiri?.ciktiKodu ?: "-"}" })
        } finally {
            db.close()
        }
    }
}
