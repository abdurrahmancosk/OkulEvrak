package com.okulevrak.app.ui.screens.diger

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.okulevrak.app.kagitnotu.NotDurumu

/** Kâğıt ekranındaki bir sayfa: PDF sayfası ([bos] boş) ya da eklenen boş sayfa. [anahtar]: not anahtarı. */
class SayfaGirisi(val pdf: Int, val bosId: Int?) {
    val anahtar: Int get() = if (bosId == null) pdf else com.okulevrak.app.kagitnotu.ANAHTAR_TABAN + bosId
}

private fun Context.etkinlik(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.etkinlik()
    else -> null
}

/**
 * Tahta modu etkisi: ekran kapanmaz, yatay yönelim, sistem çubukları gizlenir (kenardan kaydırınca geçici görünür).
 * Mod kapanınca ya da ekrandan çıkınca hepsi eski haline döner.
 */
@Composable
fun TahtaModuEtkisi(acik: Boolean) {
    val etkinlik = LocalContext.current.etkinlik()
    DisposableEffect(acik) {
        if (!acik || etkinlik == null) return@DisposableEffect onDispose {}
        val pencere = etkinlik.window
        pencere.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val denetci = WindowCompat.getInsetsController(pencere, pencere.decorView)
        denetci.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        denetci.hide(WindowInsetsCompat.Type.systemBars())
        etkinlik.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            pencere.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            denetci.show(WindowInsetsCompat.Type.systemBars())
            etkinlik.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

/** Alttaki tahta çubuğu: sayfa gezinme, küçük resimler, boş sayfa ekleme, cevap anahtarı, hızlı geçiş, çıkış. */
@Composable
fun TahtaCubugu(
    gecerli: Int, toplam: Int, onOnceki: () -> Unit, onSonraki: () -> Unit,
    kucukAcik: Boolean, onKucuk: () -> Unit, onSayfaEkle: () -> Unit,
    anahtar: Boolean, onAnahtar: () -> Unit, sube: String?,
    onHizli: ((HizliGecis) -> Unit)?, onCikis: () -> Unit, modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(modifier, shape = RoundedCornerShape(28.dp), color = cs.surface.copy(alpha = 0.96f), shadowElevation = 8.dp, tonalElevation = 2.dp) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOnceki, enabled = gecerli > 0) { Icon(Icons.Outlined.ChevronLeft, "Önceki sayfa") }
            Text("${gecerli + 1} / $toplam", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 4.dp))
            IconButton(onClick = onSonraki, enabled = gecerli < toplam - 1) { Icon(Icons.Outlined.ChevronRight, "Sonraki sayfa") }
            IconButton(onClick = onKucuk) {
                Icon(Icons.Outlined.GridView, "Sayfa küçük resimleri", tint = if (kucukAcik) cs.primary else cs.onSurface)
            }
            IconButton(onClick = onSayfaEkle) { Icon(Icons.Outlined.NoteAdd, "Boş sayfa ekle") }
            FilterChip(selected = anahtar, onClick = onAnahtar, label = { Text("Cevap anahtarı") }, modifier = Modifier.padding(horizontal = 4.dp))
            if (sube != null) Text(sube, style = MaterialTheme.typography.labelLarge, color = cs.primary, modifier = Modifier.padding(horizontal = 6.dp))
            if (onHizli != null) HizliGecis.entries.forEach { h ->
                FilterChip(selected = false, onClick = { onHizli(h) }, label = { Text(h.etiket) }, modifier = Modifier.padding(end = 4.dp))
            }
            IconButton(onClick = onCikis) { Icon(Icons.Outlined.FullscreenExit, "Tahta modundan çık") }
        }
    }
}

/** Sayfa küçük resimleri: PDF sayfası (ya da boş sayfa) + üzerindeki çizimler. Dokununca o sayfaya gider. */
@Composable
fun KucukResimSeridi(
    girisler: List<SayfaGirisi>, sayfalar: List<ImageBitmap>, durum: NotDurumu, gecerli: Int,
    onGit: (Int) -> Unit, modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = cs.surface.copy(alpha = 0.96f), shadowElevation = 8.dp) {
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
            itemsIndexed(girisler) { i, g ->
                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    @Suppress("UNUSED_EXPRESSION") durum.surum
                    Canvas(Modifier.width(78.dp).aspectRatio(0.707f).background(Color.White)
                        .border(if (i == gecerli) 3.dp else 1.dp, if (i == gecerli) cs.primary else cs.outlineVariant)
                        .clickable { onGit(i) }) {
                        if (g.bosId == null) sayfalar.getOrNull(g.pdf)?.let { b ->
                            drawImage(b, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium)
                        }
                        durum.vuruslar(g.anahtar).forEach { vurusCiz(it) }
                    }
                    Text("${i + 1}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
