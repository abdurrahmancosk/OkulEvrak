package com.okulevrak.app.ui.screens.kulup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.okulevrak.app.kulup.EokulRehberi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.kulup.EokulIslemleri
import com.okulevrak.app.kulup.KulupVerisi
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Kulüp olarak e-Okul Sosyal Etkinlik Modülüne işlenecekler; öğretmen bakıp işler, isterse işaretler. */
@Composable
internal fun EokulSekmesi(v: KulupVerisi) {
    val depo = LocalDepo.current
    val kapsam = rememberCoroutineScope()
    val pano = LocalClipboardManager.current
    val bugun = LocalDate.now(LocalZaman.current)
    val islenenAnahtari = "kulup.${v.kulup.id}.eokul"
    val basariKayit by remember(v.kulup.id) { depo.db.ayarDao().izle("kulup.${v.kulup.id}.basari") }.collectAsStateWithLifecycle(initialValue = null)
    val islenenKayit by remember(v.kulup.id) { depo.db.ayarDao().izle(islenenAnahtari) }.collectAsStateWithLifecycle(initialValue = null)
    val islenen = islenenKayit?.split('\n')?.filter { it.isNotEmpty() }?.toSet().orEmpty()
    val bolumler = remember(v, basariKayit) { EokulIslemleri.bolumler(v, EokulIslemleri.basarili(v, basariKayit)) }
    val bekleyen = EokulIslemleri.bekleyenler(bolumler, islenen, bugun)

    fun degistir(anahtar: String, isaretli: Boolean) {
        val yeni = if (isaretli) islenen + anahtar else islenen - anahtar
        kapsam.launch { depo.db.ayarDao().kaydet(Ayar(islenenAnahtari, yeni.joinToString("\n"))) }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            BilgiKarti {
                Text("e-Okul'a işlenecekler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Tarihi gelen her maddeyi işleyip yanındaki kutuyu işaretleyebilirsiniz. Her kartta \"Nasıl işlenir?\" " +
                    "bölümü, e-Okul ekranındaki alanlara ne seçeceğinizi kulübünüze göre gösterir.", style = MaterialTheme.typography.bodySmall)
                var genelAcik by rememberSaveable { mutableStateOf(false) }
                TextButton(onClick = { genelAcik = !genelAcik }, contentPadding = PaddingValues(0.dp)) {
                    Text(if (genelAcik) "Genel tarifi gizle" else "e-Okul'da nereden, nasıl işlenir?")
                }
                if (genelAcik) {
                    EokulRehberi.GENEL.forEachIndexed { i, t ->
                        Row(Modifier.padding(vertical = 2.dp)) {
                            Text("${i + 1}.", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(20.dp))
                            Text(t, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text(if (bekleyen.isEmpty()) "Şu an işlenecek bekleyen bir şey yok." else "Bekleyen: ${bekleyen.size} madde",
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    color = if (bekleyen.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp))
            }
        }
        bolumler.forEach { b ->
            item(key = "b-${b.baslik}") {
                Column(Modifier.padding(top = 8.dp)) {
                    Text(b.baslik, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(b.aciklama, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (b.maddeler.isEmpty()) item(key = "bos-${b.baslik}") { Text("Kayıt yok.", style = MaterialTheme.typography.bodyMedium) }
            items(b.maddeler, key = { it.anahtar }) { m ->
                val isaretlenebilir = m.zorunlu && m.anahtar != "danisman" && m.anahtar != "temsilci"
                val ileride = m.tarih != null && m.tarih > bugun
                val islendi = m.anahtar in islenen
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = if (islendi || ileride) MaterialTheme.colorScheme.surfaceVariant
                        else MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (islendi || ileride) 0.dp else 1.dp),
                ) {
                    Row(Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
                        if (isaretlenebilir) Checkbox(checked = islendi, onCheckedChange = { degistir(m.anahtar, it) })
                        Column(Modifier.weight(1f).padding(start = if (isaretlenebilir) 0.dp else 12.dp, top = 10.dp)) {
                            Text(m.baslik, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            if (m.ayrinti.isNotBlank()) Text(m.ayrinti, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(when {
                                !m.zorunlu -> "Kulüp içi çalışma · karar defterine yazılır, e-Okul'a işlenmesi gerekmez"
                                islendi -> "İşlendi"
                                ileride -> "Tarihi gelince işlenecek"
                                isaretlenebilir -> "İşlenecek"
                                else -> "Kontrol edin"
                            }, style = MaterialTheme.typography.labelMedium,
                                color = if (!islendi && !ileride && isaretlenebilir) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                            var acik by rememberSaveable(m.anahtar) { mutableStateOf(false) }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                if (m.alanlar.isNotEmpty()) TextButton(onClick = { acik = !acik }, contentPadding = PaddingValues(0.dp)) {
                                    Text(if (acik) "Tarifi gizle" else "Nasıl işlenir?")
                                }
                                if (m.kopya.isNotBlank() && m.zorunlu) TextButton(onClick = { pano.setText(AnnotatedString(m.kopya)) },
                                    contentPadding = PaddingValues(0.dp)) { Text(if (m.anahtar.startsWith("e|")) "Açıklamayı kopyala" else "Kopyala") }
                            }
                            if (acik) AlanTablosu(m.alanlar) { pano.setText(AnnotatedString(it)) }
                        }
                    }
                }
            }
        }
    }
}

/** e-Okul ekranındaki alanlar ve seçilecek değerler; etkinlik adı kopyalanabilir. */
@Composable
private fun AlanTablosu(alanlar: List<EokulRehberi.Alan>, kopyala: (String) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            alanlar.forEach { a ->
                Column {
                    Text(a.ad, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.deger, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        if (a.ad == "Etkinlik Adı") {
                            IconButton(onClick = { kopyala(a.deger) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Etkinlik adını kopyala", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    a.not?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}
