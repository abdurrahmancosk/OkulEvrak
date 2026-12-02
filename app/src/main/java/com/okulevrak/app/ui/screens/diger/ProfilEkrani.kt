package com.okulevrak.app.ui.screens.diger

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.okulevrak.app.belge.AdBicimi
import com.okulevrak.app.belge.BelgeLogolari
import com.okulevrak.app.ui.BilgiKarti
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.model.Profil
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.SecimAlani
import kotlinx.coroutines.launch

val OkulTuru.etiket: String
    get() = when (this) {
        OkulTuru.ANADOLU -> "Anadolu Lisesi"
        OkulTuru.FEN -> "Fen Lisesi"
        OkulTuru.SOSYAL_BILIMLER -> "Sosyal Bilimler Lisesi"
    }

@Composable
fun ProfilEkrani(onGeri: () -> Unit) {
    val dao = LocalDepo.current.db.profilDao()
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var yuklendi by rememberSaveable { mutableStateOf(false) }
    var okulAdi by rememberSaveable { mutableStateOf("") }
    var okulTuru by rememberSaveable { mutableStateOf(OkulTuru.ANADOLU) }
    var mudur by rememberSaveable { mutableStateOf("") }
    var ogretmen by rememberSaveable { mutableStateOf("") }
    var brans by rememberSaveable { mutableStateOf("Matematik") }

    LaunchedEffect(Unit) {
        if (!yuklendi) {
            dao.getir()?.let {
                okulAdi = it.okulAdi; okulTuru = it.okulTuru; mudur = it.mudur; ogretmen = it.ogretmen; brans = it.brans
            }
            yuklendi = true
        }
    }

    EkranIskeleti(baslik = "Profil", geri = onGeri, snackbar = snackbar) { ic ->
        Column(
            Modifier.fillMaxSize().padding(ic).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Bu bilgiler günlük plan, kulüp raporu gibi belgelerin başlık ve imza alanlarında kullanılır.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(okulAdi, { okulAdi = it }, label = { Text("Okul adı") }, modifier = Modifier.fillMaxWidth())
            SecimAlani(
                etiket = "Okul türü",
                secili = okulTuru.etiket,
                secenekler = OkulTuru.entries.map { it.etiket to it },
                onSec = { okulTuru = it },
            )
            if (okulTuru == OkulTuru.SOSYAL_BILIMLER) {
                Text("Sosyal Bilimler Liseleri için ayrı yıllık plan yayımlanmadığından Anadolu Lisesi planları kullanılır.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(mudur, { mudur = it }, label = { Text("Okul müdürü") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(ogretmen, { ogretmen = it }, label = { Text("Öğretmen adı soyadı") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(brans, { brans = it }, label = { Text("Branş") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    kapsam.launch {
                        // Resmî yazım: "Ad SOYAD"
                        mudur = AdBicimi.duzelt(mudur); ogretmen = AdBicimi.duzelt(ogretmen)
                        dao.kaydet(Profil(okulAdi = okulAdi.trim(), okulTuru = okulTuru, mudur = mudur,
                            ogretmen = ogretmen, brans = brans.trim()))
                        snackbar.showSnackbar("Kaydedildi")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Kaydet") }
            LogoKarti(snackbar)
        }
    }
}

/** Belge başlıklarının solundaki MEB ve sağındaki okul logosu. */
@Composable
private fun LogoKarti(snackbar: SnackbarHostState) {
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val surum by BelgeLogolari.surum.collectAsState()
    var secilen by remember { mutableStateOf(BelgeLogolari.Taraf.MEB) }
    val resimSec = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) kapsam.launch {
            runCatching {
                withContext(Dispatchers.IO) { baglam.contentResolver.openInputStream(uri)!!.use { BelgeLogolari.kaydet(baglam, secilen, it) } }
            }.onSuccess { snackbar.showSnackbar("Logo kaydedildi") }.onFailure { snackbar.showSnackbar("Resim okunamadı") }
        }
    }
    BilgiKarti {
        Text("Belge logoları", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Günlük plan, kulüp planı, raporlar, öğrenci listesi ve tutanakların başlığında solda MEB, sağda okul logosu yer alır.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BelgeLogolari.Taraf.entries.forEach { t ->
            val logo = remember(surum, t) { BelgeLogolari.oku(baglam, t) }
            val resim = remember(logo) { logo?.let { BitmapFactory.decodeByteArray(it.png, 0, it.png.size)?.asImageBitmap() } }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    if (resim != null) Image(resim, contentDescription = t.ad, modifier = Modifier.size(52.dp))
                    else Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(t.ad, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(start = 12.dp))
                TextButton(onClick = { secilen = t; resimSec.launch("image/*") }) { Text(if (resim == null) "Seç" else "Değiştir") }
                if (resim != null) TextButton(onClick = { BelgeLogolari.kaldir(baglam, t) }) { Text("Kaldır") }
            }
        }
    }
}
