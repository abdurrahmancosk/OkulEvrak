package com.okulevrak.app.ui.screens.gunlukplan

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import com.okulevrak.app.belge.DersKitaplari
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Dersin ders kitabı sayfaları (kâğıt başlığındaki aralık); çalışma kâğıdından bağımsız açılır. */
@Composable
fun KitapEkrani(kod: String, onGeri: () -> Unit) {
    val baglam = LocalContext.current
    val aralik = remember(kod) { DersKitaplari.bul(baglam, kod) }
    var yakin by rememberSaveable { mutableStateOf(false) }
    EkranIskeleti(
        baslik = "Ders kitabı",
        geri = onGeri,
        eylemler = {
            IconButton(onClick = { yakin = !yakin }) {
                Icon(if (yakin) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn, contentDescription = if (yakin) "Uzaklaştır" else "Yakınlaştır")
            }
        },
    ) { ic ->
        val sayfalar by produceState<List<Pair<Int, ImageBitmap>>?>(null, kod) {
            value = withContext(Dispatchers.IO) {
                aralik?.let { a -> runCatching { DersKitaplari.sayfalariCiz(baglam, a).map { it.first to it.second.asImageBitmap() } }.getOrDefault(emptyList()) }
                    ?: emptyList()
            }
        }
        Column(Modifier.fillMaxSize().padding(ic)) {
            Text(
                if (aralik != null) "${DersKitaplari.kitapAdi(aralik.kitap)} · ${aralik.metin}" else kod,
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
                val s = sayfalar
                when {
                    s == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    s.isEmpty() -> BosDurum("Kitap açılamadı", "Bu derse ait kitap sayfaları bulunamadı ya da kitap uygulamada yok.")
                    else -> {
                        val gen = if (yakin) maxWidth * 2 else maxWidth - 24.dp
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            s.forEach { (no, sayfa) ->
                                Image(sayfa, "Sayfa $no", contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.width(gen).shadow(2.dp).background(Color.White))
                            }
                        }
                    }
                }
            }
        }
    }
}
