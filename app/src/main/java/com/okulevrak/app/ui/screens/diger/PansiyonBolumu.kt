package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.okulevrak.app.data.model.PansiyonNobeti
import com.okulevrak.app.data.pansiyon.OkunanListe
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.TarihSecDialog
import java.time.LocalDate

/** Yaklaşan nöbetler listesinde bir pansiyon nöbeti. */
@Composable
fun PansiyonOgesi(n: PansiyonNobeti, bugun: LocalDate, onTikla: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onTikla),
        colors = if (n.tarih == bugun || n.tarih == bugun.plusDays(1)) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Bicim.tarihGunlu(n.tarih), style = MaterialTheme.typography.bodyMedium)
                Text("Pansiyon · ${n.gorev}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (n.birlikte.isNotBlank()) {
                    Text("${n.birlikte} ile", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.Bed, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Nöbet ekranındaki pansiyon kartı. */
@Composable
fun PansiyonKarti(sonListe: String?, kalan: Int, okunuyor: Boolean, onListeYukle: () -> Unit, onElleEkle: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Pansiyon nöbeti", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Okulun belletmen listesini fotoğraf, PDF ya da Excel olarak yükleyin; adınızın geçtiği günler eklenir ve " +
                    "bir gün önce hatırlatılır. Liste telefonda okunur, hiçbir yere gönderilmez.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (sonListe != null) {
                Text("Son liste: $sonListe · $kalan yaklaşan nöbet", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                OutlinedButton(onClick = onListeYukle, enabled = !okunuyor) { Text(if (okunuyor) "Okunuyor…" else "Liste yükle") }
                OutlinedButton(onClick = onElleEkle) { Text("Elle ekle") }
            }
        }
    }
}

/** Okunan listenin önizlemesi: listede aranan ad ve bulunan günler. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PansiyonOnizleme(liste: OkunanListe, ad: String, onAdDegis: (String) -> Unit) {
    val nobetler = remember(liste, ad) { liste.nobetler(ad) }
    var adlariGoster by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(liste.baslik ?: "Pansiyon listesi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text("${liste.gunSayisi} gün · ${Bicim.aralik(liste.baslangic, liste.bitis)}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(ad, onAdDegis, label = { Text("Listede aranan ad") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (nobetler.isEmpty()) {
            BilgiKarti(renk = MaterialTheme.colorScheme.tertiaryContainer) {
                Text("Bu listede adınızı bulamadım", fontWeight = FontWeight.SemiBold)
                Text("Listedeki adlardan sizinkini seçin.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Text("Nöbetleriniz (${nobetler.size})", style = MaterialTheme.typography.titleSmall)
            nobetler.forEach { n ->
                Column {
                    Text(Bicim.tarihGunlu(n.tarih), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(listOfNotNull(n.gorev, n.birlikte.takeIf { it.isNotBlank() }?.let { "$it ile" }).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            if (!adlariGoster) {
                TextButton(onClick = { adlariGoster = true }) { Text("Adım listede farklı yazılmış") }
            }
        }
        if (nobetler.isEmpty() || adlariGoster) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                liste.adlar().forEach { a -> SuggestionChip(onClick = { onAdDegis(a); adlariGoster = false }, label = { Text(a) }) }
            }
        }
        HorizontalDivider()
        Text(
            "Kaydedince bu tarih aralığındaki eski pansiyon nöbetleriniz bu listedekilerle değiştirilir. Okunan günleri kontrol edin; " +
                "yanlış okunan bir günü sonradan dokunarak düzeltebilirsiniz.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun PansiyonOnizlemeDialog(liste: OkunanListe, ilkAd: String, onKaydet: (String) -> Unit, onKapat: () -> Unit) {
    var ad by remember { mutableStateOf(ilkAd) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Pansiyon listesi") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { PansiyonOnizleme(liste, ad) { ad = it } } },
        confirmButton = { TextButton(enabled = ad.isNotBlank(), onClick = { onKaydet(ad.trim()); onKapat() }) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

/** Pansiyon nöbetini elle ekleme ya da düzeltme. */
@Composable
fun PansiyonDuzenleDialog(
    mevcut: PansiyonNobeti?,
    varsayilanTarih: LocalDate,
    onKaydet: (yeni: PansiyonNobeti, eskiTarih: LocalDate?) -> Unit,
    onSil: () -> Unit,
    onKapat: () -> Unit,
) {
    var tarih by remember { mutableStateOf(mevcut?.tarih ?: varsayilanTarih) }
    var gorev by remember { mutableStateOf(mevcut?.gorev ?: "Belletmen") }
    var birlikte by remember { mutableStateOf(mevcut?.birlikte.orEmpty()) }
    var tarihSec by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(if (mevcut == null) "Pansiyon nöbeti ekle" else "Pansiyon nöbeti") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { tarihSec = true }, modifier = Modifier.fillMaxWidth()) { Text(Bicim.tarihGunlu(tarih)) }
                OutlinedTextField(gorev, { gorev = it }, label = { Text("Görev") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(birlikte, { birlikte = it }, label = { Text("Birlikte nöbet tutan (isteğe bağlı)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                if (mevcut != null) {
                    TextButton(onClick = { onSil(); onKapat() }) { Text("Bu nöbeti sil", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = gorev.isNotBlank(), onClick = {
                onKaydet(PansiyonNobeti(tarih, gorev.trim(), birlikte.trim(), mevcut?.kaynak.orEmpty()), mevcut?.tarih)
                onKapat()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
    if (tarihSec) TarihSecDialog(tarih, { tarih = it }, { tarihSec = false })
}
