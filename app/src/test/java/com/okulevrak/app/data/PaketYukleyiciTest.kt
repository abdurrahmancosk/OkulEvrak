package com.okulevrak.app.data

import com.okulevrak.app.testKatalogu
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketYukleyici
import com.okulevrak.app.data.model.PansiyonNobeti
import com.okulevrak.app.data.model.KulupOgrencisi
import com.okulevrak.app.data.model.ProgramHucresi
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.pansiyon.PansiyonGunu
import com.okulevrak.app.data.pansiyon.PansiyonListesi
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
        PaketYukleyici(db, testKatalogu).yukle(paket)
        val depo = Depo(db, testKatalogu)

        val g = depo.gunProgrami(LocalDate.of(2026, 12, 2)).first()
        assertEquals(GunProgrami.Durum.NORMAL, g.durum)
        assertEquals(11, g.okulHaftasi)
        assertEquals("HZ-B", g.dersler.single { it.saat.no == 6 }.sinifDers.sinifAd)

        // Gerçek MEB planlarından öğrenme çıktıları
        suspend fun cikti(gun: LocalDate, no: Int) = depo.gunProgrami(gun).first().dersler.single { it.saat.no == no }.planSatiri
        val hz = cikti(LocalDate.of(2026, 12, 2), 6)!!
        assertEquals("H.2.1", hz.ciktiKodu)
        assertEquals("Mantıksal çıkarım gerektiren problemleri çözebilme", hz.ciktiMetni)
        assertEquals("12.3.1.1", cikti(LocalDate.of(2026, 12, 2), 7)?.ciktiKodu)
        assertEquals("12.3.1.2", cikti(LocalDate.of(2026, 12, 4), 7)?.ciktiKodu)
        assertEquals("9.2.2", cikti(LocalDate.of(2026, 12, 3), 5)?.ciktiKodu)
        assertEquals("9.2.3", cikti(LocalDate.of(2026, 12, 4), 5)?.ciktiKodu)
        assertEquals("MAT.U.1.2.1", cikti(LocalDate.of(2026, 12, 2), 2)?.ciktiKodu) // paketteki plan
        assertEquals(null, cikti(LocalDate.of(2026, 12, 3), 3)) // 12-B seçmeli: örnek pakette plan yok
        // 9, 12, hazırlık (üç şube tek planı paylaşır) ve paketteki seçmeli plan
        val yil = db.yilDao().aktifYilGetir()!!
        assertEquals(4, db.planDao().planlar(yil.id).first().size)

        assertEquals("Bahçe", depo.nobetYeri(LocalDate.of(2026, 12, 7)).first())
        assertEquals("Giriş kat", depo.nobetYeri(LocalDate.of(2026, 12, 14)).first())
        assertEquals("Örnek Sosyal Bilimler Lisesi", db.profilDao().getir()!!.okulAdi)
    }

    @Test
    fun pansiyonListesiKendiAraligindakiEskiKayitlarinYerineGecer() = runBlocking {
        val dao = db.nobetDao()
        dao.pansiyonKaydet(PansiyonNobeti(LocalDate.of(2026, 12, 9), "Eski", "", "eski liste"))
        dao.pansiyonKaydet(PansiyonNobeti(LocalDate.of(2027, 1, 4), "Ocak", "", "ocak listesi"))
        val liste = PansiyonListesi("Aralık", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31),
            listOf(PansiyonGunu(LocalDate.of(2026, 12, 3), "Belletmen (Erkek)", "Ali VELİ")))
        PaketYukleyici(db, testKatalogu).yukle(paket.copy(pansiyonListeleri = listOf(liste), ayarlar = mapOf("bildirim.dersOncesi" to "true")))
        val hepsi = dao.pansiyonNobetleri().first()
        assertEquals(listOf(LocalDate.of(2026, 12, 3), LocalDate.of(2027, 1, 4)), hepsi.map { it.tarih })
        assertEquals("Aralık", hepsi.first().kaynak)
        assertEquals("true", db.ayarDao().getir("bildirim.dersOncesi"))
        assertEquals(null, db.ayarDao().getir("zil.acik"))
    }

    @Test
    fun paketYenidenYuklenincekulupVerisiKorunur() = runBlocking {
        val ilkYil = PaketYukleyici(db, testKatalogu).yukle(paket)
        val kulup = db.kulupDao().yilinKulupleri(ilkYil).single()
        db.kulupDao().ogrenciKaydet(KulupOgrencisi(kulupId = kulup.id, okulNo = "1021", adSoyad = "Ayşe Yılmaz", sinif = "9-A"))
        val ikinciYil = PaketYukleyici(db, testKatalogu).yukle(paket)
        val kulupler = db.kulupDao().yilinKulupleri(ikinciYil)
        assertEquals(listOf(kulup.id), kulupler.map { it.id }) // aynı kulüp yeni yıla taşındı, kopya yok
        assertEquals(listOf("Ayşe Yılmaz"), db.kulupDao().ogrenciler(kulup.id).first().map { it.adSoyad })
    }

    @Test
    fun ikinciKezYuklemekKopyaOlusturmaz() = runBlocking {
        PaketYukleyici(db, testKatalogu).yukle(paket)
        val yilId = PaketYukleyici(db, testKatalogu).yukle(paket)
        assertEquals(4, db.programDao().surumleriGetir(yilId).size)
        assertEquals(7, db.sinifDersDao().ayrintilariGetir(yilId).size)
        assertEquals(5, db.dersDao().tumunuGetir().size)
        assertEquals(8, db.tatilDao().tatillerGetir(yilId).size)
        assertEquals(1, db.yilDao().sayi())
        assertEquals(4, db.planDao().planlar(yilId).first().size)
    }

    @Test
    fun yenidenYuklemedeTelefondakiProgramlarKorunur() = runBlocking {
        val yukleyici = PaketYukleyici(db, testKatalogu)
        var yilId = yukleyici.yukle(paket)
        val dao = db.programDao()
        // Öğretmen ilk programı defterden tamamlar: tahmini sürümü düzeltir, bir dersini değiştirir
        val ilk = dao.surumleriGetir(yilId).single { it.baslangic == LocalDate.of(2026, 9, 14) }
        dao.surumGuncelle(ilk.copy(belgeNo = "121-1", tahmini = false, not = null))
        val hucre = dao.hucreleriGetir(ilk.id).first()
        val baskaSd = db.sinifDersDao().yilinSinifDersleri(yilId).first { it.id != hucre.sinifDersId }
        dao.hucreSil(ilk.id, hucre.gun, hucre.dersSaatiNo)
        dao.hucreKaydet(hucre.copy(sinifDersId = baskaSd.id))
        dao.hucreKaydet(ProgramHucresi(ilk.id, 5, 8, baskaSd.id))
        val ekSurum = dao.surumEkle(ProgramSurumu(yilId = yilId, belgeNo = "121-5", baslangic = LocalDate.of(2027, 2, 8)))
        dao.hucreleriKopyala(ilk.id, ekSurum)
        val onceki = dao.surumleriGetir(yilId).map { it.belgeNo to it.baslangic }
        val sinifDersAdi = { sdId: Long -> runBlocking { db.sinifDersDao().ayrintilariGetir(db.yilDao().aktifYilGetir()!!.id).single { it.id == sdId }.let { it.sinifAd + it.dersAd } } }
        val oncekiHucreler = dao.hucreleriGetir(ilk.id).map { Triple(it.gun, it.dersSaatiNo, sinifDersAdi(it.sinifDersId)) }

        yilId = yukleyici.yukle(paket)
        val sonra = dao.surumleriGetir(yilId)
        assertEquals(onceki, sonra.map { it.belgeNo to it.baslangic })
        val yeniIlk = sonra.single { it.belgeNo == "121-1" }
        assertEquals(false, yeniIlk.tahmini)
        assertEquals(oncekiHucreler, dao.hucreleriGetir(yeniIlk.id).map { Triple(it.gun, it.dersSaatiNo, sinifDersAdi(it.sinifDersId)) })
        assertEquals(oncekiHucreler.size, dao.hucreleriGetir(sonra.single { it.belgeNo == "121-5" }.id).size)
        // Bugün ekranı düzeltilmiş programı gösterir
        val g = Depo(db, testKatalogu).gunProgrami(LocalDate.of(2026, 9, 18)).first()
        assertEquals(sinifDersAdi(baskaSd.let { b -> db.sinifDersDao().yilinSinifDersleri(yilId).first { it.sinifId == b.sinifId && it.dersId == b.dersId }.id }),
            g.dersler.single { it.saat.no == 8 }.sinifDers.let { it.sinifAd + it.dersAd })
    }
}
