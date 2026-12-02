package com.okulevrak.app.ui.screens.gunlukplan

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.belge.BelgeKaydedici
import com.okulevrak.app.belge.DocxCizici
import com.okulevrak.app.belge.TuvalCizici
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.data.model.GunlukPlan
import com.okulevrak.app.gunlukplan.GunlukPlanBelgesi
import com.okulevrak.app.gunlukplan.GunlukPlanIcerik
import com.okulevrak.app.gunlukplan.GunlukPlanUretici
import com.okulevrak.app.gunlukplan.GunlukPlanHazirlayici
import com.okulevrak.app.gunlukplan.HazirPlan
import com.okulevrak.app.gunlukplan.PlanDurumu
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.time.LocalDate

/** Ayar: aynı konudaki ardışık dersler için tek plan (varsayılan) ya da her ders saatine ayrı plan. */
const val GUNLUK_PLAN_BIRLESIK = "gunlukplan.birlesik"

/**
 * Günlük plan: önce uygulama içinde görüntülenir; istenirse düzenlenir, PDF ya da Word olarak indirilir veya
 * paylaşılır. Önizleme indirilen PDF ile aynı çizimdir.
 */
@Composable
fun GunlukPlanEkrani(tarih: LocalDate, dersNo: Int, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val gp by remember(tarih) { depo.gunProgrami(tarih) }.collectAsStateWithLifecycle(initialValue = null)
    val birlesik by remember { depo.db.ayarDao().izle(GUNLUK_PLAN_BIRLESIK).map { it != "false" } }
        .collectAsStateWithLifecycle(initialValue = true)
    var surum by remember { mutableIntStateOf(0) }
    val durum by produceState<PlanDurumu>(PlanDurumu.Yukleniyor, gp, birlesik, surum) {
        val g = gp ?: return@produceState
        value = withContext(Dispatchers.IO) { GunlukPlanHazirlayici.hazirla(depo, g, dersNo, birlesik) }
    }
    var duzenle by rememberSaveable { mutableStateOf(false) }
    var yakin by rememberSaveable { mutableStateOf(false) }
    var paylasMenu by remember { mutableStateOf(false) }
    val bekleyenYazici = remember { mutableStateOf<((OutputStream) -> Unit)?>(null) }

    val dosyaSonucu: (android.net.Uri?) -> Unit = { uri ->
        val yaz = bekleyenYazici.value
        bekleyenYazici.value = null
        if (uri != null && yaz != null) kapsam.launch {
            runCatching { withContext(Dispatchers.IO) { BelgeKaydedici.adrese(baglam, uri, yaz) } }
                .onSuccess { snackbar.showSnackbar("Kaydedildi") }
                .onFailure { snackbar.showSnackbar("Kaydedilemedi: ${it.message}") }
        }
    }
    val pdfSec = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BelgeKaydedici.PDF), dosyaSonucu)
    val docxSec = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BelgeKaydedici.DOCX), dosyaSonucu)

    val h = (durum as? PlanDurumu.Var)?.plan
    fun yazici(i: GunlukPlanIcerik, word: Boolean): (OutputStream) -> Unit = { out ->
        val b = GunlukPlanBelgesi.belge(i)
        val cizici = TuvalCizici.sigdir(b)
        if (word) DocxCizici(b, cizici.yaziOlcegi).yaz(out) else cizici.pdf(out)
    }
    fun dosyaAdi(hz: HazirPlan, word: Boolean) = GunlukPlanBelgesi.dosyaAdi(hz.icerik, tarih, hz.blok.saatNolari) + if (word) ".docx" else ".pdf"

    fun indir(word: Boolean) {
        val hz = h ?: return
        val ad = dosyaAdi(hz, word)
        val tur = if (word) BelgeKaydedici.DOCX else BelgeKaydedici.PDF
        val yaz = yazici(hz.icerik, word)
        kapsam.launch {
            runCatching { withContext(Dispatchers.IO) { BelgeKaydedici.indirilenlere(baglam, ad, tur, yaz) } }
                .onSuccess { uri ->
                    if (uri == null) {
                        bekleyenYazici.value = yaz
                        (if (word) docxSec else pdfSec).launch(ad)
                    } else {
                        val s = snackbar.showSnackbar("İndirilenler › OkulEvrak klasörüne kaydedildi", actionLabel = "Aç",
                            duration = SnackbarDuration.Long)
                        if (s == SnackbarResult.ActionPerformed && !BelgeKaydedici.ac(baglam, uri, tur)) {
                            snackbar.showSnackbar("Bu dosyayı açacak bir uygulama bulunamadı")
                        }
                    }
                }
                .onFailure { snackbar.showSnackbar("Kaydedilemedi: ${it.message}") }
        }
    }

    fun paylas(word: Boolean) {
        val hz = h ?: return
        kapsam.launch {
            runCatching {
                val ad = dosyaAdi(hz, word)
                val yaz = yazici(hz.icerik, word)
                withContext(Dispatchers.IO) { BelgeKaydedici.paylas(baglam, ad, if (word) BelgeKaydedici.DOCX else BelgeKaydedici.PDF, yaz) }
            }.onFailure { snackbar.showSnackbar("Paylaşılamadı: ${it.message}") }
        }
    }

    BackHandler(enabled = duzenle) { duzenle = false }

    EkranIskeleti(
        baslik = if (duzenle) "Planı düzenle" else "Günlük plan",
        geri = { if (duzenle) duzenle = false else onGeri() },
        snackbar = snackbar,
        eylemler = {
            if (!duzenle && h != null) {
                IconButton(onClick = { yakin = !yakin }) {
                    Icon(if (yakin) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn, contentDescription = if (yakin) "Uzaklaştır" else "Yakınlaştır")
                }
                IconButton(onClick = { duzenle = true }) { Icon(Icons.Outlined.Edit, contentDescription = "Düzenle") }
                Box {
                    IconButton(onClick = { paylasMenu = true }) { Icon(Icons.Outlined.Share, contentDescription = "Paylaş") }
                    DropdownMenu(expanded = paylasMenu, onDismissRequest = { paylasMenu = false }) {
                        DropdownMenuItem(text = { Text("PDF olarak paylaş") }, onClick = { paylasMenu = false; paylas(false) })
                        DropdownMenuItem(text = { Text("Word olarak paylaş") }, onClick = { paylasMenu = false; paylas(true) })
                    }
                }
            }
        },
    ) { ic ->
        when (val d = durum) {
            PlanDurumu.Yukleniyor -> Box(Modifier.fillMaxSize().padding(ic), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is PlanDurumu.Yok -> BosDurum(d.neden, modifier = Modifier.padding(ic))
            is PlanDurumu.Var -> if (duzenle) {
                DuzenlemeFormu(
                    ilk = d.plan.icerik,
                    modifier = Modifier.padding(ic),
                    onVazgec = { duzenle = false },
                    onKaydet = { yeni ->
                        kapsam.launch {
                            val hz = d.plan
                            depo.db.gunlukPlanDao().kaydet(GunlukPlan(id = hz.kayit?.id ?: 0, tarih = tarih,
                                sinifDersId = hz.blok.ilk.sinifDers.id, dersSaatleri = hz.blok.saatNolari, icerikJson = yeni.json()))
                            duzenle = false
                            surum++
                            snackbar.showSnackbar("Plan kaydedildi")
                        }
                    },
                )
            } else {
                Column(Modifier.fillMaxSize().padding(ic)) {
                    UstBilgi(
                        hz = d.plan,
                        birlesik = birlesik,
                        onBirlesik = { kapsam.launch { depo.db.ayarDao().kaydet(Ayar(GUNLUK_PLAN_BIRLESIK, it.toString())) } },
                        onTaslagaDon = {
                            kapsam.launch {
                                d.plan.kayit?.let { depo.db.gunlukPlanDao().sil(it.id) }
                                surum++
                            }
                        },
                    )
                    Onizleme(d.plan.icerik, yakin, Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { indir(false) }, modifier = Modifier.weight(1f)) { Text("PDF indir") }
                        OutlinedButton(onClick = { indir(true) }, modifier = Modifier.weight(1f)) { Text("Word indir") }
                    }
                }
            }
        }
    }
}

