package com.okulevrak.app.ui.screens.diger

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.bildirim.HatirlatmaPlanlayici
import com.okulevrak.app.domain.GunProgrami
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.SecimAlani
import com.okulevrak.app.zil.ZilAyarlari
import com.okulevrak.app.zil.ZilCalar
import com.okulevrak.app.zil.ZilKapsami
import com.okulevrak.app.zil.ZilPlani
import com.okulevrak.app.zil.ZilSesi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZilEkrani(onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val zaman = LocalZaman.current
    val bugun = LocalDate.now(zaman)
    val ayar by remember { ZilAyarlari.izle(depo.db.ayarDao()) }.collectAsStateWithLifecycle(initialValue = null)
    val yilVerisi by depo.yilVerisi.collectAsStateWithLifecycle(initialValue = null)
    val gunProgrami by remember(bugun) { depo.gunProgrami(bugun) }.collectAsStateWithLifecycle(initialValue = null)
    val calar = remember { ZilCalar(baglam.applicationContext) }
    var caliyor by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { calar.durdur() } }
    LaunchedEffect(caliyor) {
        while (caliyor) {
            delay(500)
            if (!calar.caliyor) caliyor = false
        }
    }

    val planlayici = remember { HatirlatmaPlanlayici(baglam.applicationContext, depo) }
    val guc = remember { baglam.getSystemService(PowerManager::class.java) }
    var pilKisitsiz by remember { mutableStateOf(guc?.isIgnoringBatteryOptimizations(baglam.packageName) != false) }
    var kesinAlarm by remember { mutableStateOf(planlayici.kesinAlarmVar()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        pilKisitsiz = guc?.isIgnoringBatteryOptimizations(baglam.packageName) != false
        kesinAlarm = planlayici.kesinAlarmVar()
    }

    fun kaydet(yeni: ZilAyarlari) = kapsam.launch {
        ZilAyarlari.kaydet(depo.db.ayarDao(), yeni)
        planlayici.planla()
    }

    val dosyaSec = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val a = ayar ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching { baglam.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val ad = runCatching {
                baglam.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull() ?: "ses dosyası"
            kaydet(a.copy(ses = ZilSesi.DOSYA, dosya = uri.toString(), dosyaAdi = ad))
        }
    }

    EkranIskeleti(baslik = "Okul zili", geri = onGeri) { ic ->
        val a = ayar ?: return@EkranIskeleti
        Column(
            Modifier.fillMaxSize().padding(ic).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AyarSatiri("Okul zili", "Ders başlangıç ve bitişlerinde zil çalar; uygulama kapalıyken de çalışır", a.acik) {
                kaydet(a.copy(acik = it))
            }
            if (a.acik) {
                HorizontalDivider()
                AyarSatiri("Ders başlarken", "Derslerin başlangıç saatinde", a.baslangic) { kaydet(a.copy(baslangic = it)) }
                AyarSatiri("Ders biterken", "Derslerin bitiş saatinde", a.bitis) { kaydet(a.copy(bitis = it)) }
                SecimAlani("Hangi saatlerde", a.kapsam.ad, ZilKapsami.entries.map { it.ad to it }, onSec = { kaydet(a.copy(kapsam = it)) })
                SecimAlani(
                    "Zil sesi",
                    if (a.ses == ZilSesi.DOSYA) a.dosyaAdi.ifEmpty { a.ses.ad } else a.ses.ad,
                    ZilSesi.entries.map { it.ad to it },
                    onSec = { s -> if (s == ZilSesi.DOSYA) dosyaSec.launch(arrayOf("audio/*")) else kaydet(a.copy(ses = s)) },
                )
                var seviye by remember(a.seviye) { mutableFloatStateOf(a.seviye.toFloat()) }
                Column {
                    Text("Ses düzeyi: %${seviye.toInt()}", style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = seviye, onValueChange = { seviye = it }, valueRange = 10f..100f, steps = 8,
                        onValueChangeFinished = { kaydet(a.copy(seviye = seviye.toInt())) },
                    )
                }
                AyarSatiri(
                    "Telefon sessizdeyken de çalsın",
                    if (a.sessizde) "Alarm ses düzeyiyle çalar" else "Bildirim ses düzeyiyle çalar; telefon sessizdeyse duyulmaz",
                    a.sessizde,
                ) { kaydet(a.copy(sessizde = it)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (caliyor) {
                        OutlinedButton(onClick = { calar.durdur(); caliyor = false }) {
                            Icon(Icons.Outlined.Stop, contentDescription = null)
                            Text("Durdur", Modifier.padding(start = 8.dp))
                        }
                    } else {
                        OutlinedButton(onClick = { caliyor = calar.cal(a.ses, a.sessizde, a.seviye, a.dosya) { caliyor = false } }) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Text("Dene", Modifier.padding(start = 8.dp))
                        }
                    }
                }

                val v = yilVerisi
                val g = gunProgrami
                val derslerim = if (g?.durum == GunProgrami.Durum.NORMAL) g.dersler.filter { it.tatil == null }.map { it.saat.no }.toSet() else emptySet()
                val ziller = if (v == null) emptyList() else ZilPlani.zamanlar(bugun, v.yil, v.saatler, v.tatiller, derslerim, a)
                val simdi = LocalTime.now(zaman)
                BilgiKarti {
                    Text("Bugünkü ziller", fontWeight = FontWeight.SemiBold)
                    if (ziller.isEmpty()) {
                        Text("Bugün zil çalmayacak (hafta sonu, tatil ya da ders yok).", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ziller.forEach { z ->
                                val gecti = !z.an.toLocalTime().isAfter(simdi)
                                Text(
                                    Bicim.saat(z.an.toLocalTime()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (gecti) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                if (!kesinAlarm) IzinKarti(
                    "Kesin alarm izni kapalı",
                    "Zil birkaç saniye gecikebilir. Tam zamanında çalması için uygulamaya alarm izni verin.",
                    "Alarm iznini aç",
                ) {
                    if (Build.VERSION.SDK_INT >= 31) {
                        baglam.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${baglam.packageName}")))
                    }
                }
                if (!pilKisitsiz) IzinKarti(
                    "Pil kısıtlaması açık",
                    "Bazı telefonlar pil tasarrufu için kapalı uygulamaların alarmlarını geciktirir. Zilin her zaman çalması için kısıtlamayı kaldırın.",
                    "Kısıtlamayı kaldır",
                ) { pilKisitlamasiniKaldir(baglam) }
            }
            Text(
                "Hafta sonu, tatil günleri ve tatile denk gelen ders saatlerinde zil çalmaz. Saatler, Diğer → Ders saatleri'ndeki saatlerdir. " +
                    "Zil çalarken bildirimdeki \"Durdur\" ile susturabilirsiniz.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun IzinKarti(baslik: String, metin: String, dugme: String, onTikla: () -> Unit) {
    BilgiKarti(renk = MaterialTheme.colorScheme.tertiaryContainer) {
        Text(baslik, fontWeight = FontWeight.SemiBold)
        Text(metin, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onTikla, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) { Text(dugme) }
    }
}

@SuppressLint("BatteryLife")
private fun pilKisitlamasiniKaldir(baglam: android.content.Context) {
    val istek = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${baglam.packageName}"))
    runCatching { baglam.startActivity(istek) }.onFailure {
        runCatching { baglam.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }
}
