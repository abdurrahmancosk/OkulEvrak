package com.okulevrak.app.odev

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.Odev
import com.okulevrak.app.data.model.OdevTuru
import com.okulevrak.app.data.model.ProjeDegerlendirmesi
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.domain.OdevTakvimi
import com.okulevrak.app.domain.ProjeBelgesi
import com.okulevrak.app.domain.ProjeKonulari
import com.okulevrak.app.domain.ProjeOlcegi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ProjeTest {
    private lateinit var db: OkulEvrakDatabase

    @Before
    fun kur() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OkulEvrakDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun kapat() = db.close()

    @Test
    fun olcekAgirliklariYuzdur() {
        assertEquals(ProjeOlcegi.TOPLAM, ProjeOlcegi.OLCUTLER.sumOf { it.agirlik })
        assertTrue(ProjeOlcegi.OLCUTLER.all { it.aciklamalar.size == 5 })
    }

    @Test
    fun puanVeDerece() {
        val n = ProjeOlcegi.OLCUTLER.size
        assertEquals(100.0, ProjeOlcegi.puan(List(n) { 4 }), 0.001)
        assertEquals(75.0, ProjeOlcegi.puan(List(n) { 3 }), 0.001)
        assertEquals(0.0, ProjeOlcegi.puan(List(n) { 0 }), 0.001)
        assertEquals("Pekiyi", ProjeOlcegi.derece(85.0))
        assertEquals("İyi", ProjeOlcegi.derece(84.99))
        assertEquals("Orta", ProjeOlcegi.derece(60.0))
        assertEquals("Geçer", ProjeOlcegi.derece(59.99))
        assertEquals("Geçmez", ProjeOlcegi.derece(49.99))
        // Bozuk/eksik kayıt sıfır sayılır
        assertEquals(listOf(4, 0, 0, 0, 0, 0), ProjeOlcegi.duzeyleriOku("4"))
        assertEquals(listOf(4, 3, 2, 1, 0, 4), ProjeOlcegi.duzeyleriOku(ProjeOlcegi.duzeyleriYaz(listOf(4, 3, 2, 1, 0, 4))))
    }

    @Test
    fun duyuruOnIsgunuIcinde() {
        // Perşembe 15 Nisan 2027 teslim → 10 işgünü sonra Perşembe 29 Nisan
        assertEquals(LocalDate.of(2027, 4, 29), ProjeOlcegi.duyuruSonGunu(LocalDate.of(2027, 4, 15)))
        // Cuma teslim → hafta sonu sayılmaz
        assertEquals(LocalDate.of(2027, 4, 30), ProjeOlcegi.duyuruSonGunu(LocalDate.of(2027, 4, 16)))
    }

    @Test
    fun teslimHaftasi15Nisan() {
        val h = OdevTakvimi.projeTeslimHaftasi(LocalDate.of(2026, 10, 5))
        assertEquals(LocalDate.of(2027, 4, 12)..LocalDate.of(2027, 4, 18), h)
        // Ocak-Haziran'da verilen proje de aynı yılın 15 Nisan haftasına bağlanır
        assertEquals(LocalDate.of(2027, 4, 12)..LocalDate.of(2027, 4, 18), OdevTakvimi.projeTeslimHaftasi(LocalDate.of(2027, 2, 1)))
    }

    @Test
    fun konuListesiBirKezEklenirKullaniciyaDokunulmaz() = runBlocking {
        val konular = listOf(
            KurulumPaketi.ProjeKonusuBilgisi(Seviye.HZ, "Fraktallar", "Koch"),
            KurulumPaketi.ProjeKonusuBilgisi(Seviye.S9, "Fraktallar", ""),
        )
        ProjeKonulari.ekle(db, konular)
        ProjeKonulari.ekle(db, konular)
        val dao = db.odevDao()
        assertEquals(1, dao.projeKonulari(Seviye.HZ).first().size)
        assertEquals(1, dao.projeKonulari(Seviye.S9).first().size)
        // Öğretmenin sildiği konu paket yeniden uygulanınca da geri gelir (aynı ad yoksa eklenir) ama başkaları çoğalmaz
        dao.projeKonusuSil(dao.projeKonulari(Seviye.HZ).first().single().id)
        ProjeKonulari.ekle(db, konular)
        assertEquals(1, dao.projeKonulari(Seviye.HZ).first().size)
    }

    @Test
    fun degerlendirmeOgrenciSilininceGider() = runBlocking {
        val dao = db.odevDao()
        val yilId = db.yilDao().ekle(com.okulevrak.app.data.model.EgitimYili(ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7),
            bitis = LocalDate.of(2027, 6, 18), aktif = true))
        val sinif = db.sinifDao().ekle(Sinif(ad = "HZ-A", seviye = Seviye.HZ))
        dao.ogrenciKaydet(SinifOgrencisi(sinifId = sinif, okulNo = "101", adSoyad = "Deniz Aksoy"))
        val ogr = dao.ogrencileriGetir(sinif).single()
        val odev = dao.odevKaydet(Odev(yilId = yilId, sinifId = sinif, icerik = "Fraktallar", verilis = LocalDate.of(2026, 12, 2),
            teslim = LocalDate.of(2027, 4, 15), tur = OdevTuru.PROJE))
        dao.projeDegerlendirmesiKaydet(ProjeDegerlendirmesi(odev, ogr.id, "4,4,3,3,2,4"))
        assertEquals(1, dao.projeDegerlendirmeleri(odev).first().size)
        // Aynı öğrenci için ikinci kayıt güncellenir
        dao.projeDegerlendirmesiKaydet(ProjeDegerlendirmesi(odev, ogr.id, "4,4,4,4,4,4"))
        assertEquals(100, ProjeOlcegi.puanTam(ProjeOlcegi.duzeyleriOku(dao.projeDegerlendirmeleri(odev).first().single().duzeyler)))
        dao.ogrenciSil(ogr.id)
        assertTrue(dao.projeDegerlendirmeleri(odev).first().isEmpty())
    }

    @Test
    fun olcekBelgesiOlusur() {
        val bos = ProjeBelgesi.olcek("Örnek Anadolu Lisesi", "2026-2027", "Ayşe Yılmaz")
        assertTrue(bos.ogeler.any { it is com.okulevrak.app.belge.Oge.Tablo })
        val dolu = ProjeBelgesi.olcek("Örnek Anadolu Lisesi", "2026-2027", "Ayşe Yılmaz", "Deniz Aksoy", "HZ-A", "Fraktallar",
            LocalDate.of(2027, 4, 15), listOf(4, 3, 3, 2, 4, 4), "Güzel çalışma")
        val tablo = dolu.ogeler.filterIsInstance<com.okulevrak.app.belge.Oge.Tablo>().single()
        assertTrue(tablo.satirlar[0][1].startsWith("[X] "))
        assertTrue(tablo.satirlar[1][2].startsWith("[X] "))
    }
}
