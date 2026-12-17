package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.theme.BicimSecenegi
import com.okulevrak.app.ui.theme.BicimSecenekleri
import com.okulevrak.app.ui.theme.GorunumTercihi
import com.okulevrak.app.ui.theme.RenkSecenegi
import com.okulevrak.app.ui.theme.RenkSecenekleri

/** Diğer › Görünüm: seçimler anında uygulanır. */
@Composable
fun GorunumEkrani(onGeri: () -> Unit) {
    EkranIskeleti(baslik = "Görünüm", geri = onGeri) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            GorunumSecimGovdesi()
        }
    }
}

/** İlk açılış: renk ve biçim seçilmeden uygulamaya geçilmez; atlama yoktur. */
@Composable
fun GorunumSecimEkrani(onBitti: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Spacer(Modifier.height(24.dp))
            Text("Uygulamanın görünümünü seçin", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Bir renk teması ve bir biçim seçmeniz gerekiyor. Seçiminizi istediğiniz zaman Diğer › Görünüm ekranından değiştirebilirsiniz.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            GorunumSecimGovdesi()
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onBitti,
                enabled = GorunumTercihi.secildi,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Devam") }
            if (!GorunumTercihi.secildi) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Devam etmek için bir renk ve bir biçim seçin.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GorunumSecimGovdesi() {
    val baglam = LocalContext.current
    Text("Renk teması", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    RenkSecenekleri.TUMU.chunked(2).forEach { satir ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            satir.forEach { r ->
                RenkKarti(
                    r = r,
                    secili = GorunumTercihi.renkId == r.id,
                    modifier = Modifier.weight(1f),
                ) { GorunumTercihi.renkSec(baglam, r.id) }
            }
            if (satir.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
    }
    Spacer(Modifier.height(10.dp))
    Text("Biçim", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    BicimSecenekleri.TUMU.chunked(2).forEach { satir ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            satir.forEach { b ->
                BicimKarti(
                    b = b,
                    secili = GorunumTercihi.bicimId == b.id,
                    modifier = Modifier.weight(1f),
                ) { GorunumTercihi.bicimSec(baglam, b.id) }
            }
            if (satir.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun RenkKarti(r: RenkSecenegi, secili: Boolean, modifier: Modifier, onSec: () -> Unit) {
    val cerceve = if (secili) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .border(if (secili) 2.dp else 1.dp, cerceve, RoundedCornerShape(12.dp))
            .background(r.zemin)
            .clickable(onClick = onSec)
            .padding(10.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(6.dp))) {
            Box(Modifier.weight(1f).fillMaxSize().background(r.ana))
            Box(Modifier.weight(1f).fillMaxSize().background(r.anaKap))
            Box(Modifier.weight(1f).fillMaxSize().background(r.vurgu))
            Box(Modifier.weight(1f).fillMaxSize().background(r.ikincil))
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                r.ad,
                color = r.yazi,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (secili) Text("✓", color = r.ana, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BicimKarti(b: BicimSecenegi, secili: Boolean, modifier: Modifier, onSec: () -> Unit) {
    val cerceve = if (secili) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier
            .clip(RoundedCornerShape(b.kose[2].dp))
            .border(if (secili) 2.dp else 1.dp, cerceve, RoundedCornerShape(b.kose[2].dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onSec)
            .padding(10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(b.kose[1].dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text("Örnek", color = MaterialTheme.colorScheme.onPrimaryContainer, fontFamily = b.yazi)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                b.ad,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = b.yazi,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (secili) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}
