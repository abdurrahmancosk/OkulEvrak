package com.okulevrak.app.ui.screens.program

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.DersSaati
import com.okulevrak.app.data.model.ProgramHucresi
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.domain.ProgramZamani
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.OnayDialog
import com.okulevrak.app.ui.TarihSecDialog
import com.okulevrak.app.ui.sirala
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun ProgramDetayEkrani(surumId: Long, onGeri: () -> Unit) {
    val zaman = LocalZaman.current
    val bugun = { LocalDate.now(zaman) }
    val depo = LocalDepo.current
    val dao = depo.db.programDao()
    val kapsam = rememberCoroutineScope()

    val surum by remember(surumId) { dao.surum(surumId) }.collectAsStateWithLifecycle(initialValue = null)
    val hucreler by remember(surumId) { dao.hucreler(surumId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val saatler by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.yilDao().dersSaatleri(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val sinifDersler by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.sinifDersDao().ayrintilar(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val tumSurumler by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { dao.surumler(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    // Varsayılan sekme: bugün hafta içiyse bugünün günü
    var gunIndeks by rememberSaveable { mutableIntStateOf((bugun().dayOfWeek.value - 1).takeIf { it in 0..4 } ?: 0) }
    var secilenSaat by remember { mutableStateOf<DersSaati?>(null) }
    var duzenle by remember { mutableStateOf(false) }
    var sil by remember { mutableStateOf(false) }

    val s = surum
    EkranIskeleti(
        baslik = s?.let { "Program ${it.belgeNo}" } ?: "Program",
        geri = onGeri,
        eylemler = {
            IconButton(onClick = { duzenle = true }) { Icon(Icons.Outlined.Edit, contentDescription = "Sürümü düzenle") }
            IconButton(onClick = { sil = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Sürümü sil") }
        },
    ) { ic ->
        if (s == null) return@EkranIskeleti
        val aralik = ProgramZamani.araliklar(tumSurumler).firstOrNull { it.surum.id == s.id }
        val sdMap = sinifDersler.associateBy { it.id }
        val gun = gunIndeks + 1
        val gunHucreleri = hucreler.filter { it.gun == gun }.associateBy { it.dersSaatiNo }

        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(aralik?.let { Bicim.aralik(it.baslangic, it.bitis) } ?: Bicim.tarih(s.baslangic),
                        style = MaterialTheme.typography.titleMedium)
                    if (s.tahmini) {
                        Text("Tahmini program", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
                    }
                    s.not?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
            item {
                TabRow(selectedTabIndex = gunIndeks) {
                    Bicim.GUN_KISA.forEachIndexed { i, ad ->
                        val sayi = hucreler.count { it.gun == i + 1 }
                        Tab(selected = gunIndeks == i, onClick = { gunIndeks = i },
                            text = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(ad, maxLines = 1)
                                    Text(if (sayi > 0) "$sayi ders" else "—", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            })
                    }
                }
            }
            items(saatler, key = { "saat-${it.no}" }) { saat ->
                val h = gunHucreleri[saat.no]
                val sd = h?.let { sdMap[it.sinifDersId] }
                SaatSatiri(saat, sd) { secilenSaat = saat }
                HorizontalDivider()
            }
            item { HaftalikKontrol(hucreler, sinifDersler, Modifier.padding(16.dp)) }
        }
    }

    val sec = secilenSaat
    if (sec != null && s != null) {
        SinifDersSecDialog(
            baslik = "${Bicim.GUN_UZUN[gunIndeks]}, ${sec.no}. ders",
            secenekler = sinifDersler.sirala(),
            secili = hucreler.firstOrNull { it.gun == gunIndeks + 1 && it.dersSaatiNo == sec.no }?.sinifDersId,
            onSec = { sdId ->
                kapsam.launch {
                    if (sdId == null) dao.hucreSil(s.id, gunIndeks + 1, sec.no)
                    else dao.hucreKaydet(ProgramHucresi(s.id, gunIndeks + 1, sec.no, sdId))
                }
            },
            onKapat = { secilenSaat = null },
        )
    }
    if (duzenle && s != null) {
        SurumDuzenleDialog(s, onKaydet = { kapsam.launch { dao.surumGuncelle(it) } }, onKapat = { duzenle = false })
    }
    if (sil && s != null) {
        OnayDialog(
            baslik = "Program ${s.belgeNo} silinsin mi?",
            metin = "Bu sürümün bütün ders saatleri silinir. Bu tarihlerde bir önceki sürüm geçerli sayılır.",
            onOnay = { kapsam.launch { dao.surumSil(s.id); onGeri() } },
            onKapat = { sil = false },
        )
    }
}

@Composable
private fun SaatSatiri(saat: DersSaati, sd: SinifDersAyrinti?, onTikla: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onTikla).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(96.dp)) {
            Text("${saat.no}. ders", style = MaterialTheme.typography.labelLarge)
            Text(Bicim.saatAraligi(saat.baslangic, saat.bitis), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (sd == null) {
            Text("Boş", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val r = com.okulevrak.app.ui.theme.OkulTema.renkler.sinif(sd.sinifAd)
            androidx.compose.foundation.layout.Box(
                Modifier.padding(end = 12.dp).width(5.dp).heightIn(min = 36.dp)
                    .background(r.vurgu, androidx.compose.foundation.shape.RoundedCornerShape(3.dp)),
            )
            Column {
                Text(sd.sinifAd, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = r.vurgu)
                Text(sd.dersAd, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun HaftalikKontrol(hucreler: List<ProgramHucresi>, sinifDersler: List<SinifDersAyrinti>, modifier: Modifier) {
    val sayac = hucreler.groupingBy { it.sinifDersId }.eachCount()
    val uyumsuz = sinifDersler.count { (sayac[it.id] ?: 0) != it.haftalikSaat }
    BilgiKarti(
        modifier,
        renk = if (uyumsuz == 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
    ) {
        Text("Haftalık saat kontrolü · toplam ${hucreler.size} saat", fontWeight = FontWeight.SemiBold)
        sinifDersler.sirala().forEach { sd ->
            val n = sayac[sd.id] ?: 0
            val tamam = n == sd.haftalikSaat
            Text("${if (tamam) "✓" else "!"}  ${sd.etiket}: $n / ${sd.haftalikSaat}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (tamam) FontWeight.Normal else FontWeight.Bold)
        }
    }
}

@Composable
private fun SinifDersSecDialog(
    baslik: String,
    secenekler: List<SinifDersAyrinti>,
    secili: Long?,
    onSec: (Long?) -> Unit,
    onKapat: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(baslik) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SecenekSatiri("Boş", secili == null) { onSec(null); onKapat() }
                secenekler.forEach { sd ->
                    SecenekSatiri(sd.etiket, secili == sd.id) { onSec(sd.id); onKapat() }
                }
                if (secenekler.isEmpty()) {
                    Text("Önce Diğer › Sınıflar ve dersler bölümünden sınıf ekleyin.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = onKapat) { Text("Kapat") } },
    )
}

@Composable
private fun SecenekSatiri(metin: String, secili: Boolean, onTikla: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onTikla).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = secili, onClick = onTikla)
        Text(metin)
    }
}

@Composable
private fun SurumDuzenleDialog(s: ProgramSurumu, onKaydet: (ProgramSurumu) -> Unit, onKapat: () -> Unit) {
    var belgeNo by remember { mutableStateOf(s.belgeNo) }
    var baslangic by remember { mutableStateOf(s.baslangic) }
    var tahmini by remember { mutableStateOf(s.tahmini) }
    var not by remember { mutableStateOf(s.not.orEmpty()) }
    var tarihSec by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Sürümü düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(belgeNo, { belgeNo = it }, label = { Text("Belge no") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { tarihSec = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Başlangıç: ${Bicim.tarih(baslangic)}")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(tahmini, { tahmini = it })
                    Text("Tahmini program")
                }
                OutlinedTextField(not, { not = it }, label = { Text("Not") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = belgeNo.isNotBlank(), onClick = {
                onKaydet(s.copy(belgeNo = belgeNo.trim(), baslangic = baslangic, tahmini = tahmini, not = not.trim().ifEmpty { null }))
                onKapat()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
    if (tarihSec) TarihSecDialog(baslangic, { baslangic = it }, { tarihSec = false })
}
