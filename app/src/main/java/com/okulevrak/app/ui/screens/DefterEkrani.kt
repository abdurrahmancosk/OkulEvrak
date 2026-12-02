package com.okulevrak.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.domain.DefterTakibi
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.KodEtiketi
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.OnayDialog
import com.okulevrak.app.ui.TarihSecDialog
import com.okulevrak.app.ui.ciktiEtiketi
import com.okulevrak.app.ui.rememberKopyalayici
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/** Deftere yazılmamış geçmiş dersler; her satırda yazılacak öğrenme çıktısı. */
@Composable
fun DefterEkrani(onGeri: () -> Unit, onDersAc: (LocalDate, Int) -> Unit) {
    val depo = LocalDepo.current
    val zaman = LocalZaman.current
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val kopyala = rememberKopyalayici(snackbar)
    val bosluklar by remember { depo.defterBosluklari { LocalDateTime.now(zaman) } }
        .collectAsStateWithLifecycle(initialValue = null)
    val tamam by depo.defterTamamTarihi.collectAsStateWithLifecycle(initialValue = null)
    var tarihSec by remember { mutableStateOf(false) }
    var secilen by remember { mutableStateOf<LocalDate?>(null) }

    EkranIskeleti(baslik = "Ders defteri", geri = onGeri, snackbar = snackbar) { ic ->
        val liste = bosluklar ?: return@EkranIskeleti
        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                BilgiKarti {
                    Text(
                        if (liste.isEmpty()) "Deftere yazılmamış ders yok." else "${liste.size} ders deftere yazılmamış görünüyor.",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "Bir dersi yazdığınızda yanındaki işarete dokunun. Daha önce yazdığınız günler için " +
                            "“Bir tarihe kadar hepsi yazıldı” deyebilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    tamam?.let {
                        Text("${Bicim.tarih(it)} ve öncesi yazılmış sayılıyor.", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { tarihSec = true }) { Text("Bir tarihe kadar hepsi yazıldı") }
                        if (tamam != null) TextButton(onClick = { kapsam.launch { depo.defterTamamTarihiAyarla(null) } }) { Text("Kaldır") }
                    }
                }
            }
            if (liste.isEmpty()) {
                item { BosDurum("Tebrikler, defter güncel.", modifier = Modifier.padding(top = 16.dp)) }
            }
            liste.groupBy { it.tarih }.forEach { (gun, dersler) ->
                item(key = "g$gun") {
                    Text(Bicim.tarihGunlu(gun), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                }
                items(dersler.sortedBy { it.ders.saat.no }, key = { "d${it.tarih}-${it.ders.saat.no}" }) { g ->
                    BoslukSatiri(
                        g,
                        onAc = { onDersAc(g.tarih, g.ders.saat.no) },
                        onKopyala = { kopyala(it, "${ciktiEtiketi(g.ders.sinifDers.mufredat)} kopyalandı") },
                        onYazildi = { kapsam.launch { depo.defterYazildi(g.tarih, g.ders, true) } },
                    )
                }
            }
        }
    }

    if (tarihSec) {
        TarihSecDialog(LocalDate.now(zaman).minusDays(1), onSec = { secilen = it }, onKapat = { tarihSec = false })
    }
    secilen?.let { t ->
        OnayDialog(
            baslik = "${Bicim.tarih(t)} dahil önceki bütün dersler yazıldı sayılsın mı?",
            metin = "Bu tarihe kadarki dersler listeden kalkar. İstediğiniz zaman geri alabilirsiniz.",
            onayMetni = "Evet",
            onOnay = { kapsam.launch { depo.defterTamamTarihiAyarla(t) } },
            onKapat = { secilen = null },
        )
    }
}

@Composable
private fun BoslukSatiri(g: DefterTakibi.GecmisDers, onAc: () -> Unit, onKopyala: (String) -> Unit, onYazildi: () -> Unit) {
    val p = g.ders.planSatiri
    Card(Modifier.fillMaxWidth().clickable(onClick = onAc)) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${g.ders.saat.no}. ders · ${g.ders.sinifDers.sinifAd} · ${g.ders.sinifDers.dersAd}",
                    style = MaterialTheme.typography.labelLarge)
                when {
                    p == null -> Text("Planda kayıt yok", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    p.ozelSatir -> Text(p.ciktiMetni, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                    else -> Row(verticalAlignment = Alignment.Top) {
                        KodEtiketi(p.ciktiKodu)
                        Spacer(Modifier.width(8.dp))
                        Text(p.ciktiMetni, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (p != null && !p.ozelSatir) {
                IconButton(onClick = { onKopyala(p.ciktiMetni) }) { Icon(Icons.Outlined.ContentCopy, contentDescription = "Kopyala") }
            }
            IconButton(onClick = onYazildi) { Icon(Icons.Outlined.CheckCircle, contentDescription = "Yazıldı olarak işaretle") }
        }
    }
}
