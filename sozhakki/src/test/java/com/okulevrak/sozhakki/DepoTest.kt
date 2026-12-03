package com.okulevrak.sozhakki

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.sozhakki.veri.Depo
import com.okulevrak.sozhakki.veri.ListeOkuyucu
import com.okulevrak.sozhakki.veri.Sonuc
import com.okulevrak.sozhakki.veri.SozVeritabani
import com.okulevrak.sozhakki.veri.Yedek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Söz verme, sonuç, atla, derste yok, ders süresi, liste yükleme/silme ve yedek (adlar uydurmadır). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DepoTest {
    private val baglam = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: SozVeritabani
    private lateinit var depo: Depo
    private var simdi = 1_796_300_000_000L // 2026-12-03 sabah
    private var sinifId = 0L
    private lateinit var ogr: List<Long>

    @Before
    fun kur() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(baglam, SozVeritabani::class.java).allowMainThreadQueries().build()
        depo = Depo(db) { simdi }
        val bloklar = ListeOkuyucu.dosyadan(javaClass.getResource("/puan-cizelgesi.xls")!!.readBytes())
        depo.listeEkle("puan-cizelgesi.xls", bloklar.zip(listOf("10A", "10B", "10C")) { b, ad -> ad to b.ogrenciler })
        sinifId = depo.siniflar.first().first { it.ad == "10A" }.id
        ogr = depo.durumlar(sinifId).first().map { it.ogrenci.id }
    }

    @After
    fun kapat() = db.close()

    private suspend fun sayi(id: Long) = depo.durumlar(sinifId).first().first { it.ogrenci.id == id }
    private fun ileri(dk: Int) { simdi += dk * 60_000L }

    @Test
    fun listeSiniflaraAyrilirVeAdlariVerilir() = runBlocking {
        val s = depo.sinifOzetleri.first()
        assertEquals(listOf("10A", "10B", "10C"), s.map { it.sinif.ad })
        assertEquals(listOf(10, 8, 12), s.map { it.ogrenciSayisi })
    }

    @Test
    fun sonucGirilmedenYeniSozVerilemez() = runBlocking {
        val s = depo.rastgeleSozVer(sinifId, ogr.take(3).toSet())!!
        assertEquals(Sonuc.BEKLIYOR, s.sonuc)
        assertTrue(runCatching { depo.rastgeleSozVer(sinifId, ogr.toSet()) }.exceptionOrNull() is Depo.BekleyenVar)
        assertTrue(runCatching { depo.sozVer(sinifId, ogr[5]) }.exceptionOrNull() is Depo.BekleyenVar)
        assertEquals(true, depo.sinifOzetleri.first().first { it.sinif.id == sinifId }.bekleyenVar)
        depo.sonucGir(s.id, Sonuc.DOGRU)
        assertNull(depo.bekleyen(sinifId))
        val d = sayi(s.ogrenciId)
        assertEquals(1, d.soz); assertEquals(1, d.arti); assertEquals(0, d.eksi)
        val s2 = depo.rastgeleSozVer(sinifId, ogr.take(3).toSet())!!
        assertNotEquals("üst üste aynı öğrenci", s.ogrenciId, s2.ogrenciId)
        depo.sonucGir(s2.id, Sonuc.YANLIS)
        assertEquals(1, sayi(s2.ogrenciId).eksi)
    }

    @Test
    fun yalnizcaParmakKaldiranlarArasindanSecilir() = runBlocking {
        val parmak = setOf(ogr[2], ogr[7])
        repeat(10) {
            val s = depo.rastgeleSozVer(sinifId, parmak, rastgele = Random(it))!!
            assertTrue(s.ogrenciId in parmak)
            depo.sonucGir(s.id, Sonuc.DOGRU)
        }
        assertEquals(10, sayi(ogr[2]).soz + sayi(ogr[7]).soz)
        assertTrue(kotlin.math.abs(sayi(ogr[2]).soz - sayi(ogr[7]).soz) <= 2)
    }

    @Test
    fun siniftanRastgeleDersteOlanlarArasindanVeFarkKuraliyla() = runBlocking {
        depo.yoklukDegistir(sinifId, ogr[0], true)
        val sinif = ogr.toSet()
        repeat(45) {
            val s = depo.rastgeleSozVer(sinifId, sinif, rastgele = Random(it))!!
            assertNotEquals(ogr[0], s.ogrenciId)
            depo.sonucGir(s.id, Sonuc.DOGRU)
            val sayilar = ogr.drop(1).map { o -> sayi(o).soz }
            assertTrue(sayilar.max() - sayilar.min() <= 2)
        }
        assertEquals(0, sayi(ogr[0]).soz)
        // 9 öğrenci, 45 söz: herkes 5
        assertTrue(ogr.drop(1).all { sayi(it).soz in 4..6 })
    }

    @Test
    fun atlaSayilmazVeSonrakiSorudaYineSecilebilir() = runBlocking {
        val s = depo.sozVer(sinifId, ogr[0])
        depo.atla(s.id)
        assertEquals(0, sayi(ogr[0]).soz)
        assertNull(depo.bekleyen(sinifId))
        // Aynı soruda atlanan hariç tutulur
        val s2 = depo.rastgeleSozVer(sinifId, setOf(ogr[0], ogr[1]), haric = setOf(ogr[0]))!!
        assertEquals(ogr[1], s2.ogrenciId)
        depo.sonucGir(s2.id, Sonuc.DOGRU)
        // Sonraki soruda yine seçilebilir
        val s3 = depo.rastgeleSozVer(sinifId, setOf(ogr[0]))!!
        assertEquals(ogr[0], s3.ogrenciId)
    }

    @Test
    fun dersteYokOgrenciBuDersteSecilmezSonrakiDersteSecilir() = runBlocking {
        val s = depo.sozVer(sinifId, ogr[0])
        depo.dersteYok(s.id)
        assertEquals(0, sayi(ogr[0]).soz)
        val oturum = depo.ders(sinifId)
        assertEquals(listOf(ogr[0]), depo.yoklar(oturum.id).first())
        assertNull(depo.rastgeleSozVer(sinifId, setOf(ogr[0])))
        // Blok ders: 40 dk sonra hâlâ aynı ders
        ileri(40)
        assertNull(depo.rastgeleSozVer(sinifId, setOf(ogr[0])))
        // 1 saat işlem yapılmazsa ders biter; aynı gün sonraki derste yine seçilebilir
        ileri(61)
        assertNotEquals(oturum.id, depo.ders(sinifId).id)
        assertEquals(ogr[0], depo.rastgeleSozVer(sinifId, setOf(ogr[0]))!!.ogrenciId)
    }

    @Test
    fun dersiBitirYokluklariKaldirir() = runBlocking {
        depo.yoklukDegistir(sinifId, ogr[3], true)
        assertNull(depo.rastgeleSozVer(sinifId, setOf(ogr[3])))
        depo.dersiBitir(sinifId)
        assertNotNull(depo.rastgeleSozVer(sinifId, setOf(ogr[3])))
    }

    @Test
    fun dogrudanSozUyarisi() = runBlocking {
        repeat(2) { depo.elleEkle(sinifId, ogr[0], Sonuc.DOGRU) }
        assertNull(depo.dogrudanUyari(sinifId, ogr[1], emptySet()))
        assertEquals(2, depo.dogrudanUyari(sinifId, ogr[0], emptySet()))
        // Karşılaştırma parmak kaldıranlarla
        repeat(2) { depo.elleEkle(sinifId, ogr[1], Sonuc.DOGRU) }
        assertNull(depo.dogrudanUyari(sinifId, ogr[0], setOf(ogr[0], ogr[1])))
    }

    @Test
    fun geriAlSonSonucuYenidenBekletir() = runBlocking {
        val s = depo.sozVer(sinifId, ogr[4])
        depo.sonucGir(s.id, Sonuc.YANLIS)
        val g = depo.geriAl(sinifId)!!
        assertEquals(s.id, g.id)
        assertEquals(Sonuc.BEKLIYOR, depo.bekleyen(sinifId)!!.sonuc)
        depo.sonucGir(s.id, Sonuc.DOGRU)
        assertEquals(1, sayi(ogr[4]).arti)
    }

    @Test
    fun sonradanEklenenOgrenciEnAzSayidanBaslar() = runBlocking {
        ogr.forEach { repeat(3) { _ -> depo.elleEkle(sinifId, it, Sonuc.DOGRU) } }
        depo.elleEkle(sinifId, ogr[0], Sonuc.DOGRU)
        depo.ogrenciEkle(sinifId, "999", "YENİ ÖĞRENCİ")
        val yeni = depo.durumlar(sinifId).first().first { it.ogrenci.okulNo == "999" }
        assertEquals(3, yeni.soz)
        assertEquals(0, yeni.arti)
    }

    @Test
    fun listeSilinceSiniflarVeKayitlarSilinir() = runBlocking {
        val s = depo.sozVer(sinifId, ogr[0]); depo.sonucGir(s.id, Sonuc.DOGRU)
        val listeId = depo.listeler.first().single().id
        depo.listeSil(listeId)
        assertTrue(depo.siniflar.first().isEmpty())
        assertTrue(db.dao().tumSozler().isEmpty())
        assertTrue(db.dao().tumOgrenciler().isEmpty())
    }

    @Test
    fun yeniDonemListesindeSinifAdiOnerilir() = runBlocking {
        val bloklar = ListeOkuyucu.dosyadan(javaClass.getResource("/puan-cizelgesi.xls")!!.readBytes())
        assertEquals(listOf("10A", "10B", "10C"), bloklar.map { depo.adOnerisi(it) })
        // Öğrencilerin çoğu değişmişse öneri yok
        val yabanci = ListeOkuyucu.Blok(null, (1..10).map { ListeOkuyucu.Ogr("${5000 + it}", "AD SOYAD") })
        assertNull(depo.adOnerisi(yabanci))
        // Dosyada ad varsa o kullanılır
        assertEquals("10B", depo.adOnerisi(ListeOkuyucu.Blok("10B", emptyList())))
    }

    @Test
    fun yedekGeriYuklenir() = runBlocking {
        val s = depo.sozVer(sinifId, ogr[0]); depo.sonucGir(s.id, Sonuc.DOGRU)
        depo.yoklukDegistir(sinifId, ogr[1], true)
        val yedek = Yedek.yaz(db)
        depo.listeSil(depo.listeler.first().single().id)
        Yedek.oku(db, yedek)
        assertEquals(listOf("10A", "10B", "10C"), depo.siniflar.first().map { it.ad })
        assertEquals(1, sayi(ogr[0]).arti)
        assertEquals(listOf(ogr[1]), depo.yoklar(depo.ders(sinifId).id).first())
        assertTrue(runCatching { Yedek.oku(db, "{}") }.exceptionOrNull() is Yedek.Hata)
    }
}
