package com.okulevrak.app.ui.screens.diger

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.LocalContext
import com.okulevrak.app.bildirim.HatirlatmaPlanlayici
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.data.model.PansiyonNobeti
import com.okulevrak.app.data.model.Tatil
import com.okulevrak.app.data.pansiyon.ListeHatasi
import com.okulevrak.app.data.pansiyon.ListeOkuyucu
import com.okulevrak.app.data.pansiyon.OkunanListe
import com.okulevrak.app.data.pansiyon.PansiyonKayit
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.NobetDuzeni
import com.okulevrak.app.data.model.NobetIstisna
import com.okulevrak.app.domain.Nobet
import com.okulevrak.app.domain.OkulTakvimi
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.SecimAlani
import com.okulevrak.app.ui.TarihSecDialog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Yaklaşan nöbetler listesindeki öğe: okul nöbeti haftası ya da pansiyon nöbeti. */
private sealed class NobetOgesi(val tarih: LocalDate, val anahtar: String) {
    class Okul(tarih: LocalDate) : NobetOgesi(tarih, "o$tarih")
    class Pansiyon(val nobet: PansiyonNobeti) : NobetOgesi(nobet.tarih, "p${nobet.tarih}")
}

private val LISTE_TURLERI = arrayOf(
    "image/*", "application/pdf",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-excel",
)

