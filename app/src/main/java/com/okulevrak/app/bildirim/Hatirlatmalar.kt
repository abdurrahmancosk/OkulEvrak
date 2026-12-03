package com.okulevrak.app.bildirim

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.okulevrak.app.MainActivity
import com.okulevrak.app.OkulEvrakApp
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.domain.GunProgrami
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.zil.ZilAyarlari
import com.okulevrak.app.zil.ZilCalar
import com.okulevrak.app.zil.ZilPlani
import com.okulevrak.app.zil.ZilServisi
import com.okulevrak.app.zil.ZilSesi
import com.okulevrak.app.zil.ZilZamani
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Günün hatırlatmalarını ve zillerini AlarmManager ile kurar. Hatırlatmalar birkaç dakikalık pencereli alarmlardır
 * (kesin alarm gerekmez); okul zili ise tam zamanında çalsın diye kesin alarm (alarm saati) kullanır.
 * Her gün gece yarısından sonra, açılışta ve ayar değişince yeniden planlanır.
 */
class HatirlatmaPlanlayici(private val context: Context, private val depo: Depo) {

    private val alarm = context.getSystemService(AlarmManager::class.java)

    suspend fun planla(simdi: LocalDateTime = LocalDateTime.now()) {
        hepsiniIptal()
        val ayar = BildirimAyarlari.getir(depo.db.ayarDao())
        val bugun = simdi.toLocalDate()
        val g = depo.gunProgrami(bugun).first()

        if (ayar.dersOncesi && g.durum == GunProgrami.Durum.NORMAL) {
            for (d in g.dersler) {
                if (d.tatil != null) continue
                val zaman = bugun.atTime(d.saat.baslangic).minusMinutes(ayar.dersDakika.toLong())
                if (!zaman.isAfter(simdi)) continue
                val p = d.planSatiri
                val metin = when {
                    p == null -> d.sinifDers.dersAd
                    p.ozelSatir -> p.ciktiMetni
                    else -> "${p.ciktiKodu} ${p.ciktiMetni}"
                }
                kur(KOD_DERS + d.saat.no, zaman, TUR_DERS, Bildirimler.KANAL_DERS,
                    "${d.saat.no}. ders · ${d.sinifDers.sinifAd} · ${Bicim.saat(d.saat.baslangic)}", metin)
            }
        }
        if (ayar.odev && g.durum == GunProgrami.Durum.NORMAL) odevHatirlat(bugun, simdi, g)
        if (ayar.nobet) {
            val yer = depo.nobetYeri(bugun).first()
            val zaman = bugun.atTime(ayar.nobetSaati)
            if (yer != null && zaman.isAfter(simdi)) {
                kur(KOD_NOBET, zaman, TUR_NOBET, Bildirimler.KANAL_NOBET, "Bugün nöbetçisiniz", yer)
            }
        }
        if (ayar.pansiyon) pansiyonHatirlat(bugun, simdi, ayar)
        zilleriKur(bugun, simdi, g, depo.gunProgrami(bugun.plusDays(1)).first())
        // Ertesi gün için yeniden planla
        kur(KOD_YENIDEN, bugun.plusDays(1).atTime(0, 10), TUR_YENIDEN, "", "", "")
    }

    /**
     * Teslim günü gelen ödevler: o sınıfın dersi başlarken (ödevin teslim dersi, yoksa günün ilk dersi) kontrol
     * etmeyi hatırlatır.
     */
    private suspend fun odevHatirlat(bugun: LocalDate, simdi: LocalDateTime, g: GunProgrami) {
        val odevler = depo.db.odevDao().teslimGunuOdevleri(bugun)
        for ((sinifId, l) in odevler.groupBy { it.sinifId }) {
            val dersler = g.dersler.filter { it.sinifDers.sinifId == sinifId && it.tatil == null }
            val d = dersler.firstOrNull { it.saat.no == l.first().teslimDersNo } ?: dersler.firstOrNull() ?: continue
            val zaman = bugun.atTime(d.saat.baslangic)
            if (!zaman.isAfter(simdi.minusMinutes(1))) continue
            val metin = l.joinToString("\n") {
                "• " + (if (it.tur == com.okulevrak.app.data.model.OdevTuru.EV) "" else it.tur.let { t -> com.okulevrak.app.domain.OdevTakvimi.run { t.ad } } + ": ") +
                    it.icerik.lines().first() + " (${Bicim.tarih(it.verilis)})"
            }
            kur(KOD_ODEV + d.saat.no, zaman, TUR_ODEV, Bildirimler.KANAL_ODEV,
                "Ödev kontrolü · ${d.sinifDers.sinifAd} · ${d.saat.no}. ders", metin)
        }
    }

