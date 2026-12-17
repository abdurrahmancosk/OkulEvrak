package com.okulevrak.app.ui.screens.gunlukplan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.okulevrak.app.gunlukplan.CalismaKagitlari
import com.okulevrak.app.gunlukplan.HazirPlan
import com.okulevrak.app.gunlukplan.KagitListesi

private val DUGME_BOSLUGU = PaddingValues(horizontal = 12.dp, vertical = 6.dp)

/**
 * Bir kâğıdın düğmeleri tek satırda: Öğrenci (dolu), Cevap (çerçeveli), Ders kitabı sayfaları (üçüncül renkte dolu).
 * [baslikGoster]: kâğıdın adı düğmelerin üstünde yazılır.
 */
@Composable
fun KagitGrubuSatiri(
    g: KagitListesi.Grup,
    onKagit: (String, CalismaKagitlari.Tur) -> Unit,
    onHazirlik: (String) -> Unit,
    onKitap: (String) -> Unit,
    modifier: Modifier = Modifier,
    baslikGoster: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (baslikGoster) Text(g.baslik, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface, maxLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            g.eylemler.forEach { e ->
                when {
                    e.hazirlik -> FilledTonalButton(onClick = { onHazirlik(e.kod) }, contentPadding = DUGME_BOSLUGU) {
                        Icon(Icons.Outlined.Description, contentDescription = null, Modifier.size(18.dp))
                        Text(e.etiket, Modifier.padding(start = 6.dp), maxLines = 1)
                    }
                    e.tur == CalismaKagitlari.Tur.OGRENCI -> FilledTonalButton(onClick = { onKagit(e.kod, e.tur) }, contentPadding = DUGME_BOSLUGU) {
                        Icon(Icons.Outlined.Description, contentDescription = null, Modifier.size(18.dp))
                        Text(e.etiket, Modifier.padding(start = 6.dp), maxLines = 1)
                    }
                    e.tur != null -> OutlinedButton(onClick = { onKagit(e.kod, e.tur) }, contentPadding = DUGME_BOSLUGU) {
                        Icon(Icons.Outlined.Key, contentDescription = null, Modifier.size(18.dp))
                        Text(e.etiket, Modifier.padding(start = 6.dp), maxLines = 1)
                    }
                }
            }
            if (g.kitapKod != null && g.kitapMetin != null) {
                FilledTonalButton(
                    onClick = { onKitap(g.kitapKod) }, contentPadding = DUGME_BOSLUGU,
                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, Modifier.size(18.dp))
                    Text(g.kitapMetin, Modifier.padding(start = 6.dp), maxLines = 1)
                }
            }
        }
    }
}

/** "◀ Kayma: +1 ders ▶": sınıfın hazır plandaki yerini bir ders ileri ya da geri alır. */
@Composable
fun KaymaKontrolu(kayma: Int, onKayma: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    var bilgi by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier.fillMaxWidth().background(cs.surfaceContainerHigh, RoundedCornerShape(50)).padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(cs.surfaceContainerLowest).clickable { onKayma(kayma - 1) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Önceki ders")
            }
            Text(
                if (kayma == 0) "Takvimle aynı ders" else "Kayma: ${if (kayma > 0) "+" else ""}$kayma ders",
                Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
                color = if (kayma == 0) cs.onSurfaceVariant else cs.primary, fontWeight = if (kayma == 0) FontWeight.Normal else FontWeight.Bold,
            )
            if (kayma != 0) TextButton(onClick = { onKayma(0) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Sıfırla") }
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { bilgi = !bilgi }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Info, contentDescription = "Kayma nedir?", tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            Box(Modifier.size(40.dp).clip(CircleShape).background(cs.surfaceContainerLowest).clickable { onKayma(kayma + 1) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Sonraki ders")
            }
        }
        if (bilgi) Text(
            "Sınıfınız takvimden önde ya da geride bir derste ise ileri/geri alın; bu sınıfın sonraki dersleri de kayar.",
            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}

/**
 * Günlük plan ekranının üst kartı: hangi hazır dersin kullanıldığı, kâğıtlar ve ders kitabı sayfaları, kayma.
 * Ana kâğıt görünür; ek kâğıtlar katlanır, böylece belge önizlemesi sıkışmaz.
 */
@Composable
fun KagitKarti(
    hz: HazirPlan,
    onKayma: (Int) -> Unit,
    onKagit: (String, CalismaKagitlari.Tur) -> Unit,
    onHazirlik: (String) -> Unit,
    onKitap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!hz.hazirPlanUygun && hz.hazirlikSira.isEmpty()) return
    val baglam = LocalContext.current
    val gruplar = remember(hz) { KagitListesi.olustur(baglam, hz) }
    if (!hz.hazirPlanUygun && gruplar.isEmpty()) return
    val dersler = hz.hazirDersler
    val baslik: String
    var altBaslik: String? = null
    var mesaj: String? = null
    if (hz.hazirPlanUygun) {
        if (dersler.isNotEmpty()) {
            baslik = "Hazır plan · " + dersler.joinToString(" + ") { "Tema ${it.temaNo} · ${it.sira}. ders" }
            altBaslik = dersler.joinToString(" / ") { it.baslik }
        } else {
            baslik = "Hazır plan"
            mesaj = "Bu derse denk gelen hazır plan yok (Tema 1 ya da okul temelli planlama)."
        }
    } else baslik = "Ders kâğıtları (hazırlık)"
    KagitKartiGovdesi(baslik, altBaslik, mesaj, gruplar, hz.kayma, !hz.hazirPlanUygun, onKayma, onKagit, onHazirlik, onKitap, modifier)
}

/** [KagitKarti]nın çizimi; veriyi (başlık, kâğıt grupları, kayma) dışarıdan alır. */
@Composable
fun KagitKartiGovdesi(
    baslik: String,
    altBaslik: String?,
    mesaj: String?,
    gruplar: List<KagitListesi.Grup>,
    kayma: Int,
    grupBasliklariHep: Boolean,
    onKayma: (Int) -> Unit,
    onKagit: (String, CalismaKagitlari.Tur) -> Unit,
    onHazirlik: (String) -> Unit,
    onKitap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var ekAcik by rememberSaveable { mutableStateOf(false) }
    val ana = gruplar.filter { it.ana }
    val ek = gruplar.filter { !it.ana }
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest),
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(baslik, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            altBaslik?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2) }
            mesaj?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            ana.forEach { KagitGrubuSatiri(it, onKagit, onHazirlik, onKitap, baslikGoster = ana.size > 1 || grupBasliklariHep) }
            if (ek.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().clickableSatir { ekAcik = !ekAcik }, verticalAlignment = Alignment.CenterVertically) {
                    Text("Ek kâğıtlar (${ek.size})", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = cs.primary, fontWeight = FontWeight.SemiBold)
                    Icon(if (ekAcik) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = if (ekAcik) "Daralt" else "Genişlet", tint = cs.primary)
                }
                if (ekAcik) ek.forEach { KagitGrubuSatiri(it, onKagit, onHazirlik, onKitap) }
            }
            KaymaKontrolu(kayma, onKayma)
        }
    }
}

private fun Modifier.clickableSatir(onClick: () -> Unit): Modifier =
    this.then(Modifier.clip8().clickable(onClick = onClick).padding(vertical = 4.dp))

private fun Modifier.clip8(): Modifier = this.clip(RoundedCornerShape(8.dp))
