package com.okulevrak.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.rememberKopyalayici
import com.okulevrak.app.ui.screens.plan.DefterKarti
import com.okulevrak.app.ui.screens.plan.PlanSatiriAyrintisi
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Bir dersin ayrıntısı: deftere yazılacak öğrenme çıktısı ve planın o haftaki bütün bilgileri. */
@Composable
fun DersAyrintiEkrani(tarih: LocalDate, dersNo: Int, onGeri: () -> Unit, onPlanAc: (planId: Long, hafta: Int) -> Unit) {
    val depo = LocalDepo.current
    val gp by remember(tarih) { depo.gunProgrami(tarih) }.collectAsStateWithLifecycle(initialValue = null)
    val snackbar = remember { SnackbarHostState() }
    val kopyala = rememberKopyalayici(snackbar)
    val kapsam = rememberCoroutineScope()
    var notSor by remember { mutableStateOf(false) }
    val d = gp?.dersler?.firstOrNull { it.saat.no == dersNo }

    EkranIskeleti(
        baslik = d?.let { "${it.sinifDers.sinifAd} · ${it.saat.no}. ders" } ?: "Ders",
        geri = onGeri,
        snackbar = snackbar,
    ) { ic ->
        if (gp == null) return@EkranIskeleti
        if (d == null) {
            BosDurum("Bu saatte ders bulunamadı", modifier = Modifier.padding(ic))
            return@EkranIskeleti
        }
        Column(
            Modifier.fillMaxSize().padding(ic).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(d.sinifDers.dersAd, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("${Bicim.tarihGunlu(tarih)} · ${Bicim.saatAraligi(d.saat.baslangic, d.saat.bitis)}",
                    style = MaterialTheme.typography.bodyMedium)
                gp?.okulHaftasi?.let {
                    Text("$it. hafta", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (d.tatil == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = d.yazildi,
                        onClick = { kapsam.launch { depo.defterYazildi(tarih, d, !d.yazildi) } },
                        enabled = !d.islenemedi,
                        label = { Text("Deftere yazıldı") },
                        leadingIcon = { if (d.yazildi) Icon(Icons.Filled.Check, contentDescription = null) },
                    )
                    FilterChip(
                        selected = d.islenemedi,
                        onClick = { if (d.islenemedi) kapsam.launch { depo.islenemedi(tarih, d, false) } else notSor = true },
                        label = { Text("İşlenemedi") },
                        leadingIcon = { if (d.islenemedi) Icon(Icons.Filled.Check, contentDescription = null) },
                    )
                }
                if (d.islenemedi) {
                    BilgiKarti(renk = MaterialTheme.colorScheme.errorContainer) {
                        Text("Bu ders işlenemedi" + (d.oturum?.not?.let { ": $it" } ?: "."), fontWeight = FontWeight.SemiBold)
                        Text("Planlanan konu bu sınıfın sonraki dersine kaydırıldı.")
                    }
                }
            }
            val p = d.planSatiri
            when {
                d.tatil != null -> BilgiKarti(renk = MaterialTheme.colorScheme.errorContainer) {
                    Text("Bu ders tatile denk geliyor: ${d.tatil.ad}")
                }
                p == null && d.sinifDers.yillikPlanId == null -> BilgiKarti {
                    Text("Bu sınıfa yıllık plan bağlı değil.", fontWeight = FontWeight.SemiBold)
                    Text("Plan sekmesinden bu sınıf için bir plan seçebilirsiniz.")
                }
                d.islenemedi -> Unit
                p == null -> BilgiKarti { Text("Yıllık planda bu hafta için kayıt yok.") }
                else -> {
                    DefterKarti(p, d.sinifDers.mufredat, kopyala)
                    PlanSatiriAyrintisi(p, d.sinifDers.mufredat)
                    OutlinedButton(onClick = { onPlanAc(p.planId, p.haftaNo) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Yıllık planı aç")
                    }
                }
            }
        }
    }

    if (notSor && d != null) {
        var not by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { notSor = false },
            title = { Text("Ders işlenemedi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bu dersin konusu, sınıfın bu haftaki sonraki dersine kaydırılır.")
                    OutlinedTextField(not, { not = it }, label = { Text("Neden (isteğe bağlı)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = { kapsam.launch { depo.islenemedi(tarih, d, true, not) }; notSor = false }) { Text("İşaretle") }
            },
            dismissButton = { TextButton(onClick = { notSor = false }) { Text("Vazgeç") } },
        )
    }
}
