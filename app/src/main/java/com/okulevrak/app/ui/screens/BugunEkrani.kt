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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.domain.GunDersi
import com.okulevrak.app.domain.GunProgrami
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.KodEtiketi
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.TarihSecDialog
import com.okulevrak.app.ui.ciktiEtiketi
import com.okulevrak.app.ui.rememberKopyalayici
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
fun BugunEkrani(onDersAc: (LocalDate, Int) -> Unit = { _, _ -> }, onDefterAc: () -> Unit = {}) {
    val depo = LocalDepo.current
    val zaman = LocalZaman.current
    val bugun = { LocalDate.now(zaman) }
    val saat = { LocalTime.now(zaman) }
    var tarih by rememberSaveable { mutableStateOf(bugun()) }
    var tarihSec by remember { mutableStateOf(false) }
    val gp by remember(tarih) { depo.gunProgrami(tarih) }.collectAsStateWithLifecycle(initialValue = null)
    val nobet by remember(tarih) { depo.nobetYeri(tarih) }.collectAsStateWithLifecycle(initialValue = null)
    val snackbar = remember { SnackbarHostState() }
    val kopyala = rememberKopyalayici(snackbar)
    val kapsam = rememberCoroutineScope()
    val bosluklar by remember { depo.defterBosluklari { LocalDateTime.now(zaman) } }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var simdi by remember { mutableStateOf(saat()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            simdi = saat()
        }
    }
    val bugunMu = tarih == bugun()

    val baslik = when (tarih) {
        bugun() -> "Bugün"
        bugun().minusDays(1) -> "Dün"
        bugun().plusDays(1) -> "Yarın"
        else -> Bicim.gun(tarih)
    }

    EkranIskeleti(
        baslik = baslik,
        snackbar = snackbar,
        eylemler = {
            if (!bugunMu) {
                IconButton(onClick = { tarih = bugun() }) { Icon(Icons.Outlined.Today, contentDescription = "Bugüne dön") }
            }
            IconButton(onClick = onDefterAc) {
                BadgedBox(badge = { if (bosluklar.isNotEmpty()) Badge { Text(if (bosluklar.size > 99) "99+" else "${bosluklar.size}") } }) {
                    Icon(Icons.Outlined.EditNote, contentDescription = "Deftere yazılmamış dersler")
                }
            }
        },
    ) { ic ->
        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TarihSeridi(
                    tarih = tarih,
                    altBilgi = gp?.let(::altBilgi),
                    onOnceki = { tarih = tarih.minusDays(1) },
                    onSonraki = { tarih = tarih.plusDays(1) },
                    onTarihSec = { tarihSec = true },
                )
            }
            val g = gp
            if (g?.surum?.tahmini == true && g.durum == GunProgrami.Durum.NORMAL) {
                item {
                    BilgiKarti(renk = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text("Tahmini program", fontWeight = FontWeight.SemiBold)
                        Text(g.surum.not ?: "Bu tarihlerin asıl ders programı yüklenmedi.",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            nobet?.let { yer ->
                item {
                    BilgiKarti(renk = MaterialTheme.colorScheme.primaryContainer) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(if (bugunMu) "Bugün nöbetçisiniz" else "Nöbet günü", fontWeight = FontWeight.SemiBold)
                                Text(yer, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }
            when {
                g == null -> Unit
                g.durum != GunProgrami.Durum.NORMAL -> item { DurumMesaji(g) }
                g.dersler.isEmpty() -> item { BosDurum("Bu gün dersiniz yok.", modifier = Modifier.padding(top = 24.dp)) }
                else -> {
                    val siradaki = if (bugunMu) g.dersler.firstOrNull { simdi < it.saat.baslangic && it.tatil == null } else null
                    items(g.dersler, key = { it.saat.no }) { d ->
                        val suAn = bugunMu && simdi >= d.saat.baslangic && simdi < d.saat.bitis
                        DersKarti(
                            d, suAn = suAn, siradaki = d == siradaki,
                            onTikla = { onDersAc(tarih, d.saat.no) },
                            onKopyala = { metin -> kopyala(metin, "${ciktiEtiketi(d.sinifDers.mufredat)} kopyalandı") },
                            onYazildi = { kapsam.launch { depo.defterYazildi(tarih, d, !d.yazildi) } },
                        )
                    }
                }
            }
        }
    }

    if (tarihSec) {
        TarihSecDialog(ilk = tarih, onSec = { tarih = it }, onKapat = { tarihSec = false })
    }
}

private fun altBilgi(g: GunProgrami): String? {
    val parcalar = buildList {
        g.okulHaftasi?.let { add("$it. hafta") }
        g.surum?.let { add("Program ${it.belgeNo}") }
    }
    return parcalar.joinToString(" · ").ifEmpty { null }
}

@Composable
private fun TarihSeridi(
    tarih: LocalDate,
    altBilgi: String?,
    onOnceki: () -> Unit,
    onSonraki: () -> Unit,
    onTarihSec: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onOnceki) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki gün") }
        Column(
            Modifier.weight(1f).clickable(onClick = onTarihSec).padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(Bicim.tarihGunlu(tarih), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (altBilgi != null) {
                Text(altBilgi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onSonraki) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki gün") }
    }
}

@Composable
private fun DurumMesaji(g: GunProgrami) {
    val (baslik, aciklama) = when (g.durum) {
        GunProgrami.Durum.YIL_YOK -> "Eğitim yılı tanımlı değil" to "Diğer › Kurulum paketi içe aktar ile başlayabilirsiniz."
        GunProgrami.Durum.DERS_YILI_DISINDA -> "Ders yılı dışında" to null
        GunProgrami.Durum.HAFTA_SONU -> "Hafta sonu" to "Bu gün ders yok."
        GunProgrami.Durum.TATIL -> (g.tatil?.ad ?: "Tatil") to "Bu gün ders yapılmıyor."
        GunProgrami.Durum.PROGRAM_YOK -> "Ders programı yok" to "Bu tarih için geçerli bir program sürümü bulunmuyor. Program sekmesinden ekleyebilirsiniz."
        GunProgrami.Durum.NORMAL -> return
    }
    BosDurum(baslik, aciklama, modifier = Modifier.padding(top = 24.dp))
}

@Composable
private fun DersKarti(
    d: GunDersi,
    suAn: Boolean,
    siradaki: Boolean,
    onTikla: () -> Unit,
    onKopyala: (String) -> Unit,
    onYazildi: () -> Unit,
) {
    val tatilde = d.tatil != null
    val renkler = when {
        suAn -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        tatilde -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
        else -> CardDefaults.cardColors()
    }
    Card(Modifier.fillMaxWidth().clickable(onClick = onTikla), colors = renkler) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${d.saat.no}. ders", style = MaterialTheme.typography.labelLarge)
                Text(Bicim.saat(d.saat.baslangic), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(Bicim.saat(d.saat.bitis), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(d.sinifDers.sinifAd, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    when {
                        suAn -> Etiket("Şimdi")
                        siradaki -> Etiket("Sıradaki")
                    }
                }
                Text(d.sinifDers.dersAd, style = MaterialTheme.typography.bodyLarge)
                if (tatilde) {
                    Text("Tatil: ${d.tatil!!.ad}", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (!tatilde) {
            HorizontalDivider(Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
            CiktiAlani(d, onKopyala, onYazildi)
        } else {
            Spacer(Modifier.padding(bottom = 16.dp))
        }
    }
}

@Composable
private fun CiktiAlani(d: GunDersi, onKopyala: (String) -> Unit, onYazildi: () -> Unit) {
    val p = d.planSatiri
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when {
                d.islenemedi -> {
                    Text("İşlenemedi" + (d.oturum?.not?.let { " · $it" } ?: ""), style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                    Text("Bu dersin konusu sonraki derse kaydırıldı.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                p == null && d.sinifDers.yillikPlanId == null -> Text(
                    "Yıllık plan bağlı değil · Plan sekmesinden seçebilirsiniz",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                p == null -> Text("Bu hafta için planda kayıt yok", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                p.ozelSatir -> Text(p.ciktiMetni, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic)
                else -> {
                    KodEtiketi(p.ciktiKodu)
                    Text(p.ciktiMetni, style = MaterialTheme.typography.bodyLarge, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (!d.islenemedi) {
            if (p != null && !p.ozelSatir) {
                IconButton(onClick = { onKopyala(p.ciktiMetni) }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "${ciktiEtiketi(d.sinifDers.mufredat)} metnini kopyala")
                }
            }
            IconButton(onClick = onYazildi) {
                if (d.yazildi) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Deftere yazıldı (geri almak için dokunun)",
                        tint = MaterialTheme.colorScheme.primary)
                } else {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = "Deftere yazıldı olarak işaretle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Etiket(metin: String) {
    Spacer(Modifier.width(8.dp))
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
        Text(metin, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
    }
}
