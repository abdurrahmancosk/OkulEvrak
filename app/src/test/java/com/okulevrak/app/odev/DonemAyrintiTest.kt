package com.okulevrak.app.odev

import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.belge.Oge
import com.okulevrak.app.belge.TuvalCizici
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.DavranisKaydi
import com.okulevrak.app.data.model.DavranisTuru
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.OdevTuru
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.model.TahtaKaydi
import com.okulevrak.app.data.model.TahtaSonucu
import com.okulevrak.app.data.model.TemaSinavi
import com.okulevrak.app.domain.DonemBelgeleri
import com.okulevrak.app.domain.DonemNotuHesaplayici
import com.okulevrak.app.domain.NotAyrintisi
import com.okulevrak.app.domain.OnBesOlcek
import com.okulevrak.app.domain.ProjeOdevi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** Notu oluşturan faktörler, 1./2. performans ölçek belgeleri ve dönem ekranından proje ödevi açma. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DonemAyrintiTest {
    private lateinit var db: OkulEvrakDatabase

    @Before
    fun kur() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OkulEvrakDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun kapat() = db.close()

    private fun ayrinti() = NotAyrintisi.olustur(
        tahtaSonuclari = listOf(TahtaSonucu.COZDU, TahtaSonucu.YARDIMLA, TahtaSonucu.COZEMEDI, TahtaSonucu.ATLANDI),
        ozgunSoru = 0,
        odevDurumlari = listOf(com.okulevrak.app.data.model.OdevDurumu.YAPTI, com.okulevrak.app.data.model.OdevDurumu.YARIM, com.okulevrak.app.data.model.OdevDurumu.YAPMADI),
        kitapDurumlari = listOf(com.okulevrak.app.data.model.KitapDurumu.GETIRDI, com.okulevrak.app.data.model.KitapDurumu.GETIRMEDI),
        davranislar = listOf(DavranisTuru.GEC_GELDI, DavranisTuru.GEC_GELDI, DavranisTuru.UYUDU, DavranisTuru.SOZ_ALDI),
        sinavlar = listOf(3 to 44, 2 to 40),
    )

    @Test
    fun faktorler_alinanVeKirilanPuan() {
        val a = ayrinti()
        // Tahta: 3 kalkış, 5/9 puan → %56 → düzey 2 → 10 ölçüt × 2 = 20/50 (30 kırıldı)
        assertEquals(3, a.tahtaKalkis)
        assertEquals(2, a.kaynakDuzeyi(OnBesOlcek.Kaynak.TAHTA))
        assertEquals(20, a.kaynakPuani(OnBesOlcek.Kaynak.TAHTA))
        assertEquals(30, a.kaynakKirilan(OnBesOlcek.Kaynak.TAHTA))
        // Ödev: (1 + 0,5 + 0) / 3 = %50 → düzey 2 → 6 × 2 = 12/30
        assertEquals(12, a.kaynakPuani(OnBesOlcek.Kaynak.ODEV))
        assertEquals(18, a.kaynakKirilan(OnBesOlcek.Kaynak.ODEV))
        // Kitap: 1/2 = %50 → düzey 2 → 4 × 2 = 8/20
        assertEquals(8, a.kaynakPuani(OnBesOlcek.Kaynak.KITAP))
        assertEquals(40, a.birinciToplam)
        // 2. performans: sınav (40 + 44) / 2 = 42; geç gelme 2 kayıt → −4, uyuma 1 kayıt → −2; davranış 44
        assertEquals(42, a.sinavPuani)
        assertEquals(44, a.davranisPuani)
        assertEquals(6, a.davranisKirilan)
        assertEquals(4, a.turKirilan(0))
        assertEquals(86, a.ikinciToplam)
    }

    @Test
    fun yaziliSinavlari_donemdeIkiTane_ayarTablosunda() = runBlocking {
        val ayar = db.ayarDao()
        ayar.kaydet(com.okulevrak.app.data.model.Ayar(com.okulevrak.app.domain.YaziliSinavlari.anahtar(1, 1, 1, 7), "85"))
        ayar.kaydet(com.okulevrak.app.data.model.Ayar(com.okulevrak.app.domain.YaziliSinavlari.anahtar(1, 1, 2, 7), "400"))
        ayar.kaydet(com.okulevrak.app.data.model.Ayar(com.okulevrak.app.domain.YaziliSinavlari.anahtar(1, 2, 1, 7), "60"))
        val d1 = com.okulevrak.app.domain.YaziliSinavlari.coz(ayar.onekle(com.okulevrak.app.domain.YaziliSinavlari.onek(1, 1)).first())
        assertEquals(mapOf((7L to 1) to 85, (7L to 2) to 100), d1) // 100'ü aşan puan sınırlanır; 2. dönem karışmaz
        ayar.sil(com.okulevrak.app.domain.YaziliSinavlari.anahtar(1, 1, 1, 7))
        assertEquals(1, com.okulevrak.app.domain.YaziliSinavlari.coz(ayar.onekle(com.okulevrak.app.domain.YaziliSinavlari.onek(1, 1)).first()).size)
    }

    @Test
    fun hicDuzeyi_oranSifirsaSifirPuan() {
        // Tahtada hiç çözemedi, ödevde hiç yapmadı, kitabı hiç getirmedi → üç kaynak da düzey 0 (Hiç): not 0
        val a = NotAyrintisi.olustur(
            tahtaSonuclari = listOf(TahtaSonucu.COZEMEDI),
            ozgunSoru = 0,
            odevDurumlari = listOf(com.okulevrak.app.data.model.OdevDurumu.YAPMADI),
            kitapDurumlari = listOf(com.okulevrak.app.data.model.KitapDurumu.GETIRMEDI),
            davranislar = emptyList(), sinavlar = emptyList(),
        )
        assertEquals(0, a.kaynakDuzeyi(OnBesOlcek.Kaynak.TAHTA))
        assertEquals(0, a.kaynakPuani(OnBesOlcek.Kaynak.TAHTA))
        assertEquals(50, a.kaynakKirilan(OnBesOlcek.Kaynak.TAHTA))
        assertEquals(0, a.birinciToplam)
        // Düşük ama sıfır olmayan oran hâlâ 1 (Zayıf)
        assertEquals(1, OnBesOlcek.oranDuzeyi(0.2))
        assertEquals("Hiç", OnBesOlcek.DUZEY_ADLARI[0])
        assertEquals(0, com.okulevrak.app.domain.ProjeOlcegi.puanTam(com.okulevrak.app.domain.ProjeOlcegi.duzeyleriOku(List(20) { 0 }.joinToString(","))))
        val belge = DonemBelgeleri.birinci("Okul", "2026-2027", "Ayşe Yılmaz", 1, "Deniz Aksoy", "9-A", a)
        assertEquals("X", belge.ogeler.filterIsInstance<Oge.Tablo>().first().satirlar[5][7]) // 0 sütunu
    }

    @Test
    fun ayrintilar_notlarlaAyniToplamiVerir() = runBlocking {
        val dao = db.odevDao()
        val yilId = db.yilDao().ekle(EgitimYili(ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7), bitis = LocalDate.of(2027, 6, 18), aktif = true))
        val yil = EgitimYili(id = yilId, ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7), bitis = LocalDate.of(2027, 6, 18))
        val sinifId = db.sinifDao().ekle(Sinif(ad = "9-A", seviye = Seviye.S9))
        val ogr = dao.ogrenciKaydet(SinifOgrencisi(sinifId = sinifId, okulNo = "101", adSoyad = "Deniz Aksoy"))
        val gun = LocalDate.of(2026, 12, 3)
        dao.tahtaKaydiKaydet(TahtaKaydi(yilId = yilId, sinifId = sinifId, ogrenciId = ogr, tarih = gun, dersNo = 1, sonuc = TahtaSonucu.YARDIMLA))
        dao.davranisEkle(DavranisKaydi(yilId = yilId, sinifId = sinifId, ogrenciId = ogr, tarih = gun, dersNo = 2, tur = DavranisTuru.AKISI_BOZDU))
        dao.temaSinaviKaydet(TemaSinavi(yilId = yilId, ogrenciId = ogr, temaNo = 2, donem = 1, puan = 30))
        DonemNotuHesaplayici.yenile(dao, yil, sinifId, 1)
        val a = DonemNotuHesaplayici.ayrintilar(dao, yil, sinifId, 1).getValue(ogr)
        val notlar = dao.donemNotlari(yilId, 1).first()
        assertEquals(a.birinciToplam, notlar.single { it.olcek == com.okulevrak.app.data.model.DonemOlcegi.PERFORMANS_ODEV }.toplam)
        assertEquals(a.ikinciToplam, notlar.single { it.olcek == com.okulevrak.app.data.model.DonemOlcegi.DERS_ICI }.toplam)
        assertEquals(30 + 48, a.ikinciToplam)
    }

    @Test
    fun projeOdevi_birKezAcilir_ogrenciyeAtanir() = runBlocking {
        val dao = db.odevDao()
        val yilId = db.yilDao().ekle(EgitimYili(ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7), bitis = LocalDate.of(2027, 6, 18), aktif = true))
        val yil = EgitimYili(id = yilId, ad = "2026-2027", baslangic = LocalDate.of(2026, 9, 7), bitis = LocalDate.of(2027, 6, 18))
        val sinifId = db.sinifDao().ekle(Sinif(ad = "9-A", seviye = Seviye.S9))
        val o1 = dao.ogrenciKaydet(SinifOgrencisi(sinifId = sinifId, okulNo = "101", adSoyad = "Deniz Aksoy"))
        val o2 = dao.ogrenciKaydet(SinifOgrencisi(sinifId = sinifId, okulNo = "102", adSoyad = "Efe Kaya"))
        val bugun = LocalDate.of(2027, 3, 1)
        val id1 = ProjeOdevi.hazirla(dao, yil, sinifId, 2, o1, bugun)
        val odev = dao.odev(id1).first()!!
        assertEquals(OdevTuru.PROJE, odev.tur)
        assertEquals(LocalDate.of(2027, 4, 15), odev.teslim)
        // Aynı öğrenci için aynı ödev; ikinci öğrenci aynı ödeve atanır, yeni ödev açılmaz
        assertEquals(id1, ProjeOdevi.hazirla(dao, yil, sinifId, 2, o1, bugun))
        assertEquals(id1, ProjeOdevi.hazirla(dao, yil, sinifId, 2, o2, bugun))
        assertEquals(setOf(o1, o2), dao.atamalar(id1).first().map { it.ogrenciId }.toSet())
        assertEquals(1, dao.odevler(yilId, sinifId).first().size)
        // 1. dönem ayrı bir ödevdir ve Ocak sonunda biter
        val id2 = ProjeOdevi.hazirla(dao, yil, sinifId, 1, o1, bugun)
        assertTrue(id2 != id1)
        assertEquals(LocalDate.of(2027, 1, 31), dao.odev(id2).first()!!.teslim)
    }

    @Test
    fun olcekBelgeleri_bosVeDolu_ve_png() {
        val a = ayrinti()
        val bos1 = DonemBelgeleri.birinci("Örnek Anadolu Lisesi", "2026-2027", "Ayşe Yılmaz", 1)
        val dolu1 = DonemBelgeleri.birinci("Örnek Anadolu Lisesi", "2026-2027", "Ayşe Yılmaz", 1, "Deniz Aksoy", "9-A", a)
        val bos2 = DonemBelgeleri.ikinci("Örnek Anadolu Lisesi", "2026-2027", "Ayşe Yılmaz", 1)
        val dolu2 = DonemBelgeleri.ikinci("Örnek Anadolu Lisesi", "2026-2027", "Ayşe Yılmaz", 1, "Deniz Aksoy", "9-A", a)
        val tablo = dolu1.ogeler.filterIsInstance<Oge.Tablo>().first()
        assertEquals(20, tablo.satirlar.size)
        // Tahta ölçütü (6. satır): düzey 2 işaretlenir
        assertEquals("Tahta", tablo.satirlar[5][1])
        assertEquals("X", tablo.satirlar[5][5])
        assertEquals("2", tablo.satirlar[5][8])
        assertEquals("", bos1.ogeler.filterIsInstance<Oge.Tablo>().first().satirlar[5][8])
        val sinav = dolu2.ogeler.filterIsInstance<Oge.Tablo>().first()
        assertEquals("40", sinav.satirlar[0][1]) // Tema 2
        File("build/ekranlar").mkdirs()
        mapOf("olcek-1-bos" to bos1, "olcek-1-dolu" to dolu1, "olcek-2-bos" to bos2, "olcek-2-dolu" to dolu2).forEach { (ad, b) ->
            val c = TuvalCizici.sigdir(b)
            File("build/ekranlar/$ad.png").outputStream().use { c.goruntuler(1.5f).first().compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
