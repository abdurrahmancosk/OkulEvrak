package com.okulevrak.app.odev

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.DavranisKaydi
import com.okulevrak.app.data.model.DavranisTuru
import com.okulevrak.app.data.model.DonemOlcegi
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.KitapDurumu
import com.okulevrak.app.data.model.KitapKontrolKaydi
import com.okulevrak.app.data.model.KitapKontrolu
import com.okulevrak.app.data.model.Odev
import com.okulevrak.app.data.model.OdevDurumu
import com.okulevrak.app.data.model.OdevKontrolu
import com.okulevrak.app.data.model.OdevTuru
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.model.TahtaKaydi
import com.okulevrak.app.data.model.TahtaSonucu
import com.okulevrak.app.domain.DonemNotuHesaplayici
import com.okulevrak.app.domain.ProjeOlcegi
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

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DonemNotuHesaplayiciTest {
    private lateinit var db: OkulEvrakDatabase

    @Before
    fun kur() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OkulEvrakDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun kapat() = db.close()

    @Test
    fun kontrolListelerindenNotlarVeElleToplam() = runBlocking {
        val dao = db.odevDao()
        val yilId = db.yilDao().ekle(EgitimYili(ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7), bitis = LocalDate.of(2027, 6, 18), aktif = true))
        val yil = EgitimYili(id = yilId, ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7), bitis = LocalDate.of(2027, 6, 18))
        val sinifId = db.sinifDao().ekle(Sinif(ad = "9-A", seviye = Seviye.S9))
        val ogr = dao.ogrenciKaydet(SinifOgrencisi(sinifId = sinifId, okulNo = "101", adSoyad = "Deniz Aksoy"))
        val odev = dao.odevKaydet(Odev(yilId = yilId, sinifId = sinifId, icerik = "Ödev", verilis = LocalDate.of(2026, 11, 20),
            teslim = LocalDate.of(2026, 12, 10), tur = OdevTuru.EV))
        dao.odevKontrolleriKaydet(listOf(OdevKontrolu(odev, ogr, OdevDurumu.YAPTI)))
        val kontrol = dao.kitapKontroluKaydet(KitapKontrolu(yilId = yilId, sinifId = sinifId, tarih = LocalDate.of(2026, 12, 3)))
        dao.kitapKayitlariKaydet(listOf(KitapKontrolKaydi(kontrol, ogr, KitapDurumu.GETIRDI)))
        dao.tahtaKaydiKaydet(TahtaKaydi(yilId = yilId, sinifId = sinifId, ogrenciId = ogr, tarih = LocalDate.of(2026, 12, 3), dersNo = 1, sonuc = TahtaSonucu.COZDU))
        dao.davranisEkle(DavranisKaydi(yilId = yilId, sinifId = sinifId, ogrenciId = ogr, tarih = LocalDate.of(2026, 12, 3), dersNo = 1, tur = DavranisTuru.GEC_GELDI))
        dao.davranisEkle(DavranisKaydi(yilId = yilId, sinifId = sinifId, ogrenciId = ogr, tarih = LocalDate.of(2026, 12, 4), dersNo = 2, tur = DavranisTuru.GEC_GELDI))

        DonemNotuHesaplayici.yenile(dao, yil, sinifId, 1)
        val notlar = dao.donemNotlari(yilId, 1).first()
        val perf = notlar.single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }
        val ders = notlar.single { it.olcek == DonemOlcegi.DERS_ICI }
        // Veriden gelen 7 ölçüt 5, kalan 13 ölçüt 3 → 35 + 39
        assertEquals(74, perf.toplam)
        // Geç gelme 2 kayıt → 3 (zamanında girer), akış/uyku 0 → 5; kalan 18 ölçüt 3 → 54 + 3 + 5
        assertEquals(62, ders.toplam)
        assertFalse(perf.elleGirildi)

        DonemNotuHesaplayici.toplamGir(dao, yil, sinifId, 1, ogr, DonemOlcegi.PERFORMANS_ODEV, 80)
        val perf2 = dao.donemNotlari(yilId, 1).first().single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }
        assertTrue(perf2.elleGirildi)
        assertEquals(80, perf2.toplam)
        assertEquals(80, ProjeOlcegi.puanTam(ProjeOlcegi.duzeyleriOku(perf2.duzeyler)))

        DonemNotuHesaplayici.eokulIsaretle(dao, yilId, 1, ogr, DonemOlcegi.PERFORMANS_ODEV, true)
        DonemNotuHesaplayici.yenile(dao, yil, sinifId, 1)
        assertTrue(dao.donemNotlari(yilId, 1).first().single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }.eokulIslendi)

        // Etki ayarları: ödev etkisi 0 → ödev ölçütleri serbest (toplama göre); 50 → 4 düzeyine karışır
        val odevKapali = mapOf(com.okulevrak.app.domain.DonemNotuHesaplayici.VeriKaynagi.ODEV to 0)
        DonemNotuHesaplayici.toplamGir(dao, yil, sinifId, 1, ogr, DonemOlcegi.PERFORMANS_ODEV, null, odevKapali)
        assertEquals(70, dao.donemNotlari(yilId, 1).first().single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }.toplam)
        val odevYari = mapOf(com.okulevrak.app.domain.DonemNotuHesaplayici.VeriKaynagi.ODEV to 50)
        DonemNotuHesaplayici.yenile(dao, yil, sinifId, 1, odevYari)
        assertEquals(72, dao.donemNotlari(yilId, 1).first().single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }.toplam)

        // Toplam değişince e-Okul işareti kalkar
        DonemNotuHesaplayici.toplamGir(dao, yil, sinifId, 1, ogr, DonemOlcegi.PERFORMANS_ODEV, 70)
        assertFalse(dao.donemNotlari(yilId, 1).first().single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }.eokulIslendi)
    }
}