    /**
     * Yarın pansiyon nöbeti varsa bugün belirlenen saatte hatırlatır. Saat geçtiyse (telefon kapalıydı, uygulama
     * sonradan kuruldu) hatırlatma hemen ve yalnızca bir kez gösterilir.
     */
    private suspend fun pansiyonHatirlat(bugun: LocalDate, simdi: LocalDateTime, ayar: BildirimAyarlari) {
        val yarin = bugun.plusDays(1)
        val n = depo.db.nobetDao().pansiyonNobetiGetir(yarin) ?: return
        val baslik = "Yarın pansiyon nöbetiniz var"
        val metin = pansiyonMetni(yarin, n.gorev, n.birlikte)
        val zaman = bugun.atTime(ayar.pansiyonSaati)
        when {
            zaman.isAfter(simdi) -> kur(KOD_PANSIYON, zaman, TUR_PANSIYON, Bildirimler.KANAL_PANSIYON, baslik, metin, yarin)
            depo.db.ayarDao().getir(PANSIYON_BILDIRILDI) != yarin.toString() -> {
                Bildirimler.goster(context, KOD_PANSIYON, Bildirimler.KANAL_PANSIYON, baslik, metin)
                depo.db.ayarDao().kaydet(Ayar(PANSIYON_BILDIRILDI, yarin.toString()))
            }
        }
    }

    /**
     * Bugünün ve yarının zilleri. Yarınınkiler de şimdiden kurulur: gece yeniden planlama telefonun uyku kipinde
     * gecikse bile sabah zilleri kaçmasın.
     */
    private suspend fun zilleriKur(bugun: LocalDate, simdi: LocalDateTime, g: GunProgrami, yarin: GunProgrami) {
        val zil = ZilAyarlari.getir(depo.db.ayarDao())
        if (!zil.acik) return
        val v = depo.yilVerisi.first() ?: return
        fun derslerim(p: GunProgrami) =
            if (p.durum == GunProgrami.Durum.NORMAL) p.dersler.filter { it.tatil == null }.map { it.saat.no }.toSet() else emptySet()
        (ZilPlani.zamanlar(bugun, v.yil, v.saatler, v.tatiller, derslerim(g), zil) +
            ZilPlani.zamanlar(bugun.plusDays(1), v.yil, v.saatler, v.tatiller, derslerim(yarin), zil))
            .filter { it.an.isAfter(simdi) }
            .take(ZIL_EN_FAZLA)
            .forEachIndexed { i, z -> zilKur(KOD_ZIL + i, z, zil) }
    }

    private fun zilKur(kod: Int, z: ZilZamani, zil: ZilAyarlari) {
        val niyet = Intent(context, HatirlatmaAlici::class.java)
            .putExtra(EK_TUR, TUR_ZIL).putExtra(EK_KOD, kod)
            .putExtra(ZilServisi.EK_BASLIK, z.aciklama)
            .putExtra(ZilServisi.EK_SES, zil.ses.name)
            .putExtra(ZilServisi.EK_SESSIZDE, zil.sessizde)
            .putExtra(ZilServisi.EK_SEVIYE, zil.seviye)
            .putExtra(ZilServisi.EK_DOSYA, zil.dosya)
        val ms = z.an.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val bekleyen = bekleyen(kod, niyet)
        if (kesinAlarmVar()) {
            val goster = PendingIntent.getActivity(context, kod, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            alarm?.setAlarmClock(AlarmManager.AlarmClockInfo(ms, goster), bekleyen)
        } else {
            alarm?.setWindow(AlarmManager.RTC_WAKEUP, ms, 10_000L, bekleyen)
        }
    }

    /** Zilin tam zamanında çalması için kesin alarm izni (Android 12 ve sonrasında). */
    fun kesinAlarmVar(): Boolean = Build.VERSION.SDK_INT < 31 || alarm?.canScheduleExactAlarms() == true

    fun hepsiniIptal() {
        (listOf(KOD_NOBET, KOD_ESKI_DEFTER, KOD_YENIDEN, KOD_PANSIYON) + (1..15).map { KOD_DERS + it } + (1..15).map { KOD_ODEV + it } + (0 until ZIL_EN_FAZLA).map { KOD_ZIL + it })
            .forEach { kod -> alarm?.cancel(bekleyen(kod, Intent(context, HatirlatmaAlici::class.java))) }
    }

    private fun kur(kod: Int, zaman: LocalDateTime, tur: String, kanal: String, baslik: String, metin: String, tarih: LocalDate? = null) {
        val niyet = Intent(context, HatirlatmaAlici::class.java)
            .putExtra(EK_TUR, tur).putExtra(EK_KANAL, kanal).putExtra(EK_BASLIK, baslik).putExtra(EK_METIN, metin).putExtra(EK_KOD, kod)
        tarih?.let { niyet.putExtra(EK_TARIH, it.toString()) }
        val ms = zaman.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Kesin alarm izni varsa telefon uyku kipindeyken de zamanında gelir
        if (kesinAlarmVar()) alarm?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, bekleyen(kod, niyet))
        else alarm?.setWindow(AlarmManager.RTC_WAKEUP, ms, PENCERE_MS, bekleyen(kod, niyet))
    }

