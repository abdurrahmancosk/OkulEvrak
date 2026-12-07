package com.okulevrak.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
import java.time.LocalDate

/** Bir dersin ayrıntısı: deftere yazılacak öğrenme çıktısı ve planın o haftaki bütün bilgileri. */
@Composable
fun DersAyrintiEkrani(
    tarih: LocalDate,
    dersNo: Int,
    onGeri: () -> Unit,
    onPlanAc: (planId: Long, hafta: Int) -> Unit,
    onGunlukPlan: () -> Unit = {},
    onOdevVer: (sinifId: Long) -> Unit = {},
    onOdevAc: (odevId: Long) -> Unit = {},
    onKitapAc: (kontrolId: Long) -> Unit = {},
    onSinifOdev: (sinifId: Long) -> Unit = {},
    onDavranis: (sinifId: Long, tur: com.okulevrak.app.data.model.DavranisTuru) -> Unit = { _, _ -> },
) {
    val depo = LocalDepo.current
    val gp by remember(tarih) { depo.gunProgrami(tarih) }.collectAsStateWithLifecycle(initialValue = null)
    val snackbar = remember { SnackbarHostState() }
    val kopyala = rememberKopyalayici(snackbar)
    val d = gp?.dersler?.firstOrNull { it.saat.no == dersNo }
    val kapsam = rememberCoroutineScope()
    var hazirSurum by remember { mutableIntStateOf(0) }
    // Hazır ders planı (9. sınıf Matematik, Tema 2–7) ve tema içindeki sırası
    val hazirPlan by produceState<Pair<com.okulevrak.app.gunlukplan.PlanBlogu, com.okulevrak.app.gunlukplan.HazirEslesme>?>(null, gp, hazirSurum) {
        val g = gp ?: return@produceState
        value = withContext(Dispatchers.IO) {
            val blok = com.okulevrak.app.gunlukplan.GunlukPlanUretici.blok(g, dersNo, birlesik = false) ?: return@withContext null
            val kaynak = blok.ilk.sinifDers.yillikPlanId?.let { depo.db.planDao().planGetir(it) }?.kaynak
            com.okulevrak.app.gunlukplan.GunlukPlanHazirlayici.hazirEslesme(depo, blok, kaynak)?.let { blok to it }
        }
    }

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
                FilledTonalButton(onClick = onGunlukPlan, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Description, contentDescription = null)
                    Text("Günlük planı görüntüle", Modifier.padding(start = 8.dp))
                }
                hazirPlan?.let { (blok, e) ->
                    com.okulevrak.app.ui.screens.gunlukplan.HazirPlanSecici(e) { n ->
                        kapsam.launch {
                            com.okulevrak.app.gunlukplan.GunlukPlanHazirlayici.siraSec(depo, blok, e, n)
                            hazirSurum++
                        }
                    }
                }
            }
            if (d.tatil == null) {
                com.okulevrak.app.ui.screens.odev.DersOdevBolumu(
                    sinifId = d.sinifDers.sinifId, sinifAd = d.sinifDers.sinifAd, tarih = tarih, dersNo = dersNo,
                    onOdevVer = { onOdevVer(d.sinifDers.sinifId) }, onOdevAc = onOdevAc, onKitapAc = onKitapAc,
                    onSinif = { onSinifOdev(d.sinifDers.sinifId) },
                    onDavranis = { onDavranis(d.sinifDers.sinifId, it) },
                )
                com.okulevrak.app.ui.screens.odev.TahtaBolumu(d.sinifDers.sinifId, tarih, dersNo)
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
}
