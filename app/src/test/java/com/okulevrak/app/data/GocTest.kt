package com.okulevrak.app.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.okulevrak.app.data.db.OkulEvrakDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Kullanıcı verisi olan veritabanının şema göçlerinde veri kaybetmediğini doğrular. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class GocTest {
    @get:Rule
    val yardimci = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), OkulEvrakDatabase::class.java)

    @Test
    fun surum2den4e() {
        yardimci.createDatabase("goc.db", 2).apply {
            execSQL("INSERT INTO EgitimYili (id, ad, baslangic, bitis, aktif) VALUES (1, '2026-2027', 20710, 20994, 1)")
            execSQL("INSERT INTO Tatil (id, yilId, ad, baslangic, bitis, ilkDersNo) VALUES (1, 1, 'Ara tatil', 20773, 20777, NULL)")
            execSQL("INSERT INTO YillikPlan (id, yilId, dersId, seviye, baslik, kaynak, haftalikSaat) VALUES (1, 1, 1, 'S9', 'Plan', 'test', 6)")
            execSQL(
                "INSERT INTO PlanSatiri (id, planId, sira, haftaNo, tarihAraligi, saat, unite, konu, ciktiKodu, ciktiMetni, " +
                    "surecBilesenleri, olcme, sdb, degerler, okuryazarlik, belirliGunler, tatilMi) " +
                    "VALUES (1, 1, 0, 1, '14-18 Eylül', 6, 'SAYILAR', 'Konu', '9.1.1', 'Metin', '', '', '', '', '', '', 0)"
            )
            close()
        }
        val db = yardimci.runMigrationsAndValidate("goc.db", 4, true, *OkulEvrakDatabase.GOCLER)
        db.query("SELECT ciktiKodu, yontem, aracGerec, farklilastirma FROM PlanSatiri").use { c ->
            c.moveToFirst()
            assertEquals("9.1.1", c.getString(0))
            assertEquals("", c.getString(1))
            assertEquals("", c.getString(2))
            assertEquals("", c.getString(3))
        }
        db.query("SELECT COUNT(*) FROM Tatil").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.execSQL("INSERT INTO Ayar (anahtar, deger) VALUES ('deneme', '1')")
        db.query("SELECT deger FROM Ayar").use { c -> c.moveToFirst(); assertEquals("1", c.getString(0)) }
    }

    @Test
    fun surum4ten5e() {
        yardimci.createDatabase("goc5.db", 4).apply {
            execSQL("INSERT INTO EgitimYili (id, ad, baslangic, bitis, aktif) VALUES (1, '2026-2027', 20710, 20994, 1)")
            execSQL("INSERT INTO Ayar (anahtar, deger) VALUES ('bildirim.nobet', 'true')")
            close()
        }
        val db = yardimci.runMigrationsAndValidate("goc5.db", 5, true, *OkulEvrakDatabase.GOCLER)
        db.query("SELECT deger FROM Ayar WHERE anahtar = 'bildirim.nobet'").use { c -> c.moveToFirst(); assertEquals("true", c.getString(0)) }
        db.execSQL("INSERT INTO PansiyonNobeti (tarih, gorev, birlikte, kaynak) VALUES (20790, 'Belletmen (Erkek)', 'Ali Veli', 'Aralık')")
        db.query("SELECT gorev FROM PansiyonNobeti WHERE tarih = 20790").use { c -> c.moveToFirst(); assertEquals("Belletmen (Erkek)", c.getString(0)) }
    }

    @Test
    fun surum5ten6ya() {
        yardimci.createDatabase("goc6.db", 5).apply {
            execSQL("INSERT INTO EgitimYili (id, ad, baslangic, bitis, aktif) VALUES (1, '2026-2027', 20710, 20994, 1)")
            execSQL("INSERT INTO Sinif (id, ad, seviye) VALUES (3, '9-C', 'S9')")
            close()
        }
        val db = yardimci.runMigrationsAndValidate("goc6.db", 6, true, *OkulEvrakDatabase.GOCLER)
        db.query("SELECT ad FROM Sinif WHERE id = 3").use { c -> c.moveToFirst(); assertEquals("9-C", c.getString(0)) }
        db.execSQL("INSERT INTO SinifOgrencisi (id, sinifId, okulNo, adSoyad) VALUES (1, 3, '101', 'Deniz Aksoy')")
        db.execSQL("INSERT INTO Odev (id, yilId, sinifId, icerik, verilis, verilisDersNo, teslim, teslimDersNo) VALUES (1, 1, 3, 'Sayfa 12', 20790, 2, 20792, 4)")
        db.execSQL("INSERT INTO OdevKontrolu (odevId, ogrenciId, durum) VALUES (1, 1, 'YARIM')")
        db.query("SELECT durum FROM OdevKontrolu").use { c -> c.moveToFirst(); assertEquals("YARIM", c.getString(0)) }
    }

    @Test
    fun surum6dan7ye() {
        yardimci.createDatabase("goc7.db", 6).apply {
            execSQL("INSERT INTO EgitimYili (id, ad, baslangic, bitis, aktif) VALUES (1, '2026-2027', 20710, 20994, 1)")
            execSQL("INSERT INTO Sinif (id, ad, seviye) VALUES (3, '9-C', 'S9')")
            execSQL("INSERT INTO SinifOgrencisi (id, sinifId, okulNo, adSoyad) VALUES (1, 3, '101', 'Deniz Aksoy')")
            execSQL("INSERT INTO Odev (id, yilId, sinifId, icerik, verilis, verilisDersNo, teslim, teslimDersNo) VALUES (1, 1, 3, 'Sayfa 12', 20790, 2, 20792, 4)")
            close()
        }
        val db = yardimci.runMigrationsAndValidate("goc7.db", 7, true, *OkulEvrakDatabase.GOCLER)
        db.query("SELECT icerik FROM Odev").use { c -> c.moveToFirst(); assertEquals("Sayfa 12", c.getString(0)) }
        db.execSQL("INSERT INTO DavranisKaydi (yilId, sinifId, ogrenciId, tarih, dersNo, tur) VALUES (1, 3, 1, 20790, 2, 'GEC_GELDI')")
        db.query("SELECT tur FROM DavranisKaydi").use { c -> c.moveToFirst(); assertEquals("GEC_GELDI", c.getString(0)) }
    }

    @Test
    fun surum7den8e() {
        yardimci.createDatabase("goc8.db", 7).apply {
            execSQL("INSERT INTO EgitimYili (id, ad, baslangic, bitis, aktif) VALUES (1, '2026-2027', 20710, 20994, 1)")
            execSQL("INSERT INTO Sinif (id, ad, seviye) VALUES (3, '9-C', 'S9')")
            execSQL("INSERT INTO SinifOgrencisi (id, sinifId, okulNo, adSoyad) VALUES (1, 3, '101', 'Deniz Aksoy')")
            execSQL("INSERT INTO Odev (id, yilId, sinifId, icerik, verilis, verilisDersNo, teslim, teslimDersNo) VALUES (1, 1, 3, 'Sayfa 12', 20790, 2, 20792, 4)")
            close()
        }
        val db = yardimci.runMigrationsAndValidate("goc8.db", 8, true, *OkulEvrakDatabase.GOCLER)
        db.query("SELECT tur FROM Odev WHERE id = 1").use { c -> c.moveToFirst(); assertEquals("EV", c.getString(0)) }
        db.execSQL("INSERT INTO Odev (id, yilId, sinifId, icerik, verilis, teslim, tur) VALUES (2, 1, 3, 'Proje', 20790, 20820, 'PROJE')")
        db.execSQL("INSERT INTO OdevAtamasi (odevId, ogrenciId, konu) VALUES (2, 1, 'Enerji')")
        db.query("SELECT konu FROM OdevAtamasi").use { c -> c.moveToFirst(); assertEquals("Enerji", c.getString(0)) }
    }

    @Test
    fun surum8den9a() {
        yardimci.createDatabase("goc9.db", 8).apply {
            execSQL("INSERT INTO EgitimYili (id, ad, baslangic, bitis, aktif) VALUES (1, '2026-2027', 20710, 20994, 1)")
            execSQL("INSERT INTO Sinif (id, ad, seviye) VALUES (3, '9-C', 'S9')")
            execSQL("INSERT INTO SinifOgrencisi (id, sinifId, okulNo, adSoyad) VALUES (1, 3, '101', 'Deniz Aksoy')")
            close()
        }
        val db = yardimci.runMigrationsAndValidate("goc9.db", 9, true, *OkulEvrakDatabase.GOCLER)
        db.query("SELECT adSoyad, tahtaBaslangic FROM SinifOgrencisi").use { c ->
            c.moveToFirst(); assertEquals("Deniz Aksoy", c.getString(0)); assertEquals(0, c.getInt(1))
        }
        db.execSQL("INSERT INTO TahtaKaydi (yilId, sinifId, ogrenciId, tarih, dersNo, sonuc) VALUES (1, 3, 1, 20790, 2, 'COZDU')")
        db.execSQL("INSERT INTO TahtaKaydi (yilId, sinifId, ogrenciId, tarih, dersNo, sonuc) VALUES (1, 3, 1, 20790, 2, NULL)")
        db.query("SELECT COUNT(*) FROM TahtaKaydi WHERE sonuc IS NULL").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
    }

    @Test
    fun surum9dan10a() {
        yardimci.createDatabase("goc10.db", 9).apply {
            execSQL("INSERT INTO EgitimYili (id, ad, baslangic, bitis, aktif) VALUES (1, '2026-2027', 20710, 20994, 1)")
            execSQL("INSERT INTO Sinif (id, ad, seviye) VALUES (3, 'HZ-A', 'HZ')")
            execSQL("INSERT INTO SinifOgrencisi (id, sinifId, okulNo, adSoyad, tahtaBaslangic) VALUES (1, 3, '101', 'Deniz Aksoy', 2)")
            execSQL("INSERT INTO Odev (id, yilId, sinifId, icerik, verilis, teslim, tur) VALUES (1, 1, 3, 'Fraktallar', 20790, 20925, 'PROJE')")
            close()
        }
        val db = yardimci.runMigrationsAndValidate("goc10.db", 10, true, *OkulEvrakDatabase.GOCLER)
        db.query("SELECT icerik, tur FROM Odev").use { c -> c.moveToFirst(); assertEquals("Fraktallar", c.getString(0)); assertEquals("PROJE", c.getString(1)) }
        db.execSQL("INSERT INTO ProjeKonusu (seviye, ad, aciklama) VALUES ('HZ', 'Fraktallar', '')")
        db.execSQL("INSERT INTO ProjeDegerlendirmesi (odevId, ogrenciId, duzeyler, yorum) VALUES (1, 1, '4,3,2,1,0,4', '')")
        db.query("SELECT COUNT(*) FROM ProjeDegerlendirmesi").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
    }

    @Test
    fun surum10dan11e() {
        yardimci.createDatabase("goc11.db", 10).apply {
            execSQL("INSERT INTO EgitimYili (id, ad, baslangic, bitis, aktif) VALUES (1, '2026-2027', 20710, 20994, 1)")
            execSQL("INSERT INTO Sinif (id, ad, seviye) VALUES (3, 'HZ-A', 'HZ')")
            execSQL("INSERT INTO SinifOgrencisi (id, sinifId, okulNo, adSoyad, tahtaBaslangic) VALUES (1, 3, '101', 'Deniz Aksoy', 2)")
            execSQL("INSERT INTO Odev (id, yilId, sinifId, icerik, verilis, teslim, tur) VALUES (1, 1, 3, 'Fraktallar', 20790, 20925, 'PROJE')")
            execSQL("INSERT INTO ProjeDegerlendirmesi (odevId, ogrenciId, duzeyler, yorum) VALUES (1, 1, '4,3,2,1,0,4', '')")
            close()
        }
        val db = yardimci.runMigrationsAndValidate("goc11.db", 11, true, *OkulEvrakDatabase.GOCLER)
        // Eski proje kaydı korunur (6 değerli eski ölçek; okuma aşamasında eski kabul edilir)
        db.query("SELECT duzeyler FROM ProjeDegerlendirmesi").use { c -> c.moveToFirst(); assertEquals("4,3,2,1,0,4", c.getString(0)) }
        db.execSQL("INSERT INTO DonemNotu (yilId, ogrenciId, donem, olcek, toplam, duzeyler, elleGirildi, eokulIslendi) VALUES (1, 1, 1, 'DERS_ICI', 72, '3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3', 0, 0)")
        db.query("SELECT toplam FROM DonemNotu").use { c -> c.moveToFirst(); assertEquals(72, c.getInt(0)) }
    }

    @Test
    fun surum11den12ye() {
        yardimci.createDatabase("goc12.db", 11).apply {
            execSQL("INSERT INTO EgitimYili (id, ad, baslangic, bitis, aktif) VALUES (1, '2026-2027', 20710, 20994, 1)")
            execSQL("INSERT INTO Sinif (id, ad, seviye) VALUES (3, '9-A', 'S9')")
            execSQL("INSERT INTO SinifOgrencisi (id, sinifId, okulNo, adSoyad, tahtaBaslangic) VALUES (1, 3, '101', 'Deniz Aksoy', 0)")
            execSQL("INSERT INTO DonemNotu (yilId, ogrenciId, donem, olcek, toplam, duzeyler, elleGirildi, eokulIslendi) VALUES (1, 1, 1, 'DERS_ICI', 72, '3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3,3', 0, 1)")
            execSQL("INSERT INTO DonemNotu (yilId, ogrenciId, donem, olcek, toplam, duzeyler, elleGirildi, eokulIslendi) VALUES (1, 1, 1, 'PERFORMANS_ODEV', 80, '4,4,4,4,4,4,4,4,4,4,4,4,4,4,4,4,4,4,4,4', 0, 1)")
            close()
        }
        val db = yardimci.runMigrationsAndValidate("goc12.db", 12, true, *OkulEvrakDatabase.GOCLER)
        // Eski ölçekle hesaplanmış ders içi notu silinir; 1. performans korunur
        db.query("SELECT olcek, toplam FROM DonemNotu").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst(); assertEquals("PERFORMANS_ODEV", c.getString(0)); assertEquals(80, c.getInt(1))
        }
        db.execSQL("INSERT INTO TemaSinavi (yilId, ogrenciId, temaNo, donem, puan) VALUES (1, 1, 2, 1, 42)")
        db.query("SELECT puan FROM TemaSinavi").use { c -> c.moveToFirst(); assertEquals(42, c.getInt(0)) }
    }
}
