package com.okulevrak.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.okulevrak.app.domain.GunDersi
import com.okulevrak.app.gunlukplan.CalismaKagitlari
import com.okulevrak.app.gunlukplan.KagitListesi
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.screens.gunlukplan.KagitGrubuSatiri
import com.okulevrak.app.ui.theme.OkulTema
import java.time.LocalDate

/** Ders ayrıntısının üst kartı: Bugün ekranındaki ders kartıyla aynı dil (sınıfın rengi, saat, sınıf adı). */
@Composable
fun DersBaslikKarti(d: GunDersi, tarih: LocalDate, hafta: Int?) {
    val cs = MaterialTheme.colorScheme
    val renk = OkulTema.renkler.sinif(d.sinifDers.sinifAd)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Column(
                Modifier.width(84.dp).fillMaxHeight().background(renk.zemin).padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("${d.saat.no}. ders", style = MaterialTheme.typography.labelLarge, color = renk.zeminUstu)
                Text(Bicim.saat(d.saat.baslangic), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = renk.zeminUstu)
                Text(Bicim.saat(d.saat.bitis), style = MaterialTheme.typography.bodySmall, color = renk.zeminUstu.copy(alpha = 0.75f))
            }
            Column(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(d.sinifDers.sinifAd, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = renk.vurgu)
                Text(d.sinifDers.dersAd, style = MaterialTheme.typography.bodyLarge)
                Text(Bicim.tarihGunlu(tarih) + (hafta?.let { " · $it. hafta" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
        }
    }
}

/** Ders ayrıntısındaki hızlı eylem kartı: üstte simge, altta ad; [vurgulu] ana eylemdir, [rozet] sayaç gösterir. */
@Composable
fun EylemKarti(simge: ImageVector, ad: String, onTikla: () -> Unit, modifier: Modifier = Modifier, vurgulu: Boolean = false, rozet: Int? = null) {
    val cs = MaterialTheme.colorScheme
    Card(
        onClick = onTikla,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = if (vurgulu) cs.primaryContainer else cs.surfaceContainerLowest),
        border = if (vurgulu) null else BorderStroke(1.dp, cs.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (vurgulu) 0.dp else 1.dp),
    ) {
        Box(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                com.okulevrak.app.ui.YuvarlakSimge(simge, if (vurgulu) cs.primary else cs.surfaceContainerHigh, if (vurgulu) cs.onPrimary else cs.onSurfaceVariant)
                Text(ad, Modifier.padding(start = 10.dp).weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium,
                    color = if (vurgulu) cs.onPrimaryContainer else cs.onSurface, maxLines = 2)
                if (rozet != null && rozet > 0) {
                    Text(
                        rozet.toString(),
                        Modifier.padding(start = 6.dp).background(cs.primary, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelMedium, color = cs.onPrimary, fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** Eylem kartlarını ikişerli sıralara dizer; tek kalan kart tam genişlikte uzanır. */
@Composable
fun EylemIzgarasi(kartlar: List<@Composable (Modifier) -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        kartlar.chunked(2).forEach { sira ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                sira.forEach { kart -> kart(Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

/** Başlığa dokununca açılıp kapanan bölüm (uzun plan ayrıntıları için). */
@Composable
fun KatlanirBolum(baslik: String, modifier: Modifier = Modifier, acikBasta: Boolean = false, icerik: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var acik by rememberSaveable { mutableStateOf(acikBasta) }
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest),
        border = BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { acik = !acik }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(baslik, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Icon(if (acik) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = if (acik) "Daralt" else "Genişlet")
            }
            if (acik) {
                HorizontalDivider(color = cs.outlineVariant)
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { icerik() }
            }
        }
    }
}

/** "Kâğıtlar ve kitap" sayfasının içeriği: dersin asıl kâğıdı, ders kitabı sayfaları ve ek kâğıtlar. */
@Composable
fun KagitlarVeKitapIcerigi(
    gruplar: List<KagitListesi.Grup>,
    onKagit: (String, CalismaKagitlari.Tur) -> Unit,
    onHazirlik: (String) -> Unit,
    onKitap: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ana = gruplar.filter { it.ana }
    val ek = gruplar.filter { !it.ana }
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Kâğıtlar ve kitap", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        ana.forEach { KagitGrubuSatiri(it, onKagit, onHazirlik, onKitap, baslikGoster = ana.size > 1 || it.eylemler.any { e -> e.hazirlik }) }
        if (ek.isNotEmpty()) {
            Text("Ek kâğıtlar", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            ek.forEach { g ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest), border = BorderStroke(1.dp, cs.outlineVariant)) {
                    KagitGrubuSatiri(g, onKagit, onHazirlik, onKitap, Modifier.padding(12.dp))
                }
            }
        }
    }
}
