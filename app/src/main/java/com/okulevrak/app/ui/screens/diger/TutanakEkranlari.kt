package com.okulevrak.app.ui.screens.diger

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.belge.BelgeKaydedici
import com.okulevrak.app.belge.Tutanaklar
import com.okulevrak.app.data.model.Belge
import com.okulevrak.app.data.model.BelgeTuru
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.OnayDialog
import com.okulevrak.app.ui.SecimAlani
import com.okulevrak.app.ui.TarihSecDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** Toplantı tutanakları: PDF ya da fotoğraf olarak yüklenir, türe göre listelenir. */
@Composable
fun TutanaklarEkrani(onGeri: () -> Unit, onAc: (Long) -> Unit) {
    val depo = LocalDepo.current
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val bugun = LocalDate.now(LocalZaman.current)
    val belgeler by remember { depo.db.belgeDao().belgeler() }.collectAsStateWithLifecycle(initialValue = emptyList())
    var filtre by rememberSaveable { mutableStateOf<String?>(null) }
    var yeni by remember { mutableStateOf<Pair<String, String>?>(null) } // kaydedilen dosya adı, görünen ad
    val snackbar = remember { SnackbarHostState() }
    val sec = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        kapsam.launch {
            runCatching { withContext(Dispatchers.IO) { Tutanaklar.kopyala(baglam, uri) to Tutanaklar.gorunenAd(baglam, uri) } }
                .onSuccess { yeni = it }
                .onFailure { snackbar.showSnackbar(it.message ?: "Dosya eklenemedi") }
        }
    }
    EkranIskeleti(
        baslik = "Toplantı tutanakları",
        geri = onGeri,
        snackbar = snackbar,
        fab = {
            ExtendedFloatingActionButton(onClick = { sec.launch(arrayOf("application/pdf", "image/*")) },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) }, text = { Text("Tutanak ekle") })
        },
    ) { ic ->
        Column(Modifier.fillMaxSize().padding(ic)) {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = filtre == null, onClick = { filtre = null }, label = { Text("Hepsi") }) }
                items(BelgeTuru.entries) { t ->
                    FilterChip(selected = filtre == t.name, onClick = { filtre = t.name }, label = { Text(Tutanaklar.TUR_ADLARI.getValue(t)) })
                }
            }
            val liste = belgeler.filter { filtre == null || it.tur.name == filtre }
            if (liste.isEmpty()) {
                BosDurum("Tutanak yok", "Zümre, şube ve öğretmenler kurulu tutanaklarını PDF ya da fotoğraf olarak ekleyin; uygulamanın içinde açılır.")
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(liste, key = { it.id }) { b ->
                        Card(Modifier.fillMaxWidth().clickable { onAc(b.id) }) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (Tutanaklar.pdfMi(b.dosyaAdi)) Icons.Outlined.PictureAsPdf else Icons.Outlined.Image,
                                    contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(b.baslik, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${Tutanaklar.TUR_ADLARI.getValue(b.tur)} · ${Bicim.tarih(b.tarih)}",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    yeni?.let { (dosya, ad) ->
        val baslik = Tutanaklar.baslikOnerisi(ad)
        TutanakBilgiDialog(
            ilk = Belge(tur = Tutanaklar.tahminiTur(baslik), baslik = baslik, tarih = bugun, dosyaAdi = dosya),
            onKaydet = { b -> kapsam.launch { depo.db.belgeDao().ekle(b) } },
            onVazgec = { Tutanaklar.dosya(baglam, dosya).delete() },
            onKapat = { yeni = null },
        )
    }
}

@Composable
private fun TutanakBilgiDialog(ilk: Belge, onKaydet: (Belge) -> Unit, onVazgec: () -> Unit, onKapat: () -> Unit) {
    var baslik by remember { mutableStateOf(ilk.baslik) }
    var tur by remember { mutableStateOf(ilk.tur) }
    var tarih by remember { mutableStateOf(ilk.tarih) }
    var tarihSec by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { onVazgec(); onKapat() },
        title = { Text("Tutanak bilgileri") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(baslik, { baslik = it }, label = { Text("Başlık") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SecimAlani("Tür", Tutanaklar.TUR_ADLARI.getValue(tur), BelgeTuru.entries.map { Tutanaklar.TUR_ADLARI.getValue(it) to it }, onSec = { tur = it })
                OutlinedButton(onClick = { tarihSec = true }, modifier = Modifier.fillMaxWidth()) { Text("Toplantı tarihi: ${Bicim.tarih(tarih)}") }
            }
        },
        confirmButton = {
            TextButton(enabled = baslik.isNotBlank(), onClick = { onKaydet(ilk.copy(baslik = baslik.trim(), tur = tur, tarih = tarih)); onKapat() }) {
                Text("Kaydet")
            }
        },
        dismissButton = { TextButton(onClick = { onVazgec(); onKapat() }) { Text("Vazgeç") } },
    )
    if (tarihSec) TarihSecDialog(tarih, { tarih = it }, { tarihSec = false })
}

/** Tutanağın uygulama içinde görüntülenmesi; paylaşma, başka uygulamada açma, düzenleme, silme. */
@Composable
fun TutanakEkrani(id: Long, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val b by remember(id) { depo.db.belgeDao().belge(id) }.collectAsStateWithLifecycle(initialValue = null)
    var yakin by rememberSaveable { mutableStateOf(false) }
    var duzenle by remember { mutableStateOf(false) }
    var sil by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val belge = b
    EkranIskeleti(
        baslik = belge?.baslik ?: "Tutanak",
        geri = onGeri,
        snackbar = snackbar,
        eylemler = {
            if (belge != null) {
                IconButton(onClick = { yakin = !yakin }) {
                    Icon(if (yakin) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn, contentDescription = if (yakin) "Uzaklaştır" else "Yakınlaştır")
                }
                IconButton(onClick = {
                    val f = Tutanaklar.dosya(baglam, belge.dosyaAdi)
                    kapsam.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                BelgeKaydedici.paylas(baglam, belge.baslik + "." + f.extension, Tutanaklar.mime(belge.dosyaAdi)) { out ->
                                    f.inputStream().use { it.copyTo(out) }
                                }
                            }
                        }.onFailure { snackbar.showSnackbar("Paylaşılamadı") }
                    }
                }) { Icon(Icons.Outlined.Share, contentDescription = "Paylaş") }
                IconButton(onClick = { duzenle = true }) { Icon(Icons.Outlined.Edit, contentDescription = "Bilgileri düzenle") }
                IconButton(onClick = { sil = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Sil") }
            }
        },
    ) { ic ->
        if (belge == null) return@EkranIskeleti
        val sayfalar by produceState<List<ImageBitmap>?>(null, belge.dosyaAdi) {
            value = withContext(Dispatchers.IO) {
                runCatching { Tutanaklar.sayfalar(baglam, belge.dosyaAdi).map { it.asImageBitmap() } }.getOrDefault(emptyList())
            }
        }
        Column(Modifier.fillMaxSize().padding(ic)) {
            Text("${Tutanaklar.TUR_ADLARI.getValue(belge.tur)} · ${Bicim.tarih(belge.tarih)}",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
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
                                Image(sayfa, "Sayfa ${i + 1}", contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.width(gen).shadow(2.dp).background(Color.White))
                            }
                        }
                    }
                }
            }
            TextButton(onClick = {
                val f = Tutanaklar.dosya(baglam, belge.dosyaAdi)
                val kopya = File(baglam.cacheDir, "paylasim").apply { mkdirs() }.let { File(it, belge.baslik + "." + f.extension) }
                f.copyTo(kopya, overwrite = true)
                val uri = FileProvider.getUriForFile(baglam, "${baglam.packageName}.dosyalar", kopya)
                if (!BelgeKaydedici.ac(baglam, uri, Tutanaklar.mime(belge.dosyaAdi))) kapsam.launch { snackbar.showSnackbar("Açacak uygulama bulunamadı") }
            }, modifier = Modifier.padding(8.dp)) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = null)
                Text("Başka uygulamada aç", Modifier.padding(start = 8.dp))
            }
        }
    }
    if (duzenle && belge != null) TutanakBilgiDialog(belge, onKaydet = { kapsam.launch { depo.db.belgeDao().guncelle(it) } }, onVazgec = {},
        onKapat = { duzenle = false })
    if (sil && belge != null) OnayDialog("Tutanağı sil", "“${belge.baslik}” silinecek.", onOnay = {
        kapsam.launch {
            depo.db.belgeDao().sil(belge.id)
            Tutanaklar.dosya(baglam, belge.dosyaAdi).delete()
            onGeri()
        }
    }, onKapat = { sil = false })
}
