package com.okulevrak.app.ui.screens.diger

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.belge.BelgeKaydedici
import com.okulevrak.app.data.db.OkulEvrakDatabase
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.yedek.Yedekleme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime

private const val SON_YEDEK = "yedek.son"

/** Bütün verilerin tek dosyaya yedeklenmesi ve geri yüklenmesi. */
@Composable
fun YedekEkrani(onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val son by remember { depo.db.ayarDao().izle(SON_YEDEK) }.collectAsStateWithLifecycle(initialValue = null)
    var calisiyor by remember { mutableStateOf(false) }
    var onay by remember { mutableStateOf<Pair<Uri, Yedekleme.Bilgi>?>(null) }

    suspend fun kaydedildi() {
        depo.db.ayarDao().kaydet(Ayar(SON_YEDEK, LocalDateTime.now().withNano(0).toString()))
    }
    val dosyaSec = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) kapsam.launch {
            runCatching { withContext(Dispatchers.IO) { BelgeKaydedici.adrese(baglam, uri) { Yedekleme.disa(baglam, depo.db, it) } } }
                .onSuccess { kaydedildi(); snackbar.showSnackbar("Yedek kaydedildi") }
                .onFailure { snackbar.showSnackbar("Yedek alınamadı: ${it.message}") }
        }
    }
    val yedekSec = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) kapsam.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    baglam.contentResolver.openInputStream(uri)!!.use {
                        Yedekleme.ac(it, File(baglam.cacheDir, "yedek-kontrol"), OkulEvrakDatabase.SURUM)
                    }.also { File(baglam.cacheDir, "yedek-kontrol").deleteRecursively() }
                }
            }.onSuccess { onay = uri to it }.onFailure { snackbar.showSnackbar(it.message ?: "Yedek okunamadı") }
        }
    }

    EkranIskeleti(baslik = "Yedekleme", geri = onGeri, snackbar = snackbar) { ic ->
        Column(Modifier.fillMaxSize().padding(ic).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BilgiKarti {
                Text("Yedek al", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Program, planlar, düzenlediğiniz günlük planlar, nöbetler, kulüp kayıtları, tutanaklar ve ayarlar tek bir " +
                    ".zip dosyasına kaydedilir. Dosyayı Drive'a ya da bilgisayarınıza koyarsanız telefon değişse de verileriniz kaybolmaz.",
                    style = MaterialTheme.typography.bodyMedium)
                son?.let { Text("Son yedek: ${it.replace('T', ' ')}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Button(enabled = !calisiyor, onClick = {
                        val ad = Yedekleme.dosyaAdi()
                        if (Build.VERSION.SDK_INT < 29) { dosyaSec.launch(ad); return@Button }
                        calisiyor = true
                        kapsam.launch {
                            runCatching {
                                withContext(Dispatchers.IO) { BelgeKaydedici.indirilenlere(baglam, ad, "application/zip") { Yedekleme.disa(baglam, depo.db, it) } }
                            }.onSuccess { uri ->
                                kaydedildi()
                                val s = snackbar.showSnackbar("İndirilenler › OkulEvrak klasörüne kaydedildi", actionLabel = "Paylaş",
                                    duration = SnackbarDuration.Long)
                                if (s == SnackbarResult.ActionPerformed && uri != null) {
                                    withContext(Dispatchers.IO) {
                                        BelgeKaydedici.paylas(baglam, ad, "application/zip") { out ->
                                            baglam.contentResolver.openInputStream(uri)?.use { it.copyTo(out) }
                                        }
                                    }
                                }
                            }.onFailure { snackbar.showSnackbar("Yedek alınamadı: ${it.message}") }
                            calisiyor = false
                        }
                    }) { Text("Yedek al") }
                    OutlinedButton(enabled = !calisiyor, onClick = {
                        kapsam.launch {
                            runCatching {
                                withContext(Dispatchers.IO) { BelgeKaydedici.paylas(baglam, Yedekleme.dosyaAdi(), "application/zip") { Yedekleme.disa(baglam, depo.db, it) } }
                            }.onSuccess { kaydedildi() }.onFailure { snackbar.showSnackbar("Yedek alınamadı: ${it.message}") }
                        }
                    }) { Text("Drive'a / paylaş") }
                }
            }
            BilgiKarti {
                Text("Yedekten geri yükle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Daha önce aldığınız .zip yedeğini seçin. Telefondaki veriler yedektekilerle değiştirilir ve uygulama yeniden açılır.",
                    style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = { yedekSec.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    modifier = Modifier.padding(top = 4.dp)) { Text("Yedek dosyası seç") }
            }
            Text("Android'in kendi yedeklemesi açıksa uygulama verileri ayrıca Google hesabınıza da yedeklenir; " +
                "yine de ara sıra buradan yedek alıp Drive'a koymanız önerilir.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    onay?.let { (uri, bilgi) ->
        AlertDialog(
            onDismissRequest = { onay = null },
            title = { Text("Yedeği geri yükle") },
            text = {
                Text("Yedek tarihi: ${bilgi.tarih.replace('T', ' ')}\nUygulama sürümü: ${bilgi.uygulama}\nTutanak sayısı: ${bilgi.tutanakSayisi}\n\n" +
                    "Telefondaki bütün OkulEvrak verileri bu yedektekilerle değiştirilecek.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onay = null
                    kapsam.launch(Dispatchers.IO) {
                        runCatching {
                            baglam.contentResolver.openInputStream(uri)!!.use { Yedekleme.geriYukle(baglam.applicationContext, depo.db, it, OkulEvrakDatabase.SURUM) }
                        }.onFailure { withContext(Dispatchers.Main) { snackbar.showSnackbar("Geri yüklenemedi: ${it.message}") } }
                    }
                }) { Text("Geri yükle") }
            },
            dismissButton = { TextButton(onClick = { onay = null }) { Text("Vazgeç") } },
        )
    }
}
