package com.okulevrak.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.TextButton
import com.okulevrak.app.gunlukplan.CalismaKagitlari
import com.okulevrak.app.gunlukplan.GunlukPlanHazirlayici
import com.okulevrak.app.gunlukplan.KagitListesi
import com.okulevrak.app.gunlukplan.PlanDurumu
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.ui.screens.gunlukplan.GUNLUK_PLAN_BIRLESIK
import com.okulevrak.app.ui.screens.odev.kitapKontroluAc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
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

/** Bir dersin ayrıntısı: dersin kartı, hızlı eylemler, ders içi kayıtlar ve (katlanabilir) planın o haftaki bilgileri. */
@OptIn(ExperimentalMaterial3Api::class)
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
    onKagit: (String, CalismaKagitlari.Tur) -> Unit = { _, _ -> },
    onHazirlikKagidi: (String) -> Unit = {},
    onKitap: (String) -> Unit = {},
) {
    val depo = LocalDepo.current
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val gp by remember(tarih) { depo.gunProgrami(tarih) }.collectAsStateWithLifecycle(initialValue = null)
    val snackbar = remember { SnackbarHostState() }
    val kopyala = rememberKopyalayici(snackbar)
    val d = gp?.dersler?.firstOrNull { it.saat.no == dersNo }
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val birlesik by remember { depo.db.ayarDao().izle(GUNLUK_PLAN_BIRLESIK).map { it != "false" } }
        .collectAsStateWithLifecycle(initialValue = true)
    // Hazır plan ve ders kâğıtları: Günlük plan ekranıyla aynı hazırlayıcı (yalnızca kâğıt listesi alınır)
    val kagitlar by produceState(emptyList<KagitListesi.Grup>(), gp, birlesik) {
        val g = gp ?: return@produceState
        if (d == null || d.tatil != null) return@produceState
        value = withContext(Dispatchers.IO) {
            ((GunlukPlanHazirlayici.hazirla(depo, g, dersNo, birlesik)) as? PlanDurumu.Var)?.plan?.let { KagitListesi.olustur(baglam, it) }.orEmpty()
        }
    }
    var kagitSayfasi by rememberSaveable { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DersBaslikKarti(d, tarih, gp?.okulHaftasi)
            if (d.tatil == null) {
                val sinifId = d.sinifDers.sinifId
                com.okulevrak.app.ui.screens.odev.DersOdevUyarilari(sinifId = sinifId, tarih = tarih, onOdevAc = onOdevAc)
                EylemIzgarasi(
                    buildList {
                        add { m -> EylemKarti(Icons.Outlined.Description, "Günlük plan", onGunlukPlan, m, vurgulu = true) }
                        if (kagitlar.isNotEmpty()) add { m -> EylemKarti(Icons.Outlined.AttachFile, "Kâğıtlar ve kitap", { kagitSayfasi = true }, m, rozet = kagitlar.size) }
                        add { m -> EylemKarti(Icons.AutoMirrored.Outlined.Assignment, "Ödev ver", { onOdevVer(sinifId) }, m) }
                        add { m ->
                            EylemKarti(Icons.AutoMirrored.Outlined.MenuBook, "Kitap yoklaması", {
                                val y = yil ?: return@EylemKarti
                                kapsam.launch { onKitapAc(kitapKontroluAc(depo, y.id, sinifId, tarih, dersNo)) }
                            }, m)
                        }
                    },
                )
                com.okulevrak.app.ui.screens.odev.TahtaBolumu(sinifId, tarih, dersNo)
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Ders içi kayıtlar", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { onSinifOdev(sinifId) }) { Text("Sınıf listeleri ›") }
                }
                com.okulevrak.app.ui.screens.odev.DersDavranisDugmeleri(sinifId, tarih, dersNo) { onDavranis(sinifId, it) }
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
                    KatlanirBolum("Plan ayrıntıları") {
                        PlanSatiriAyrintisi(p, d.sinifDers.mufredat)
                        OutlinedButton(onClick = { onPlanAc(p.planId, p.haftaNo) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Yıllık planı aç")
                        }
                    }
                }
            }
        }
        if (kagitSayfasi) {
            ModalBottomSheet(onDismissRequest = { kagitSayfasi = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                KagitlarVeKitapIcerigi(
                    kagitlar,
                    onKagit = { k, t -> kagitSayfasi = false; onKagit(k, t) },
                    onHazirlik = { kagitSayfasi = false; onHazirlikKagidi(it) },
                    onKitap = { kagitSayfasi = false; onKitap(it) },
                )
            }
        }
    }
}
