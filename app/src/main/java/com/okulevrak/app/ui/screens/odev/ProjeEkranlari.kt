package com.okulevrak.app.ui.screens.odev

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.okulevrak.app.data.model.ProjeDegerlendirmesi
import com.okulevrak.app.data.model.ProjeKonusu
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.domain.ProjeBelgesi
import com.okulevrak.app.domain.ProjeOlcegi
import com.okulevrak.app.ui.BelgeEylemleri
import com.okulevrak.app.ui.BelgeOnizleme
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.IndirmeDugmeleri
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.OnayDialog
import com.okulevrak.app.ui.rememberBelgeIslemleri
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Proje konusu seçimi: düzeye göre listeden ya da öğretmenin yazdığı serbest konu. */
@Composable
fun KonuSecDialog(
    seviye: Seviye, baslik: String, konular: List<ProjeKonusu>,
    onEkle: (String) -> Unit, onSilKonu: (ProjeKonusu) -> Unit, onSec: (String) -> Unit, onKapat: () -> Unit,
) {
    var kendi by rememberSaveable { mutableStateOf("") }
    var listeyeEkle by rememberSaveable { mutableStateOf(true) }
    var yaziyor by rememberSaveable { mutableStateOf(false) }
    var sil by remember { mutableStateOf<ProjeKonusu?>(null) }
    if (yaziyor) {
        AlertDialog(
            onDismissRequest = { yaziyor = false },
            title = { Text("Kendi konusu") },
            text = {
                Column {
                    OutlinedTextField(kendi, { kendi = it }, label = { Text("Proje konusu (öğrenci önerisi vb.)") }, minLines = 2,
                        modifier = Modifier.fillMaxWidth())
                    Row(Modifier.clickable { listeyeEkle = !listeyeEkle }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = listeyeEkle, onCheckedChange = { listeyeEkle = it })
                        Text("Listeye de ekle", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = kendi.isNotBlank(), onClick = {
                    val ad = kendi.trim()
                    if (listeyeEkle && konular.none { it.ad.equals(ad, ignoreCase = true) }) onEkle(ad)
                    onSec(ad)
                }) { Text("Bu konuyu ver") }
            },
            dismissButton = { TextButton(onClick = { yaziyor = false }) { Text("Geri") } },
        )
    } else {
        AlertDialog(
            onDismissRequest = onKapat,
            title = { Text("Proje konusu · ${ProjeOlcegi.seviyeAdi(seviye)}") },
            text = {
                LazyColumn {
                    item { Text(baslik, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp)) }
                    items(konular, key = { it.id }) { k ->
                        Row(Modifier.fillMaxWidth().clickable { onSec(k.ad) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(k.ad, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                if (k.aciklama.isNotBlank()) Text(k.aciklama, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { sil = k }) { Icon(Icons.Outlined.Delete, contentDescription = "Konuyu listeden sil") }
                        }
                        HorizontalDivider()
                    }
                    item {
                        if (konular.isEmpty()) Text("Bu düzey için kayıtlı konu yok.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
                        TextButton(onClick = { yaziyor = true }) { Text("Kendi konusunu yaz…") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
        )
    }
    sil?.let { k ->
        OnayDialog("Konuyu sil", "“${k.ad}” listeden silinecek (daha önce verilmiş ödevler etkilenmez).", onOnay = {
            onSilKonu(k); sil = null
        }, onKapat = { sil = null })
    }
}

/** Bir öğrencinin proje ölçeği değerlendirmesi: ölçüt ölçüt düzey seçilir, puan 100 üzerinden hesaplanır. */
@Composable
fun ProjeOlcekDialog(
    ogrenciAdi: String, konu: String?, mevcut: ProjeDegerlendirmesi?,
    onKaydet: (duzeyler: List<Int>, yorum: String) -> Unit, onSil: () -> Unit, onYazdir: () -> Unit, onKapat: () -> Unit,
) {
    val duzeyler = remember { mutableStateListOf<Int>().apply { addAll(mevcut?.let { ProjeOlcegi.duzeyleriOku(it.duzeyler) } ?: List(ProjeOlcegi.OLCUTLER.size) { 3 }) } }
    var yorum by rememberSaveable { mutableStateOf(mevcut?.yorum.orEmpty()) }
    var gorusYaz by remember { mutableStateOf(false) }
    val puan = ProjeOlcegi.puan(duzeyler)
    if (gorusYaz) {
        var taslak by remember { mutableStateOf(yorum) }
        AlertDialog(
            onDismissRequest = { gorusYaz = false },
            title = { Text("Öğretmen görüşü") },
            text = { OutlinedTextField(taslak, { taslak = it }, label = { Text("Görüş (isteğe bağlı)") }, minLines = 3, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { yorum = taslak.trim(); gorusYaz = false }) { Text("Tamam") } },
            dismissButton = { TextButton(onClick = { gorusYaz = false }) { Text("Vazgeç") } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(ogrenciAdi) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!konu.isNullOrBlank()) Text("Konu: $konu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${ProjeOlcegi.puanMetni(puan)} / 100 · ${ProjeOlcegi.derece(puan)}", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                ProjeOlcegi.OLCUTLER.forEachIndexed { i, o ->
                    Text(o.ad, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 4, 3, 2, 1).forEach { d ->
                            FilterChip(selected = duzeyler[i] == d, onClick = { duzeyler[i] = d }, label = { Text(ProjeOlcegi.DUZEY_ADLARI[d - 1]) })
                        }
                    }
                }
                if (yorum.isNotBlank()) Text("Görüş: $yorum", style = MaterialTheme.typography.bodyMedium)
                Row {
                    TextButton(onClick = { gorusYaz = true }) { Text(if (yorum.isBlank()) "Görüş ekle" else "Görüşü değiştir") }
                    TextButton(onClick = onYazdir) { Text("Ölçek belgesi") }
                    if (mevcut != null) TextButton(onClick = onSil) { Text("Değerlendirmeyi sil") }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onKaydet(duzeyler.toList(), yorum.trim()) }) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Kapat") } },
    )
}

/** Proje değerlendirme ölçeği belgesi: [ogrenciId] verilirse o öğrencinin değerlendirmesiyle doldurulur, yoksa boş form. */
@Composable
fun ProjeOlcekBelgeEkrani(odevId: Long, ogrenciId: Long?, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val snackbar = remember { SnackbarHostState() }
    val islemler = rememberBelgeIslemleri(snackbar)
    var yakin by rememberSaveable { mutableStateOf(false) }
    val odev by remember { dao.odev(odevId) }.collectAsStateWithLifecycle(initialValue = null)
    val degerlendirmeler by remember { dao.projeDegerlendirmeleri(odevId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val atamalar by remember { dao.atamalar(odevId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val profil by remember { depo.db.profilDao().izle() }.collectAsStateWithLifecycle(initialValue = null)
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val siniflar by depo.dersVerilenSiniflar.collectAsStateWithLifecycle(initialValue = emptyList())
    val o = odev
    val ogrenciler by remember(o?.sinifId) { o?.let { dao.ogrenciler(it.sinifId) } ?: kotlinx.coroutines.flow.flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val ogr = ogrenciler.firstOrNull { it.id == ogrenciId }
    val d = degerlendirmeler.firstOrNull { it.ogrenciId == ogrenciId }
    val belge = remember(o, ogr, d, profil, yil, atamalar) {
        if (yil == null || (o == null && odevId > 0)) null else if (o == null) ProjeBelgesi.olcek(
            okul = profil?.okulAdi.orEmpty(), yil = yil?.ad.orEmpty(), ogretmen = profil?.ogretmen.orEmpty(),
        ) else ProjeBelgesi.olcek(
            okul = profil?.okulAdi.orEmpty(), yil = yil?.ad.orEmpty(), ogretmen = profil?.ogretmen.orEmpty(),
            ogrenci = ogr?.adSoyad, sinif = siniflar.firstOrNull { it.id == o.sinifId }?.ad,
            konu = atamalar.firstOrNull { it.ogrenciId == ogrenciId }?.konu?.takeIf { it.isNotBlank() } ?: o.icerik.takeIf { ogr == null }.orEmpty(),
            teslim = o.teslim, duzeyler = d?.let { ProjeOlcegi.duzeyleriOku(it.duzeyler) }, yorum = d?.yorum.orEmpty(),
        )
    }
    val dosya = ProjeBelgesi.dosyaAdi(ogr?.adSoyad)
    EkranIskeleti(
        baslik = "Proje değerlendirme ölçeği", geri = onGeri, snackbar = snackbar,
        eylemler = { if (belge != null) BelgeEylemleri(yakin, { yakin = it }) { word -> islemler.paylas(belge, dosya, word) } },
    ) { ic ->
        if (belge == null) return@EkranIskeleti
        Column(Modifier.fillMaxSize().padding(ic)) {
            androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { BelgeOnizleme(belge, yakin, Modifier.fillMaxSize()) }
            IndirmeDugmeleri { word -> islemler.indir(belge, dosya, word) }
        }
    }
}