@Composable
private fun UstBilgi(hz: HazirPlan, birlesik: Boolean, onBirlesik: (Boolean) -> Unit, onTaslagaDon: () -> Unit) {
    val i = hz.icerik
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("${i.sinif} · ${i.ders}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("${i.tarih} · ${i.dersSaati}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Aynı konudaki ardışık derslere tek plan", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = birlesik, onCheckedChange = onBirlesik)
        }
        if (hz.kayit != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bu plan sizin düzenlemenizle kaydedildi.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                TextButton(onClick = onTaslagaDon) { Text("Taslağa dön") }
            }
        }
        if (hz.blok.ilk.planSatiri == null) {
            BilgiKarti(renk = MaterialTheme.colorScheme.tertiaryContainer) {
                Text("Yıllık planda bu ders için kayıt yok. Kalem simgesiyle boş alanları doldurabilirsiniz.",
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    HorizontalDivider()
}

@Composable
private fun Onizleme(icerik: GunlukPlanIcerik, yakin: Boolean, modifier: Modifier) {
    val sayfalar by produceState<List<ImageBitmap>?>(null, icerik) {
        value = withContext(Dispatchers.Default) {
            TuvalCizici.sigdir(GunlukPlanBelgesi.belge(icerik)).goruntuler(2.5f).map { it.asImageBitmap() }
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
        val s = sayfalar
        if (s == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@BoxWithConstraints
        }
        val genislik = if (yakin) maxWidth * 2 else maxWidth - 24.dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            s.forEachIndexed { n, sayfa ->
                Image(
                    bitmap = sayfa,
                    contentDescription = "Günlük plan, sayfa ${n + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.width(genislik).aspectRatio(TuvalCizici.GEN / TuvalCizici.YUK).shadow(2.dp).background(Color.White),
                )
            }
        }
    }
}

@Composable
private fun DuzenlemeFormu(ilk: GunlukPlanIcerik, modifier: Modifier, onVazgec: () -> Unit, onKaydet: (GunlukPlanIcerik) -> Unit) {
    var i by remember(ilk) { mutableStateOf(ilk) }
    val ciktiAdi = if (i.ciktiEtiketi == "KAZANIM") "Kazanım" else "Öğrenme çıktısı"
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Değiştirdiğiniz metinler kaydedilir; PDF ve Word bu hâliyle oluşturulur. \"Taslağa dön\" ile ilk taslağa dönebilirsiniz.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Alan("Ünite / tema", i.unite) { i = i.copy(unite = it) }
        Alan("Konu (içerik çerçevesi)", i.konu) { i = i.copy(konu = it) }
        Alan("$ciktiAdi kodu", i.ciktiKodu, tekSatir = true) { i = i.copy(ciktiKodu = it) }
        Alan(ciktiAdi, i.ciktiMetni) { i = i.copy(ciktiMetni = it) }
        Alan("Süreç bileşenleri", i.surecBilesenleri) { i = i.copy(surecBilesenleri = it) }
        Alan("Beceriler", i.beceriler) { i = i.copy(beceriler = it) }
        Alan("Kaynak", i.kaynak) { i = i.copy(kaynak = it) }
        SureliAlan("Ön bilgi / köprü kurma", i.onBilgi, i.onBilgiSure) { m, s -> i = i.copy(onBilgi = m, onBilgiSure = s) }
        SureliAlan("Giriş (dikkat çekme)", i.giris, i.girisSure) { m, s -> i = i.copy(giris = m, girisSure = s) }
        SureliAlan("Gelişme (işleniş)", i.gelisme, i.gelismeSure) { m, s -> i = i.copy(gelisme = m, gelismeSure = s) }
        SureliAlan("Sonuç (özet, pekiştirme)", i.sonuc, i.sonucSure) { m, s -> i = i.copy(sonuc = m, sonucSure = s) }
        Alan("Yöntem ve teknikler", i.yontem) { i = i.copy(yontem = it) }
        Alan("Araç-gereç", i.aracGerec) { i = i.copy(aracGerec = it) }
        Alan("Ölçme ve değerlendirme", i.olcme) { i = i.copy(olcme = it) }
        Alan("Farklılaştırma", i.farklilastirma) { i = i.copy(farklilastirma = it) }
        Alan("Ödev / açıklama", i.odev) { i = i.copy(odev = it) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onVazgec, modifier = Modifier.weight(1f)) { Text("Vazgeç") }
            Button(onClick = { onKaydet(i) }, modifier = Modifier.weight(1f)) { Text("Kaydet") }
        }
    }
}

@Composable
private fun Alan(etiket: String, deger: String, tekSatir: Boolean = false, onDegis: (String) -> Unit) {
    OutlinedTextField(
        value = deger, onValueChange = onDegis, label = { Text(etiket) },
        singleLine = tekSatir, minLines = if (tekSatir) 1 else 2, modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SureliAlan(etiket: String, metin: String, sure: Int, onDegis: (String, Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(etiket, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            OutlinedTextField(
                value = sure.toString(),
                onValueChange = { v -> v.filter(Char::isDigit).take(3).toIntOrNull()?.let { onDegis(metin, it) } ?: onDegis(metin, 0) },
                label = { Text("dk") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(88.dp),
            )
        }
        OutlinedTextField(value = metin, onValueChange = { onDegis(it, sure) }, minLines = 2, modifier = Modifier.fillMaxWidth())
    }
}
