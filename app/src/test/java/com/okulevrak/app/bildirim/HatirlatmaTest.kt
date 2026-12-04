package com.okulevrak.app.bildirim

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketYukleyici
import com.okulevrak.app.testKatalogu
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import com.okulevrak.app.data.model.PansiyonNobeti
import com.okulevrak.app.zil.ZilAyarlari
import com.okulevrak.app.zil.ZilKapsami
import com.okulevrak.app.zil.ZilServisi
import com.okulevrak.app.zil.ZilSesi
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HatirlatmaTest {
    private val baglam = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: OkulEvrakDatabase
    private lateinit var planlayici: HatirlatmaPlanlayici
    private val alarm get() = shadowOf(baglam.getSystemService(AlarmManager::class.java))

    @Before
    fun kur() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(baglam, OkulEvrakDatabase::class.java).allowMainThreadQueries().build()
        PaketYukleyici(db, testKatalogu).yukle(KurulumPaketi.ayristir(javaClass.getResource("/ornek-kurulum.json")!!.readText()))
        planlayici = HatirlatmaPlanlayici(baglam, Depo(db, testKatalogu))
        // Uygulamanın açılışta kurduğu alarmları temizle
        planlayici.hepsiniIptal()
    }

    @After
    fun kapat() = db.close()

    private fun ms(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun gunBasindaButunDerslerKurulur() = runBlocking {
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 8, 0))
        val zamanlar = alarm.scheduledAlarms.map { it.triggerAtTime }.sorted()
        // 7 ders (2-8) + ertesi gün yeniden planlama
        assertEquals(8, zamanlar.size)
        assertEquals(ms(LocalDateTime.of(2026, 12, 2, 9, 5)), zamanlar.first())
        assertTrue(ms(LocalDateTime.of(2026, 12, 2, 13, 5)) in zamanlar)  // 6. ders
        assertEquals(ms(LocalDateTime.of(2026, 12, 3, 0, 10)), zamanlar.last())
    }

    @Test
    fun gecmisDerslerKurulmazNobetGunuEklenir() = runBlocking {
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 13, 20))
        assertEquals(3, alarm.scheduledAlarms.size) // 7. ve 8. ders + yeniden
        planlayici.hepsiniIptal()
        planlayici.planla(LocalDateTime.of(2026, 12, 7, 7, 0))
        val zamanlar = alarm.scheduledAlarms.map { it.triggerAtTime }
        assertTrue(ms(LocalDateTime.of(2026, 12, 7, 7, 30)) in zamanlar) // nöbet: Bahçe
        assertEquals(5 + 2, zamanlar.size) // Pazartesi 5 ders + nöbet + yeniden
    }

    @Test
    fun pansiyonNobetiBirGunOnceSaat17deHatirlatilir() = runBlocking {
        db.nobetDao().pansiyonKaydet(PansiyonNobeti(LocalDate.of(2026, 12, 3), "Belletmen (Erkek)", "Ali VELİ"))
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 8, 0))
        assertTrue(ms(LocalDateTime.of(2026, 12, 2, 17, 0)) in alarm.scheduledAlarms.map { it.triggerAtTime })
        planlayici.hepsiniIptal()
        planlayici.planla(LocalDateTime.of(2026, 12, 1, 8, 0))
        assertFalse(ms(LocalDateTime.of(2026, 12, 1, 17, 0)) in alarm.scheduledAlarms.map { it.triggerAtTime })
    }

    @Test
    fun saatiGecenPansiyonHatirlatmasiHemenVeBirKezGosterilir() = runBlocking {
        shadowOf(baglam as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        db.nobetDao().pansiyonKaydet(PansiyonNobeti(LocalDate.of(2026, 12, 3), "Belletmen (Erkek)", "Ali VELİ"))
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 20, 9))
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 21, 0))
        val bildirimler = shadowOf(baglam.getSystemService(NotificationManager::class.java)).allNotifications
        assertEquals(1, bildirimler.size)
        assertEquals("Yarın pansiyon nöbetiniz var", shadowOf(bildirimler.first()).contentTitle)
        val metin = shadowOf(bildirimler.first()).contentText.toString()
        assertTrue(metin, metin.endsWith("Belletmen (Erkek) · Ali VELİ ile"))
    }

    @Test
    fun zilAcikkenDersSaatlerineKesinAlarmKurulur() = runBlocking {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        ZilAyarlari.kaydet(db.ayarDao(), ZilAyarlari(acik = true, kapsam = ZilKapsami.TUM_DERSLER))
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 8, 0))
        val gece = ms(LocalDateTime.of(2026, 12, 3, 0, 0))
        // Yarının (Perşembe) zilleri de şimdiden kurulur
        assertEquals(32, alarm.scheduledAlarms.count { it.alarmClockInfo != null })
        val ziller = alarm.scheduledAlarms.filter { it.alarmClockInfo != null && it.triggerAtTime < gece }
        assertEquals(16, ziller.size)
        assertEquals(ms(LocalDateTime.of(2026, 12, 2, 8, 20)), ziller.minOf { it.triggerAtTime })
        assertEquals(ms(LocalDateTime.of(2026, 12, 2, 15, 30)), ziller.maxOf { it.triggerAtTime })
        // Yalnızca derslerim: Çarşamba 2-8. dersler
        ZilAyarlari.kaydet(db.ayarDao(), ZilAyarlari(acik = true, kapsam = ZilKapsami.DERSLERIM))
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 8, 0))
        assertEquals(14, alarm.scheduledAlarms.count { it.alarmClockInfo != null && it.triggerAtTime < gece })
        // Kapatınca hepsi kaldırılır
        ZilAyarlari.kaydet(db.ayarDao(), ZilAyarlari(acik = false))
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 8, 0))
        assertEquals(0, alarm.scheduledAlarms.count { it.alarmClockInfo != null })
    }

    @Test
    fun cumaPlanlanincaHaftaSonuZiliKurulmaz() = runBlocking {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        ZilAyarlari.kaydet(db.ayarDao(), ZilAyarlari(acik = true, kapsam = ZilKapsami.TUM_DERSLER))
        planlayici.planla(LocalDateTime.of(2026, 12, 4, 15, 0)) // Cuma 15:00: yalnızca 8. dersin bitişi
        assertEquals(listOf(ms(LocalDateTime.of(2026, 12, 4, 15, 30))),
            alarm.scheduledAlarms.filter { it.alarmClockInfo != null }.map { it.triggerAtTime })
    }

    @Test
    fun zilAlarmiGelinceZilHizmetiBaslar() {
        val niyet = Intent(baglam, HatirlatmaAlici::class.java)
            .putExtra(HatirlatmaPlanlayici.EK_TUR, HatirlatmaPlanlayici.TUR_ZIL)
            .putExtra(ZilServisi.EK_BASLIK, "3. ders başlıyor")
            .putExtra(ZilServisi.EK_SES, ZilSesi.MELODI.name)
        HatirlatmaAlici().onReceive(baglam, niyet)
        val hizmet = shadowOf(baglam as Application).nextStartedService
        assertEquals(ZilServisi::class.java.name, hizmet.component?.className)
        assertEquals("3. ders başlıyor", hizmet.getStringExtra(ZilServisi.EK_BASLIK))
        assertEquals(ZilSesi.MELODI.name, hizmet.getStringExtra(ZilServisi.EK_SES))
    }

    @Test
    fun alarmGelinceBildirimGosterilir() {
        shadowOf(baglam as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val niyet = Intent(baglam, HatirlatmaAlici::class.java)
            .putExtra(HatirlatmaPlanlayici.EK_TUR, HatirlatmaPlanlayici.TUR_DERS)
            .putExtra(HatirlatmaPlanlayici.EK_KANAL, Bildirimler.KANAL_DERS)
            .putExtra(HatirlatmaPlanlayici.EK_BASLIK, "6. ders · HZ-B · 13:10")
            .putExtra(HatirlatmaPlanlayici.EK_METIN, "H.2.1 Mantıksal çıkarım gerektiren problemleri çözebilme")
            .putExtra(HatirlatmaPlanlayici.EK_KOD, 1006)
        HatirlatmaAlici().onReceive(baglam, niyet)
        val bildirimler = shadowOf(baglam.getSystemService(NotificationManager::class.java)).allNotifications
        assertEquals(1, bildirimler.size)
        assertEquals("6. ders · HZ-B · 13:10", shadowOf(bildirimler.first()).contentTitle)
    }
}
