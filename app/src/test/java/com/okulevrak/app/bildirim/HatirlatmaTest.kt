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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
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
        // 7 ders (2-8) + gün sonu defter + ertesi gün yeniden planlama
        assertEquals(9, zamanlar.size)
        assertEquals(ms(LocalDateTime.of(2026, 12, 2, 9, 5)), zamanlar.first())
        assertTrue(ms(LocalDateTime.of(2026, 12, 2, 13, 5)) in zamanlar)  // 6. ders
        assertTrue(ms(LocalDateTime.of(2026, 12, 2, 16, 0)) in zamanlar)  // defter
        assertEquals(ms(LocalDateTime.of(2026, 12, 3, 0, 10)), zamanlar.last())
    }

    @Test
    fun gecmisDerslerKurulmazNobetGunuEklenir() = runBlocking {
        planlayici.planla(LocalDateTime.of(2026, 12, 2, 13, 20))
        assertEquals(4, alarm.scheduledAlarms.size) // 7. ve 8. ders + defter + yeniden
        planlayici.hepsiniIptal()
        planlayici.planla(LocalDateTime.of(2026, 12, 7, 7, 0))
        val zamanlar = alarm.scheduledAlarms.map { it.triggerAtTime }
        assertTrue(ms(LocalDateTime.of(2026, 12, 7, 7, 30)) in zamanlar) // nöbet: Bahçe
        assertEquals(5 + 3, zamanlar.size) // Pazartesi 5 ders + nöbet + defter + yeniden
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
