package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.okulevrak.app.belge.BelgeKaydedici
import com.okulevrak.app.belge.DersKagitlari
import com.okulevrak.app.belge.Tutanaklar
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Gömülü ders kâğıtları: temaya göre listelenir, uygulamanın içinde açılır. */
@Composable
fun DersKagitlariEkrani(onGeri: () -> Unit, onAc: (String) -> Unit) {
    val baglam = LocalContext.current
    val tumu = remember { DersKagitlari.liste(baglam) }
    val temalar = remember(tumu) { tumu.map { it.tema }.distinct().sorted() }
    var tema by rememberSaveable { mutableStateOf(temalar.firstOrNull() ?: 1) }
    EkranIskeleti(baslik = "Ders kâğıtları", geri = onGeri) { ic ->
        if (tumu.isEmpty()) {
            BosDurum("Ders kâğıdı yok", "Bu kuruluma ders kâğıtları gömülmemiş.")
            return@EkranIskeleti
        }
        Column(Modifier.fillMaxSize().padding(ic)) {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(temalar) { t -> FilterChip(selected = tema == t, onClick = { tema = t }, label = { Text("Tema $t") }) }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(tumu.filter { it.tema == tema }, key = { it.kod }) { k ->
                    Card(Modifier.fillMaxWidth().clickable { onAc(k.kod) }) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(k.baslik, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(k.tur, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Bir ders kâğıdı: öğrenci kâğıdı ve cevap anahtarı; PDF görüntüleme, PDF/Word paylaşma. */
@Composable
fun DersKagidiEkrani(
    kod: String,
    onGeri: () -> Unit,
    tarih: java.time.LocalDate? = null,
    dersNo: Int? = null,
    onHizli: (HizliGecis) -> Unit = {},
) {
    val baglam = LocalContext.current
    val depo = com.okulevrak.app.ui.LocalDepo.current
    val gp by remember(tarih) { if (tarih != null) depo.gunProgrami(tarih) else kotlinx.coroutines.flow.flowOf(null) }
        .collectAsStateWithLifecycle(initialValue = null)
    val sinifDers = remember(gp, dersNo) { gp?.dersler?.firstOrNull { it.saat.no == dersNo }?.sinifDers }
    val notlar = remember { com.okulevrak.app.kagitnotu.KagitNotlari(File(baglam.filesDir, com.okulevrak.app.kagitnotu.KagitNotlari.KLASOR)) }
    val ayar = remember { NotAyari() }
    var sifirlaSor by remember { mutableStateOf(false) }
    val kapsam = rememberCoroutineScope()
    val k = remember(kod) { DersKagitlari.liste(baglam).firstOrNull { it.kod == kod } }
    var anahtar by rememberSaveable { mutableStateOf(false) }
    var yakin by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    EkranIskeleti(
        baslik = k?.baslik ?: "Ders kâğıdı",
        geri = onGeri,
        snackbar = snackbar,
        eylemler = {
            if (k != null) {
                val ad = if (anahtar) k.anahtar else k.ogrenci
                IconButton(onClick = { yakin = !yakin }) {
                    Icon(if (yakin) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn, contentDescription = if (yakin) "Uzaklaştır" else "Yakınlaştır")
                }
                IconButton(onClick = {
                    kapsam.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                val f = DersKagitlari.cikar(baglam, ad, "pdf")
                                BelgeKaydedici.paylas(baglam, ad + ".pdf", BelgeKaydedici.PDF) { out -> f.inputStream().use { it.copyTo(out) } }
                            }
                        }.onFailure { snackbar.showSnackbar("Paylaşılamadı") }
                    }
                }) { Icon(Icons.Outlined.PictureAsPdf, contentDescription = "PDF paylaş") }
                IconButton(onClick = {
                    kapsam.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                val f = DersKagitlari.cikar(baglam, ad, "docx")
                                BelgeKaydedici.paylas(baglam, ad + ".docx", BelgeKaydedici.DOCX) { out -> f.inputStream().use { it.copyTo(out) } }
                            }
                        }.onFailure { snackbar.showSnackbar("Paylaşılamadı") }
                    }
                }) { Icon(Icons.Outlined.Share, contentDescription = "Word paylaş") }
            }
        },
    ) { ic ->
        if (k == null) return@EkranIskeleti
        val ad = if (anahtar) k.anahtar else k.ogrenci
        val sayfalar by produceState<List<ImageBitmap>?>(null, ad) {
            value = withContext(Dispatchers.IO) {
                runCatching { Tutanaklar.pdfSayfalari(DersKagitlari.cikar(baglam, ad, "pdf")).map { it.asImageBitmap() } }.getOrDefault(emptyList())
            }
        }
        val kagitKimligi = "$kod-${if (anahtar) "cevap" else "ogrenci"}"
        val durum = remember(sinifDers?.id, kagitKimligi) {
            sinifDers?.let { notlar.yukle(it.yilId, it.id, kagitKimligi) } ?: com.okulevrak.app.kagitnotu.NotDurumu()
        }
        val kaydet = { sinifDers?.let { notlar.kaydet(it.yilId, it.id, kagitKimligi, durum) }; Unit }
        Column(Modifier.fillMaxSize().padding(ic)) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = !anahtar, onClick = { anahtar = false }, label = { Text("Öğrenci kâğıdı") })
                FilterChip(selected = anahtar, onClick = { anahtar = true }, label = { Text("Cevap anahtarı") })
                if (sinifDers != null) Text("Not: ${sinifDers.sinifAd}", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp))
            }
            if (sinifDers != null) NotCubugu(ayar, durum, kaydet, onSifirla = { sifirlaSor = true })
            else Text("Kâğıda not almak için dersi günlük plan ekranından açın (not şubeye özel saklanır).",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp))
            if (sifirlaSor && sinifDers != null) androidx.compose.material3.AlertDialog(
                onDismissRequest = { sifirlaSor = false },
                title = { Text("Notlar silinsin mi?") },
                text = { Text("${sinifDers.sinifAd} şubesinin bu kâğıttaki tüm notları silinir. Diğer şubelerin notları etkilenmez.") },
                confirmButton = { TextButton(onClick = {
                    notlar.sifirla(sinifDers.yilId, sinifDers.id, kagitKimligi)
                    (1..200).forEach { durum.sayfayiTemizle(it - 1) }; kaydet(); sifirlaSor = false
                }) { Text("Sil") } },
                dismissButton = { TextButton(onClick = { sifirlaSor = false }) { Text("Vazgeç") } },
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
                val s = sayfalar
                when {
                    s == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    s.isEmpty() -> BosDurum("Belge açılamadı", "Paylaş düğmesiyle başka bir uygulamada açmayı deneyin.")
                    else -> {
                        val gen = if (yakin) maxWidth * 2 else maxWidth - 24.dp
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            s.forEachIndexed { i, sayfa ->
                                Box(Modifier.width(gen).shadow(2.dp).background(Color.White)) {
                                    Image(sayfa, "Sayfa ${i + 1}", contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth())
                                    if (sinifDers != null) NotKatmani(i, durum, ayar, onDegisti = kaydet,
                                        modifier = Modifier.matchParentSize())
                                }
                            }
                        }
                    }
                }
            }
            if (sinifDers != null) HizliGecisCubugu(onHizli)
            TextButton(onClick = {
                runCatching {
                    val f = DersKagitlari.cikar(baglam, ad, "pdf")
                    val kopya = File(baglam.cacheDir, "paylasim").apply { mkdirs() }.let { File(it, "$ad.pdf") }
                    f.copyTo(kopya, overwrite = true)
                    val uri = FileProvider.getUriForFile(baglam, "${baglam.packageName}.dosyalar", kopya)
                    if (!BelgeKaydedici.ac(baglam, uri, BelgeKaydedici.PDF)) kapsam.launch { snackbar.showSnackbar("Açacak uygulama bulunamadı") }
                }
            }, modifier = Modifier.padding(8.dp)) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = null)
                Text("Başka uygulamada aç", Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Ders sırasında kâğıttan diğer ders ekranlarına hızlı geçiş hedefleri. */
enum class HizliGecis(val etiket: String) { TAHTA("Tahtaya kalk"), ODEV("Ödev kontrolü"), DAVRANIS("Davranış") }

@Composable
private fun HizliGecisCubugu(onHizli: (HizliGecis) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = true, onClick = {}, label = { Text("Kâğıt") })
        HizliGecis.entries.forEach { h -> FilterChip(selected = false, onClick = { onHizli(h) }, label = { Text(h.etiket) }) }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun NotCubugu(ayar: NotAyari, durum: com.okulevrak.app.kagitnotu.NotDurumu, kaydet: () -> Unit, onSifirla: () -> Unit) {
    @Suppress("UNUSED_EXPRESSION") durum.surum
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.Center, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        androidx.compose.foundation.layout.Box {
            var menu by remember { mutableStateOf(false) }
            FilterChip(selected = true, onClick = { menu = true }, label = { Text("Araç: ${ayar.arac.etiket} ▾") })
            androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                NotAraci.entries.forEach { a ->
                    androidx.compose.material3.DropdownMenuItem(text = { Text(a.etiket) }, onClick = { ayar.arac = a; menu = false })
                }
            }
        }
        listOf(NotAraci.KALEM, NotAraci.DOLMA, NotAraci.FOSFORLU, NotAraci.SILGI, NotAraci.KEMENT).forEach { a ->
            FilterChip(selected = ayar.arac == a, onClick = { ayar.arac = a }, label = { Text(a.etiket) })
        }
        NotAyari.RENKLER.forEach { r -> RenkNoktasi(r, ayar.renk == r) { ayar.renk = r; if (ayar.arac == NotAraci.SILGI || ayar.arac == NotAraci.ALAN_SILGI || ayar.arac == NotAraci.KEMENT || ayar.arac == NotAraci.LAZER) ayar.arac = NotAraci.KALEM } }
        androidx.compose.material3.Slider(
            value = ayar.kalinlik, onValueChange = { ayar.kalinlik = it }, valueRange = NotAyari.EN_INCE..NotAyari.EN_KALIN,
            modifier = Modifier.width(140.dp),
        )
        if (ayar.secim.isNotEmpty()) TextButton(onClick = {
            durum.sil(ayar.secimSayfa, ayar.secim); ayar.secimiTemizle(); kaydet()
        }) { Text("Seçiliyi sil") }
        TextButton(onClick = { durum.geriAl(); ayar.secimiTemizle(); kaydet() }, enabled = durum.geriAlinabilir) { Text("Geri al") }
        TextButton(onClick = { durum.yinele(); ayar.secimiTemizle(); kaydet() }, enabled = durum.yinelenebilir) { Text("Yinele") }
        TextButton(onClick = onSifirla, enabled = !durum.bos) { Text("Notları sil") }
    }
}
