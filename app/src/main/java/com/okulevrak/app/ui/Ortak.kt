package com.okulevrak.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.SinifDersAyrinti
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Tahta modu: alt gezinme çubuğu ve sistem çubukları gizlenir (kâğıt ekranı açar). */
val LocalTahtaModu = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableState<Boolean>> { androidx.compose.runtime.mutableStateOf(false) }
val LocalDepo = staticCompositionLocalOf<Depo> { error("Depo sağlanmadı") }

/** Uygulamanın kullandığı saat; testlerde sabit bir tarihe ayarlanabilir. */
val LocalZaman = staticCompositionLocalOf<Clock> { Clock.systemDefaultZone() }

/** Türkçe tarih/saat biçimleri. */
object Bicim {
    val TR: Locale = Locale.forLanguageTag("tr")
    private val uzun = DateTimeFormatter.ofPattern("d MMMM yyyy", TR)
    private val uzunGunlu = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", TR)
    private val kisa = DateTimeFormatter.ofPattern("d MMMM", TR)
    private val gunAdi = DateTimeFormatter.ofPattern("EEEE", TR)
    private val saat = DateTimeFormatter.ofPattern("HH:mm")

    fun tarih(t: LocalDate): String = t.format(uzun)
    fun tarihGunlu(t: LocalDate): String = t.format(uzunGunlu)
    fun gun(t: LocalDate): String = t.format(gunAdi).replaceFirstChar { it.titlecase(TR) }
    fun saat(t: LocalTime): String = t.format(saat)
    fun saatAraligi(a: LocalTime, b: LocalTime) = "${saat(a)}–${saat(b)}"

    /** "12 Ekim – 22 Kasım 2026" ya da "23 Kasım 2026 – devam ediyor". */
    fun aralik(bas: LocalDate, bit: LocalDate?): String = when {
        bit == null -> "${tarih(bas)} – devam ediyor"
        bas == bit -> tarih(bas)
        bas.year == bit.year && bas.month == bit.month -> "${bas.dayOfMonth}–${tarih(bit)}"
        bas.year == bit.year -> "${bas.format(kisa)} – ${tarih(bit)}"
        else -> "${tarih(bas)} – ${tarih(bit)}"
    }

    val GUN_KISA = listOf("Pzt", "Sal", "Çar", "Per", "Cum")
    val GUN_UZUN = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")

    fun saatOku(metin: String): LocalTime? = runCatching {
        val p = metin.trim().replace('.', ':').split(':')
        LocalTime.of(p[0].toInt(), p.getOrElse(1) { "0" }.toInt())
    }.getOrNull()
}

/** Alt gezinme çubuğunun içinde kullanılan ekran iskeleti (üst çubuk + içerik). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EkranIskeleti(
    baslik: String,
    geri: (() -> Unit)? = null,
    eylemler: @Composable RowScope.() -> Unit = {},
    snackbar: SnackbarHostState? = null,
    fab: @Composable () -> Unit = {},
    ustCubuk: Boolean = true,
    icerik: @Composable (PaddingValues) -> Unit,
) {
    val okul = com.okulevrak.app.ui.theme.OkulTema.renkler
    Scaffold(
        topBar = {
            if (ustCubuk) Box(Modifier.background(okul.baslik)) {
                TopAppBar(
                    title = { Text(baslik, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) },
                    navigationIcon = {
                        if (geri != null) {
                            IconButton(onClick = geri) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri") }
                        }
                    },
                    actions = eylemler,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                        titleContentColor = okul.baslikUstu,
                        navigationIconContentColor = okul.baslikUstu,
                        actionIconContentColor = okul.baslikUstu,
                    ),
                )
            }
        },
        snackbarHost = { snackbar?.let { SnackbarHost(it) } },
        floatingActionButton = fab,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        content = icerik,
    )
}

@Composable
fun BosDurum(baslik: String, aciklama: String? = null, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(baslik, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (aciklama != null) {
                Text(aciklama, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun BilgiKarti(
    modifier: Modifier = Modifier,
    renk: Color = MaterialTheme.colorScheme.secondaryContainer,
    icerik: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = renk)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = icerik)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarihSecDialog(ilk: LocalDate, onSec: (LocalDate) -> Unit, onKapat: () -> Unit) {
    val durum = rememberDatePickerState(
        initialSelectedDateMillis = ilk.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onKapat,
        confirmButton = {
            TextButton(onClick = {
                durum.selectedDateMillis?.let { onSec(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onKapat()
            }) { Text("Tamam") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    ) {
        DatePicker(durum)
    }
}

@Composable
fun OnayDialog(baslik: String, metin: String, onayMetni: String = "Sil", onOnay: () -> Unit, onKapat: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(baslik) },
        text = { Text(metin) },
        confirmButton = { TextButton(onClick = { onOnay(); onKapat() }) { Text(onayMetni) } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

/** Ekran içeriğini tablette de okunur genişlikte tutar. */
fun Modifier.icerikGenisligi(): Modifier = this.fillMaxWidth().widthIn(max = 720.dp)

