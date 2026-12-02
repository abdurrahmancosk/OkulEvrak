package com.okulevrak.app.ui.screens.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.KodEtiketi
import com.okulevrak.app.ui.ciktiEtiketi

/** Deftere yazılacak öğrenme çıktısı/kazanım ve kopyalama düğmeleri. */
@Composable
fun DefterKarti(p: PlanSatiri, mufredat: Mufredat, onKopyala: (metin: String, bildirim: String) -> Unit) {
    val etiket = ciktiEtiketi(mufredat)
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Deftere yazılacak ${etiket.lowercase(Bicim.TR)}", style = MaterialTheme.typography.labelLarge)
            if (p.ozelSatir) {
                Text(p.ciktiMetni, style = MaterialTheme.typography.titleMedium, fontStyle = FontStyle.Italic)
            } else {
                KodEtiketi(p.ciktiKodu)
                Text(p.ciktiMetni, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onKopyala(p.ciktiMetni, "$etiket kopyalandı") }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                        Text("  Metni kopyala")
                    }
                    OutlinedButton(onClick = { onKopyala(p.ciktiKodu, "Kod kopyalandı") }) { Text("Kodu kopyala") }
                }
            }
        }
    }
}

/** Plan satırının ayrıntıları (boş alanlar gösterilmez). */
@Composable
fun PlanSatiriAyrintisi(p: PlanSatiri, mufredat: Mufredat, modifier: Modifier = Modifier) {
    val eski = mufredat == Mufredat.ESKI
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Alan(if (eski) "Ünite" else "Ünite / tema", p.unite)
        Alan(if (eski) "Konu" else "Konu (içerik çerçevesi)", p.konu)
        Alan(if (eski) "Kazanım açıklaması" else "Süreç bileşenleri", p.surecBilesenleri)
        Alan(if (eski) "Ölçme ve değerlendirme" else "Ölçme ve değerlendirme (öğrenme kanıtları)", p.olcme)
        Alan("Sosyal-duygusal öğrenme becerileri", p.sdb)
        Alan("Değerler", p.degerler)
        Alan("Okuryazarlık becerileri", p.okuryazarlik)
        Alan("Yöntem ve teknikler", p.yontem)
        Alan("Araç-gereç", p.aracGerec)
        Alan("Belirli gün ve haftalar", p.belirliGunler)
        Alan("Farklılaştırma", p.farklilastirma, kisalt = true)
        Text("${p.haftaNo}. hafta · ${p.tarihAraligi} · planda ${p.saat} saat", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Alan(baslik: String, deger: String, kisalt: Boolean = false) {
    if (deger.isBlank()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(baslik, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Text(deger.trim(), style = MaterialTheme.typography.bodyMedium, maxLines = if (kisalt) 6 else Int.MAX_VALUE)
    }
}
