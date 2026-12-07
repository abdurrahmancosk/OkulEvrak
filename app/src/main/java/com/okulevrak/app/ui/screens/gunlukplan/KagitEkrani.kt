package com.okulevrak.app.ui.screens.gunlukplan

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.okulevrak.app.belge.BelgeKaydedici
import com.okulevrak.app.belge.Tutanaklar
import com.okulevrak.app.belge.BelgeLogolari
import com.okulevrak.app.gunlukplan.CalismaKagitlari
import com.okulevrak.app.gunlukplan.KagitBasligi
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Hazır planın öğrenci kâğıdı ya da cevap anahtarı: uygulama içinde görüntülenir; paylaşılır, indirilir, yazdırmak için açılır. */
@Composable
fun KagitEkrani(dersId: String, tur: CalismaKagitlari.Tur, onGeri: () -> Unit) {
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var yakin by rememberSaveable { mutableStateOf(false) }
    val ad = CalismaKagitlari.gorunenAd(dersId, tur)
    val depo = LocalDepo.current
    val logoSurum by BelgeLogolari.surum.collectAsState()
    val dosya by produceState<File?>(null, dersId, tur, logoSurum) {
        value = withContext(Dispatchers.IO) {
            // Başlık (okul adı, logolar, öğretmen) telefondaki Profil'den; okunamazsa başlıksız kâğıt
            val baslik = runCatching { KagitBasligi.bilgi(baglam, depo) }.getOrNull()
            runCatching { CalismaKagitlari.dosya(baglam, dersId, tur, baslik) }.getOrNull()
        }
    }
    fun yaz(f: File) = { out: java.io.OutputStream -> f.inputStream().use { it.copyTo(out) }; Unit }
    EkranIskeleti(
        baslik = tur.ad,
        geri = onGeri,
        snackbar = snackbar,
        eylemler = {
            val f = dosya
            if (f != null) {
                IconButton(onClick = { yakin = !yakin }) {
                    Icon(if (yakin) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn, contentDescription = if (yakin) "Uzaklaştır" else "Yakınlaştır")
                }
                IconButton(onClick = {
                    kapsam.launch {
                        runCatching { withContext(Dispatchers.IO) { BelgeKaydedici.paylas(baglam, ad, "application/pdf", yaz(f)) } }
                            .onFailure { snackbar.showSnackbar("Paylaşılamadı") }
                    }
                }) { Icon(Icons.Outlined.Share, contentDescription = "Paylaş") }
                IconButton(onClick = {
                    kapsam.launch {
                        val uri = runCatching { withContext(Dispatchers.IO) { BelgeKaydedici.indirilenlere(baglam, ad, "application/pdf", yaz(f)) } }.getOrNull()
                        snackbar.showSnackbar(if (uri != null) "İndirilenler/OkulEvrak klasörüne kaydedildi" else "Kaydedilemedi; Paylaş ile kaydedin")
                    }
                }) { Icon(Icons.Outlined.Download, contentDescription = "İndir") }
            }
        },
    ) { ic ->
        val f = dosya
        val sayfalar by produceState<List<ImageBitmap>?>(null, f) {
            if (f != null) value = withContext(Dispatchers.IO) {
                runCatching { Tutanaklar.pdfSayfalari(f).map { it.asImageBitmap() } }.getOrDefault(emptyList())
            }
        }
        Column(Modifier.fillMaxSize().padding(ic)) {
            Text("$dersId · ${tur.ad}${if (tur == CalismaKagitlari.Tur.CEVAP) " (öğretmen içindir)" else ""}",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
                val s = sayfalar
                when {
                    s == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    s.isEmpty() -> BosDurum("Kâğıt açılamadı", "Paylaş düğmesiyle başka bir uygulamada açmayı deneyin.")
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
            Row(Modifier.padding(8.dp)) {
                TextButton(onClick = {
                    val k = dosya ?: return@TextButton
                    val kopya = File(baglam.cacheDir, "paylasim").apply { mkdirs() }.let { File(it, ad) }
                    k.copyTo(kopya, overwrite = true)
                    val uri = FileProvider.getUriForFile(baglam, "${baglam.packageName}.dosyalar", kopya)
                    if (!BelgeKaydedici.ac(baglam, uri, "application/pdf")) kapsam.launch { snackbar.showSnackbar("Açacak uygulama bulunamadı") }
                }) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null)
                    Text("Yazdırmak için başka uygulamada aç", Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
