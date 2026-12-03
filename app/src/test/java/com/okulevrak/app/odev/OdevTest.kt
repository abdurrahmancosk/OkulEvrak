package com.okulevrak.app.odev

import android.app.AlarmManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.bildirim.BildirimAyarlari
import com.okulevrak.app.bildirim.HatirlatmaPlanlayici
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.Odev
import com.okulevrak.app.data.model.OdevDurumu
import com.okulevrak.app.data.model.OdevKontrolu
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketYukleyici
import com.okulevrak.app.domain.GunProgrami
import com.okulevrak.app.domain.OdevTakvimi
import com.okulevrak.app.kulup.OgrenciListesi
import com.okulevrak.app.testKatalogu
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Ödevin teslim günü, ders saatinde hatırlatma, öğrenci listelerinin dağıtılması (adlar uydurmadır). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class OdevTest {
    private val baglam = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: OkulEvrakDatabase
    private lateinit var depo: Depo
    private val paket by lazy { KurulumPaketi.ayristir(javaClass.getResource("/ornek-kurulum.json")!!.readText()) }
    private val carsamba = LocalDate.of(2026, 12, 2)

    @Before
    fun kur() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(baglam, OkulEvrakDatabase::class.java).allowMainThreadQueries().build()
        PaketYukleyici(db, testKatalogu).yukle(paket)
        depo = Depo(db, testKatalogu)
    }

    @After
    fun kapat() = db.close()

    private suspend fun ilkDers() = depo.gunProgrami(carsamba).first().dersler.first { it.tatil == null }

    @Test
    fun teslimGunuSinifinBirSonrakiDersidir() = runBlocking {
        val v = depo.yilVerisi.first()!!
        val d = ilkDers()
        val sinifId = d.sinifDers.sinifId
        assertTrue(d.saat.no in OdevTakvimi.gununDersleri(v, sinifId, carsamba))
        val sonraki = OdevTakvimi.sonrakiDers(v, sinifId, carsamba)!!
        assertTrue(sonraki.tarih.isAfter(carsamba))
        assertEquals(OdevTakvimi.gununDersleri(v, sinifId, sonraki.tarih).first(), sonraki.dersNo)
        // Aradaki günlerde o sınıfla ders yok (hafta sonu ve tatiller atlanır)
        var t = carsamba.plusDays(1)
        while (t.isBefore(sonraki.tarih)) {
            assertTrue(t.toString(), OdevTakvimi.gununDersleri(v, sinifId, t).isEmpty())
            t = t.plusDays(1)
        }
        // Ders yılı bitince sonraki ders yok
        assertEquals(null, OdevTakvimi.sonrakiDers(v, sinifId, v.yil.bitis))
    }

    @Test
    fun teslimGunuDersSaatindeHatirlatilir() = runBlocking {
        val d = ilkDers()
        val yil = depo.aktifYil.first()!!
        db.odevDao().odevKaydet(Odev(yilId = yil.id, sinifId = d.sinifDers.sinifId, icerik = "Kitap s. 45, 1-10",
            verilis = carsamba.minusDays(5), teslim = carsamba, teslimDersNo = d.saat.no))
        val planlayici = HatirlatmaPlanlayici(baglam, depo)
        planlayici.hepsiniIptal()
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 8, 0))
        val alarm = shadowOf(baglam.getSystemService(AlarmManager::class.java))
        val ms = carsamba.atTime(d.saat.baslangic).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertTrue(ms in alarm.scheduledAlarms.map { it.triggerAtTime })
        assertEquals(1, depo.teslimOdevleri(carsamba).first()[d.sinifDers.sinifId]?.size)

        // Ayar kapatılırsa kurulmaz
        BildirimAyarlari.kaydet(db.ayarDao(), BildirimAyarlari(odev = false, dersOncesi = false))
        planlayici.hepsiniIptal()
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 8, 0))
        assertFalse(ms in alarm.scheduledAlarms.map { it.triggerAtTime })
    }

    @Test
    fun kontrolBekleyenVePaketYenidenYuklenince() = runBlocking {
        val d = ilkDers()
        val yil = depo.aktifYil.first()!!
        val dao = db.odevDao()
        val ogr = dao.ogrenciKaydet(SinifOgrencisi(sinifId = d.sinifDers.sinifId, okulNo = "101", adSoyad = "Deniz Aksoy"))
        val o1 = dao.odevKaydet(Odev(yilId = yil.id, sinifId = d.sinifDers.sinifId, icerik = "A", verilis = carsamba, teslim = carsamba.plusDays(2)))
        dao.odevKaydet(Odev(yilId = yil.id, sinifId = d.sinifDers.sinifId, icerik = "B", verilis = carsamba, teslim = carsamba.plusDays(9)))
        dao.odevKontroluKaydet(OdevKontrolu(o1, ogr, OdevDurumu.YARIM))
        // Ders içi listeler: aynı derste geç geldi ve uyudu ayrı ayrı; işaret kaldırılabilir
        val no = d.saat.no
        dao.davranisEkle(com.okulevrak.app.data.model.DavranisKaydi(yilId = yil.id, sinifId = d.sinifDers.sinifId, ogrenciId = ogr, tarih = carsamba, dersNo = no, tur = com.okulevrak.app.data.model.DavranisTuru.GEC_GELDI))
        dao.davranisEkle(com.okulevrak.app.data.model.DavranisKaydi(yilId = yil.id, sinifId = d.sinifDers.sinifId, ogrenciId = ogr, tarih = carsamba, dersNo = no, tur = com.okulevrak.app.data.model.DavranisTuru.UYUDU))
        dao.davranisEkle(com.okulevrak.app.data.model.DavranisKaydi(yilId = yil.id, sinifId = d.sinifDers.sinifId, ogrenciId = ogr, tarih = carsamba, dersNo = null, tur = com.okulevrak.app.data.model.DavranisTuru.AKISI_BOZDU))
        assertEquals(2, dao.dersinDavranislari(d.sinifDers.sinifId, carsamba, no).first().size)
        assertEquals(1, dao.dersinDavranislari(d.sinifDers.sinifId, carsamba, null).first().size)
        dao.davranisSil(ogr, carsamba, no, com.okulevrak.app.data.model.DavranisTuru.UYUDU)
        assertEquals(listOf(com.okulevrak.app.data.model.DavranisTuru.GEC_GELDI), dao.dersinDavranislari(d.sinifDers.sinifId, carsamba, no).first().map { it.tur })
        val odevler = dao.odevler(yil.id, d.sinifDers.sinifId).first()
        assertEquals(emptyList<Odev>(), OdevTakvimi.kontrolBekleyen(odevler, setOf(o1), carsamba.plusDays(5)))
        assertEquals(listOf("A"), OdevTakvimi.kontrolBekleyen(odevler, emptySet(), carsamba.plusDays(5)).map { it.icerik })

        // Kurulum paketi yeniden yüklenince ödevler, işaretler ve öğrenciler kalır (yeni yıla taşınır)
        PaketYukleyici(db, testKatalogu).yukle(paket)
        val yeniYil = depo.aktifYil.first()!!
        assertEquals(2, dao.odevler(yeniYil.id, d.sinifDers.sinifId).first().size)
        assertEquals(OdevDurumu.YARIM, dao.odevKontrolleri(o1).first().single().durum)
        assertEquals(1, dao.ogrencileriGetir(d.sinifDers.sinifId).size)
        assertEquals(2, dao.davranislar(yeniYil.id, d.sinifDers.sinifId).first().size)
    }

    @Test
    fun paketteSinifListeleriBirKezEklenir() = runBlocking {
        val d = ilkDers()
        val sinifAd = db.sinifDao().tumu().first().first { it.id == d.sinifDers.sinifId }.ad
        val liste = listOf(
            com.okulevrak.app.data.paket.KurulumPaketi.OgrenciBilgisi("101", "Deniz Aksoy", sinifAd, null),
            com.okulevrak.app.data.paket.KurulumPaketi.OgrenciBilgisi("102", "Selin Er", sinifAd, null),
            com.okulevrak.app.data.paket.KurulumPaketi.OgrenciBilgisi("103", "Kemal Arıkan", "10-Z", null), // ders verilmeyen sınıf
        )
        PaketYukleyici(db, testKatalogu).yukle(paket.copy(sinifOgrencileri = liste))
        PaketYukleyici(db, testKatalogu).yukle(paket.copy(sinifOgrencileri = liste))
        assertEquals(listOf("Deniz Aksoy", "Selin Er"), db.odevDao().ogrencileriGetir(d.sinifDers.sinifId).map { it.adSoyad }.sorted())
    }

    @Test
    fun projeOdeviYalnizSecilenOgrencilere() = runBlocking {
        val d = ilkDers()
        val yil = depo.aktifYil.first()!!
        val dao = db.odevDao()
        val sinif = d.sinifDers.sinifId
        listOf("Deniz Aksoy", "Selin Er", "Kemal Arıkan").forEachIndexed { i, a ->
            dao.ogrenciKaydet(SinifOgrencisi(sinifId = sinif, okulNo = "${101 + i}", adSoyad = a))
        }
        val ogr = dao.ogrencileriGetir(sinif).sortedBy { it.okulNo }
        val v = depo.yilVerisi.first()!!
        // Varsayılan teslim: ev ödevi bir sonraki ders, performans ~2 hafta, proje 15 Nisan haftası
        val ev = OdevTakvimi.varsayilanTeslim(v, sinif, carsamba, com.okulevrak.app.data.model.OdevTuru.EV)!!
        val perf = OdevTakvimi.varsayilanTeslim(v, sinif, carsamba, com.okulevrak.app.data.model.OdevTuru.PERFORMANS)!!
        val proje = OdevTakvimi.varsayilanTeslim(v, sinif, carsamba, com.okulevrak.app.data.model.OdevTuru.PROJE)!!
        assertTrue(ev.tarih < perf.tarih && perf.tarih < proje.tarih)
        assertTrue(!perf.tarih.isBefore(carsamba.plusDays(14)))
        // Proje: 15 Nisan 2027'yi (Perşembe) içine alan haftanın (12–18 Nisan) son ders günü
        assertTrue(proje.tarih in LocalDate.of(2027, 4, 12)..LocalDate.of(2027, 4, 18))

        val id = dao.odevKaydet(Odev(yilId = yil.id, sinifId = sinif, icerik = "Enerji projesi", verilis = carsamba, teslim = proje.tarih,
            tur = com.okulevrak.app.data.model.OdevTuru.PROJE))
        dao.atamalariKaydet(listOf(com.okulevrak.app.data.model.OdevAtamasi(id, ogr[1].id, "Okulun elektrik tüketimi")))
        val sorumlu = OdevTakvimi.sorumlular(ogr, dao.atamalar(id).first())
        assertEquals(listOf("Selin Er"), sorumlu.map { it.adSoyad })
        // Ataması olmayan ödev bütün sınıfa verilmiştir
        assertEquals(3, OdevTakvimi.sorumlular(ogr, emptyList()).size)
        // Öğrenci silinince ataması da silinir
        dao.ogrenciSil(ogr[1].id)
        assertTrue(dao.atamalar(id).first().isEmpty())
    }

    @Test
    fun ogrenciListesiSiniflaraDagitilir() {
        val siniflar = listOf(Sinif(1, "9-C", Seviye.S9), Sinif(2, "11-A", Seviye.S11), Sinif(3, "HZ-B", Seviye.HZ))
        val liste = listOf(
            OgrenciListesi.Ogrenci("101", "Deniz Aksoy", "9. Sınıf / C Şubesi"),
            OgrenciListesi.Ogrenci("102", "Selin Er", "11/A"),
            OgrenciListesi.Ogrenci("103", "Kemal Arıkan", "Hazırlık / B"),
            OgrenciListesi.Ogrenci("104", "Ayşe Yılmaz", "10-D"), // ders verilmeyen sınıf
        )
        val d = OdevTakvimi.dagit(liste, siniflar)
        assertEquals(listOf("Deniz Aksoy"), d[1]?.map { it.adSoyad })
        assertEquals(listOf("Selin Er"), d[2]?.map { it.adSoyad })
        assertEquals(listOf("Kemal Arıkan"), d[3]?.map { it.adSoyad })
        assertFalse(d.values.flatten().any { it.adSoyad == "Ayşe Yılmaz" })
        // Sınıfın sayfasından: yalnızca o sınıfınkiler
        assertEquals(listOf("Deniz Aksoy"), OdevTakvimi.dagit(liste, siniflar, 1)[1]?.map { it.adSoyad })
        // Sınıf adı yazmayan tek sınıf listesi sayfadaki sınıfa verilir
        val sinifsiz = listOf(OgrenciListesi.Ogrenci("201", "Zeynep Kaya", ""), OgrenciListesi.Ogrenci("202", "Ali Can", ""))
        assertEquals(2, OdevTakvimi.dagit(sinifsiz, siniflar, 2)[2]?.size)
        // Başka bir sınıfın listesi bu sınıfa eklenmez
        assertTrue(OdevTakvimi.dagit(listOf(liste[1]), siniflar, 1).isEmpty())
        assertNotNull(OdevTakvimi.sinifAnahtari("9/C").takeIf { it == "9C" })
    }
}