/** Listede aranacak ad (profildeki addan farklı yazılmışsa kullanıcının seçtiği). */
const val PANSIYON_AD = "pansiyon.ad"

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun NobetEkrani(onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val bugun = LocalDate.now(LocalZaman.current)
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val duzen by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.nobetDao().duzen(it.id) } ?: flowOf(null) }
    }.collectAsStateWithLifecycle(initialValue = null)
    val istisnalar by depo.db.nobetDao().istisnalar().collectAsStateWithLifecycle(initialValue = emptyList())
    val tatiller by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.tatilDao().tatiller(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val pansiyon by remember { depo.db.nobetDao().pansiyonNobetleri() }.collectAsStateWithLifecycle(initialValue = emptyList())
    var duzenle by remember { mutableStateOf(false) }
    var hafta by remember { mutableStateOf<LocalDate?>(null) }
    var pansiyonDuzenle by remember { mutableStateOf<PansiyonNobeti?>(null) }
    var pansiyonEkle by remember { mutableStateOf(false) }
    var okunuyor by remember { mutableStateOf(false) }
    var okunan by remember { mutableStateOf<OkunanListe?>(null) }
    var okunanAd by remember { mutableStateOf("") }
    var hata by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val listeSec = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        kapsam.launch {
            okunuyor = true
            try {
                okunanAd = depo.db.ayarDao().getir(PANSIYON_AD) ?: depo.db.profilDao().getir()?.ogretmen.orEmpty()
                okunan = ListeOkuyucu.oku(baglam, uri, bugun.plusDays(15).year)
            } catch (e: ListeHatasi) {
                hata = e.message
            } catch (e: Exception) {
                hata = "Liste okunamadı (${e.message ?: e.javaClass.simpleName})."
            } finally {
                okunuyor = false
            }
        }
    }

    EkranIskeleti(baslik = "Nöbet", geri = onGeri, snackbar = snackbar) { ic ->
        val y = yil
        val d = duzen
        val okulGunleri = if (y != null && d != null) {
            val ilk = maxOf(bugun, d.baslangicTarihi).with(TemporalAdjusters.nextOrSame(DayOfWeek.of(d.gun)))
            generateSequence(ilk) { it.plusWeeks(1) }.takeWhile { !it.isAfter(y.bitis) }.take(12).toList()
        } else {
            emptyList()
        }
        val ogeler = (okulGunleri.map { NobetOgesi.Okul(it) } +
            pansiyon.filter { !it.tarih.isBefore(bugun) }.map { NobetOgesi.Pansiyon(it) }).sortedBy { it.tarih }
        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (y != null) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (d == null) {
                                Text("Okul nöbeti düzeni tanımlı değil", style = MaterialTheme.typography.titleMedium)
                            } else {
                                Text("Okul nöbeti: her ${Bicim.GUN_UZUN[d.gun - 1]}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Yerler sırasıyla: ${d.yerler.joinToString(" → ")}")
                                Text("${Bicim.tarih(d.baslangicTarihi)} haftası: ${d.yerler.getOrNull(d.baslangicYerIndeksi) ?: "-"}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { duzenle = true }) { Text(if (d == null) "Oluştur" else "Düzeni değiştir") }
                        }
                    }
                }
            }
            item {
                PansiyonKarti(
                    sonListe = pansiyon.lastOrNull { it.kaynak.isNotEmpty() }?.kaynak,
                    kalan = pansiyon.count { !it.tarih.isBefore(bugun) },
                    okunuyor = okunuyor,
                    onListeYukle = { listeSec.launch(LISTE_TURLERI) },
                    onElleEkle = { pansiyonEkle = true },
                )
            }
            if (ogeler.isNotEmpty()) {
                item {
                    Text("Yaklaşan nöbetler", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    Text("Değiştirmek için bir nöbete dokunun (tatil sonrası değişen haftalar, yanlış okunan günler).",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(ogeler, key = { it.anahtar }) { o ->
                when (o) {
                    is NobetOgesi.Pansiyon -> PansiyonOgesi(o.nobet, bugun) { pansiyonDuzenle = o.nobet }
                    is NobetOgesi.Okul -> if (d != null) OkulNobetiOgesi(o.tarih, d, istisnalar, tatiller, bugun) { hafta = o.tarih }
                }
            }
        }
    }

    if (duzenle) {
        val y = yil
        if (y != null) {
            DuzenDialog(duzen, varsayilanTarih = bugun, onKaydet = { yeni ->
                kapsam.launch { depo.db.nobetDao().duzenKaydet(yeni.copy(yilId = y.id, id = duzen?.id ?: 0)) }
            }, onKapat = { duzenle = false })
        }
    }
    val d = duzen
    val g = hafta
    if (d != null && g != null) {
        HaftaDialog(
            tarih = g,
            yerler = d.yerler,
            mevcut = istisnalar.firstOrNull { it.tarih == g },
            onSec = { istisna ->
                kapsam.launch {
                    if (istisna == null) depo.db.nobetDao().istisnaSil(g) else depo.db.nobetDao().istisnaKaydet(istisna)
                }
            },
            onKapat = { hafta = null },
        )
    }
    if (pansiyonEkle || pansiyonDuzenle != null) {
        PansiyonDuzenleDialog(
            mevcut = pansiyonDuzenle,
            varsayilanTarih = bugun,
            onKaydet = { yeni, eski ->
                kapsam.launch {
                    if (eski != null && eski != yeni.tarih) depo.db.nobetDao().pansiyonSil(eski)
                    depo.db.nobetDao().pansiyonKaydet(yeni)
                    HatirlatmaPlanlayici(baglam.applicationContext, depo).planla()
                }
            },
            onSil = {
                pansiyonDuzenle?.let { n ->
                    kapsam.launch {
                        depo.db.nobetDao().pansiyonSil(n.tarih)
                        HatirlatmaPlanlayici(baglam.applicationContext, depo).planla()
                    }
                }
            },
            onKapat = { pansiyonEkle = false; pansiyonDuzenle = null },
        )
    }
    okunan?.let { liste ->
        PansiyonOnizlemeDialog(liste, okunanAd, onKaydet = { ad ->
            kapsam.launch {
                val kayit = liste.pansiyonListesi(ad)
                PansiyonKayit.listeyiUygula(depo.db, kayit)
                depo.db.ayarDao().kaydet(Ayar(PANSIYON_AD, ad))
                HatirlatmaPlanlayici(baglam.applicationContext, depo).planla()
                snackbar.showSnackbar(
                    if (kayit.nobetler.isEmpty()) "Bu listede nöbetiniz yok" else "${kayit.nobetler.size} pansiyon nöbeti kaydedildi"
                )
            }
        }, onKapat = { okunan = null })
    }
    hata?.let { m ->
        AlertDialog(
            onDismissRequest = { hata = null },
            title = { Text("Liste okunamadı") },
            text = { Text(m) },
            confirmButton = { TextButton(onClick = { hata = null }) { Text("Tamam") } },
        )
    }
}

@Composable
private fun OkulNobetiOgesi(
    g: LocalDate,
    d: NobetDuzeni,
    istisnalar: List<NobetIstisna>,
    tatiller: List<Tatil>,
    bugun: LocalDate,
    onTikla: () -> Unit,
) {
    val istisna = istisnalar.firstOrNull { it.tarih == g }
    val tatil = OkulTakvimi.tamGunTatil(tatiller, g)
    val yer = Nobet.yer(d, istisnalar, tatiller, g)
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onTikla),
        colors = if (g == bugun) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        else CardDefaults.cardColors(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Bicim.tarihGunlu(g), style = MaterialTheme.typography.bodyMedium)
                when {
                    tatil != null && istisna == null -> Text("Okul nöbeti · tatil: ${tatil.ad}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    yer == null -> Text("Okul nöbeti yok", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> Text("Okul · $yer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            if (istisna != null) Text("değiştirildi", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DuzenDialog(mevcut: NobetDuzeni?, varsayilanTarih: LocalDate, onKaydet: (NobetDuzeni) -> Unit, onKapat: () -> Unit) {
    var gun by remember { mutableStateOf(mevcut?.gun ?: 1) }
    var yerlerMetni by remember { mutableStateOf(mevcut?.yerler?.joinToString("\n").orEmpty()) }
    var tarih by remember { mutableStateOf(mevcut?.baslangicTarihi ?: varsayilanTarih) }
    var indeks by remember { mutableStateOf(mevcut?.baslangicYerIndeksi ?: 0) }
    var tarihSec by remember { mutableStateOf(false) }
    val yerler = yerlerMetni.lines().map { it.trim() }.filter { it.isNotEmpty() }

    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Nöbet düzeni") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SecimAlani("Nöbet günü", Bicim.GUN_UZUN[gun - 1], (1..5).map { Bicim.GUN_UZUN[it - 1] to it }, onSec = { gun = it })
                OutlinedTextField(yerlerMetni, { yerlerMetni = it }, label = { Text("Yerler (her satıra bir yer, sırasıyla)") },
                    minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { tarihSec = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Bilinen bir nöbet tarihi: ${Bicim.tarih(tarih)}")
                }
                if (yerler.isNotEmpty()) {
                    SecimAlani("O tarihteki yer", yerler.getOrElse(indeks) { yerler.first() }, yerler.mapIndexed { i, y -> y to i },
                        onSec = { indeks = it })
                }
            }
        },
        confirmButton = {
            TextButton(enabled = yerler.isNotEmpty(), onClick = {
                onKaydet(NobetDuzeni(yilId = 0, gun = gun, yerler = yerler, baslangicTarihi = tarih,
                    baslangicYerIndeksi = indeks.coerceIn(0, yerler.size - 1)))
                onKapat()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
    if (tarihSec) TarihSecDialog(tarih, { tarih = it }, { tarihSec = false })
}

@Composable
private fun HaftaDialog(tarih: LocalDate, yerler: List<String>, mevcut: NobetIstisna?, onSec: (NobetIstisna?) -> Unit, onKapat: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(Bicim.tarihGunlu(tarih)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Secenek("Düzene göre", mevcut == null) { onSec(null); onKapat() }
                yerler.forEach { y -> Secenek(y, mevcut?.yer == y) { onSec(NobetIstisna(tarih, y)); onKapat() } }
                Secenek("Bu hafta nöbet yok", mevcut != null && mevcut.yer == null) { onSec(NobetIstisna(tarih, null)); onKapat() }
            }
        },
        confirmButton = { TextButton(onClick = onKapat) { Text("Kapat") } },
    )
}

@Composable
private fun Secenek(metin: String, secili: Boolean, onTikla: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onTikla), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = secili, onClick = onTikla)
        Text(metin)
    }
}
