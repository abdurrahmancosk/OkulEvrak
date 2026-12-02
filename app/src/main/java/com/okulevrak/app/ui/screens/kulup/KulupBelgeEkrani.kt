package com.okulevrak.app.ui.screens.kulup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import com.okulevrak.app.kulup.OgrenciListesi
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

    val basariAnahtari = "kulup.$kulupId.basari"
    val basariKayit by remember(basariAnahtari) { depo.db.ayarDao().izle(basariAnahtari) }.collectAsStateWithLifecycle(initialValue = null)
    var ogrenciSec by remember { mutableStateOf(false) }

    val baslik = rapor?.let { KulupBelgeleri.baslik(it).replaceFirstChar { c -> c.uppercase() } } ?: when (tur) {
        "liste" -> "Öğrenci listesi"
        "tutanak" -> "Toplantı tutanakları"
        "veli" -> "Veli izin belgeleri"
        "katilim" -> "Katılım belgeleri"
        "basari" -> "Başarı belgeleri"
        else -> "Yıllık çalışma planı"
    }
    val veri = v
    /** Başarı belgesi alacaklar: seçim kaydı yoksa kulüp temsilcisi. */
    val basarili = veri?.let { x ->
        basariKayit?.let { k -> k.split(',').mapNotNull { it.toLongOrNull() }.toSet().let { ids -> x.ogrenciler.filter { it.id in ids } } }
            ?: listOfNotNull(KulupBelgeleri.temsilci(x))
    }.orEmpty()
    val belge = remember(veri, rapor, kayitli, basarili) {
        veri?.let {
            when {
                rapor != null -> KulupBelgeleri.rapor(it, rapor, kayitli, bugun)
                tur == "liste" -> KulupBelgeleri.ogrenciListesi(it)
                tur == "tutanak" -> KulupBelgeleri.tutanaklar(it)
                tur == "veli" -> KulupBelgeleri.veliIzinleri(it)
                tur == "katilim" -> KulupBelgeleri.belgeler(it, KulupBelgeleri.BelgeTuru.KATILIM, it.ogrenciler)
                tur == "basari" -> KulupBelgeleri.belgeler(it, KulupBelgeleri.BelgeTuru.BASARI, basarili)
                else -> KulupBelgeleri.plan(it)
            }
        }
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
            } else if (tur == "basari") {
                TextButton(onClick = { ogrenciSec = true }, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text("Öğrencileri seç (${basarili.size} öğrenci)")
                }
            } else if (tur == "plan" && veri.plan.isEmpty()) {
                Text("Plan henüz oluşturulmadı: kulübün Plan sekmesinden oluşturabilirsiniz.",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
            }
            if (tur == "katilim" || tur == "basari") {
                Text("T.C. kimlik no ve belge no okulda elle yazılır (kişisel veri uygulamada tutulmaz).",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
            BelgeOnizleme(belge, yakin, Modifier.weight(1f))
            IndirmeDugmeleri { word -> islemler.indir(belge, KulupBelgeleri.dosyaAdi(veri, baslik), word) }
        }
    }
    if (ogrenciSec && veri != null) {
        val secili = remember { mutableStateListOf<Long>().apply { addAll(basarili.map { it.id }) } }
        AlertDialog(
            onDismissRequest = { ogrenciSec = false },
            title = { Text("Başarı belgesi verilecekler") },
            text = {
                LazyColumn {
                    items(veri.ogrenciler.sortedWith(compareBy({ OgrenciListesi.sinifSirasi(it.sinif) }, { it.adSoyad })), key = { it.id }) { o ->
                        Row(Modifier.fillMaxWidth().clickable { if (o.id in secili) secili.remove(o.id) else secili.add(o.id) },
                            verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = o.id in secili, onCheckedChange = null, modifier = Modifier.padding(8.dp))
                            Text("${com.okulevrak.app.belge.AdBicimi.duzelt(o.adSoyad)} · ${o.sinif}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    kapsam.launch { depo.db.ayarDao().kaydet(Ayar(basariAnahtari, secili.joinToString(","))) }
                    ogrenciSec = false
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { ogrenciSec = false }) { Text("Vazgeç") } },
        )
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
