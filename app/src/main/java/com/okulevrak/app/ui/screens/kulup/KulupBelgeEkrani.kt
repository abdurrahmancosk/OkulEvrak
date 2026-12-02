package com.okulevrak.app.ui.screens.kulup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.kulup.KulupBelgeleri
import com.okulevrak.app.kulup.RaporTuru
import com.okulevrak.app.ui.BelgeEylemleri
import com.okulevrak.app.ui.BelgeOnizleme
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.IndirmeDugmeleri
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.rememberBelgeIslemleri
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/** "plan", "ay-2026-12", "donem1", "donem2", "yil" → rapor türü (plan için null). */
fun raporTuru(tur: String): RaporTuru? = when {
    tur.startsWith("ay-") -> RaporTuru.Aylik(YearMonth.parse(tur.removePrefix("ay-")))
    tur == "donem1" -> RaporTuru.BirinciDonem
    tur == "donem2" -> RaporTuru.IkinciDonem
    tur == "yil" -> RaporTuru.YilSonu
    else -> null
}

/** Kulüp planının ya da raporunun önizlemesi; değerlendirme metni düzenlenebilir, PDF/Word indirilir. */
@Composable
fun KulupBelgeEkrani(kulupId: Long, tur: String, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val islemler = rememberBelgeIslemleri(snackbar)
    val bugun = LocalDate.now(LocalZaman.current)
    val v by remember(kulupId) { depo.kulupVerisi(kulupId) }.collectAsStateWithLifecycle(initialValue = null)
    val rapor = remember(tur) { raporTuru(tur) }
    val anahtar = "kulup.$kulupId.degerlendirme.${rapor?.anahtar}"
    val kayitli by remember(anahtar) { depo.db.ayarDao().izle(anahtar) }.collectAsStateWithLifecycle(initialValue = null)
    var yakin by rememberSaveable { mutableStateOf(false) }
    var duzenle by remember { mutableStateOf(false) }

    val baslik = rapor?.let { KulupBelgeleri.baslik(it).replaceFirstChar { c -> c.uppercase() } } ?: "Yıllık çalışma planı"
    val veri = v
    val belge = remember(veri, rapor, kayitli) {
        veri?.let { if (rapor == null) KulupBelgeleri.plan(it) else KulupBelgeleri.rapor(it, rapor, kayitli, bugun) }
    }
    EkranIskeleti(
        baslik = baslik,
        geri = onGeri,
        snackbar = snackbar,
        eylemler = {
            if (belge != null && veri != null) {
                BelgeEylemleri(yakin, { yakin = it }) { word -> islemler.paylas(belge, KulupBelgeleri.dosyaAdi(veri, baslik), word) }
            }
        },
    ) { ic ->
        if (belge == null || veri == null) return@EkranIskeleti
        Column(Modifier.fillMaxSize().padding(ic)) {
            if (rapor != null) {
                TextButton(onClick = { duzenle = true }, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(if (kayitli.isNullOrBlank()) "Değerlendirmeyi düzenle" else "Değerlendirmeyi düzenle (düzenlendi)")
                }
            } else if (veri.plan.isEmpty()) {
                Text("Plan henüz oluşturulmadı: kulübün Plan sekmesinden oluşturabilirsiniz.",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
            }
            BelgeOnizleme(belge, yakin, Modifier.weight(1f))
            IndirmeDugmeleri { word -> islemler.indir(belge, KulupBelgeleri.dosyaAdi(veri, baslik), word) }
        }
    }
    if (duzenle && rapor != null && veri != null) {
        var metin by remember { mutableStateOf(kayitli?.takeIf { it.isNotBlank() } ?: KulupBelgeleri.varsayilanDegerlendirme(veri, rapor)) }
        AlertDialog(
            onDismissRequest = { duzenle = false },
            title = { Text("Değerlendirme") },
            text = { OutlinedTextField(metin, { metin = it }, minLines = 6, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = {
                    kapsam.launch { depo.db.ayarDao().kaydet(Ayar(anahtar, metin.trim())) }
                    duzenle = false
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = {
                    kapsam.launch { depo.db.ayarDao().sil(anahtar) }
                    duzenle = false
                }) { Text("Otomatik metne dön") }
            },
        )
    }
}
