package com.okulevrak.app.zil

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.okulevrak.app.R
import com.okulevrak.app.bildirim.Bildirimler

/**
 * Zili çalan kısa ömürlü ön plan hizmeti. Kesin alarm geldiğinde başlatılır; uygulama kapalıyken de çalışır,
 * ses bitince kendini kapatır. Bildirimdeki "Durdur" ile susturulabilir.
 */
class ZilServisi : Service() {
    private var calar: ZilCalar? = null
    private val isleyici = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == EYLEM_DURDUR) {
            bitir()
            return START_NOT_STICKY
        }
        onPlanaAl(intent?.getStringExtra(EK_BASLIK) ?: "Okul zili")
        val ses = ZilSesi.entries.firstOrNull { it.name == intent?.getStringExtra(EK_SES) } ?: ZilSesi.CINLEME
        val c = ZilCalar(this)
        calar?.durdur()
        calar = c
        val sessizde = intent?.getBooleanExtra(EK_SESSIZDE, true) ?: true
        val seviye = intent?.getIntExtra(EK_SEVIYE, 80) ?: 80
        if (!c.cal(ses, sessizde, seviye, intent?.getStringExtra(EK_DOSYA).orEmpty()) { bitir() }) {
            bitir()
            return START_NOT_STICKY
        }
        isleyici.removeCallbacksAndMessages(null)
        isleyici.postDelayed({ bitir() }, EN_UZUN_MS)
        return START_NOT_STICKY
    }

    private fun onPlanaAl(baslik: String) {
        Bildirimler.kanallariOlustur(this)
        val durdur = PendingIntent.getService(
            this, 1, Intent(this, ZilServisi::class.java).setAction(EYLEM_DURDUR),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val bildirim = NotificationCompat.Builder(this, Bildirimler.KANAL_ZIL)
            .setSmallIcon(R.drawable.ic_bildirim)
            .setContentTitle("Zil çalıyor")
            .setContentText(baslik)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .addAction(0, "Durdur", durdur)
            .build()
        val tur = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        ServiceCompat.startForeground(this, BILDIRIM_NO, bildirim, tur)
    }

    private fun bitir() {
        isleyici.removeCallbacksAndMessages(null)
        calar?.durdur()
        calar = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        isleyici.removeCallbacksAndMessages(null)
        calar?.durdur()
        super.onDestroy()
    }

    companion object {
        const val EK_BASLIK = "baslik"
        const val EK_SES = "ses"
        const val EK_SESSIZDE = "sessizde"
        const val EK_SEVIYE = "seviye"
        const val EK_DOSYA = "dosya"
        private const val EYLEM_DURDUR = "com.okulevrak.app.ZIL_DURDUR"
        private const val BILDIRIM_NO = 7001
        private const val EN_UZUN_MS = 20_000L

        /** Hizmeti başlatır; Android hizmeti başlatmaya izin vermezse false döner. */
        fun baslat(context: Context, niyet: Intent): Boolean = try {
            ContextCompat.startForegroundService(context, Intent(niyet).setClass(context, ZilServisi::class.java))
            true
        } catch (e: Exception) {
            false
        }
    }
}
