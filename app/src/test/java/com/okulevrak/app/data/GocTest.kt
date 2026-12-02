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
}
