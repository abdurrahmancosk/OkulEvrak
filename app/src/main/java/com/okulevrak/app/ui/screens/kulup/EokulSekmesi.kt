package com.okulevrak.app.ui.screens.kulup

import androidx.compose.foundation.layout.Arrangement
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
                Text("e-Okul › Sosyal Etkinlik Modülü. Tarihi gelen her maddeyi işleyip yanındaki kutuyu işaretleyebilirsiniz; " +
                    "\"Kopyala\" ile metni e-Okul'a yapıştırabilirsiniz.", style = MaterialTheme.typography.bodySmall)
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
                val isaretlenebilir = m.anahtar != "danisman" && m.anahtar != "temsilci"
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
                                islendi -> "İşlendi"
                                ileride -> "Tarihi gelince işlenecek"
                                isaretlenebilir -> "İşlenecek"
                                else -> "Kontrol edin"
                            }, style = MaterialTheme.typography.labelMedium,
                                color = if (!islendi && !ileride && isaretlenebilir) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                            if (m.kopya.isNotBlank()) TextButton(onClick = { pano.setText(AnnotatedString(m.kopya)) },
                                contentPadding = PaddingValues(0.dp)) { Text("Kopyala") }
                        }
                    }
                }
            }
        }
    }
}
