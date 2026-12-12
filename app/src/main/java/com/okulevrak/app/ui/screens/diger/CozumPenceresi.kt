package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.okulevrak.app.kagitnotu.Cozum

/** Sayfa görüntüsünden soru bölgesinin kesiti (kesit sayfa görüntüsünün kendi çözünürlüğündedir; bulanıklaşmaz). */
@Composable
private fun SoruKesiti(sayfa: ImageBitmap, c: Cozum, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(c.w / c.h).background(Color.White)) {
        val bw = sayfa.width.toFloat()
        drawImage(
            sayfa, srcOffset = IntOffset((c.x * bw).toInt(), (c.y * bw).toInt()),
            srcSize = IntSize((c.w * bw).toInt().coerceAtLeast(1), (c.h * bw).toInt().coerceAtLeast(1)),
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
        )
    }
}

/**
 * Çözüm penceresi: üstte (ya da solda) seçilen soru, altında (ya da sağında) sınırsız boş çözüm kâğıdı.
 * Aynı araçlar ve yakınlaştırma çalışır; çözüm, soruyla birlikte şubenin notuna kaydedilir.
 */
@Composable
fun CozumPenceresi(
    cozum: Cozum, sayfa: ImageBitmap, ayar: NotAyari, kaydet: () -> Unit, zum: YakinlastirmaDurumu,
    onKapat: () -> Unit, onSil: () -> Unit, modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onKapat) { Text("← Kâğıda dön") }
            Text("Çözüm penceresi", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onSil) { Text("Çözümü sil") }
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
            YakinlastirmaKutusu(zum, Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (cozum.yon == 0) {
                        SoruKesiti(sayfa, cozum, Modifier.fillMaxWidth().shadow(2.dp))
                        Cozumkagidi(cozum, ayar, kaydet, Modifier.fillMaxWidth().aspectRatio(1f / cozum.alan))
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SoruKesiti(sayfa, cozum, Modifier.weight(0.38f).shadow(2.dp))
                            Cozumkagidi(cozum, ayar, kaydet, Modifier.weight(0.62f).aspectRatio(1f / cozum.alan))
                        }
                    }
                    Spacer(Modifier.height(72.dp))
                }
            }
        }
    }
}

@Composable
private fun Cozumkagidi(c: Cozum, ayar: NotAyari, kaydet: () -> Unit, modifier: Modifier) {
    Box(modifier.shadow(2.dp, RoundedCornerShape(2.dp)).background(Color.White)) {
        NotKatmani(0, c.durum, ayar, onDegisti = kaydet, modifier = Modifier.fillMaxSize())
    }
}
