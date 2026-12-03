package com.okulevrak.sozhakki

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.okulevrak.sozhakki.ui.AdlandirmaEkrani
import com.okulevrak.sozhakki.ui.AnaEkran
import com.okulevrak.sozhakki.ui.ListelerEkrani
import com.okulevrak.sozhakki.ui.OkunanDosya
import com.okulevrak.sozhakki.ui.SinifEkrani
import com.okulevrak.sozhakki.ui.SozHakkiTema
import com.okulevrak.sozhakki.veri.Depo
import com.okulevrak.sozhakki.veri.ListeOkuyucu
import com.okulevrak.sozhakki.veri.Sonuc
import com.okulevrak.sozhakki.veri.SozVeritabani
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** Ekranları uydurma adlı listeyle çizip PNG olarak kaydeder (sozhakki/build/ekranlar/). */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "tr-w400dp-h860dp-xxhdpi")
class EkranTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var db: SozVeritabani
    private lateinit var depo: Depo
    private val klasor = File("build/ekranlar").apply { mkdirs() }
    private val bloklar by lazy { ListeOkuyucu.dosyadan(javaClass.getResource("/puan-cizelgesi.xls")!!.readBytes()) }
    private var sinifId = 0L

    @Before
    fun kur() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), SozVeritabani::class.java)
            .allowMainThreadQueries().build()
        depo = Depo(db)
        depo.listeEkle("OOK07003R091_123.XLS", bloklar.zip(listOf("10A", "10B", "11C")) { b, ad -> ad to b.ogrenciler })
        sinifId = depo.siniflar.first().first().id
        // Birkaç ders geçmiş gibi
        val ogr = depo.durumlar(sinifId).first().map { it.ogrenci.id }
        val r = Random(3)
        repeat(18) {
            val s = depo.rastgeleSozVer(sinifId, ogr.filter { r.nextBoolean() }.toSet().ifEmpty { setOf(ogr[0]) }, rastgele = r)!!
            depo.sonucGir(s.id, if (r.nextInt(3) == 0) Sonuc.YANLIS else Sonuc.DOGRU)
        }
    }

    @After
    fun kapat() = db.close()

    private fun cek(ad: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(File(klasor, "$ad.png").path)
    }

    @Test
    fun anaEkran() {
        compose.setContent { SozHakkiTema { AnaEkran(depo, onSinif = {}, onListeler = {}) } }
        cek("01-siniflar")
    }

    @Test
    fun dersVeSozVerme() {
        compose.setContent { SozHakkiTema { SinifEkrani(depo, sinifId, onGeri = {}) } }
        compose.waitForIdle()
        // Parmak kaldıranlar
        compose.onNodeWithText("Elif ARSLAN").performClick()
        compose.onNodeWithText("Zeynep KAYA").performClick()
        compose.onNodeWithText("Yusuf ŞEN").performClick()
        cek("02-ders-parmak-kaldiranlar")
        compose.onNodeWithText("Büşra ÇELİK").performTouchInput { longClick() }
        compose.waitForIdle()
        captureScreenRoboImage(File(klasor, "03-ders-basili-tutma.png").path)
        compose.onNodeWithText("Derste yok").performClick()
        compose.onNodeWithText("Söz ver (3 parmak)").performClick()
        compose.waitUntil(5_000) { runBlocking { depo.bekleyen(sinifId) } != null }
        cek("04-soz-hakki-sonuc-bekliyor")
        compose.onNodeWithText("Doğru").performClick()
        compose.waitUntil(5_000) { runBlocking { depo.bekleyen(sinifId) } == null }
        cek("05-ders-sonuc-girildi")
        compose.onNodeWithText("Sınıftan rastgele").performClick()
        compose.waitUntil(5_000) { runBlocking { depo.bekleyen(sinifId) } != null }
        cek("05b-siniftan-rastgele")
        val secilen = runBlocking { depo.bekleyen(sinifId)!!.ogrenciId }
        compose.onNodeWithText("Atla").performClick()
        compose.waitUntil(5_000) { runBlocking { depo.bekleyen(sinifId) }?.let { it.ogrenciId != secilen } == true }
    }

    @Test
    fun kayitlar() {
        compose.setContent { SozHakkiTema { SinifEkrani(depo, sinifId, onGeri = {}, ilkSekme = 1) } }
        cek("06-kayitlar")
        compose.onNodeWithText("Mehmet Can DEMİR").performClick()
        compose.waitForIdle()
        captureScreenRoboImage(File(klasor, "07-ogrenci-kayitlari.png").path)
    }

    @Test
    fun listeler() {
        compose.setContent { SozHakkiTema { ListelerEkrani(depo, onGeri = {}) } }
        cek("08-listeler")
    }

    @Test
    fun yeniListeAdlandirma() {
        val yeni = bloklar.take(2) + ListeOkuyucu.Blok(null, (1..9).map { i: Int -> ListeOkuyucu.Ogr("${700 + i}", "DENİZ YILDIZ $i") })
        val o = OkunanDosya("OOK07003R091_456.XLS", yeni, runBlocking { yeni.map { depo.adOnerisi(it) } })
        compose.setContent { SozHakkiTema { AdlandirmaEkrani(o, onYukle = {}, onKapat = {}) } }
        compose.waitForIdle()
        cek("09-yeni-liste-sinif-adlari")
    }
}
