package com.okulevrak.app.ui.screens.kulup

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.okulevrak.app.data.model.KulupEtkinlik
import com.okulevrak.app.data.model.KulupOgrencisi
import com.okulevrak.app.data.model.KulupPlanSatiri
import com.okulevrak.app.kulup.EtkinlikOnerileri
import com.okulevrak.app.kulup.KulupBelgeleri
import com.okulevrak.app.kulup.UrunDeposu
import com.okulevrak.app.kulup.UrunTuru
import com.okulevrak.app.kulup.OgrenciListesi
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.SecimAlani
import com.okulevrak.app.ui.TarihSecDialog
import java.time.LocalDate

@Composable
internal fun MetinDialog(baslik: String, etiket: String, ilk: String, onKaydet: (String) -> Unit, onKapat: () -> Unit) {
    var metin by remember { mutableStateOf(ilk) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(baslik) },
        text = { OutlinedTextField(metin, { metin = it }, label = { Text(etiket) }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(enabled = metin.isNotBlank(), onClick = { onKaydet(metin.trim()); onKapat() }) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

@Composable
internal fun BilgiDialog(baslik: String, metin: String, onKapat: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(baslik) },
        text = { Text(metin) },
        confirmButton = { TextButton(onClick = onKapat) { Text("Tamam") } },
    )
}

@Composable
internal fun OgrenciDialog(mevcut: KulupOgrencisi?, onKaydet: (KulupOgrencisi) -> Unit, onSil: () -> Unit, onKapat: () -> Unit) {
    var no by remember { mutableStateOf(mevcut?.okulNo.orEmpty()) }
    var ad by remember { mutableStateOf(mevcut?.adSoyad.orEmpty()) }
    var sinif by remember { mutableStateOf(mevcut?.sinif.orEmpty()) }
    var gorev by remember { mutableStateOf(KulupBelgeleri.gorevDuzelt(mevcut?.gorev)) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(if (mevcut == null) "Öğrenci ekle" else "Öğrenci") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(ad, { ad = it }, label = { Text("Adı soyadı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(no, { no = it.filter(Char::isDigit) }, label = { Text("Okul no") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sinif, { sinif = it }, label = { Text("Sınıfı (ör. 10-B)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SecimAlani("Kulüpteki görevi", gorev ?: "Üye",
                    listOf("Üye" to null) + (KulupBelgeleri.GOREVLER + listOfNotNull(gorev)).distinct().map { it to it }, onSec = { gorev = it })
                if (gorev == KulupBelgeleri.TEMSILCI) Text("Kulüp temsilcisi üyeler arasından seçilir; görev dağılımını bildirir, karar defterini tutar.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (mevcut != null) TextButton(onClick = { onSil(); onKapat() }) { Text("Öğrenciyi sil", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = ad.isNotBlank(), onClick = {
                onKaydet(KulupOgrencisi(id = mevcut?.id ?: 0, kulupId = mevcut?.kulupId ?: 0, okulNo = no.trim(), adSoyad = ad.trim(),
                    sinif = OgrenciListesi.sinifDuzelt(sinif), gorev = gorev))
                onKapat()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

@Composable
internal fun YapistirDialog(onOku: (String) -> Unit, onKapat: () -> Unit) {
    var metin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Listeyi yapıştır") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("e-Okul'daki öğrenci listesini seçip kopyalayın ve buraya yapıştırın. Her satırda okul no, ad soyad ve sınıf olmalı.",
                    style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(metin, { metin = it }, minLines = 6, modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    placeholder = { Text("1234  Ayşe Yılmaz  10-A") })
            }
        },
        confirmButton = { TextButton(enabled = metin.isNotBlank(), onClick = { onOku(metin); onKapat() }) { Text("Oku") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

@Composable
internal fun IceAktarmaDialog(liste: List<OgrenciListesi.Ogrenci>, yeniSayisi: Int, onEkle: () -> Unit, onKapat: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("${liste.size} öğrenci bulundu") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (yeniSayisi < liste.size) {
                    Text("${liste.size - yeniSayisi} öğrenci zaten listede; ${yeniSayisi} öğrenci eklenecek.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                liste.forEach { o ->
                    Text("${com.okulevrak.app.belge.AdBicimi.duzelt(o.adSoyad)}  ·  ${o.sinif.ifEmpty { "sınıf yok" }}${o.okulNo.takeIf { it.isNotEmpty() }?.let { "  ·  No $it" }.orEmpty()}",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(enabled = yeniSayisi > 0, onClick = { onEkle(); onKapat() }) { Text("$yeniSayisi öğrenciyi ekle") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

@Composable
internal fun PlanAyiDialog(s: KulupPlanSatiri, onKaydet: (KulupPlanSatiri) -> Unit, onKapat: () -> Unit) {
    var etkinlik by remember { mutableStateOf(s.etkinlik) }
    var hedef by remember { mutableStateOf(s.hedef) }
    var belirli by remember { mutableStateOf(s.belirliGun) }
    var sorumlu by remember { mutableStateOf(s.sorumlu) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(KulupBelgeleri.ayAdi(s.ay)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(etkinlik, { etkinlik = it }, label = { Text("Yapılacak çalışmalar (her satıra bir çalışma)") },
                    minLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(hedef, { hedef = it }, label = { Text("Amaç") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(belirli, { belirli = it }, label = { Text("Belirli gün ve haftalar") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sorumlu, { sorumlu = it }, label = { Text("Sorumlular") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onKaydet(s.copy(etkinlik = etkinlik.trim(), hedef = hedef.trim(), belirliGun = belirli.trim(), sorumlu = sorumlu.trim()))
                onKapat()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EtkinlikDialog(
    mevcut: KulupEtkinlik?,
    varsayilanTarih: LocalDate,
    varsayilanKatilim: Int,
    kulupAd: String,
    plan: List<KulupPlanSatiri>,
    onKaydet: (KulupEtkinlik) -> Unit,
    onSil: () -> Unit,
    onKapat: () -> Unit,
) {
    var tarih by remember { mutableStateOf(mevcut?.tarih ?: varsayilanTarih) }
    var baslik by remember { mutableStateOf(mevcut?.baslik.orEmpty()) }
    var aciklama by remember { mutableStateOf(mevcut?.aciklama.orEmpty()) }
    var katilim by remember { mutableStateOf((mevcut?.katilimciSayisi ?: varsayilanKatilim).takeIf { it > 0 }?.toString().orEmpty()) }
    var saat by remember { mutableStateOf(mevcut?.toplumHizmetiSaati?.takeIf { it > 0 }?.toString().orEmpty()) }
    var tarihSec by remember { mutableStateOf(false) }
    val oneriler = EtkinlikOnerileri.alternatifler(plan.filter { it.ay == tarih.monthValue }.flatMap { it.etkinlik.lines() }, baslik)
    var urun by remember { mutableStateOf(EtkinlikOnerileri.urunTuru(mevcut?.baslik.orEmpty()) ?: UrunTuru.AFIS) }
    val baglam = androidx.compose.ui.platform.LocalContext.current
    val kapsam = rememberCoroutineScope()
    var afis by remember { mutableStateOf<Bitmap?>(null) }
    var slaytlar by remember { mutableStateOf<List<Bitmap>?>(null) }
    var video by remember { mutableStateOf<java.io.File?>(null) }
    /** Hazırlanıyorsa ilerleme (0..1); hazırlanmıyorsa null. */
    var hazirlik by remember { mutableStateOf<Float?>(null) }
    var bilgi by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(if (mevcut == null) "Etkinlik ekle" else "Etkinlik") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { tarihSec = true }, modifier = Modifier.fillMaxWidth()) { Text(Bicim.tarihGunlu(tarih)) }
                OutlinedTextField(baslik, { baslik = it }, label = { Text("Etkinlik") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (oneriler.isNotEmpty()) {
                    Text(if (mevcut == null) "Öneriler (dokunarak seçin):" else "Başka öneriler (dokunarak seçin):",
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        oneriler.forEach { o ->
                            SuggestionChip(onClick = {
                                baslik = o.baslik
                                if (aciklama.isBlank()) aciklama = o.aciklama
                            }, label = { Text(o.baslik + if (o.urun != null) " · ${o.urun.ad}" else "", maxLines = 2) })
                        }
                    }
                }
                if (mevcut != null) {
                    val e = mevcut.copy(baslik = baslik, aciklama = aciklama)
                    Text("Ürünler", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Text("Etkinliğin konusuna uygun afiş (PDF), sunum (PowerPoint) ve video (MP4) hazırlanır; MEB ve okul logoları eklenir.",
                        style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UrunTuru.entries.forEach { t ->
                            FilterChip(selected = urun == t, enabled = hazirlik == null, onClick = { urun = t }, label = { Text(t.ad) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = hazirlik == null, onClick = {
                            val t = urun
                            kapsam.launch {
                                hazirlik = 0f
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        when (t) {
                                            UrunTuru.AFIS -> afis = UrunDeposu.ilkSayfa(UrunDeposu.uret(baglam, kulupAd, e))
                                            UrunTuru.SUNUM -> slaytlar = UrunDeposu.slaytlar(baglam, kulupAd, e)
                                            UrunTuru.VIDEO -> video = UrunDeposu.uret(baglam, kulupAd, e, t) { p -> ensureActive(); hazirlik = p }
                                        }
                                    }
                                }.onFailure { if (it !is kotlinx.coroutines.CancellationException) bilgi = "${t.ad} hazırlanamadı." }
                                hazirlik = null
                            }
                        }) { Text("${urun.ad} göster") }
                        OutlinedButton(enabled = hazirlik == null, onClick = {
                            val t = urun
                            kapsam.launch {
                                hazirlik = 0f
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        val f = UrunDeposu.uret(baglam, kulupAd, e, t) { p -> ensureActive(); hazirlik = p }
                                        UrunDeposu.indir(baglam, f, UrunDeposu.dosyaAdi(baslik, t), t)
                                    }
                                    bilgi = "${t.ad} İndirilenler/OkulEvrak klasörüne kaydedildi."
                                }.onFailure { if (it !is kotlinx.coroutines.CancellationException) bilgi = "${t.ad} indirilemedi." }
                                hazirlik = null
                            }
                        }) { Text("İndir") }
                    }
                    hazirlik?.let { p ->
                        if (urun == UrunTuru.VIDEO) {
                            LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                            Text("Video hazırlanıyor… %${(p * 100).toInt()}", style = MaterialTheme.typography.bodySmall)
                        } else Text("${urun.ad} hazırlanıyor…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedTextField(aciklama, { aciklama = it }, label = { Text("Açıklama (nasıl yapıldı, sonuç)") }, minLines = 2,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(katilim, { katilim = it.filter(Char::isDigit).take(4) }, label = { Text("Katılan öğrenci sayısı") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(saat, { saat = it.filter(Char::isDigit).take(3) }, label = { Text("Toplum hizmeti (saat)") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                if (mevcut != null) TextButton(onClick = { onSil(); onKapat() }) { Text("Etkinliği sil", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = baslik.isNotBlank(), onClick = {
                onKaydet(KulupEtkinlik(id = mevcut?.id ?: 0, kulupId = mevcut?.kulupId ?: 0, tarih = tarih, baslik = baslik.trim(),
                    aciklama = aciklama.trim(), katilimciSayisi = katilim.toIntOrNull() ?: 0, toplumHizmetiSaati = saat.toIntOrNull() ?: 0,
                    fotoUriler = mevcut?.fotoUriler.orEmpty(), planSatiriId = mevcut?.planSatiriId))
                onKapat()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
    if (tarihSec) TarihSecDialog(tarih, { tarih = it }, { tarihSec = false })
    afis?.let { b ->
        AlertDialog(
            onDismissRequest = { afis = null },
            title = { Text("Afiş") },
            text = { Image(b.asImageBitmap(), contentDescription = "Afiş", modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { afis = null }) { Text("Kapat") } },
        )
    }
    slaytlar?.let { l ->
        AlertDialog(
            onDismissRequest = { slaytlar = null },
            title = { Text("Sunum (${l.size} slayt)") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    l.forEachIndexed { i, b -> Image(b.asImageBitmap(), contentDescription = "Slayt ${i + 1}", modifier = Modifier.fillMaxWidth()) }
                    Text("İndirilen dosya PowerPoint ile açılır ve düzenlenebilir.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { slaytlar = null }) { Text("Kapat") } },
        )
    }
    video?.let { f ->
        AlertDialog(
            onDismissRequest = { video = null },
            title = { Text("Video") },
            text = { VideoOynatici(f) },
            confirmButton = { TextButton(onClick = { video = null }) { Text("Kapat") } },
        )
    }
    bilgi?.let { m ->
        AlertDialog(onDismissRequest = { bilgi = null }, text = { Text(m) },
            confirmButton = { TextButton(onClick = { bilgi = null }) { Text("Tamam") } })
    }
}

/** MP4 dosyasını döngüyle oynatır; dokununca durur ya da devam eder. */
@Composable
private fun VideoOynatici(dosya: java.io.File) {
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { c ->
            android.widget.VideoView(c).apply {
                setVideoPath(dosya.path)
                setOnPreparedListener { it.isLooping = true; start() }
                setOnTouchListener { v, olay ->
                    if (olay.action == android.view.MotionEvent.ACTION_UP) {
                        if (isPlaying) pause() else start()
                        v.performClick()
                    }
                    true
                }
            }
        },
        onRelease = { it.stopPlayback() },
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
    )
}
