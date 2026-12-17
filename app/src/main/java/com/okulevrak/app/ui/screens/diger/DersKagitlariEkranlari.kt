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
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.NoteAdd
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

/**
 * Üzerine not alınabilen bir kâğıdın kaynağı: gömülü hazırlık kâğıtları da, hazır planın (9–12. sınıf) kâğıtları da
 * bu arayüzle açılır. [kimlik] not dosyasının adında kullanılır; [ad] uzantısız görünen addır; [word] yoksa Word düğmesi çıkmaz.
 */
class KagitKaynagi(
    val baslik: String,
    val kimlik: String,
    val ad: (anahtar: Boolean) -> String,
    val pdf: suspend (anahtar: Boolean) -> File,
    val word: ((anahtar: Boolean) -> File)? = null,
    val surum: Int = 0,
    /** PDF'i olmayan boş not kâğıdı: tek beyaz sayfa, dışa aktarma ve PDF düğmeleri yok. */
    val bos: Boolean = false,
)

/** Derse özgü boş not kâğıdı (PDF'den bağımsız). Notları şubeye özel `bos-ogrenci.json` dosyasında tutulur. */
val BOS_SAYFA_KAGIDI = KagitKaynagi(
    baslik = "Boş sayfa", kimlik = "bos", ad = { "Boş sayfa" },
    pdf = { error("Boş sayfanın PDF'i yok") }, bos = true,
)

