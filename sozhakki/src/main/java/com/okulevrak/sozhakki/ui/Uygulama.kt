package com.okulevrak.sozhakki.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.okulevrak.sozhakki.veri.Depo
import com.okulevrak.sozhakki.veri.SinifOzeti
import com.okulevrak.sozhakki.veri.Yedek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SozHakkiUygulamasi(depo: Depo) {
    SozHakkiTema {
        val nav = rememberNavController()
        NavHost(nav, startDestination = "ana") {
            composable("ana") {
                AnaEkran(depo, onSinif = { nav.navigate("sinif/$it") }, onListeler = { nav.navigate("listeler") })
            }
            composable("sinif/{id}") { g ->
                val id = g.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                SinifEkrani(depo, id, onGeri = { nav.popBackStack() })
            }
            composable("listeler") { ListelerEkrani(depo, onGeri = { nav.popBackStack() }) }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------- ortak

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Iskelet(
    baslik: String,
    onGeri: (() -> Unit)? = null,
    snackbar: SnackbarHostState? = null,
    eylemler: @Composable () -> Unit = {},
    altCubuk: @Composable () -> Unit = {},
    altBaslik: String? = null,
    fab: @Composable () -> Unit = {},
    icerik: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(baslik, fontWeight = FontWeight.SemiBold)
                        if (altBaslik != null) Text(altBaslik, style = MaterialTheme.typography.bodySmall)
                    }
                },
                navigationIcon = {
                    if (onGeri != null) IconButton(onClick = onGeri) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Geri") }
                },
                actions = { eylemler() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
        bottomBar = altCubuk,
        floatingActionButton = fab,
        snackbarHost = { if (snackbar != null) SnackbarHost(snackbar) },
        content = icerik,
    )
}

@Composable
fun BosDurum(baslik: String, aciklama: String, modifier: Modifier = Modifier, dugme: @Composable () -> Unit = {}) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(baslik, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(aciklama, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            dugme()
        }
    }
}

@Composable
fun Rozet(metin: String, zemin: Color, yazi: Color) {
    Surface(shape = RoundedCornerShape(50), color = zemin) {
        Text(metin, Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold, color = yazi)
    }
}

@Composable
fun OnayDialog(baslik: String, metin: String, onayMetni: String, onOnay: () -> Unit, onKapat: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(baslik) },
        text = { Text(metin) },
        confirmButton = { TextButton(onClick = { onOnay(); onKapat() }) { Text(onayMetni) } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

private val TR = Locale.forLanguageTag("tr")
fun tarihSaat(t: Long): String = DateTimeFormatter.ofPattern("d MMMM yyyy EEEE, HH:mm", TR).format(Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()))
fun kisaTarih(t: Long): String = DateTimeFormatter.ofPattern("d MMM", TR).format(Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()))

/** "AYŞE NUR YILMAZ" → "Ayşe Nur YILMAZ": adlar okunaklı, soyadı büyük harfle. */
fun adYaz(adSoyad: String): String {
    val p = adSoyad.trim().split(Regex("\\s+"))
    if (p.size < 2) return adSoyad
    val adlar = p.dropLast(1).joinToString(" ") { s -> s.lowercase(TR).replaceFirstChar { it.titlecase(TR) } }
    return "$adlar ${p.last().uppercase(TR)}"
}

// ---------------------------------------------------------------------------------------------------------------- ana

@Composable
fun AnaEkran(depo: Depo, onSinif: (Long) -> Unit, onListeler: () -> Unit) {
    val siniflar by depo.sinifOzetleri.collectAsState(initial = null)
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var menu by remember { mutableStateOf(false) }
    var geriYuklenecek by remember { mutableStateOf<Uri?>(null) }

    val yedekAl = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) kapsam.launch {
            val sonuc = runCatching { yedekYaz(baglam, depo, uri) }
            snackbar.showSnackbar(if (sonuc.isSuccess) "Yedek kaydedildi" else "Yedek kaydedilemedi")
        }
    }
    val yedekSec = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> geriYuklenecek = uri }

    Iskelet(
        baslik = "Söz Hakkı",
        snackbar = snackbar,
        eylemler = {
            IconButton(onClick = onListeler) { Icon(Icons.Outlined.FolderOpen, "Listeler") }
            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Diğer") }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Öğrenci listeleri") }, onClick = { menu = false; onListeler() })
                DropdownMenuItem(text = { Text("Yedek al") }, onClick = { menu = false; yedekAl.launch("soz-hakki-yedek.json") })
                DropdownMenuItem(text = { Text("Yedekten geri yükle") }, onClick = { menu = false; yedekSec.launch(arrayOf("*/*")) })
            }
        },
    ) { ic ->
        val s = siniflar ?: return@Iskelet
        if (s.isEmpty()) {
            BosDurum("Henüz sınıf yok", "e-Okul'dan indirdiğiniz öğrenci listesini (.xls) yükleyin; sınıflar kendiliğinden ayrılır.",
                Modifier.padding(ic)) {
                Button(onClick = onListeler) { Text("Liste yükle") }
            }
            return@Iskelet
        }
        LazyVerticalGrid(
            GridCells.Adaptive(150.dp),
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(s, key = { it.sinif.id }) { SinifKarti(it) { onSinif(it.sinif.id) } }
        }
    }

    geriYuklenecek?.let { uri ->
        OnayDialog(
            "Yedekten geri yüklensin mi?",
            "Telefondaki bütün listeler ve söz kayıtları silinip yedektekilerle değiştirilecek.",
            "Geri yükle",
            onOnay = {
                kapsam.launch {
                    val sonuc = runCatching { yedekOku(baglam, depo, uri) }
                    snackbar.showSnackbar(sonuc.exceptionOrNull()?.let { it.message ?: "Yedek yüklenemedi" } ?: "Yedek geri yüklendi")
                }
            },
            onKapat = { geriYuklenecek = null },
        )
    }
}

private suspend fun yedekYaz(baglam: Context, depo: Depo, uri: Uri) = withContext(Dispatchers.IO) {
    val metin = Yedek.yaz(depo.db)
    baglam.contentResolver.openOutputStream(uri)!!.use { it.write(metin.toByteArray()) }
}

private suspend fun yedekOku(baglam: Context, depo: Depo, uri: Uri) = withContext(Dispatchers.IO) {
    val metin = baglam.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
    Yedek.oku(depo.db, metin)
}

@Composable
private fun SinifKarti(o: SinifOzeti, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(2.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(o.sinif.ad, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = cs.primary)
            Text("${o.ogrenciSayisi} öğrenci", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${o.sozSayisi} söz", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            if (o.bekleyenVar) Rozet("Sonuç bekliyor", cs.secondaryContainer, cs.onSecondaryContainer)
        }
    }
}
