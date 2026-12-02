package com.okulevrak.app.zil

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.PowerManager

/** Zil sesini çalar. Telefon görüşmesi sırasında (ses odağı alınamazsa) çalmaz. */
class ZilCalar(private val context: Context) {
    private var oynatici: MediaPlayer? = null
    private var odak: AudioFocusRequest? = null
    private val sesYoneticisi = context.getSystemService(AudioManager::class.java)

    /** Çalmaya başladıysa true. [bitince] ses bitince ya da hata olunca bir kez çağrılır. */
    fun cal(ses: ZilSesi, sessizde: Boolean, seviye: Int, dosya: String = "", bitince: () -> Unit = {}): Boolean {
        durdur()
        val nitelik = AudioAttributes.Builder()
            .setUsage(if (sessizde) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val istek = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(nitelik).build()
        if (sesYoneticisi?.requestAudioFocus(istek) == AudioManager.AUDIOFOCUS_REQUEST_FAILED) return false
        odak = istek
        var bitti = false
        fun bir() { if (!bitti) { bitti = true; durdur(); bitince() } }
        return try {
            val mp = MediaPlayer()
            oynatici = mp
            mp.setAudioAttributes(nitelik)
            val kendi = if (ses == ZilSesi.DOSYA && dosya.isNotEmpty()) {
                runCatching { mp.setDataSource(context, Uri.parse(dosya)) }.isSuccess
            } else {
                false
            }
            // Seçilen dosya silinmiş ya da erişilemiyorsa klasik zil çalar
            if (!kendi) context.resources.openRawResourceFd(ses.kaynak).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            val v = seviye.coerceIn(5, 100) / 100f
            mp.setVolume(v, v)
            mp.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setOnCompletionListener { bir() }
            mp.setOnErrorListener { _, _, _ -> bir(); true }
            mp.prepare()
            mp.start()
            true
        } catch (e: Exception) {
            durdur()
            false
        }
    }

    val caliyor: Boolean get() = runCatching { oynatici?.isPlaying == true }.getOrDefault(false)

    fun durdur() {
        oynatici?.let { runCatching { it.stop() }; it.release() }
        oynatici = null
        odak?.let { sesYoneticisi?.abandonAudioFocusRequest(it) }
        odak = null
    }
}
