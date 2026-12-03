package com.okulevrak.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import com.okulevrak.app.ui.YuvarlakSimge
import com.okulevrak.app.ui.theme.OkulTema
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Today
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
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun BugunEkrani(onDersAc: (LocalDate, Int) -> Unit = { _, _ -> }, onGunlukPlan: (LocalDate, Int) -> Unit = { _, _ -> }) {
    val depo = LocalDepo.current
    val zaman = LocalZaman.current
    val bugun = { LocalDate.now(zaman) }
    val saat = { LocalTime.now(zaman) }
    var tarih by rememberSaveable { mutableStateOf(bugun()) }
    var tarihSec by remember { mutableStateOf(false) }
    val gp by remember(tarih) { depo.gunProgrami(tarih) }.collectAsStateWithLifecycle(initialValue = null)
    val nobet by remember(tarih) { depo.nobetYeri(tarih) }.collectAsStateWithLifecycle(initialValue = null)
    val pansiyon by remember(tarih) { depo.pansiyonNobeti(tarih) }.collectAsStateWithLifecycle(initialValue = null)
    val yarinPansiyon by remember(tarih) { depo.pansiyonNobeti(tarih.plusDays(1)) }.collectAsStateWithLifecycle(initialValue = null)
    val odevler by remember(tarih) { depo.teslimOdevleri(tarih) }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val snackbar = remember { SnackbarHostState() }
    val kopyala = rememberKopyalayici(snackbar)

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
                            YuvarlakSimge(Icons.Outlined.Shield, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(if (bugunMu) "Bugün nöbetçisiniz" else "Nöbet günü", fontWeight = FontWeight.SemiBold)
                                Text(yer, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }
            pansiyon?.let { n ->
                item {
                    PansiyonKarti(if (bugunMu) "Bugün pansiyon nöbetiniz var" else "Pansiyon nöbeti", n.gorev, n.birlikte,
                        MaterialTheme.colorScheme.tertiaryContainer)
                }
            }
            yarinPansiyon?.takeIf { bugunMu }?.let { n ->
                item {
                    PansiyonKarti("Yarın pansiyon nöbetiniz var", n.gorev, n.birlikte, MaterialTheme.colorScheme.secondaryContainer)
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
                        // Ödev uyarısı sınıfın o günkü teslim dersinde (yoksa ilk dersinde) gösterilir
                        val sinifOdevleri = odevler[d.sinifDers.sinifId].orEmpty()
                        val odevDersi = g.dersler.filter { it.sinifDers.sinifId == d.sinifDers.sinifId && it.tatil == null }
                            .let { l -> l.firstOrNull { x -> sinifOdevleri.any { it.teslimDersNo == x.saat.no } } ?: l.firstOrNull() }
                        DersKarti(
                            d, suAn = suAn, siradaki = d == siradaki,
                            odevSayisi = if (odevDersi == d) sinifOdevleri.size else 0,
                            onTikla = { onDersAc(tarih, d.saat.no) },
                            onGunlukPlan = { onGunlukPlan(tarih, d.saat.no) },
                            onKopyala = { metin -> kopyala(metin, "${ciktiEtiketi(d.sinifDers.mufredat)} kopyalandı") },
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

@Composable
private fun PansiyonKarti(baslik: String, gorev: String, birlikte: String, renk: androidx.compose.ui.graphics.Color) {
    BilgiKarti(renk = renk) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            YuvarlakSimge(Icons.Outlined.Bed, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.onTertiary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(baslik, fontWeight = FontWeight.SemiBold)
                Text(gorev, style = MaterialTheme.typography.titleMedium)
                if (birlikte.isNotBlank()) Text("$birlikte ile", style = MaterialTheme.typography.bodyMedium)
            }
        }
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
            Text(Bicim.tarihGunlu(tarih), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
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
        GunProgrami.Durum.PROGRAM_YOK -> "Ders programı yok" to "Bu tarih için geçerli bir program sürümü bulunmuyor. Diğer › Ders programı bölümünden ekleyebilirsiniz."
        GunProgrami.Durum.NORMAL -> return
    }
    BosDurum(baslik, aciklama, modifier = Modifier.padding(top = 24.dp))
}

@Composable
private fun DersKarti(
    d: GunDersi,
    suAn: Boolean,
    siradaki: Boolean,
    odevSayisi: Int = 0,
    onTikla: () -> Unit,
    onKopyala: (String) -> Unit,
    onGunlukPlan: () -> Unit = {},
) {
    val tatilde = d.tatil != null
    val renk = OkulTema.renkler.sinif(d.sinifDers.sinifAd)
    val cs = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onTikla),
        colors = CardDefaults.cardColors(containerColor = if (tatilde) cs.surfaceContainerHigh else cs.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = if (tatilde) 0.dp else 2.dp),
        border = if (suAn) BorderStroke(2.dp, cs.primary) else null,
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            // Sol: sınıfın rengiyle ders saati
            Column(
                Modifier.width(84.dp).fillMaxHeight().background(if (tatilde) cs.surfaceVariant else renk.zemin).padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val ust = if (tatilde) cs.onSurfaceVariant else renk.zeminUstu
                Text("${d.saat.no}. ders", style = MaterialTheme.typography.labelLarge, color = ust)
                Text(Bicim.saat(d.saat.baslangic), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ust)
                Text(Bicim.saat(d.saat.bitis), style = MaterialTheme.typography.bodySmall, color = ust.copy(alpha = 0.75f))
            }
            Column(Modifier.weight(1f)) {
                Row(Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(d.sinifDers.sinifAd, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                        color = if (tatilde) cs.onSurfaceVariant else renk.vurgu)
                    when {
                        suAn -> Etiket("Şimdi", cs.primary, cs.onPrimary)
                        siradaki -> Etiket("Sıradaki", cs.secondaryContainer, cs.onSecondaryContainer)
                    }
                    if (odevSayisi > 0 && !tatilde) Etiket(if (odevSayisi > 1) "$odevSayisi ödev kontrolü" else "Ödev kontrolü", cs.secondary, cs.onSecondary)
                }
                Text(d.sinifDers.dersAd, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp, end = 12.dp))
                if (tatilde) {
                    Text("Tatil: ${d.tatil!!.ad}", style = MaterialTheme.typography.bodyMedium, color = cs.error,
                        modifier = Modifier.padding(start = 16.dp, end = 12.dp, bottom = 14.dp))
                } else {
                    HorizontalDivider(Modifier.padding(start = 16.dp, top = 10.dp), color = cs.outlineVariant)
                    CiktiAlani(d, onKopyala, onGunlukPlan)
                }
            }
        }
    }
}

@Composable
private fun CiktiAlani(d: GunDersi, onKopyala: (String) -> Unit, onGunlukPlan: () -> Unit) {
    val p = d.planSatiri
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when {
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
        if (p != null && !p.ozelSatir) {
            IconButton(onClick = { onKopyala(p.ciktiMetni) }) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "${ciktiEtiketi(d.sinifDers.mufredat)} metnini kopyala")
            }
        }
        if (d.tatil == null) {
            IconButton(onClick = onGunlukPlan) { Icon(Icons.Outlined.Description, contentDescription = "Günlük plan") }
        }
    }
}

@Composable
private fun Etiket(metin: String, zemin: androidx.compose.ui.graphics.Color, yazi: androidx.compose.ui.graphics.Color) {
    Spacer(Modifier.width(8.dp))
    androidx.compose.material3.Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(50), color = zemin) {
        Text(metin, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = yazi)
    }
}
