package com.okulevrak.app.ui

import com.okulevrak.app.testKatalogu
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketYukleyici
import com.okulevrak.app.ui.screens.diger.PaketOnizleme
import com.okulevrak.app.ui.screens.diger.PansiyonOnizleme
import com.okulevrak.app.data.model.PansiyonNobeti
import com.okulevrak.app.data.pansiyon.BelletmenListesi
import com.okulevrak.app.data.pansiyon.OkunanListe
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import com.okulevrak.app.belge.TuvalCizici
import com.okulevrak.app.gunlukplan.GunlukPlanBelgesi
import com.okulevrak.app.gunlukplan.GunlukPlanHazirlayici
import com.okulevrak.app.gunlukplan.PlanDurumu
import com.okulevrak.app.ui.theme.OkulEvrakTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Ekranları örnek kurulum paketiyle çizip PNG olarak kaydeder (app/build/ekranlar/).
 * Aynı zamanda ekranların ve diyalogların çökmeden açıldığını doğrular.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "tr-w400dp-h860dp-xxhdpi")
class EkranGoruntuleriTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var db: OkulEvrakDatabase
    private lateinit var nav: NavHostController
    private val paket by lazy { KurulumPaketi.ayristir(javaClass.getResource("/ornek-kurulum.json")!!.readText()) }
    private val klasor = File("build/ekranlar").apply { mkdirs() }

    @Before
    fun kur() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), OkulEvrakDatabase::class.java).build()
        runBlocking { PaketYukleyici(db, testKatalogu).yukle(paket) }
    }

    @After
    fun kapat() = db.close()

    private fun baslat(an: LocalDateTime) {
        val bolge = ZoneId.of("Europe/Istanbul")
        val zaman = Clock.fixed(an.atZone(bolge).toInstant(), bolge)
        compose.setContent {
            CompositionLocalProvider(LocalZaman provides zaman) {
                OkulEvrakTheme {
                    nav = rememberNavController()
                    OkulEvrakUygulamasi(Depo(db, testKatalogu), nav)
                }
            }
        }
    }

    private fun bekle(metin: String) = compose.waitUntilAtLeastOneExists(hasText(metin, substring = true), 10_000)

    /** Kaydırılabilir listede metni içeren öğeye kaydırır. */
    private fun kaydir(metin: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(metin, substring = true))
        compose.waitForIdle()
    }

    private fun git(rota: String, bekleMetin: String) {
        compose.runOnUiThread { nav.navigate(rota) }
        bekle(bekleMetin)
    }

    private fun kaydet(ad: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(File(klasor, "$ad.png").path)
    }

    /** Diyaloglar ayrı pencerede açıldığı için bütün ekranı yakalar. */
    private fun ekraniKaydet(ad: String) {
        compose.waitForIdle()
        captureScreenRoboImage(File(klasor, "$ad.png").path)
    }

    @Test
    fun anaEkranlar() {
        baslat(LocalDateTime.of(2026, 12, 2, 13, 20))
        bekle("HZ-B")
        kaydet("01-bugun")
        git("diger/program", "121-4")
        kaydet("02-program-listesi")
        git("diger/program/4", "Haftalık saat kontrolü")
        kaydet("03-program-detay")
        git("diger", "Ders programı")
        kaydet("04-diger")
        git("diger/yil", "Cumhuriyet")
        kaydet("05-yil-tatiller")
        git("diger/saatler", "13:10")
        kaydet("06-ders-saatleri")
        git("diger/siniflar", "HZ-A")
        kaydet("07-siniflar")
        git("diger/profil", "Örnek Sosyal")
        kaydet("08-profil")
        git("diger/paket", "Dosya seç")
        kaydet("09-paket")
    }

    @Test
    fun nobetGunu() {
        baslat(LocalDateTime.of(2026, 12, 7, 8, 5))
        bekle("Bahçe")
        kaydet("10-bugun-nobet")
    }

    @Test
    fun yarimGunTatil() {
        baslat(LocalDateTime.of(2026, 10, 28, 9, 0))
        bekle("HZ-A")
        kaydir("Cumhuriyet Bayramı arifesi")
        kaydet("11-bugun-yarim-gun")
    }

    @Test
    fun araTatil() {
        baslat(LocalDateTime.of(2026, 11, 18, 9, 0))
        bekle("ara tatili")
        kaydet("12-bugun-ara-tatil")
    }

    @Test
    fun diyaloglar() {
        baslat(LocalDateTime.of(2026, 12, 2, 13, 20))
        bekle("HZ-B")
        git("diger/program/4", "Haftalık saat kontrolü")
        compose.onNodeWithText("1. ders").performClick()
        bekle("Boş")
        ekraniKaydet("13-hucre-sec")
        compose.onNodeWithText("Kapat").performClick()

        diyalogAc("diger/program", "121-4", "Yeni sürüm", "14-yeni-surum")
        diyalogAc("diger/siniflar", "HZ-A", "Ekle", "15-sinif-ekle")
        diyalogAc("diger/yil", "Cumhuriyet", "Tatil ekle", "16-tatil-ekle")
    }

    /**
     * Metin alanı olan diyaloglarda imleç yanıp sönme animasyonu sürekli kare istediği için
     * test saati elle ilerletilir.
     */
    private fun diyalogAc(rota: String, bekleMetin: String, dugme: String, ad: String) {
        compose.mainClock.autoAdvance = true
        git(rota, bekleMetin)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText(dugme, useUnmergedTree = true).performClick()
        compose.mainClock.advanceTimeBy(1_500)
        captureScreenRoboImage(File(klasor, "$ad.png").path)
        compose.onNodeWithText("Vazgeç").performClick()
        compose.mainClock.advanceTimeBy(1_500)
    }

    @Test
    fun planEkranlari() {
        baslat(LocalDateTime.of(2026, 12, 2, 13, 20))
        bekle("Mantıksal çıkarım")
        git("ders/2026-12-02/6", "Deftere yazılacak")
        kaydet("18-ders-ayrintisi")
        git("plan", "Bu hafta okulun")
        kaydet("19-plan-listesi")
        val hz = runBlocking {
            val yil = db.yilDao().aktifYilGetir()!!
            db.planDao().kaynakIleGetir(yil.id, "katalog:anadolu-hz")!!
        }
        git("plan/${hz.id}?hafta=11", "11. hafta")
        kaydet("20-plan-detay")
        git("plan", "Bu hafta okulun")
        kaydir("Plan seç")
        compose.onNodeWithText("Plan seç").performClick()
        bekle("MEB planları")
        ekraniKaydet("21-plan-sec")
    }

    @Test
    fun bugunAltinciDersAyrinti() {
        // 12-B (eski müfredat) dersinde "Kazanım" etiketi
        baslat(LocalDateTime.of(2026, 12, 2, 14, 10))
        bekle("HZ-B")
        kaydir("12.3.1.1")
        compose.onAllNodesWithText("12.3.1.1").onFirst().assertExists()
        kaydet("23-bugun-12b")
        git("ders/2026-12-02/7", "Deftere yazılacak kazanım")
        kaydet("22-ders-ayrintisi-kazanim")
    }

    private fun dersEkranlari(onek: String) {
        baslat(LocalDateTime.of(2026, 12, 2, 14, 10))
        bekle("HZ-B")
        git("ders/2026-12-02/7", "Ders içi kayıtlar")
        kaydet("$onek-ders-ayrintisi-ust")
        compose.onNodeWithText("Plan ayrıntıları").performScrollTo()
        kaydet("$onek-ders-ayrintisi-alt")
        git("gunlukplan/2026-12-02/7", "Aynı konudaki ardışık")
        kaydet("$onek-gunluk-plan")
    }

    @Test
    fun dersAyrintisiYeniTasarim() = dersEkranlari("50")

    @Test
    @Config(sdk = [34], qualifiers = "tr-w400dp-h860dp-night-xxhdpi")
    fun dersAyrintisiYeniTasarimKoyu() = dersEkranlari("51-koyu")

    private fun kagitBilesenleri(onek: String) {
        val ana = com.okulevrak.app.gunlukplan.KagitListesi.Grup(
            "Çalışma kâğıdı", true,
            listOf(
                com.okulevrak.app.gunlukplan.KagitListesi.Eylem("Öğrenci", com.okulevrak.app.gunlukplan.CalismaKagitlari.Tur.OGRENCI, "MAT9-T2-D05"),
                com.okulevrak.app.gunlukplan.KagitListesi.Eylem("Cevap", com.okulevrak.app.gunlukplan.CalismaKagitlari.Tur.CEVAP, "MAT9-T2-D05"),
            ), "MAT9-T2-D05", "s. 45–48",
        )
        fun ek(ad: String, kitap: String?) = com.okulevrak.app.gunlukplan.KagitListesi.Grup(
            ad, false,
            listOf(
                com.okulevrak.app.gunlukplan.KagitListesi.Eylem("Öğrenci", com.okulevrak.app.gunlukplan.CalismaKagitlari.Tur.OGRENCI, "x"),
                com.okulevrak.app.gunlukplan.KagitListesi.Eylem("Cevap", com.okulevrak.app.gunlukplan.CalismaKagitlari.Tur.CEVAP, "x"),
            ), kitap?.let { "x" }, kitap,
        )
        compose.setContent {
            OkulEvrakTheme {
                Surface {
                    androidx.compose.foundation.layout.Column(
                        Modifier.padding(vertical = 16.dp),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
                    ) {
                        com.okulevrak.app.ui.screens.KagitlarVeKitapIcerigi(listOf(ana, ek("Ek alıştırma 1", "s. 49"), ek("Mini quiz", null)), { _, _ -> }, {}, {})
                        androidx.compose.foundation.layout.Box(Modifier.padding(horizontal = 16.dp)) {
                            com.okulevrak.app.ui.screens.gunlukplan.KagitKartiGovdesi(
                                "Hazır plan · Tema 2 · 5. ders", "Üçgenlerde eşlik: K.A.K., A.K.A.", null,
                                listOf(ana, ek("Ek alıştırma 1", "s. 49"), ek("Mini quiz", null)), 1, false, {}, { _, _ -> }, {}, {},
                            )
                        }
                        androidx.compose.foundation.layout.Box(Modifier.padding(horizontal = 16.dp)) {
                            com.okulevrak.app.ui.screens.gunlukplan.KaymaKontrolu(0, {})
                        }
                    }
                }
            }
        }
        kaydet("$onek-kagit-bilesenleri")
    }

    @Test
    fun kagitBilesenleriAcik() = kagitBilesenleri("52")

    @Test
    @Config(sdk = [34], qualifiers = "tr-w400dp-h860dp-night-xxhdpi")
    fun kagitBilesenleriKoyu() = kagitBilesenleri("53-koyu")

    @Test
    fun hesapTablosu() {
        val t = com.okulevrak.app.tablo.Tablo.dogrusalSablon("deneme", "y = 2x + 3 değer tablosu")
        runBlocking { com.okulevrak.app.tablo.TabloDeposu(db.ayarDao()).kaydet(t, 1L) }
        baslat(LocalDateTime.of(2026, 12, 2, 16, 0))
        bekle("HZ-B")
        git("diger/hesaptablosu", "Hesap tabloları")
        bekle("değer tablosu")
        kaydet("40-hesap-tablolari")
        git("diger/hesaptablosu/deneme", "Aşağı doldur")
        kaydet("41-hesap-tablosu")
        compose.onNodeWithContentDescription("Grafik").performClick()
        bekle("En uygun doğru")
        kaydet("42-hesap-grafik-nokta")
        compose.onNodeWithText("Sütun").performClick()
        compose.waitForIdle()
        kaydet("43-hesap-grafik-sutun")
        compose.onNodeWithText("Daire").performClick()
        compose.waitForIdle()
        kaydet("44-hesap-grafik-daire")
    }

    @Test
    fun nobetEkrani() {
        baslat(LocalDateTime.of(2026, 12, 2, 16, 0))
        bekle("HZ-B")
        git("diger/nobet", "Yaklaşan nöbetler")
        kaydet("25-nobet")
    }

    @Test
    fun pansiyonVeBildirimler() {
        val kaynak = "2026 Aralık Ayı Belletmen Öğretmen Listesi"
        runBlocking {
            val dao = db.nobetDao()
            dao.pansiyonKaydet(PansiyonNobeti(LocalDate.of(2026, 12, 3), "Belletmen (Erkek)", "Kemal AKSU", kaynak))
            dao.pansiyonKaydet(PansiyonNobeti(LocalDate.of(2026, 12, 5), "Belletmen (Erkek)", "Mehmet KARA", kaynak))
            dao.pansiyonKaydet(PansiyonNobeti(LocalDate.of(2026, 12, 16), "Belletmen (Erkek)", "Abdulkadir KOÇAK", kaynak))
        }
        baslat(LocalDateTime.of(2026, 12, 2, 13, 20))
        bekle("Yarın pansiyon")
        kaydet("26-bugun-pansiyon-yarin")
        git("diger/nobet", "Liste yükle")
        kaydet("27-nobet-pansiyon")
        git("diger/bildirim", "Pansiyon nöbeti")
        kaydet("24-bildirimler")
    }

    @Test
    fun pansiyonListesiOnizleme() {
        val satirlar = listOf(
            listOf("2026 Aralık Ayı Belletmen Öğretmen Listesi"),
            listOf("Tarih", "Belletmen(KIZ)", "Belletmen(KIZ)", "Belletmen(ERKEK)", "Belletmen(ERKEK)"),
        ) + (1..31).map { g ->
            val erkek = when (g) {
                3 -> listOf("Kemal AKSU", "Abdullah KOÇAK")
                5 -> listOf("Abdullah KOÇAK", "Mehmet KARA")
                16 -> listOf("Abdullah KOÇAK", "Abdulkadir KOÇAK")
                else -> listOf("Hasan TUNÇ", "Yusuf ŞEN")
            }
            listOf("$g.12.2026", "Elif ARSLAN", "Zeynep KAYA") + erkek
        }
        val liste = OkunanListe(listOf(BelletmenListesi.tablo(satirlar, 2026)!!))
        var ad by mutableStateOf("Abdullah Koçak")
        compose.setContent {
            OkulEvrakTheme {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) { PansiyonOnizleme(liste, ad) { ad = it } }
                }
            }
        }
        bekle("Nöbetleriniz (3)")
        kaydet("29-pansiyon-onizleme")
        compose.runOnUiThread { ad = "Abdullah Koç" }
        bekle("bulamadım")
        kaydet("30-pansiyon-ad-secimi")
    }

    @Test
    fun gunlukPlan() {
        baslat(LocalDateTime.of(2026, 12, 2, 13, 20))
        bekle("HZ-B")
        git("ders/2026-12-02/6", "Günlük planı görüntüle")
        kaydet("32-ders-ayrintisi-gunluk-plan")
        git("gunlukplan/2026-12-02/6", "PDF indir")
        compose.waitUntil(30_000) {
            compose.onAllNodes(hasContentDescription("Belge sayfası 1")).fetchSemanticsNodes().isNotEmpty()
        }
        kaydet("33-gunluk-plan")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Düzenle").performClick()
        compose.mainClock.advanceTimeBy(1_500)
        compose.onRoot().captureRoboImage(File(klasor, "34-gunluk-plan-duzenle.png").path)
        // Örnek veriden üretilen planın sayfaları (görsel kontrol için)
        val depo = Depo(db, testKatalogu)
        listOf(6 to "35-gunluk-plan-hz", 7 to "36-gunluk-plan-12b").forEach { (no, ad) ->
            val plan = runBlocking {
                val gp = depo.gunProgrami(LocalDate.of(2026, 12, 2)).first()
                (GunlukPlanHazirlayici.hazirla(depo, gp, no, birlesik = true) as PlanDurumu.Var).plan
            }
            val cizici = TuvalCizici.sigdir(GunlukPlanBelgesi.belge(plan.icerik))
            cizici.goruntuler(2f).forEachIndexed { i, b ->
                File(klasor, "$ad-${i + 1}.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
            File(klasor, "$ad.docx").outputStream().use {
                com.okulevrak.app.belge.DocxCizici(GunlukPlanBelgesi.belge(plan.icerik), cizici.yaziOlcegi).yaz(it)
            }
        }
    }

    @Test
    fun kulupEkranlari() {
        val kulupId = runBlocking {
            val yil = db.yilDao().aktifYilGetir()!!
            val k = db.kulupDao().yilinKulupleri(yil.id).single()
            val dao = db.kulupDao()
            dao.ogretmenEkle(com.okulevrak.app.data.model.KulupOgretmeni(kulupId = k.id, adSoyad = "selin er"))
            listOf(
                Triple("1021", "Ayşe YILMAZ", "9-C") to "Başkan", Triple("1187", "Mehmet DEMİR", "HZ-B") to "Sekreter",
                Triple("1203", "Zeynep KAYA", "HZ-A") to null, Triple("1250", "Elif ARSLAN", "11-A") to null,
            ).forEach { (o, g) ->
                dao.ogrenciKaydet(com.okulevrak.app.data.model.KulupOgrencisi(kulupId = k.id, okulNo = o.first, adSoyad = o.second, sinif = o.third, gorev = g))
            }
            dao.planSatirlariEkle(com.okulevrak.app.kulup.KulupPlanUretici.uret(k.ad, k.id))
            dao.etkinlikKaydet(com.okulevrak.app.data.model.KulupEtkinlik(kulupId = k.id, tarih = LocalDate.of(2026, 10, 20),
                baslik = "Haberin yapısı: 5N1K ile haber çözümleme çalışması", aciklama = "Gazete haberleri gruplarla incelendi.", katilimciSayisi = 18))
            dao.etkinlikKaydet(com.okulevrak.app.data.model.KulupEtkinlik(kulupId = k.id, tarih = LocalDate.of(2026, 12, 1),
                baslik = "Dezenformasyon ve yalan haber: doğrulama atölyesi", aciklama = "Teyit araçları uygulamalı tanıtıldı.",
                katilimciSayisi = 15, toplumHizmetiSaati = 2))
            k.id
        }
        baslat(LocalDateTime.of(2026, 12, 2, 13, 20))
        bekle("HZ-B")
        git("kulup", "öğrenci")
        kaydet("40-kulup-listesi")
        git("kulup/$kulupId", "Danışman öğretmenler")
        kaydet("41-kulup-genel")
        compose.onNodeWithText("Öğrenciler").performClick()
        bekle("Ayşe YILMAZ")
        kaydet("42-kulup-ogrenciler")
        compose.onNodeWithText("Yıllık plan").performClick()
        bekle("Planı görüntüle")
        kaydet("43-kulup-plan")
        compose.onNodeWithText("Etkinlikler").performClick()
        bekle("Plandan yeniden oluştur")
        kaydet("44-kulup-etkinlikler")
        compose.onNodeWithText("Raporlar").performClick()
        bekle("Toplantı tutanakları (karar defteri)")
        kaydet("45-kulup-raporlar")
        compose.onNodeWithText("e-Okul").performClick()
        bekle("e-Okul'a işlenecekler")
        kaydet("45a-kulup-eokul")
        compose.onNodeWithText("e-Okul'da nereden, nasıl işlenir?").performClick()
        bekle("Sosyal Etkinlik Tamamlama")
        kaydet("45b-kulup-eokul-genel")
        compose.onNodeWithText("Genel tarifi gizle").performClick()
        // Bir çalışmanın tarifi: başlığın altındaki "Nasıl işlenir?" düğmesi
        val liste = compose.onAllNodes(androidx.compose.ui.test.hasScrollToIndexAction()).onFirst()
        liste.performScrollToNode(hasText("Dezenformasyon", substring = true))
        compose.waitForIdle()
        val ust = compose.onNode(hasText("Dezenformasyon", substring = true)).fetchSemanticsNode().boundsInRoot.top
        val dugmeler = compose.onAllNodes(hasText("Nasıl işlenir?"))
        val i = dugmeler.fetchSemanticsNodes().withIndex().filter { it.value.boundsInRoot.top > ust }.minBy { it.value.boundsInRoot.top }.index
        dugmeler[i].performClick()
        bekle("Alt Hedef")
        liste.performScrollToNode(hasText("Etkinlik Düzeyi"))
        kaydet("45c-kulup-eokul-tarif")
        git("kulup/$kulupId/belge/donem1", "PDF indir")
        compose.waitUntil(30_000) { compose.onAllNodes(hasContentDescription("Belge sayfası 1")).fetchSemanticsNodes().isNotEmpty() }
        kaydet("46-kulup-rapor-onizleme")
        // Belge sayfaları (görsel kontrol)
        val depo = Depo(db, testKatalogu)
        val v = runBlocking { depo.kulupVerisi(kulupId).first()!! }
        // Uydurma logolar (gerçek okul logosu depoya konmaz)
        fun logo(renk: Int): com.okulevrak.app.belge.Logo {
            val b = android.graphics.Bitmap.createBitmap(120, 120, android.graphics.Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(b).drawCircle(60f, 60f, 58f, android.graphics.Paint().apply { color = renk })
            val png = java.io.ByteArrayOutputStream().also { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
            return com.okulevrak.app.belge.Logo(png, 120, 120)
        }
        val logolar = com.okulevrak.app.belge.Logolar(logo(0xFFD32F2F.toInt()), logo(0xFF1A237E.toInt()))
        val kb = com.okulevrak.app.kulup.KulupBelgeleri
        listOf(
            "47-kulup-plan-sayfa" to kb.plan(v).copy(logolar = logolar),
            "48-kulup-donem-raporu" to kb.rapor(v, com.okulevrak.app.kulup.RaporTuru.BirinciDonem, null, LocalDate.of(2027, 1, 22)).copy(logolar = logolar),
            "48a-kulup-ogrenci-listesi" to kb.ogrenciListesi(v).copy(logolar = logolar),
            "48b-kulup-tutanak" to kb.tutanaklar(v).copy(logolar = logolar),
            "48c-kulup-katilim-belgesi" to kb.belgeler(v, com.okulevrak.app.kulup.KulupBelgeleri.BelgeTuru.KATILIM, v.ogrenciler.take(1)),
            "48d-kulup-veli-izin" to kb.veliIzinleri(v),
        ).forEach { (ad, belge) ->
            val cizici = TuvalCizici.sigdir(belge)
            cizici.goruntuler(2f).forEachIndexed { i, b ->
                File(klasor, "$ad-${i + 1}.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
            File(klasor, "$ad.docx").outputStream().use { com.okulevrak.app.belge.DocxCizici(belge, cizici.yaziOlcegi).yaz(it) }
        }
    }

    @Test
    fun tutanakVeYedek() {
        runBlocking {
            db.belgeDao().ekle(com.okulevrak.app.data.model.Belge(tur = com.okulevrak.app.data.model.BelgeTuru.ZUMRE,
                baslik = "1. Dönem Başı Matematik Zümre Toplantısı", tarih = LocalDate.of(2026, 9, 10), dosyaAdi = "a.pdf"))
            db.belgeDao().ekle(com.okulevrak.app.data.model.Belge(tur = com.okulevrak.app.data.model.BelgeTuru.SUBE_OGRETMENLER_KURULU,
                baslik = "9-C Şube Öğretmenler Kurulu", tarih = LocalDate.of(2026, 11, 26), dosyaAdi = "b.jpg"))
        }
        baslat(LocalDateTime.of(2026, 12, 2, 13, 20))
        bekle("HZ-B")
        git("diger", "Ders saatleri")
        kaydet("49-diger")
        git("diger/tutanak", "Zümre Toplantısı")
        kaydet("50-tutanaklar")
        git("diger/yedek", "Yedekten geri yükle")
        kaydet("51-yedek")
    }

    @Test
    fun odevVeKitapKontrolu() {
        val carsamba = LocalDate.of(2026, 12, 2)
        val (sinifId, dersNo, odevId, kitapId, projeId) = runBlocking {
            val depo = Depo(db, testKatalogu)
            val d = depo.gunProgrami(carsamba).first().dersler.first { it.tatil == null }
            val yil = depo.aktifYil.first()!!
            val dao = db.odevDao()
            val sinif = d.sinifDers.sinifId
            val adlar = listOf("Deniz Aksoy", "Selin Er", "Kemal Arıkan", "Ayşe Yılmaz", "Zeynep Kaya", "Mehmet Demir", "Elif Şahin", "Can Yıldız")
            dao.ogrencileriEkle(adlar.mapIndexed { i, a -> com.okulevrak.app.data.model.SinifOgrencisi(sinifId = sinif, okulNo = "${101 + i}", adSoyad = a) })
            val ogr = dao.ogrencileriGetir(sinif).sortedBy { it.okulNo }
            val eski = dao.odevKaydet(com.okulevrak.app.data.model.Odev(yilId = yil.id, sinifId = sinif, icerik = "Ders kitabı s. 32, 1–8. sorular",
                verilis = LocalDate.of(2026, 11, 25), teslim = LocalDate.of(2026, 11, 27)))
            val durumlar = com.okulevrak.app.data.model.OdevDurumu.entries
            dao.odevKontrolleriKaydet(ogr.mapIndexed { i, o -> com.okulevrak.app.data.model.OdevKontrolu(eski, o.id, if (i < 4) durumlar[0] else durumlar[i % 5]) })
            val bugunku = dao.odevKaydet(com.okulevrak.app.data.model.Odev(yilId = yil.id, sinifId = sinif, icerik = "Çalışma kâğıdı: Kümeler, 10 soru",
                verilis = LocalDate.of(2026, 11, 30), verilisDersNo = 3, teslim = carsamba, teslimDersNo = d.saat.no))
            dao.odevKontrolleriKaydet(ogr.take(3).map { com.okulevrak.app.data.model.OdevKontrolu(bugunku, it.id, durumlar[0]) } +
                com.okulevrak.app.data.model.OdevKontrolu(bugunku, ogr[3].id, durumlar[2]))
            val kitap = dao.kitapKontroluKaydet(com.okulevrak.app.data.model.KitapKontrolu(yilId = yil.id, sinifId = sinif, tarih = LocalDate.of(2026, 11, 27)))
            dao.kitapKayitlariKaydet(ogr.mapIndexed { i, o -> com.okulevrak.app.data.model.KitapKontrolKaydi(kitap, o.id,
                com.okulevrak.app.data.model.KitapDurumu.entries[if (i == 2) 1 else if (i == 5) 2 else 0]) })
            val tr = com.okulevrak.app.data.model.DavranisTuru.entries
            listOf(Triple(1, 0, carsamba), Triple(4, 1, carsamba), Triple(6, 1, carsamba), Triple(1, 0, LocalDate.of(2026, 11, 25)), Triple(7, 2, LocalDate.of(2026, 11, 25)))
                .forEach { (i, t, g) -> dao.davranisEkle(com.okulevrak.app.data.model.DavranisKaydi(yilId = yil.id, sinifId = sinif, ogrenciId = ogr[i].id,
                    tarih = g, dersNo = d.saat.no, tur = tr[t])) }
            val ts = com.okulevrak.app.data.model.TahtaSonucu.entries
            listOf(Triple(3, ts[0], LocalDate.of(2026, 11, 25)), Triple(0, ts[1], LocalDate.of(2026, 11, 25)), Triple(5, ts[0], LocalDate.of(2026, 11, 25)),
                Triple(7, ts[2], LocalDate.of(2026, 11, 27)), Triple(1, ts[3], LocalDate.of(2026, 11, 27)), Triple(4, ts[0], LocalDate.of(2026, 11, 27)),
                Triple(6, ts[0], LocalDate.of(2026, 11, 30)), Triple(0, ts[0], LocalDate.of(2026, 11, 30)), Triple(2, ts[4], LocalDate.of(2026, 11, 30)))
                .forEach { (i, r, g) -> dao.tahtaKaydiKaydet(com.okulevrak.app.data.model.TahtaKaydi(yilId = yil.id, sinifId = sinif, ogrenciId = ogr[i].id,
                    tarih = g, dersNo = d.saat.no, sonuc = r)) }
            dao.tahtaKaydiKaydet(com.okulevrak.app.data.model.TahtaKaydi(yilId = yil.id, sinifId = sinif, ogrenciId = ogr[7].id, tarih = carsamba, dersNo = d.saat.no,
                sonuc = com.okulevrak.app.data.model.TahtaSonucu.DERSTE_YOK))
            dao.tahtaKaydiKaydet(com.okulevrak.app.data.model.TahtaKaydi(yilId = yil.id, sinifId = sinif, ogrenciId = ogr[5].id, tarih = carsamba, dersNo = d.saat.no))
            val proje = dao.odevKaydet(com.okulevrak.app.data.model.Odev(yilId = yil.id, sinifId = sinif, icerik = "Okulumuzun enerji tüketimi: veri toplama ve grafik",
                verilis = LocalDate.of(2026, 11, 4), teslim = LocalDate.of(2026, 11, 25), teslimDersNo = d.saat.no, tur = com.okulevrak.app.data.model.OdevTuru.PROJE))
            dao.atamalariKaydet(listOf(com.okulevrak.app.data.model.OdevAtamasi(proje, ogr[1].id, "Elektrik faturaları"),
                com.okulevrak.app.data.model.OdevAtamasi(proje, ogr[6].id, "Su tüketimi")))
            dao.odevKontrolleriKaydet(listOf(com.okulevrak.app.data.model.OdevKontrolu(proje, ogr[1].id, durumlar[0])))
            val seviye = db.sinifDao().tumu().first().first { it.id == sinif }.seviye
            com.okulevrak.app.domain.ProjeKonulari.ekle(db, listOf(
                "Farklı inşa yöntemleri" to "Eşkenar üçgen, ikizkenar üçgen ve karenin farklı yollardan inşasını araştırma; rapor ve dijital sunum.",
                "Fraktallar" to "Koch kar tanesi ve Sierpinski üçgeni gibi fraktalları araştırma ve dijital araçla çizme.",
                "Süslemelerde geometri" to "Geometrik süslemeleri araştırma, çözümleme ve sergileme.",
            ).map { (a, b) -> com.okulevrak.app.data.paket.KurulumPaketi.ProjeKonusuBilgisi(seviye, a, b) })
            dao.projeDegerlendirmesiKaydet(com.okulevrak.app.data.model.ProjeDegerlendirmesi(proje, ogr[1].id, List(20) { if (it < 10) 4 else 3 }.joinToString(","), "Verileri düzenli topladı."))
            listOf(sinif, d.saat.no.toLong(), bugunku, kitap, proje)
        }
        baslat(LocalDateTime.of(2026, 12, 2, 8, 30))
        bekle("Ödev kontrolü")
        kaydet("60-bugun-odev-uyarisi")
        git("ders/2026-12-02/$dersNo", "Günlük planı görüntüle")
        compose.onNodeWithText("kontrol listeleri", substring = true).performScrollTo()
        compose.waitForIdle()
        kaydet("61-ders-odev-bolumu")
        compose.onNodeWithText("Tahtaya kalkacak", substring = true).performScrollTo()
        compose.waitForIdle()
        kaydet("74-ders-tahta-bekleyen")
        git("odev/sinif/$sinifId?sekme=3", "Tahtaya öğrenci kaldır")
        kaydet("75-sinif-tahta-sekmesi")
        runBlocking {
            val dao = db.odevDao()
            val b = dao.sinifinTahtaKayitlari(sinifId).first { it.sonuc == null }
            com.okulevrak.app.domain.TahtaSecici.sonucla(dao, b.id, com.okulevrak.app.data.model.TahtaSonucu.YARDIMLA)
        }
        compose.waitForIdle()
        bekle("Toplam")
        kaydet("76-tahta-sonuc-islendi")
        kaydir("Geçmiş")
        kaydet("77-tahta-gecmis")
        git("odev", "öğrenci")
        kaydet("62-odev-siniflar")
        git("odev/sinif/$sinifId", "Teslim")
        kaydet("63-sinif-odevler")
        compose.onNodeWithText("Çizelge").performClick()
        bekle("Toplam")
        kaydet("64-sinif-odev-cizelgesi")
        git("odev/kontrol/$odevId", "Yaptı")
        kaydet("65-odev-kontrol-listesi")
        git("odev/kitap/$kitapId", "Getirdi")
        kaydet("66-kitap-kontrol-listesi")
        git("odev/sinif/$sinifId?sekme=1", "Bugün kontrol et")
        compose.onNodeWithText("Çizelge").performClick()
        bekle("Toplam")
        kaydet("67-kitap-cizelgesi")
        git("odev/sinif/$sinifId?sekme=4", "Dosyadan")
        kaydet("68-sinif-ogrenciler")
        git("odev/davranis/$sinifId?tarih=2026-12-02&ders=$dersNo&tur=GEC_GELDI", "Derse geç gelenler")
        kaydet("70-ders-ici-gec-gelenler")
        git("odev/sinif/$sinifId?sekme=2", "Bugün işaretle")
        kaydet("71-sinif-ders-ici")
        git("odev/sinif/$sinifId?sekme=5", "e-Okul metnini kopyala")
        kaydet("81-donem-notlari")
        compose.onNodeWithText("Yazılı notu gir").performScrollTo().performClick()
        compose.waitForIdle()
        kaydir("Yazılı sınav notları")
        kaydet("81c-donem-yazili")
        kaydir("Ders içi davranış")
        kaydet("81b-donem-ogrenci-ayrinti")
        git("odev/ver/$sinifId?tarih=2026-12-02&ders=$dersNo", "Kontrol (teslim) günü")
        bekle("ders")
        kaydet("69-odev-ver")
        git("odev/kontrol/$projeId", "Elektrik faturaları")
        kaydet("72-proje-kontrol")
        git("odev/ver/$sinifId?odev=$projeId", "Su tüketimi")
        kaydet("73-proje-duzenle")
        compose.onAllNodesWithText("Değiştir")[2].performScrollTo()
        kaydet("73b-proje-konulari")
        compose.onAllNodesWithText("Değiştir")[2].performClick()
        bekle("Kendi konusunu yaz")
        ekraniKaydet("78-proje-konu-secici")
        compose.onNodeWithText("Vazgeç").performClick()
        val ogr1 = runBlocking { db.odevDao().ogrencileriGetir(sinifId).sortedBy { it.okulNo }[1].id }
        git("odev/kontrol/$projeId", "Elektrik faturaları")
        compose.onAllNodesWithText("düzenle", substring = true)[0].performClick()
        bekle("Projenin amacını belirleme")
        ekraniKaydet("79-proje-olcek-formu")
        compose.onNodeWithText("Kapat").performClick()
        git("odev/olcek/$projeId?ogrenci=$ogr1", "PDF indir")
        compose.waitUntil(30_000) { compose.onAllNodes(hasContentDescription("Belge sayfası 1")).fetchSemanticsNodes().isNotEmpty() }
        kaydet("80-proje-olcek-belgesi")
    }

    @Test
    fun paketOnizleme() {
        compose.setContent {
            OkulEvrakTheme {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                        PaketOnizleme(paket, yilVar = true, calisiyor = false, onVazgec = {}, onIceAktar = {})
                    }
                }
            }
        }
        bekle("Paketin içeriği")
        kaydet("17-paket-onizleme")
    }
}