    private fun bekleyen(kod: Int, niyet: Intent): PendingIntent =
        PendingIntent.getBroadcast(context, kod, niyet, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    companion object {
        const val EK_TUR = "tur"
        const val EK_KANAL = "kanal"
        const val EK_BASLIK = "baslik"
        const val EK_METIN = "metin"
        const val EK_KOD = "kod"
        const val EK_TARIH = "tarih"
        const val TUR_DERS = "ders"
        const val TUR_NOBET = "nobet"
        const val TUR_PANSIYON = "pansiyon"
        const val TUR_ZIL = "zil"
        const val TUR_YENIDEN = "yeniden"
        const val TUR_ODEV = "odev"
        const val KOD_DERS = 1000
        const val KOD_NOBET = 2000
        /** Eski sürümlerdeki gün sonu defter hatırlatması; kurulu kalmışsa iptal edilir. */
        private const val KOD_ESKI_DEFTER = 3000
        const val KOD_YENIDEN = 4000
        const val KOD_PANSIYON = 5000
        const val KOD_ZIL = 6000
        const val KOD_ODEV = 7000
        private const val ZIL_EN_FAZLA = 40
        private const val PENCERE_MS = 60_000L
        /** Son pansiyon hatırlatmasının yapıldığı nöbet tarihi (aynı nöbet için iki kez hatırlatılmasın). */
        const val PANSIYON_BILDIRILDI = "pansiyon.bildirildi"

        fun pansiyonMetni(tarih: LocalDate, gorev: String, birlikte: String): String =
            listOf(Bicim.tarihGunlu(tarih), gorev, birlikte.takeIf { it.isNotBlank() }?.let { "$it ile" })
                .filterNotNull().joinToString(" · ")

        /** Uygulamanın kendi deposuyla arka planda yeniden planlar. */
        fun arkaPlandaPlanla(context: Context, bitti: () -> Unit = {}) {
            val app = context.applicationContext as? OkulEvrakApp ?: return bitti()
            CoroutineScope(Dispatchers.Default).launch {
                try { HatirlatmaPlanlayici(app, app.depo).planla() } finally { bitti() }
            }
        }
    }
}

/** Alarm geldiğinde bildirimi gösterir, zili çalar ya da ertesi günün hatırlatmalarını kurar. */
class HatirlatmaAlici : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tur = intent.getStringExtra(HatirlatmaPlanlayici.EK_TUR)
        val kod = intent.getIntExtra(HatirlatmaPlanlayici.EK_KOD, 0)
        when (tur) {
            HatirlatmaPlanlayici.TUR_DERS, HatirlatmaPlanlayici.TUR_NOBET, HatirlatmaPlanlayici.TUR_PANSIYON, HatirlatmaPlanlayici.TUR_ODEV -> {
                Bildirimler.goster(
                    context, kod, intent.getStringExtra(HatirlatmaPlanlayici.EK_KANAL).orEmpty(),
                    intent.getStringExtra(HatirlatmaPlanlayici.EK_BASLIK).orEmpty(), intent.getStringExtra(HatirlatmaPlanlayici.EK_METIN).orEmpty(),
                )
                val tarih = intent.getStringExtra(HatirlatmaPlanlayici.EK_TARIH)
                val app = context.applicationContext as? OkulEvrakApp
                if (tur == HatirlatmaPlanlayici.TUR_PANSIYON && tarih != null && app != null) {
                    val sonuc = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            app.depo.db.ayarDao().kaydet(Ayar(HatirlatmaPlanlayici.PANSIYON_BILDIRILDI, tarih))
                        } finally {
                            sonuc.finish()
                        }
                    }
                }
            }
            HatirlatmaPlanlayici.TUR_ZIL -> zilCal(context, intent)
            HatirlatmaPlanlayici.TUR_YENIDEN -> {
                val sonuc = goAsync()
                HatirlatmaPlanlayici.arkaPlandaPlanla(context) { sonuc.finish() }
            }
        }
    }

    /** Zili ön plan hizmetiyle çalar; Android hizmete izin vermezse alıcının içinde kısa süre çalar. */
    private fun zilCal(context: Context, intent: Intent) {
        if (ZilServisi.baslat(context, intent)) return
        val sonuc = goAsync()
        val bitti = AtomicBoolean(false)
        val bitir = { if (bitti.compareAndSet(false, true)) sonuc.finish() }
        val ses = ZilSesi.entries.firstOrNull { it.name == intent.getStringExtra(ZilServisi.EK_SES) } ?: ZilSesi.KLASIK
        val calar = ZilCalar(context.applicationContext)
        val sessizde = intent.getBooleanExtra(ZilServisi.EK_SESSIZDE, true)
        val seviye = intent.getIntExtra(ZilServisi.EK_SEVIYE, 80)
        if (!calar.cal(ses, sessizde, seviye, intent.getStringExtra(ZilServisi.EK_DOSYA).orEmpty()) { bitir() }) {
            bitir()
            return
        }
        Handler(Looper.getMainLooper()).postDelayed({ calar.durdur(); bitir() }, 9_000L)
    }
}

/** Telefon yeniden başlayınca, uygulama güncellenince ya da saat değişince hatırlatmaları yeniden kurar. */
class SistemOlayAlici : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                val sonuc = goAsync()
                HatirlatmaPlanlayici.arkaPlandaPlanla(context) { sonuc.finish() }
            }
        }
    }
}
