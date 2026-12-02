package com.okulevrak.app.ui.screens.plan

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.model.PlanSatiri
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.data.model.YillikPlan
import com.okulevrak.app.data.plan.PlanAtayici
import com.okulevrak.app.domain.OkulTakvimi
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.KodEtiketi
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.sirala
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Planın kaynağına göre kısa açıklama. */
fun YillikPlan.kaynakEtiketi(): String = when {
    kaynak.startsWith("katalog:") -> "MEB planı"
    kaynak.startsWith("paket:") -> "Okul planı"
    else -> "Plan"
}

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
private fun rememberYilVerisi(): YilVerisi {
    val depo = LocalDepo.current
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val planlar by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.planDao().planlar(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val sinifDersler by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.sinifDersDao().ayrintilar(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val tatiller by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.tatilDao().tatiller(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val satirlar by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.planDao().yilSatirlari(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val bugun = LocalDate.now(LocalZaman.current)
    val hafta = yil?.let { OkulTakvimi.okulHaftasi(it, tatiller, bugun) }
    return YilVerisi(yil?.id, planlar, sinifDersler, satirlar.groupBy { it.planId }, hafta)
}

private data class YilVerisi(
    val yilId: Long?,
    val planlar: List<YillikPlan>,
    val sinifDersler: List<SinifDersAyrinti>,
    val satirlar: Map<Long, List<PlanSatiri>>,
    /** Bugünün okul haftası (tatil haftasında ya da yıl dışında null). */
    val buHafta: Int?,
)

@Composable
fun PlanListesiEkrani(onAc: (planId: Long, hafta: Int?) -> Unit) {
    val v = rememberYilVerisi()
    var secim by remember { mutableStateOf<SinifDersAyrinti?>(null) }
    val plansizlar = v.sinifDersler.sirala().filter { it.yillikPlanId == null }

    EkranIskeleti(baslik = "Yıllık planlar") { ic ->
        if (v.yilId == null) {
            BosDurum("Eğitim yılı yok", "Diğer › Kurulum paketi içe aktar ile başlayabilirsiniz.", Modifier.padding(ic))
            return@EkranIskeleti
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    v.buHafta?.let { "Bu hafta okulun $it. haftası." } ?: "Bu hafta okul haftası değil (tatil ya da ders yılı dışı).",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val siraliPlanlar = v.planlar.sortedWith(compareBy({ it.seviye.ordinal }, { it.baslik }))
            items(siraliPlanlar, key = { it.id }) { p ->
                val siniflar = v.sinifDersler.filter { it.yillikPlanId == p.id }.sirala()
                val buHaftaSatirlari = v.buHafta?.let { h -> v.satirlar[p.id].orEmpty().filter { it.haftaNo == h } }.orEmpty()
                Card(Modifier.fillMaxWidth().clickable { onAc(p.id, v.buHafta) }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(p.baslik, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${p.kaynakEtiketi()} · ${siniflar.joinToString { it.sinifAd }.ifEmpty { "sınıf bağlı değil" }}",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (buHaftaSatirlari.isNotEmpty()) {
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                            Text("Bu hafta", style = MaterialTheme.typography.labelLarge)
                            buHaftaSatirlari.forEach { s -> SatirOzeti(s) }
                        }
                    }
                }
            }
            if (plansizlar.isNotEmpty()) {
                item {
                    Text("Planı olmayan dersler", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                }
                items(plansizlar, key = { "sd-${it.id}" }) { sd ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(sd.etiket, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            OutlinedButton(onClick = { secim = sd }) { Text("Plan seç") }
                        }
                    }
                }
            }
        }
    }
    secim?.let { sd -> PlanSecDialog(sd, v.planlar, onKapat = { secim = null }) }
}

@Composable
private fun SatirOzeti(s: PlanSatiri) {
    Row(verticalAlignment = Alignment.Top) {
        if (s.ozelSatir) {
            Text(s.ciktiMetni, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, modifier = Modifier.weight(1f))
        } else {
            KodEtiketi(s.ciktiKodu)
            Spacer(Modifier.width(8.dp))
            Text(s.ciktiMetni, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f))
        }
        Text("  ${s.saat} sa", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PlanDetayEkrani(planId: Long, hafta: Int?, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val v = rememberYilVerisi()
    val plan by remember(planId) { depo.db.planDao().plan(planId) }.collectAsStateWithLifecycle(initialValue = null)
    val satirlar by remember(planId) { depo.db.planDao().satirlar(planId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var acik by rememberSaveable { mutableStateOf(setOf<Long>()) }
    val liste = rememberLazyListState()
    val mufredat = v.sinifDersler.firstOrNull { it.yillikPlanId == planId }?.mufredat ?: Mufredat.MAARIF
    val hedef = hafta ?: v.buHafta
    val haftalar = satirlar.groupBy { it.haftaNo }.toSortedMap()

    // Açılışta hedef haftaya kaydır (başlık + bilgi satırından sonra her hafta: başlık + satırlar)
    LaunchedEffect(haftalar.isNotEmpty(), hedef) {
        if (haftalar.isEmpty() || hedef == null) return@LaunchedEffect
        var indeks = 1
        for ((h, l) in haftalar) {
            if (h >= hedef) break
            indeks += 1 + l.size
        }
        liste.scrollToItem(indeks)
    }

    EkranIskeleti(baslik = plan?.baslik ?: "Yıllık plan", geri = onGeri) { ic ->
        val p = plan ?: return@EkranIskeleti
        LazyColumn(Modifier.fillMaxSize().padding(ic), state = liste, contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                val siniflar = v.sinifDersler.filter { it.yillikPlanId == planId }.sirala().joinToString { it.sinifAd }
                Text(
                    "${p.kaynakEtiketi()} · ${siniflar.ifEmpty { "sınıf bağlı değil" }} · haftada ${p.haftalikSaat} saat",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            haftalar.forEach { (h, l) ->
                val vurgu = h == hedef
                item(key = "h$h") {
                    Card(
                        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (vurgu) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("$h. hafta", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("  ${l.first().tarihAraligi}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            if (h == v.buHafta) Text("bu hafta", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                items(l, key = { it.id }) { s ->
                    val acikMi = s.id in acik
                    Column(
                        Modifier.fillMaxWidth().clickable { acik = if (acikMi) acik - s.id else acik + s.id }
                            .padding(horizontal = 16.dp, vertical = 8.dp).animateContentSize(),
                    ) {
                        SatirOzeti(s)
                        if (acikMi) {
                            PlanSatiriAyrintisi(s, mufredat, Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Bir sınıf-ders için yıllık plan seçimi: MEB planları, bu yıl yüklenmiş planlar ya da plan yok. */
@Composable
fun PlanSecDialog(sd: SinifDersAyrinti, yilPlanlari: List<YillikPlan>, onKapat: () -> Unit) {
    val depo = LocalDepo.current
    val kapsam = rememberCoroutineScope()
    val profil by depo.db.profilDao().izle().collectAsStateWithLifecycle(initialValue = null)
    val okulTuru = profil?.okulTuru ?: OkulTuru.ANADOLU
    val katalog = depo.katalog.kayitlar.filter { it.seviye == sd.seviye }
        .sortedByDescending { okulTuru in it.okulTurleri }
    val digerPlanlar = yilPlanlari.filter { !it.kaynak.startsWith("katalog:") && it.seviye == sd.seviye }
    var calisiyor by remember { mutableStateOf(false) }
    var hata by remember { mutableStateOf<String?>(null) }

    fun uygula(is_: suspend () -> Unit) {
        calisiyor = true
        kapsam.launch {
            runCatching { is_() }
                .onSuccess { onKapat() }
                .onFailure { hata = "Plan bağlanamadı: ${it.message}"; calisiyor = false }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!calisiyor) onKapat() },
        title = { Text("${sd.etiket} için yıllık plan") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (calisiyor) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.width(24.dp), strokeWidth = 2.dp)
                        Text("  Plan yükleniyor…")
                    }
                    return@Column
                }
                hata?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Text("MEB planları", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                katalog.forEach { k ->
                    val secili = yilPlanlari.firstOrNull { it.id == sd.yillikPlanId }?.kaynak == k.kaynak
                    SecimSatiri(k.baslik + if (okulTuru in k.okulTurleri) "" else " (başka okul türü)", secili) {
                        uygula {
                            val yil = depo.db.yilDao().aktifYilGetir() ?: error("Eğitim yılı yok")
                            PlanAtayici(depo.db, depo.katalog).katalogPlaniniBagla(sd.id, yil.id, sd.dersId, k)
                        }
                    }
                }
                if (digerPlanlar.isNotEmpty()) {
                    Text("Bu yıl yüklenen planlar", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                    digerPlanlar.forEach { p ->
                        SecimSatiri(p.baslik, sd.yillikPlanId == p.id) { uygula { depo.db.planDao().sinifDerseBagla(sd.id, p.id) } }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SecimSatiri("Plan yok", sd.yillikPlanId == null) {
                    uygula {
                        val yil = depo.db.yilDao().aktifYilGetir() ?: error("Eğitim yılı yok")
                        PlanAtayici(depo.db, depo.katalog).planiKaldir(sd.id, yil.id)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onKapat, enabled = !calisiyor) { Text("Kapat") } },
    )
}

@Composable
private fun SecimSatiri(metin: String, secili: Boolean, onTikla: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onTikla).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = secili, onClick = onTikla)
        Text(metin)
    }
}
