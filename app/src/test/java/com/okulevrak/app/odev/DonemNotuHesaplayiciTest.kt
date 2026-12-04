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
    private val tarih = LocalDate.of(2026, 12, 3)

    @Before
    fun kur() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OkulEvrakDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun kapat() = db.close()

    private class Kurulum(val yil: EgitimYili, val sinifId: Long, val ogr: Long)

    private suspend fun kurulum(): Kurulum {
        val yilId = db.yilDao().ekle(EgitimYili(ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7), bitis = LocalDate.of(2027, 6, 18), aktif = true))
        val yil = EgitimYili(id = yilId, ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7), bitis = LocalDate.of(2027, 6, 18))
        val sinifId = db.sinifDao().ekle(Sinif(ad = "9-A", seviye = Seviye.S9))
        val ogr = db.odevDao().ogrenciKaydet(SinifOgrencisi(sinifId = sinifId, okulNo = "101", adSoyad = "Deniz Aksoy"))
        return Kurulum(yil, sinifId, ogr)
    }

    private suspend fun tahta(k: Kurulum, sonuc: TahtaSonucu) =
        db.odevDao().tahtaKaydiKaydet(TahtaKaydi(yilId = k.yil.id, sinifId = k.sinifId, ogrenciId = k.ogr, tarih = tarih, dersNo = 1, sonuc = sonuc))

    private suspend fun davranis(k: Kurulum, tur: DavranisTuru, gun: LocalDate = tarih) =
        db.odevDao().davranisEkle(DavranisKaydi(yilId = k.yil.id, sinifId = k.sinifId, ogrenciId = k.ogr, tarih = gun, dersNo = 2, tur = tur))

    private suspend fun notlar(k: Kurulum) = db.odevDao().donemNotlari(k.yil.id, 1).first()

    @Test
    fun veridenNotlar_kaynaklarinPaylari_ve_eokulIsareti() = runBlocking {
        val k = kurulum()
        val dao = db.odevDao()
        val odev = dao.odevKaydet(Odev(yilId = k.yil.id, sinifId = k.sinifId, icerik = "Ödev", verilis = LocalDate.of(2026, 11, 20),
            teslim = LocalDate.of(2026, 12, 10), tur = OdevTuru.EV))
        dao.odevKontrolleriKaydet(listOf(OdevKontrolu(odev, k.ogr, OdevDurumu.YAPTI)))
        val kontrol = dao.kitapKontroluKaydet(KitapKontrolu(yilId = k.yil.id, sinifId = k.sinifId, tarih = tarih))
        dao.kitapKayitlariKaydet(listOf(KitapKontrolKaydi(kontrol, k.ogr, KitapDurumu.GETIRDI)))
        tahta(k, TahtaSonucu.COZDU)
        davranis(k, DavranisTuru.GEC_GELDI)
        davranis(k, DavranisTuru.GEC_GELDI, LocalDate.of(2026, 12, 4))

        DonemNotuHesaplayici.yenile(dao, k.yil, k.sinifId, 1)
        // Tahta, ödev ve kitap hepsi tam: 50 + 30 + 20 = 100
        assertEquals(100, notlar(k).single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }.toplam)
        // Geç gelme 2 kayıt → düzey 3 (4 ölçüt: 12); diğer dört kaynak tam (4 × 4 × 5 = 80)
        val ders = notlar(k).single { it.olcek == DonemOlcegi.DERS_ICI }
        assertEquals(92, ders.toplam)
        assertFalse(ders.elleGirildi)
        assertEquals(100, ProjeOlcegi.puanTam(ProjeOlcegi.duzeyleriOku(notlar(k).single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }.duzeyler)))

        DonemNotuHesaplayici.eokulIsaretle(dao, k.yil.id, 1, k.ogr, DonemOlcegi.PERFORMANS_ODEV, true)
        DonemNotuHesaplayici.yenile(dao, k.yil, k.sinifId, 1)
        assertTrue(notlar(k).single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }.eokulIslendi)

        // Yeni kalkış (yardımla, 2 puan): tahta oranı (3/3 + 2/3)/2 = 5/6 → düzey 4 (40) + ödev 30 + kitap 20 = 90; işaret kalkar
        tahta(k, TahtaSonucu.YARDIMLA)
        DonemNotuHesaplayici.yenile(dao, k.yil, k.sinifId, 1)
        val guncel = notlar(k).single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }
        assertEquals(90, guncel.toplam)
        assertFalse(guncel.eokulIslendi)
    }

    @Test
    fun tahtaYuzde50_ozgunSoruDahil_veEksikVeriOrta() = runBlocking {
        val k = kurulum()
        tahta(k, TahtaSonucu.YARDIMLA)
        DonemNotuHesaplayici.yenile(db.odevDao(), k.yil, k.sinifId, 1)
        // Tahta oranı 2/3 → düzey 3 (30). Ödev ve kitap yok: Orta (18 + 12). Toplam 60.
        assertEquals(60, notlar(k).single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }.toplam)

        davranis(k, DavranisTuru.OZGUN_SORU_SORDU)
        DonemNotuHesaplayici.yenile(db.odevDao(), k.yil, k.sinifId, 1)
        // Özgün soru +3 ek puan: (2 + 3) / 3 → en çok 1 → düzey 5 (50). 50 + 18 + 12 = 80.
        assertEquals(80, notlar(k).single { it.olcek == DonemOlcegi.PERFORMANS_ODEV }.toplam)
    }

    @Test
    fun dersIci_besOlumsuzKaynakEsitPay_saygisizlikDahil() = runBlocking {
        val k = kurulum()
        davranis(k, DavranisTuru.OGRETMENE_SAYGISIZ)
        repeat(3) { davranis(k, DavranisTuru.ARKADASA_SAYGISIZ) }
        DonemNotuHesaplayici.yenile(db.odevDao(), k.yil, k.sinifId, 1)
        // Öğretmene 1 kayıt → 4 (16); arkadaşa 3 kayıt → 2 (8); geç, akış, uyku yok → 5 × 3 × 4 = 60. Toplam 84.
        assertEquals(84, notlar(k).single { it.olcek == DonemOlcegi.DERS_ICI }.toplam)
    }

    @Test
    fun veriYoksa_notYazilmaz() = runBlocking {
        val k = kurulum()
        DonemNotuHesaplayici.yenile(db.odevDao(), k.yil, k.sinifId, 1)
        assertTrue(notlar(k).isEmpty())
    }
}
