package com.okulevrak.sozhakki.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.okulevrak.sozhakki.veri.Depo
import com.okulevrak.sozhakki.veri.Liste
import com.okulevrak.sozhakki.veri.ListeOkuyucu
import com.okulevrak.sozhakki.veri.Sinif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Okunan dosya: sınıf blokları ve önerilen adları. */
data class OkunanDosya(val dosyaAdi: String, val bloklar: List<ListeOkuyucu.Blok>, val oneriler: List<String?>)

@Composable
fun ListelerEkrani(depo: Depo, onGeri: () -> Unit) {
    val listeler by depo.listeler.collectAsState(initial = null)
    val siniflar by depo.siniflar.collectAsState(initial = emptyList())
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var okunan by remember { mutableStateOf<OkunanDosya?>(null) }
    var silinecek by remember { mutableStateOf<Liste?>(null) }

    val dosyaSec = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) kapsam.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val veri = baglam.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                    val ad = dosyaAdi(baglam, uri)
                    val bloklar = ListeOkuyucu.dosyadan(veri)
                    OkunanDosya(ad, bloklar, bloklar.map { depo.adOnerisi(it) })
                }
            }.onSuccess { okunan = it }
                .onFailure { snackbar.showSnackbar(it.message ?: "Dosya okunamadı") }
        }
    }

    okunan?.let { o ->
        AdlandirmaEkrani(o, onYukle = { adlar ->
            kapsam.launch {
                depo.listeEkle(o.dosyaAdi, o.bloklar.zip(adlar) { b, ad -> ad to b.ogrenciler })
                snackbar.showSnackbar("${o.bloklar.size} sınıf yüklendi")
            }
        }, onKapat = { okunan = null })
        return
    }

    Iskelet(
        "Öğrenci listeleri", onGeri = onGeri, snackbar = snackbar,
        fab = {
            ExtendedFloatingActionButton(
                onClick = { dosyaSec.launch(arrayOf("application/vnd.ms-excel", "application/octet-stream", "*/*")) },
                icon = { Icon(Icons.Outlined.UploadFile, null) },
                text = { Text("Liste yükle") },
            )
        },
    ) { ic ->
        val l = listeler ?: return@Iskelet
        if (l.isEmpty()) {
            BosDurum("Yüklenmiş liste yok",
                "e-Okul'dan indirdiğiniz .xls dosyasını \"Liste yükle\" ile seçin. Sınıflar kendiliğinden ayrılır; sınıf adı dosyada yoksa siz yazarsınız.",
                Modifier.padding(ic))
            return@Iskelet
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Yeni dönemde ya da yılda listeler değişince yeni dosyayı yükleyin, eskisini buradan silin.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(l, key = { it.id }) { liste -> ListeKarti(liste, siniflar.filter { it.listeId == liste.id }) { silinecek = liste } }
        }
    }

    silinecek?.let { s ->
        val sayi = siniflar.count { it.listeId == s.id }
        OnayDialog(
            "Liste silinsin mi?",
            "\"${s.dosyaAdi}\" listesindeki $sayi sınıf, öğrencileri ve bütün söz kayıtları silinecek. Bu işlem geri alınamaz.",
            "Sil",
            onOnay = { kapsam.launch { depo.listeSil(s.id) } },
            onKapat = { silinecek = null },
        )
    }
}

private fun dosyaAdi(baglam: android.content.Context, uri: Uri): String =
    runCatching {
        baglam.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: "e-Okul listesi"

@Composable
private fun ListeKarti(liste: Liste, siniflar: List<Sinif>, onSil: () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(liste.dosyaAdi, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Yüklenme: ${tarihSaat(liste.yuklenme)}", style = MaterialTheme.typography.bodySmall)
                Text(if (siniflar.isEmpty()) "Sınıf yok" else siniflar.joinToString(", ") { it.ad }, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onSil) { Icon(Icons.Outlined.Delete, "Listeyi sil") }
        }
    }
}

/** Yüklenen dosyadaki sınıflar: adı bulunamayanlara kullanıcı ad yazar. */
@Composable
fun AdlandirmaEkrani(o: OkunanDosya, onYukle: (List<String>) -> Unit, onKapat: () -> Unit) {
    val adlar = remember(o) { mutableStateListOf(*o.oneriler.map { it.orEmpty() }.toTypedArray()) }
    val bulunamayan = o.oneriler.count { it == null }
    BackHandler(onBack = onKapat)
    Iskelet(
        "${o.bloklar.size} sınıf bulundu", altBaslik = o.dosyaAdi, onGeri = onKapat,
        altCubuk = {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onKapat, modifier = Modifier.weight(1f)) { Text("Vazgeç") }
                Button(enabled = adlar.all { it.isNotBlank() }, onClick = { onYukle(adlar.map { it.trim() }); onKapat() },
                    modifier = Modifier.weight(1f)) { Text("Yükle") }
            }
        },
    ) { ic ->
        Column(
            Modifier.fillMaxSize().padding(ic).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                if (bulunamayan > 0) "Dosyada sınıf adı yazmıyor. Öğrencilere bakarak her sınıfın adını yazın (ör. 10A)."
                else "Sınıf adlarını kontrol edin, gerekirse değiştirin.",
                style = MaterialTheme.typography.bodyMedium,
            )
            o.bloklar.forEachIndexed { i, b ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${i + 1}. sınıf: ${b.ogrenciler.size} öğrenci", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(b.ogrenciler.take(3).joinToString("\n") { "${it.okulNo}  ${adYaz(it.adSoyad)}" } + if (b.ogrenciler.size > 3) "\n…" else "",
                            style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            adlar[i], { adlar[i] = it },
                            label = { Text(if (o.oneriler[i] != null) "Sınıf adı (önerilen)" else "Sınıf adı") },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