/** Sınıf-dersleri hazırlık, 9, 10, 11, 12 sırasıyla dizer. */
fun List<SinifDersAyrinti>.sirala(): List<SinifDersAyrinti> =
    sortedWith(compareBy({ it.seviye.ordinal }, { it.sinifAd }, { it.dersAd }))

/**
 * Açılır seçim alanı. ExposedDropdownMenuBox diyalog içinde sorun çıkarabildiği için
 * basit bir kart + DropdownMenu kullanılır.
 */
@Composable
fun <T> SecimAlani(
    etiket: String,
    secili: String,
    secenekler: List<Pair<String, T>>,
    onSec: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var acik by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedCard(onClick = { acik = true }, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(etiket, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(secili, style = MaterialTheme.typography.bodyLarge)
                }
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
        }
        DropdownMenu(expanded = acik, onDismissRequest = { acik = false }) {
            secenekler.forEach { (ad, deger) ->
                DropdownMenuItem(text = { Text(ad) }, onClick = { onSec(deger); acik = false })
            }
        }
    }
}

/** Maarif Modeli için "Öğrenme çıktısı", eski müfredat için "Kazanım". */
fun ciktiEtiketi(m: Mufredat): String = if (m == Mufredat.ESKI) "Kazanım" else "Öğrenme çıktısı"

/** Öğrenme çıktısı / kazanım kodu için küçük etiket. */
@Composable
fun KodEtiketi(kod: String, modifier: Modifier = Modifier) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(kod, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/**
 * Panoya kopyalayan bir işlev döner. Android 13 ve sonrası kendi bildirimini gösterdiği için
 * yalnızca eski sürümlerde ayrıca kısa bir bildirim gösterilir.
 */
@Composable
fun rememberKopyalayici(snackbar: SnackbarHostState?): (metin: String, bildirim: String) -> Unit {
    val pano = androidx.compose.ui.platform.LocalClipboardManager.current
    val kapsam = androidx.compose.runtime.rememberCoroutineScope()
    return remember(pano, snackbar) {
        { metin, bildirim ->
            pano.setText(androidx.compose.ui.text.AnnotatedString(metin))
            if (snackbar != null && android.os.Build.VERSION.SDK_INT < 33) {
                kapsam.launch { snackbar.showSnackbar(bildirim) }
            }
        }
    }
}

/** Renkli yuvarlak zemin üzerinde simge (menü ve bilgi kartlarında). */
@Composable
fun YuvarlakSimge(
    simge: androidx.compose.ui.graphics.vector.ImageVector,
    zemin: Color,
    renk: Color,
    modifier: Modifier = Modifier,
    boyut: androidx.compose.ui.unit.Dp = 40.dp,
) {
    Box(
        modifier.size(boyut).clip(androidx.compose.foundation.shape.CircleShape).background(zemin),
        contentAlignment = Alignment.Center,
    ) {
        Icon(simge, contentDescription = null, tint = renk, modifier = Modifier.size(boyut * 0.55f))
    }
}
