package com.okulevrak.app.odev

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.model.TahtaSonucu
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketYukleyici
import com.okulevrak.app.domain.SinifOgrencileri
import com.okulevrak.app.domain.TahtaSecici
import com.okulevrak.app.testKatalogu
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.random.Random

/** Tahtaya öğrenci kaldırma: eşit dağılım, atla, derste yok, sonuç işlenmeden devam edilmemesi, not hesabı (adlar uydurmadır). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TahtaTest {
    private val baglam = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: OkulEvrakDatabase
    private lateinit var depo: Depo
    private val paket by lazy { KurulumPaketi.ayristir(javaClass.getResource("/ornek-kurulum.json")!!.readText()) }
    private val gun = LocalDate.of(2026, 12, 2)
    private var sinif = 0L
    private var yil = 0L

    @Before
    fun kur() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(baglam, OkulEvrakDatabase::class.java).allowMainThreadQueries().build()
        PaketYukleyici(db, testKatalogu).yukle(paket)
        depo = Depo(db, testKatalogu)
        sinif = depo.gunProgrami(gun).first().dersler.first { it.tatil == null }.sinifDers.sinifId
        yil = depo.aktifYil.first()!!.id
    }

    @After
    fun kapat() = db.close()

    private suspend fun ogrenciler(n: Int): List<SinifOgrencisi> {
        db.odevDao().ogrencileriEkle((1..n).map { SinifOgrencisi(sinifId = sinif, okulNo = "${100 + it}", adSoyad = "Öğrenci $it") })
        return db.odevDao().ogrencileriGetir(sinif).sortedBy { it.okulNo }
    }

    private suspend fun sec(r: Random, sonuc: TahtaSonucu = TahtaSonucu.COZDU, dersNo: Int? = 2): SinifOgrencisi {
        val s = TahtaSecici.kaldir(db.odevDao(), yil, sinif, gun, dersNo, r) as TahtaSecici.Sonuc.Secildi
        TahtaSecici.sonucla(db.odevDao(), s.kayit.id, sonuc)
        return s.ogrenci
    }

    @Test
    fun yuzSoruSonundaHerkesEsitDagilir() = runBlocking {
        val liste = ogrenciler(25)
        val r = Random(7)
        var onceki = -1L
        repeat(400) {
            val o = sec(r)
            assertNotEquals("üst üste aynı öğrenci", onceki, o.id)
            onceki = o.id
            // Hiçbir an en çok kalkanla en az kalkan arasında FARK+1'den fazla fark olmaz
            val sayilar = db.odevDao().sinifinTahtaKayitlari(sinif).groupingBy { it.ogrenciId }.eachCount()
            val enAz = liste.minOf { sayilar[it.id] ?: 0 }
            val enCok = liste.maxOf { sayilar[it.id] ?: 0 }
            assertTrue("fark $enAz..$enCok", enCok - enAz <= TahtaSecici.FARK + 1)
        }
        val sayilar = db.odevDao().sinifinTahtaKayitlari(sinif).groupingBy { it.ogrenciId }.eachCount()
        assertEquals(400, sayilar.values.sum())
        liste.forEach { assertTrue("${it.adSoyad}: ${sayilar[it.id]}", (sayilar[it.id] ?: 0) in 14..18) }
        // Sıra tahmin edilemez: farklı tohumlarla farklı sıralar çıkar
    }

    @Test
    fun haftadaHerkesEsitYakinKalkar() = runBlocking {
        // 24 öğrenci; haftada 4 ders, derste 6 soru: iki haftada (48 soru) herkes tam 2 kez kalkar, hiç kimse hiç kalkmadan kalmaz
        val liste = ogrenciler(24)
        val r = Random(3)
        repeat(48) { sec(r, dersNo = 1 + it / 6 % 4) }
        val sayilar = db.odevDao().sinifinTahtaKayitlari(sinif).groupingBy { it.ogrenciId }.eachCount()
        liste.forEach { assertEquals(it.adSoyad, 2, sayilar[it.id]) }
    }

    @Test
    fun sonucIslenmedenYeniOgrenciSecilemez() = runBlocking {
        ogrenciler(5)
        val ilk = TahtaSecici.kaldir(db.odevDao(), yil, sinif, gun, 2, Random(1)) as TahtaSecici.Sonuc.Secildi
        val ikinci = TahtaSecici.kaldir(db.odevDao(), yil, sinif, gun, 2, Random(2))
        assertTrue(ikinci is TahtaSecici.Sonuc.Bekleyen)
        assertEquals(ilk.kayit.id, (ikinci as TahtaSecici.Sonuc.Bekleyen).kayit.id)
        // Başka derste de aynı bekleyen kayıt görünür
        assertTrue(TahtaSecici.kaldir(db.odevDao(), yil, sinif, gun.plusDays(1), 3, Random(3)) is TahtaSecici.Sonuc.Bekleyen)
        TahtaSecici.sonucla(db.odevDao(), ilk.kayit.id, TahtaSonucu.YARDIMLA)
        assertTrue(TahtaSecici.kaldir(db.odevDao(), yil, sinif, gun, 2, Random(4)) is TahtaSecici.Sonuc.Secildi)
    }

    @Test
    fun atlananOgrenciSonrakiSorudaYineSecilebilir() = runBlocking {
        val liste = ogrenciler(3)
        val r = Random(11)
        val atlanan = sec(r, TahtaSonucu.ATLANDI)
        // Atla kalkış sayılmaz
        assertEquals(0, TahtaSecici.sayi(atlanan, db.odevDao().sinifinTahtaKayitlari(sinif)))
        val sonraki = HashSet<Long>()
        repeat(12) { sonraki += sec(r).id }
        assertTrue("atlanan öğrenci yeniden seçilebilmeli", atlanan.id in sonraki)
        assertEquals(3, liste.size)
    }

    @Test
    fun dersteYokOgrenciYalnizOHerdeSecilmez() = runBlocking {
        val liste = ogrenciler(4)
        val yok = liste[0]
        TahtaSecici.dersteYok(db.odevDao(), yil, sinif, yok.id, gun, 2, true)
        val r = Random(5)
        val ikinciDers = HashSet<Long>()
        repeat(20) { assertNotEquals(yok.id, sec(r, dersNo = 2).id) }
        repeat(40) { ikinciDers += sec(r, dersNo = 4).id } // aynı gün sonraki derste derse gelmiş olabilir
        assertTrue(yok.id in ikinciDers)
        // İşaret kaldırılınca o derste de seçilebilir
        TahtaSecici.dersteYok(db.odevDao(), yil, sinif, yok.id, gun, 2, false)
        assertTrue(TahtaSecici.dersteOlmayanlar(db.odevDao().sinifinTahtaKayitlari(sinif), gun, 2).isEmpty())
        // Kayıt işlenirken seçilen öğrenci derste yoksa kalkış sayılmaz
        val s = TahtaSecici.kaldir(db.odevDao(), yil, sinif, gun, 6, Random(9)) as TahtaSecici.Sonuc.Secildi
        val once = TahtaSecici.sayi(s.ogrenci, db.odevDao().sinifinTahtaKayitlari(sinif)) // bekleyen kayıt dahil
        TahtaSecici.sonucla(db.odevDao(), s.kayit.id, TahtaSonucu.DERSTE_YOK)
        assertEquals(once - 1, TahtaSecici.sayi(s.ogrenci, db.odevDao().sinifinTahtaKayitlari(sinif)))
        assertTrue(s.ogrenci.id in TahtaSecici.dersteOlmayanlar(db.odevDao().sinifinTahtaKayitlari(sinif), gun, 6))
    }

    @Test
    fun herkesDerstedeYoksaSecilmez() = runBlocking {
        val liste = ogrenciler(2)
        liste.forEach { TahtaSecici.dersteYok(db.odevDao(), yil, sinif, it.id, gun, 2, true) }
        assertTrue(TahtaSecici.kaldir(db.odevDao(), yil, sinif, gun, 2) is TahtaSecici.Sonuc.HerkesYok)
        assertNull(TahtaSecici.sec(liste, db.odevDao().sinifinTahtaKayitlari(sinif), gun, 2))
    }

    @Test
    fun notHesabi() = runBlocking {
        val o = ogrenciler(1).single()
        // 10 kez kalkmış, toplam 21 puan: 30 üzerinden 21, 100 üzerinden 70
        val sonuclar = listOf(3, 3, 3, 3, 2, 2, 2, 1, 1, 1).map { p -> TahtaSonucu.entries.first { it.puan == p && it != TahtaSonucu.ISTEMEDI } }
        sonuclar.forEach { sec(Random(1), it) }
        val ozet = TahtaSecici.ozetler(listOf(o), db.odevDao().sinifinTahtaKayitlari(sinif)).single()
        assertEquals(10, ozet.kalkis)
        assertEquals(21, ozet.puan)
        assertEquals("21/30", ozet.puanMetni)
        assertEquals(70, ozet.yuzde)
        // Atla ve derste yok nota girmez; çözmek istemedi 0 puanla kalkış sayılır
        sec(Random(2), TahtaSonucu.ATLANDI)
        sec(Random(3), TahtaSonucu.ISTEMEDI)
        val ozet2 = TahtaSecici.ozetler(listOf(o), db.odevDao().sinifinTahtaKayitlari(sinif)).single()
        assertEquals(11, ozet2.kalkis)
        assertEquals("21/33", ozet2.puanMetni)
        assertEquals(64, ozet2.yuzde)
        assertNull(TahtaSecici.yuzde(0, 0))
    }

    @Test
    fun sonradanGelenOgrenciSurekliSecilmez() = runBlocking {
        ogrenciler(10)
        val r = Random(21)
        repeat(100) { sec(r) } // herkes ~10 kez kalktı
        SinifOgrencileri.kaydet(db, SinifOgrencisi(sinifId = sinif, okulNo = "999", adSoyad = "Yeni Gelen"))
        val yeni = db.odevDao().ogrencileriGetir(sinif).first { it.okulNo == "999" }
        assertTrue("başlangıç ${yeni.tahtaBaslangic}", yeni.tahtaBaslangic in 8..11)
        var yeniSayisi = 0
        repeat(22) { if (sec(r).id == yeni.id) yeniSayisi++ }
        assertTrue("yeni gelen $yeniSayisi kez seçildi", yeniSayisi in 1..4)
    }

    @Test
    fun kayitlarPaketYenidenYuklenincedeKalir() = runBlocking {
        ogrenciler(3)
        sec(Random(1), TahtaSonucu.COZDU)
        PaketYukleyici(db, testKatalogu).yukle(paket)
        val yeniYil = depo.aktifYil.first()!!.id
        assertEquals(1, db.odevDao().tahtaKayitlari(yeniYil, sinif).first().size)
    }
}
