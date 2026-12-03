package com.okulevrak.app.ui.screens.diger

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.bildirim.BildirimAyarlari
import com.okulevrak.app.bildirim.Bildirimler
import com.okulevrak.app.bildirim.HatirlatmaPlanlayici
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import kotlinx.coroutines.launch

@Composable
fun BildirimEkrani(onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val ayar by remember { BildirimAyarlari.izle(depo.db.ayarDao()) }.collectAsStateWithLifecycle(initialValue = null)
    var izin by remember { mutableStateOf(Bildirimler.izinVar(baglam)) }
    val izinIste = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { izin = it }

    fun kaydet(yeni: BildirimAyarlari) = kapsam.launch {
        BildirimAyarlari.kaydet(depo.db.ayarDao(), yeni)
        HatirlatmaPlanlayici(baglam.applicationContext, depo).planla()
    }

    EkranIskeleti(baslik = "Bildirimler", geri = onGeri) { ic ->
        val a = ayar ?: return@EkranIskeleti
        Column(
            Modifier.fillMaxSize().padding(ic).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!izin) {
                BilgiKarti(renk = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text("Bildirim izni verilmedi", fontWeight = FontWeight.SemiBold)
                    Text("Hatırlatmaların görünmesi için uygulamaya bildirim izni vermeniz gerekiyor.")
                    Button(onClick = { if (Build.VERSION.SDK_INT >= 33) izinIste.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("İzin ver")
                    }
                }
            }
            AyarSatiri("Ders öncesi", "Dersten önce sınıf ve deftere yazılacak öğrenme çıktısı", a.dersOncesi) {
                kaydet(a.copy(dersOncesi = it))
            }
            if (a.dersOncesi) {
                SayiAlani("Kaç dakika önce", a.dersDakika.toString()) { v -> v.toIntOrNull()?.takeIf { it in 0..60 }?.let { kaydet(a.copy(dersDakika = it)) } }
            }
            HorizontalDivider()
            AyarSatiri("Nöbet sabahı", "Nöbet günü nöbet yeriniz", a.nobet) { kaydet(a.copy(nobet = it)) }
            if (a.nobet) {
                SaatAlaniBildirim("Saat", Bicim.saat(a.nobetSaati)) { t -> Bicim.saatOku(t)?.let { kaydet(a.copy(nobetSaati = it)) } }
            }
            HorizontalDivider()
            AyarSatiri("Pansiyon nöbeti", "Pansiyon nöbetinizden bir gün önce hatırlatma", a.pansiyon) { kaydet(a.copy(pansiyon = it)) }
            if (a.pansiyon) {
                SaatAlaniBildirim("Bir gün önce saat", Bicim.saat(a.pansiyonSaati)) { t ->
                    Bicim.saatOku(t)?.let { kaydet(a.copy(pansiyonSaati = it)) }
                }
            }
            HorizontalDivider()
            AyarSatiri("Ödev kontrolü", "Ödevin teslim günü, o sınıfın ders saatinde kontrol hatırlatması", a.odev) { kaydet(a.copy(odev = it)) }
            HorizontalDivider()
            OutlinedButton(
                onClick = { Bildirimler.goster(baglam, 9999, Bildirimler.KANAL_DERS, "6. ders · HZ-B · 13:10", "H.2.1 Mantıksal çıkarım gerektiren problemleri çözebilme (deneme bildirimi)") },
                enabled = izin,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Deneme bildirimi gönder") }
            Text("Bildirimler birkaç dakikalık sapmayla gelebilir; telefonun pil tasarrufu ayarları gecikmeye yol açabilir.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun AyarSatiri(baslik: String, aciklama: String, acik: Boolean, onDegis: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(baslik, style = MaterialTheme.typography.titleMedium)
            Text(aciklama, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = acik, onCheckedChange = onDegis)
    }
}

@Composable
private fun SayiAlani(etiket: String, deger: String, onKaydet: (String) -> Unit) {
    var metin by remember(deger) { mutableStateOf(deger) }
    OutlinedTextField(
        metin, { metin = it.filter(Char::isDigit).take(2); onKaydet(metin) },
        label = { Text(etiket) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SaatAlaniBildirim(etiket: String, deger: String, onKaydet: (String) -> Unit) {
    var metin by remember(deger) { mutableStateOf(deger) }
    OutlinedTextField(
        metin, { metin = it.take(5); if (Bicim.saatOku(metin) != null && metin.length == 5) onKaydet(metin) },
        label = { Text("$etiket (SS:DD)") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
    )
}