/** Bir ders kâğıdı: öğrenci kâğıdı ve cevap anahtarı; PDF görüntüleme, PDF/Word paylaşma, üzerine not. */
@Composable
fun DersKagidiEkrani(
    kod: String,
    kaynak: KagitKaynagi? = null,
    baslangicAnahtar: Boolean = false,
    onGeri: () -> Unit,
    tarih: java.time.LocalDate? = null,
    dersNo: Int? = null,
    onHizli: (HizliGecis) -> Unit = {},
    /** PDF ekranından PDF'ten bağımsız boş not sayfasına geçiş (null: düğme yok). */
    onBosSayfa: (() -> Unit)? = null,
) {
    val baglam = LocalContext.current
    val depo = com.okulevrak.app.ui.LocalDepo.current
    val gp by remember(tarih) { if (tarih != null) depo.gunProgrami(tarih) else kotlinx.coroutines.flow.flowOf(null) }
        .collectAsStateWithLifecycle(initialValue = null)
    val sinifDers = remember(gp, dersNo) { gp?.dersler?.firstOrNull { it.saat.no == dersNo }?.sinifDers }
    val notlar = remember { com.okulevrak.app.kagitnotu.KagitNotlari(File(baglam.filesDir, com.okulevrak.app.kagitnotu.KagitNotlari.KLASOR)) }
    val ayar = remember { NotAyari(baglam.getSharedPreferences("okulevrak", android.content.Context.MODE_PRIVATE)) }
    var sifirlaSor by remember { mutableStateOf(false) }
    // Metin kutusu / resim penceresi: (sayfa, x, y, var olan nesnenin sırası ya da -1)
    var metinHedef by remember { mutableStateOf<List<Float>?>(null) }
    var resimHedef by remember { mutableStateOf<List<Float>?>(null) }
    var resimSecici by remember { mutableStateOf<List<Float>?>(null) }
    var resimSecenek by remember { mutableStateOf(false) }
    var soruHedef by remember { mutableStateOf<List<Float>?>(null) }      // sayfa, x, y, w, h
    var acikCozum by remember { mutableStateOf<Int?>(null) }
    var cozumSilSor by remember { mutableStateOf(false) }
    val cozumZum = remember { YakinlastirmaDurumu() }
    val kapsam = rememberCoroutineScope()
    val k = remember(kod, kaynak) {
        kaynak ?: DersKagitlari.liste(baglam).firstOrNull { it.kod == kod }?.let { ky ->
            KagitKaynagi(
                baslik = ky.baslik, kimlik = kod,
                ad = { a -> if (a) ky.anahtar else ky.ogrenci },
                pdf = { a -> DersKagitlari.cikar(baglam, if (a) ky.anahtar else ky.ogrenci, "pdf") },
                word = { a -> DersKagitlari.cikar(baglam, if (a) ky.anahtar else ky.ogrenci, "docx") },
            )
        }
    }
    var anahtar by rememberSaveable { mutableStateOf(baslangicAnahtar) }
    val zum = remember { YakinlastirmaDurumu() }
    val tahta = com.okulevrak.app.ui.LocalTahtaModu.current
    TahtaModuEtkisi(tahta.value)
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { tahta.value = false } }
    androidx.activity.compose.BackHandler(tahta.value && acikCozum == null) { tahta.value = false }
    val konumlar = remember { HashMap<Int, Float>() }              // sayfa anahtarı → içerikte üst konum (px)
    var girisSayisi by remember { mutableStateOf(0) }
    var kucukAcik by remember { mutableStateOf(false) }
    var bekleyenKaydir by remember { mutableStateOf<Int?>(null) }
    var bosSil by remember { mutableStateOf<Int?>(null) }
    val dolgu = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
    var sayfaListesi by remember { mutableStateOf<List<SayfaGirisi>>(emptyList()) }
    val gecerliGiris = remember {
        androidx.compose.runtime.derivedStateOf {
            // Geçerli sayfa: görünümün ortasındaki sayfa
            val orta = (-zum.kayma.y + zum.gorunum.height / 2f) / zum.olcek
            sayfaListesi.indices.lastOrNull { (konumlar[sayfaListesi[it].anahtar] ?: 0f) <= orta } ?: 0
        }
    }
    val snackbar = remember { SnackbarHostState() }
    EkranIskeleti(
        baslik = k?.baslik ?: "Ders kâğıdı",
        geri = onGeri,
        snackbar = snackbar,
        ustCubuk = !tahta.value,
        eylemler = {
            if (k != null) {
                val ad = k.ad(anahtar)
                if (onBosSayfa != null && !k.bos) IconButton(onClick = onBosSayfa) { Icon(Icons.Outlined.NoteAdd, contentDescription = "Boş sayfa aç") }
                if (sinifDers != null) IconButton(onClick = { tahta.value = true }) { Icon(Icons.Outlined.Fullscreen, contentDescription = "Tahta modu") }
                IconButton(onClick = { kapsam.launch { zum.fling?.cancel(); zum.olcegeGit(if (zum.olcek > 1.05f) 1f else 2f) } }) {
                    Icon(if (zum.olcek > 1.05f) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn, contentDescription = if (zum.olcek > 1.05f) "Sığdır" else "Yakınlaştır")
                }
                if (sinifDers != null && !k.bos) IconButton(onClick = {
                    kapsam.launch {
                        runCatching {
                            val kimlik = "${k.kimlik}-${if (anahtar) "cevap" else "ogrenci"}"
                            val d = notlar.yukle(sinifDers.yilId, sinifDers.id, kimlik)
                            if (d.bos) { snackbar.showSnackbar("Bu kâğıtta henüz not yok"); return@runCatching }
                            val sube = sinifDers.sinifAd.filter { it.isLetterOrDigit() }
                            withContext(Dispatchers.IO) {
                                val f = k.pdf(anahtar)
                                val sf = Tutanaklar.pdfSayfalari(f, genislik = 1600)
                                BelgeKaydedici.paylas(baglam, "$ad-$sube-notlu.pdf", BelgeKaydedici.PDF) { out -> com.okulevrak.app.kagitnotu.NotPdf.yaz(sf, d, out) }
                            }
                        }.onFailure { snackbar.showSnackbar("Notlu PDF hazırlanamadı") }
                    }
                }) { Icon(Icons.Outlined.Draw, contentDescription = "Notlu PDF paylaş") }
                if (!k.bos) IconButton(onClick = {
                    kapsam.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                val f = k.pdf(anahtar)
                                BelgeKaydedici.paylas(baglam, ad + ".pdf", BelgeKaydedici.PDF) { out -> f.inputStream().use { it.copyTo(out) } }
                            }
                        }.onFailure { snackbar.showSnackbar("Paylaşılamadı") }
                    }
                }) { Icon(Icons.Outlined.PictureAsPdf, contentDescription = "PDF paylaş") }
                val word = k.word
                if (word != null && !k.bos) IconButton(onClick = {
                    kapsam.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                val f = word(anahtar)
                                BelgeKaydedici.paylas(baglam, ad + ".docx", BelgeKaydedici.DOCX) { out -> f.inputStream().use { it.copyTo(out) } }
                            }
                        }.onFailure { snackbar.showSnackbar("Paylaşılamadı") }
                    }
                }) { Icon(Icons.Outlined.Share, contentDescription = "Word paylaş") }
            }
        },
    ) { ic ->
        if (k == null) return@EkranIskeleti
        val ad = k.ad(anahtar)
        val sayfalar by produceState<List<ImageBitmap>?>(null, ad, k.surum) {
            value = withContext(Dispatchers.IO) {
                if (k.bos) return@withContext listOf(android.graphics.Bitmap.createBitmap(1240, 1754, android.graphics.Bitmap.Config.ARGB_8888)
                    .apply { eraseColor(android.graphics.Color.WHITE) }.asImageBitmap())
                runCatching {
                    val f = k.pdf(anahtar)
                    val say = runCatching { android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { pfd -> android.graphics.pdf.PdfRenderer(pfd).use { it.pageCount } } }.getOrDefault(1)
                    Tutanaklar.pdfSayfalari(f, genislik = if (say <= 4) 2200 else 1600).map { it.asImageBitmap() }
                }.getOrDefault(emptyList())
            }
        }
        val kagitKimligi = "${k.kimlik}-${if (anahtar) "cevap" else "ogrenci"}"
        val durum = remember(sinifDers?.id, kagitKimligi) {
            sinifDers?.let { notlar.yukle(it.yilId, it.id, kagitKimligi) } ?: com.okulevrak.app.kagitnotu.NotDurumu()
        }
        val kaydet = { sinifDers?.let { notlar.kaydet(it.yilId, it.id, kagitKimligi, durum) }; Unit }
        Column(Modifier.fillMaxSize().padding(ic)) {
            if (!tahta.value) Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (!k.bos) FilterChip(selected = !anahtar, onClick = { anahtar = false }, label = { Text("Öğrenci kâğıdı") })
                if (!k.bos) FilterChip(selected = anahtar, onClick = { anahtar = true }, label = { Text("Cevap anahtarı") })
                if (sinifDers != null) Text("Not: ${sinifDers.sinifAd}", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp))
            }
            if (sinifDers == null && !tahta.value) Text("Kâğıda not almak için dersi günlük plan ekranından açın (not şubeye özel saklanır).",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp))
        fun resimEkle(uri: android.net.Uri?) {
            val h = resimSecici; resimSecici = null
            if (uri != null && h != null) kapsam.launch {
                val r = withContext(Dispatchers.IO) { runCatching { resimHazirla(baglam, uri) }.getOrNull() }
                if (r == null) snackbar.showSnackbar("Resim eklenemedi")
                else {
                    val (veri, oran) = r
                    val gen = 0.4f
                    durum.nesneEkle(h[0].toInt(), com.okulevrak.app.kagitnotu.Nesne.Resim((h[1] - gen / 2).coerceIn(0f, 1f - gen), h[2].coerceAtLeast(0f), gen, oran, veri)); kaydet()
                }
            }
        }
        val resimAl = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { resimEkle(it) }
        var kameraDosyasi by remember { mutableStateOf<File?>(null) }
        val kameraAl = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.TakePicture()) { tamam ->
            val f = kameraDosyasi; kameraDosyasi = null
            if (tamam && f != null) resimEkle(androidx.core.content.FileProvider.getUriForFile(baglam, "${baglam.packageName}.dosyalar", f))
            else resimSecici = null
        }
        if (resimSecenek) androidx.compose.material3.AlertDialog(
            onDismissRequest = { resimSecenek = false; resimSecici = null },
            title = { Text("Resim ekle") },
            text = { Text("Resmi nereden alalım?") },
            confirmButton = {
                TextButton(onClick = {
                    resimSecenek = false
                    val f = File(File(baglam.cacheDir, "kamera").apply { mkdirs() }, "foto-${System.currentTimeMillis()}.jpg")
                    kameraDosyasi = f
                    runCatching { kameraAl.launch(androidx.core.content.FileProvider.getUriForFile(baglam, "${baglam.packageName}.dosyalar", f)) }
                        .onFailure { resimSecici = null; kapsam.launch { snackbar.showSnackbar("Kamera açılamadı") } }
                }) { Text("Kamera ile çek") }
            },
            dismissButton = { TextButton(onClick = { resimSecenek = false; resimAl.launch("image/*") }) { Text("Galeriden seç") } },
        )
        bosSil?.let { id ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { bosSil = null },
                title = { Text("Sayfa silinsin mi?") },
                text = { Text("Bu boş sayfa ve üzerindeki yazılar silinir. Kâğıdın kendi sayfaları silinemez.") },
                confirmButton = { TextButton(onClick = { durum.bosSayfaSil(id); kaydet(); bosSil = null }) { Text("Sil") } },
                dismissButton = { TextButton(onClick = { bosSil = null }) { Text("Vazgeç") } },
            )
        }
        soruHedef?.let { h ->
            var yon by remember(h) { mutableStateOf(0) }
            var alan by remember(h) { mutableStateOf(1.4f) }
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { soruHedef = null },
                title = { Text("Soru için çözüm alanı") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Alan nerede açılsın?", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = yon == 0, onClick = { yon = 0 }, label = { Text("Altına") })
                            FilterChip(selected = yon == 1, onClick = { yon = 1 }, label = { Text("Sağına") })
                        }
                        Text("Alan büyüklüğü", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = alan == 0.7f, onClick = { alan = 0.7f }, label = { Text("Yarım sayfa") })
                            FilterChip(selected = alan == 1.4f, onClick = { alan = 1.4f }, label = { Text("Tam sayfa") })
                            FilterChip(selected = alan == 2.8f, onClick = { alan = 2.8f }, label = { Text("İki sayfa") })
                        }
                    }
                },
                confirmButton = { TextButton(onClick = {
                    val c = com.okulevrak.app.kagitnotu.Cozum(durum.sonrakiCozumNo(), h[0].toInt(), h[1], h[2], h[3], h[4], yon, alan)
                    durum.cozumEkle(c); kaydet(); soruHedef = null; cozumZum.sifirla(); acikCozum = c.id
                }) { Text("Çözüm penceresini aç") } },
                dismissButton = { TextButton(onClick = { soruHedef = null }) { Text("Vazgeç") } },
            )
        }
        if (cozumSilSor) androidx.compose.material3.AlertDialog(
            onDismissRequest = { cozumSilSor = false },
            title = { Text("Çözüm silinsin mi?") },
            text = { Text("Bu sorunun çözümü ve üzerindeki yazılar silinir.") },
            confirmButton = { TextButton(onClick = {
                acikCozum?.let { durum.cozumSil(it) }; acikCozum = null; cozumSilSor = false; kaydet()
            }) { Text("Sil") } },
            dismissButton = { TextButton(onClick = { cozumSilSor = false }) { Text("Vazgeç") } },
        )
        metinHedef?.let { h ->
            val sf = h[0].toInt(); val sira = h[3].toInt()
            val var1 = durum.nesneler(sf).getOrNull(sira) as? com.okulevrak.app.kagitnotu.Nesne.Metin
            MetinPenceresi(var1, ayar.kalemRengi, ayar, onTamam = { m ->
                ayar.metinBicimiKaydet(m.boyut, m.kalin, m.egik, m.zemin)
                if (var1 != null) durum.nesneDegistir(sf, sira, var1.degisik(m.metin, m.boyut, m.renk, m.kalin, m.egik, m.zemin))
                else if (m.metin.isNotBlank()) durum.nesneEkle(sf, com.okulevrak.app.kagitnotu.Nesne.Metin(h[1], h[2], m.metin, m.boyut, m.renk, m.kalin, m.egik, m.zemin))
                kaydet(); metinHedef = null
            }, onSil = { if (var1 != null) { durum.nesneSil(sf, sira); kaydet() }; metinHedef = null },
                onCogalt = if (var1 == null) null else { m ->
                    ayar.metinBicimiKaydet(m.boyut, m.kalin, m.egik, m.zemin)
                    durum.nesneEkle(sf, com.okulevrak.app.kagitnotu.Nesne.Metin(var1.x + 0.03f, var1.y + 0.03f, m.metin, m.boyut, m.renk, m.kalin, m.egik, m.zemin, var1.genislik))
                    kaydet(); metinHedef = null
                }, onKapat = { metinHedef = null })
        }
        resimHedef?.let { h ->
            val sf = h[0].toInt(); val sira = h[3].toInt()
            val r = durum.nesneler(sf).getOrNull(sira) as? com.okulevrak.app.kagitnotu.Nesne.Resim
            if (r == null) resimHedef = null else androidx.compose.material3.AlertDialog(
                onDismissRequest = { resimHedef = null },
                title = { Text("Resim") },
                text = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { durum.nesneDegistir(sf, sira, r.boyutlu(r.genislik * 0.85f)); kaydet(); resimHedef = null }) { Text("Küçült") }
                        TextButton(onClick = { durum.nesneDegistir(sf, sira, r.boyutlu(r.genislik * 1.2f)); kaydet(); resimHedef = null }) { Text("Büyüt") }
                        TextButton(onClick = { durum.nesneSil(sf, sira); kaydet(); resimHedef = null }) { Text("Sil") }
                    }
                },
                confirmButton = { TextButton(onClick = { resimHedef = null }) { Text("Tamam") } },
            )
        }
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
            Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
                val s = sayfalar
                when {
                    s == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    s.isEmpty() -> BosDurum("Belge açılamadı", "Paylaş düğmesiyle başka bir uygulamada açmayı deneyin.")
                    else -> {
                        val acik = acikCozum?.let { durum.cozum(it) }
                        if (acik != null && sinifDers != null) {
                            androidx.activity.compose.BackHandler { acikCozum = null }
                            CozumPenceresi(acik, s[acik.sayfa.coerceIn(0, s.lastIndex)], ayar, kaydet, cozumZum,
                                onKapat = { acikCozum = null }, onSil = { cozumSilSor = true })
                        } else {
                            YakinlastirmaKutusu(zum, Modifier.fillMaxSize()) {
                                @Suppress("UNUSED_EXPRESSION") durum.surum
                                val girisler = buildList {
                                    s.indices.forEach { i -> add(SayfaGirisi(i, null)); durum.bosSayfalar(i).forEach { add(SayfaGirisi(i, it.id)) } }
                                }
                                androidx.compose.runtime.SideEffect { sayfaListesi = girisler; girisSayisi = girisler.size }
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    girisler.forEach { g ->
                                        val i = g.pdf
                                        Box(Modifier.fillMaxWidth().shadow(2.dp).background(Color.White)
                                            .then(if (g.bosId != null) Modifier.aspectRatio(595f / 842f) else Modifier)
                                            .androidx_konum { konumlar[g.anahtar] = it }) {
                                            if (g.bosId == null) Image(s[i], "Sayfa ${i + 1}", contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth())
                                            if (sinifDers != null) {
                                                NotKatmani(g.anahtar, durum, ayar, onDegisti = kaydet, modifier = Modifier.matchParentSize(),
                                                    onMetin = { sf, x, y, sira -> metinHedef = listOf(sf.toFloat(), x, y, sira.toFloat()) },
                                                    onResim = { sf, x, y, sira ->
                                                        if (sira >= 0) resimHedef = listOf(sf.toFloat(), x, y, sira.toFloat())
                                                        else { resimSecici = listOf(sf.toFloat(), x, y); resimSecenek = true }
                                                    },
                                                    onSoru = { sf, x, y, w, h -> if (g.bosId == null) soruHedef = listOf(sf.toFloat(), x, y, w, h) })
                                                if (g.bosId == null) androidx.compose.foundation.layout.BoxWithConstraints(Modifier.matchParentSize()) {
                                                    durum.cozumler(i).forEach { c ->
                                                        androidx.compose.material3.Surface(
                                                            onClick = { acikCozum = c.id; cozumZum.sifirla() },
                                                            shape = RoundedCornerShape(10.dp), color = Color(0xFFEF6C00),
                                                            modifier = Modifier.offset(maxWidth * (c.x + c.w) - 84.dp, maxWidth * c.y - 14.dp),
                                                        ) { Text("Çözüm ▸", color = Color.White, style = MaterialTheme.typography.labelLarge,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
                                                    }
                                                } else Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                                                    androidx.compose.material3.Surface(onClick = { bosSil = g.bosId }, shape = RoundedCornerShape(10.dp),
                                                        color = Color(0xCC444444)) { Text("Sayfayı sil", color = Color.White, style = MaterialTheme.typography.labelLarge,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            androidx.compose.runtime.LaunchedEffect(bekleyenKaydir, girisSayisi) {
                                val hedef = bekleyenKaydir ?: return@LaunchedEffect
                                kotlinx.coroutines.delay(150)
                                konumlar[hedef]?.let { zum.ustuneGit(it - dolgu); bekleyenKaydir = null }
                            }
                        }
                    }
                }
                if (s != null && s.isNotEmpty() && zum.olcek > 1.02f) Text("%${(zum.olcek * 100).toInt()}", style = MaterialTheme.typography.labelMedium,
                    color = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                        .background(Color(0x99000000), androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp))
                if (sinifDers != null) NotCubugu(ayar, acikCozum?.let { durum.cozum(it)?.durum } ?: durum, kaydet, onSifirla = { sifirlaSor = true },
                    onResimEkle = {
                        sayfaListesi.getOrNull(gecerliGiris.value)?.let { g -> resimSecici = listOf(g.anahtar.toFloat(), 0.5f, 0.08f); resimSecenek = true }
                    },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
                if (tahta.value && s != null && s.isNotEmpty() && acikCozum == null) {
                    val gidis: (Int) -> Unit = { idx ->
                        sayfaListesi.getOrNull(idx)?.let { g -> konumlar[g.anahtar]?.let { y -> kapsam.launch { zum.fling?.cancel(); zum.ustuneGit(y - dolgu) } } }
                    }
                    androidx.compose.foundation.layout.Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (kucukAcik) KucukResimSeridi(sayfaListesi, s, durum, gecerliGiris.value, onGit = gidis, modifier = Modifier.padding(horizontal = 16.dp))
                        TahtaCubugu(
                            gecerli = gecerliGiris.value, toplam = girisSayisi,
                            onOnceki = { gidis(gecerliGiris.value - 1) }, onSonraki = { gidis(gecerliGiris.value + 1) },
                            kucukAcik = kucukAcik, onKucuk = { kucukAcik = !kucukAcik },
                            onSayfaEkle = {
                                val gec = sayfaListesi.getOrNull(gecerliGiris.value)
                                if (gec != null) { val bs = durum.bosSayfaEkle(gec.pdf); kaydet(); bekleyenKaydir = com.okulevrak.app.kagitnotu.ANAHTAR_TABAN + bs.id }
                            },
                            anahtar = anahtar, onAnahtar = { anahtar = !anahtar }, sube = sinifDers?.sinifAd,
                            onHizli = if (sinifDers != null) onHizli else null, onCikis = { tahta.value = false },
                        )
                    }
                }
            }
            if (sinifDers != null && !tahta.value) HizliGecisCubugu(onHizli)
            if (!tahta.value && !k.bos) TextButton(onClick = {
                kapsam.launch {
                    runCatching {
                        val kopya = withContext(Dispatchers.IO) {
                            val f = k.pdf(anahtar)
                            File(baglam.cacheDir, "paylasim").apply { mkdirs() }.let { File(it, "$ad.pdf") }.also { f.copyTo(it, overwrite = true) }
                        }
                        val uri = FileProvider.getUriForFile(baglam, "${baglam.packageName}.dosyalar", kopya)
                        if (!BelgeKaydedici.ac(baglam, uri, BelgeKaydedici.PDF)) snackbar.showSnackbar("Açacak uygulama bulunamadı")
                    }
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

/** Seçilen resmi en çok 1280 piksele indirip JPEG'e çevirir; (bayt, yükseklik/genişlik) döner. */
private fun resimHazirla(baglam: android.content.Context, uri: android.net.Uri): Pair<ByteArray, Float> {
    val sinir = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    baglam.contentResolver.openInputStream(uri)!!.use { android.graphics.BitmapFactory.decodeStream(it, null, sinir) }
    var ornek = 1
    while (maxOf(sinir.outWidth, sinir.outHeight) / ornek > 2560) ornek *= 2
    val b = baglam.contentResolver.openInputStream(uri)!!.use {
        android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = ornek })
    }!!
    val k = minOf(1f, 1280f / maxOf(b.width, b.height))
    val kucuk = if (k < 1f) android.graphics.Bitmap.createScaledBitmap(b, (b.width * k).toInt(), (b.height * k).toInt(), true) else b
    val zemin = android.graphics.Bitmap.createBitmap(kucuk.width, kucuk.height, android.graphics.Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(zemin).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(kucuk, 0f, 0f, null) }
    val cikis = java.io.ByteArrayOutputStream()
    zemin.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, cikis)
    return cikis.toByteArray() to kucuk.height.toFloat() / kucuk.width
}

/** Metin kutusu ayarları (pencerenin sonucu). */
private class MetinAyarlari(val metin: String, val boyut: Float, val renk: Int, val kalin: Boolean, val egik: Boolean, val zemin: Int)

private val MATEMATIK_SIMGELERI = listOf("²", "³", "ⁿ", "½", "√", "π", "±", "×", "÷", "≤", "≥", "≠", "≈", "∞", "°", "∠", "△", "⊥", "∥",
    "∈", "∪", "∩", "∅", "ℝ", "ℤ", "ℕ", "Δ", "α", "β", "θ", "→", "⇒", "⇔", "∑", "∫", "₁", "₂", "|", "′")
private val ZEMINLER = listOf(0, 0xFFFFF59D.toInt(), 0xFFBBDEFB.toInt(), 0xFFC8E6C9.toInt(), 0xFFF8BBD0.toInt())

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MetinPenceresi(
    var1: com.okulevrak.app.kagitnotu.Nesne.Metin?, varsayilanRenk: Int, ayar: NotAyari,
    onTamam: (MetinAyarlari) -> Unit, onSil: () -> Unit, onCogalt: ((MetinAyarlari) -> Unit)?, onKapat: () -> Unit,
) {
    var deger by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(var1?.metin ?: "", androidx.compose.ui.text.TextRange((var1?.metin ?: "").length))) }
    var boyut by remember { mutableStateOf(var1?.boyut ?: ayar.metinBoyut) }
    var renk by remember { mutableStateOf(var1?.renk ?: varsayilanRenk) }
    var kalin by remember { mutableStateOf(var1?.kalin ?: ayar.metinKalin) }
    var egik by remember { mutableStateOf(var1?.egik ?: ayar.metinEgik) }
    var zemin by remember { mutableStateOf(var1?.zemin ?: ayar.metinZemin) }
    fun ayarlar() = MetinAyarlari(deger.text, boyut, renk, kalin, egik, zemin)
    fun ekle(t: String) {
        val sel = deger.selection
        val yeni = deger.text.replaceRange(sel.min, sel.max, t)
        deger = androidx.compose.ui.text.input.TextFieldValue(yeni, androidx.compose.ui.text.TextRange(sel.min + t.length))
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(if (var1 == null) "Metin kutusu" else "Metni düzenle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(deger, { deger = it }, modifier = Modifier.fillMaxWidth(), minLines = 3,
                    label = { Text("Yazı") })
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    MATEMATIK_SIMGELERI.forEach { t ->
                        androidx.compose.material3.OutlinedButton(onClick = { ekle(t) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.width(44.dp)) { Text(t) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("S" to 0.02f, "M" to 0.028f, "L" to 0.04f, "XL" to 0.06f).forEach { (ad, b) ->
                        FilterChip(selected = kotlin.math.abs(boyut - b) < 0.002f, onClick = { boyut = b }, label = { Text(ad) })
                    }
                }
                androidx.compose.material3.Slider(boyut, { boyut = it }, valueRange = 0.012f..0.09f)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = kalin, onClick = { kalin = !kalin }, label = { Text("Kalın", fontWeight = FontWeight.Bold) })
                    FilterChip(selected = egik, onClick = { egik = !egik }, label = { Text("İtalik", fontStyle = androidx.compose.ui.text.font.FontStyle.Italic) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NotAyari.RENKLER.forEach { r -> RenkNoktasi(r, renk == r) { renk = r } }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Zemin", Modifier.padding(end = 8.dp), style = MaterialTheme.typography.labelLarge)
                    ZEMINLER.forEach { z ->
                        Box(Modifier.padding(4.dp).size(30.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .background(if (z == 0) Color.White else Color(z))
                            .border(if (zemin == z) 3.dp else 1.dp, if (zemin == z) Color(0xFFFF9800) else Color.Gray, androidx.compose.foundation.shape.CircleShape)
                            .clickable { zemin = z }, contentAlignment = Alignment.Center) { if (z == 0) Text("∅", style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Text("İpucu: kutunun sağ kenarındaki turuncu noktayı sürükleyerek yazıyı alt satıra kaydırabilirsiniz.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { onTamam(ayarlar()) }) { Text("Tamam") } },
        dismissButton = {
            Row {
                if (var1 != null) TextButton(onClick = onSil) { Text("Sil") }
                if (onCogalt != null) TextButton(onClick = { onCogalt(ayarlar()) }) { Text("Çoğalt") }
                TextButton(onClick = onKapat) { Text("Vazgeç") }
            }
        },
    )
}

/** Yerleşimden sonra düzenin üst konumunu (içerik piksel, üst dolgusuz) bildirir. */
private fun Modifier.androidx_konum(bildir: (Float) -> Unit): Modifier =
    this.onGloballyPositioned { bildir(it.positionInParent().y) }
