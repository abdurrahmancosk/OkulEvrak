package com.okulevrak.app.bildirim

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.okulevrak.app.MainActivity
import com.okulevrak.app.R

/** Bildirim kanalları ve gösterim. */
object Bildirimler {
    const val KANAL_DERS = "dersler"
    const val KANAL_NOBET = "nobet"
    const val KANAL_PANSIYON = "pansiyon"
    const val KANAL_ZIL = "zil"
    const val KANAL_ODEV = "odev"

    fun kanallariOlustur(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannels(listOf(
            NotificationChannel(KANAL_DERS, "Ders öncesi", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Dersten önce sınıf ve deftere yazılacak öğrenme çıktısı" },
            NotificationChannel(KANAL_NOBET, "Nöbet", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Nöbet günü sabahı nöbet yeri" },
            NotificationChannel(KANAL_PANSIYON, "Pansiyon nöbeti", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Pansiyon (belletmen) nöbetinden bir gün önce hatırlatma" },
            NotificationChannel(KANAL_ODEV, "Ödev kontrolü", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Ödevin teslim günü, o sınıfın ders saatinde ödevi kontrol etme hatırlatması" },
            NotificationChannel(KANAL_ZIL, "Okul zili", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Zil çalarken görünen ve zili durdurmaya yarayan bildirim"; setSound(null, null) },
        ))
    }

    fun izinVar(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun goster(context: Context, id: Int, kanal: String, baslik: String, metin: String) {
        if (!izinVar(context)) return
        kanallariOlustur(context)
        val ac = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val b = NotificationCompat.Builder(context, kanal)
            .setSmallIcon(R.drawable.ic_bildirim)
            .setContentTitle(baslik)
            .setContentText(metin)
            .setStyle(NotificationCompat.BigTextStyle().bigText(metin))
            .setContentIntent(ac)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, b)
        } catch (_: SecurityException) {
            // İzin, kontrol ile gösterim arasında geri alındıysa
        }
    }
}
