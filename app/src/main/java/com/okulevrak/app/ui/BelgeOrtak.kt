package com.okulevrak.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.okulevrak.app.belge.Belge
import com.okulevrak.app.belge.BelgeKaydedici
import com.okulevrak.app.belge.DocxCizici
import com.okulevrak.app.belge.BelgeLogolari
import com.okulevrak.app.belge.TuvalCizici
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

/** Belgenin uygulama içi önizlemesi: indirilecek PDF'in aynı çizimi; yakınlaştırılabilir. */
@Composable
fun BelgeOnizleme(belge: Belge, yakin: Boolean, modifier: Modifier = Modifier) {
    val baglam = LocalContext.current
    val logoSurumu by BelgeLogolari.surum.collectAsState()
    val sayfalar by produceState<List<ImageBitmap>?>(null, belge, logoSurumu) {
        value = withContext(Dispatchers.Default) {
            TuvalCizici.sigdir(belge.logolu(baglam)).goruntuler(2.5f).map { it.asImageBitmap() }
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
        val s = sayfalar
        if (s == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@BoxWithConstraints
        }
        val genislik = if (yakin) maxWidth * 2 else maxWidth - 24.dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            s.forEachIndexed { n, sayfa ->
                Image(
                    bitmap = sayfa,
                    contentDescription = "Belge sayfası ${n + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.width(genislik).aspectRatio(TuvalCizici.GEN / TuvalCizici.YUK).shadow(2.dp).background(Color.White),
                )
            }
        }
    }
}

/** Başlıklı belgelere (plan, rapor, liste, tutanak) MEB ve okul logolarını ekler. */
fun Belge.logolu(baglam: android.content.Context): Belge =
    if (logolar != null || ogeler.none { it is com.okulevrak.app.belge.Oge.Baslik }) this else copy(logolar = BelgeLogolari.getir(baglam))

/** Belgeyi PDF/Word olarak İndirilenler'e kaydetme ve paylaşma. */
class BelgeIslemleri internal constructor(
    private val baglam: android.content.Context,
    private val kapsam: CoroutineScope,
    private val snackbar: SnackbarHostState,
    private val dosyaSec: (word: Boolean, ad: String, yaz: (OutputStream) -> Unit) -> Unit,
) {
    fun yazici(belge0: Belge, word: Boolean): (OutputStream) -> Unit = { out ->
        val belge = belge0.logolu(baglam)
        val cizici = TuvalCizici.sigdir(belge)
        if (word) DocxCizici(belge, cizici.yaziOlcegi).yaz(out) else cizici.pdf(out)
    }

    /** [ad] uzantısız dosya adıdır. */
    fun indir(belge: Belge, ad: String, word: Boolean) {
        val dosya = ad + if (word) ".docx" else ".pdf"
        val tur = if (word) BelgeKaydedici.DOCX else BelgeKaydedici.PDF
        val yaz = yazici(belge, word)
        kapsam.launch {
            runCatching { withContext(Dispatchers.IO) { BelgeKaydedici.indirilenlere(baglam, dosya, tur, yaz) } }
                .onSuccess { uri ->
                    if (uri == null) {
                        dosyaSec(word, dosya, yaz) // Android 9 ve öncesi: dosya seçici
                    } else {
                        val s = snackbar.showSnackbar("İndirilenler › OkulEvrak klasörüne kaydedildi", actionLabel = "Aç",
                            duration = SnackbarDuration.Long)
                        if (s == SnackbarResult.ActionPerformed && !BelgeKaydedici.ac(baglam, uri, tur)) {
                            snackbar.showSnackbar("Bu dosyayı açacak bir uygulama bulunamadı")
                        }
                    }
                }
                .onFailure { snackbar.showSnackbar("Kaydedilemedi: ${it.message}") }
        }
    }

    fun paylas(belge: Belge, ad: String, word: Boolean) {
        kapsam.launch {
            runCatching {
                val yaz = yazici(belge, word)
                withContext(Dispatchers.IO) {
                    BelgeKaydedici.paylas(baglam, ad + if (word) ".docx" else ".pdf", if (word) BelgeKaydedici.DOCX else BelgeKaydedici.PDF, yaz)
                }
            }.onFailure { snackbar.showSnackbar("Paylaşılamadı: ${it.message}") }
        }
    }
}

@Composable
fun rememberBelgeIslemleri(snackbar: SnackbarHostState): BelgeIslemleri {
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val bekleyen = remember { mutableStateOf<((OutputStream) -> Unit)?>(null) }
    val sonuc: (Uri?) -> Unit = { uri ->
        val yaz = bekleyen.value
        bekleyen.value = null
        if (uri != null && yaz != null) kapsam.launch {
            runCatching { withContext(Dispatchers.IO) { BelgeKaydedici.adrese(baglam, uri, yaz) } }
                .onSuccess { snackbar.showSnackbar("Kaydedildi") }
                .onFailure { snackbar.showSnackbar("Kaydedilemedi: ${it.message}") }
        }
    }
    val pdfSec = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BelgeKaydedici.PDF), sonuc)
    val docxSec = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BelgeKaydedici.DOCX), sonuc)
    return remember(snackbar) {
        BelgeIslemleri(baglam, kapsam, snackbar) { word, ad, yaz ->
            bekleyen.value = yaz
            (if (word) docxSec else pdfSec).launch(ad)
        }
    }
}

/** Üst çubuk için yakınlaştırma ve paylaşım düğmeleri. */
@Composable
fun BelgeEylemleri(yakin: Boolean, onYakin: (Boolean) -> Unit, onPaylas: (word: Boolean) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    IconButton(onClick = { onYakin(!yakin) }) {
        Icon(if (yakin) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn, contentDescription = if (yakin) "Uzaklaştır" else "Yakınlaştır")
    }
    Box {
        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.Share, contentDescription = "Paylaş") }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("PDF olarak paylaş") }, onClick = { menu = false; onPaylas(false) })
            DropdownMenuItem(text = { Text("Word olarak paylaş") }, onClick = { menu = false; onPaylas(true) })
        }
    }
}

/** Alttaki "PDF indir" ve "Word indir" düğmeleri. */
@Composable
fun IndirmeDugmeleri(onIndir: (word: Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { onIndir(false) }, modifier = Modifier.weight(1f)) { Text("PDF indir") }
        OutlinedButton(onClick = { onIndir(true) }, modifier = Modifier.weight(1f)) { Text("Word indir") }
    }
}
