package com.okulevrak.app.ui.screens.kulup

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.Kulup
import com.okulevrak.app.data.model.KulupEtkinlik
import com.okulevrak.app.data.model.KulupOgrencisi
import com.okulevrak.app.data.model.KulupOgretmeni
import com.okulevrak.app.data.model.KulupPlanSatiri
import com.okulevrak.app.kulup.KulupBelgeleri
import com.okulevrak.app.kulup.KulupDoldurucu
import com.okulevrak.app.kulup.KulupPlanUretici
import com.okulevrak.app.kulup.KulupVerisi
import com.okulevrak.app.kulup.OgrenciListesi
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.OnayDialog
import com.okulevrak.app.ui.SecimAlani
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

// ===================================================================== kulüp listesi

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun KulupListesiEkrani(onAc: (Long) -> Unit) {
    val depo = LocalDepo.current
    val kapsam = rememberCoroutineScope()
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val kulupler by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.kulupDao().kulupler(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val ogretmenler by remember { depo.db.kulupDao().butunOgretmenler() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val ogrenciler by remember { depo.db.kulupDao().butunOgrenciler() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val etkinlikler by remember { depo.db.kulupDao().butunEtkinlikler() }.collectAsStateWithLifecycle(initialValue = emptyList())
    var ekle by remember { mutableStateOf(false) }

    EkranIskeleti(
        baslik = "Kulüpler",
        fab = {
            if (yil != null) ExtendedFloatingActionButton(
                onClick = { ekle = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Kulüp ekle") },
            )
        },
    ) { ic ->
        when {
            yil == null -> BosDurum("Eğitim yılı yok", modifier = Modifier.padding(ic))
            kulupler.isEmpty() -> BosDurum(
                "Henüz kulüp yok",
                "Danışmanı olduğunuz kulübü ekleyin; öğrencileri, yıllık planı, etkinlikleri ve raporları buradan yönetin.",
                Modifier.padding(ic),
            )
            else -> LazyColumn(Modifier.fillMaxSize().padding(ic), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(kulupler, key = { it.id }) { k ->
                    val e = etkinlikler.filter { it.kulupId == k.id }
                    Card(Modifier.fillMaxWidth().clickable { onAc(k.id) }) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.okulevrak.app.ui.YuvarlakSimge(Icons.Outlined.Groups, MaterialTheme.colorScheme.tertiaryContainer,
                                MaterialTheme.colorScheme.tertiary, boyut = 48.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(k.ad, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(ogretmenler.filter { it.kulupId == k.id }.joinToString(", ") { com.okulevrak.app.belge.AdBicimi.duzelt(it.adSoyad) }.ifEmpty { "Danışman öğretmen eklenmedi" },
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${ogrenciler.count { it.kulupId == k.id }} öğrenci · ${e.size} etkinlik · ${e.sumOf { it.toplumHizmetiSaati }} saat toplum hizmeti",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
    if (ekle) {
        MetinDialog("Kulüp ekle", "Kulübün adı", "", onKaydet = { ad ->
            val y = yil ?: return@MetinDialog
            kapsam.launch {
                val id = depo.db.kulupDao().ekle(Kulup(yilId = y.id, ad = ad))
                depo.db.profilDao().getir()?.ogretmen?.takeIf { it.isNotBlank() }?.let {
                    depo.db.kulupDao().ogretmenEkle(KulupOgretmeni(kulupId = id, adSoyad = it, ben = true))
                }
                onAc(id)
            }
        }, onKapat = { ekle = false })
    }
}

// ===================================================================== kulüp ayrıntısı

private val SEKMELER = listOf("Genel", "Öğrenciler", "Yıllık plan", "Etkinlikler", "Raporlar", "e-Okul")

/** Kulüp belgesi türü (rota parametresi): "plan", "liste", "tutanak", "veli", "katilim", "basari", "ay-2026-12", "donem1", "donem2", "yil". */
@Composable
fun KulupDetayEkrani(kulupId: Long, onGeri: () -> Unit, onBelge: (String) -> Unit, ilkSekme: Int = 0) {
    val depo = LocalDepo.current
    val v by remember(kulupId) { depo.kulupVerisi(kulupId) }.collectAsStateWithLifecycle(initialValue = null)
    var sekme by rememberSaveable { mutableIntStateOf(ilkSekme) }
    val snackbar = remember { SnackbarHostState() }
    // İlk açılışta plan ve etkinlik kayıtları kendiliğinden hazırlanır
    LaunchedEffect(kulupId) { KulupDoldurucu.bosaDoldur(depo.db, kulupId) }

    EkranIskeleti(baslik = v?.kulup?.ad ?: "Kulüp", geri = onGeri, snackbar = snackbar) { ic ->
        val veri = v ?: return@EkranIskeleti
        Column(Modifier.fillMaxSize().padding(ic)) {
            ScrollableTabRow(selectedTabIndex = sekme, edgePadding = 8.dp) {
                SEKMELER.forEachIndexed { i, s -> Tab(selected = sekme == i, onClick = { sekme = i }, text = { Text(s) }) }
            }
            when (sekme) {
                0 -> GenelSekmesi(veri, onSilindi = onGeri)
                1 -> OgrencilerSekmesi(veri, snackbar)
                2 -> PlanSekmesi(veri, onBelge)
                3 -> EtkinliklerSekmesi(veri)
                4 -> RaporlarSekmesi(veri, onBelge)
                else -> EokulSekmesi(veri)
            }
        }
    }
}

@Composable
private fun GenelSekmesi(v: KulupVerisi, onSilindi: () -> Unit) {
    val dao = LocalDepo.current.db.kulupDao()
    val kapsam = rememberCoroutineScope()
    var adDegistir by remember { mutableStateOf(false) }
    var ogretmenEkle by remember { mutableStateOf(false) }
    var sil by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            BilgiKarti {
                Text(v.kulup.ad, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${v.ogrenciler.size} öğrenci · ${v.etkinlikler.size} etkinlik · ${v.etkinlikler.sumOf { it.toplumHizmetiSaati }} saat toplum hizmeti")
                TextButton(onClick = { adDegistir = true }) { Text("Adını değiştir") }
            }
        }
        item { Text("Danışman öğretmenler", style = MaterialTheme.typography.titleMedium) }
        items(v.ogretmenler, key = { it.id }) { o ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(com.okulevrak.app.belge.AdBicimi.duzelt(o.adSoyad), style = MaterialTheme.typography.bodyLarge)
                    if (o.ben) Text("Siz", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { kapsam.launch { dao.ogretmenSil(o.id) } }) {
                    Icon(Icons.Outlined.Delete, contentDescription = "${o.adSoyad} adlı öğretmeni çıkar")
                }
            }
        }
        item {
            OutlinedButton(onClick = { ogretmenEkle = true }) { Text("Öğretmen ekle") }
            Text("Kulübün birden çok danışman öğretmeni olabilir; plan ve raporlarda hepsinin imza yeri bulunur.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            HorizontalDivider()
            TextButton(onClick = { sil = true }) { Text("Kulübü sil", color = MaterialTheme.colorScheme.error) }
        }
    }
    if (adDegistir) MetinDialog("Kulübün adı", "Ad", v.kulup.ad, onKaydet = { ad ->
        kapsam.launch { dao.guncelle(v.kulup.copy(ad = ad)) }
    }, onKapat = { adDegistir = false })
    if (ogretmenEkle) MetinDialog("Öğretmen ekle", "Adı soyadı", "", onKaydet = { ad ->
        kapsam.launch { dao.ogretmenEkle(KulupOgretmeni(kulupId = v.kulup.id, adSoyad = ad)) }
    }, onKapat = { ogretmenEkle = false })
    if (sil) OnayDialog(
        "Kulübü sil", "“${v.kulup.ad}” ve bütün öğrenci, plan ve etkinlik kayıtları silinecek.",
        onOnay = { kapsam.launch { dao.sil(v.kulup.id); onSilindi() } }, onKapat = { sil = false },
    )
}

@Composable
private fun OgrencilerSekmesi(v: KulupVerisi, snackbar: SnackbarHostState) {
    val depo = LocalDepo.current
    val dao = depo.db.kulupDao()
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var duzenlenen by remember { mutableStateOf<KulupOgrencisi?>(null) }
    var yeni by remember { mutableStateOf(false) }
    var yapistir by remember { mutableStateOf(false) }
    var bulunan by remember { mutableStateOf<List<OgrenciListesi.Ogrenci>?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }

    val dosyaSec = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        kapsam.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val ad = baglam.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }.orEmpty()
                    val veri = baglam.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Dosya açılamadı")
                    OgrenciListesi.dosyadan(ad, veri)
                }
            }.onSuccess { bulunan = it }.onFailure { hata = it.message ?: "Liste okunamadı" }
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            BilgiKarti {
                Text("${v.ogrenciler.size} öğrenci", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("e-Okul'dan aldığınız Excel listesini seçin ya da e-Okul ekranındaki listeyi kopyalayıp yapıştırın. Liste telefonda kalır.",
                    style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Button(onClick = { dosyaSec.launch(arrayOf("*/*")) }) { Text("Dosyadan") }
                    OutlinedButton(onClick = { yapistir = true }) { Text("Yapıştır") }
                    OutlinedButton(onClick = { yeni = true }) { Text("Ekle") }
                }
            }
        }
        items(v.ogrenciler.sortedWith(compareBy({ OgrenciListesi.sinifSirasi(it.sinif) }, { it.adSoyad })), key = { it.id }) { o ->
            Row(Modifier.fillMaxWidth().clickable { duzenlenen = o }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(com.okulevrak.app.belge.AdBicimi.duzelt(o.adSoyad), style = MaterialTheme.typography.bodyLarge)
                    Text(listOf(o.sinif, o.okulNo.takeIf { it.isNotBlank() }?.let { "No $it" }).filterNotNull().joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                o.gorev?.let { AssistChip(onClick = { duzenlenen = o }, label = { Text(it) }) }
            }
            HorizontalDivider()
        }
    }

    if (yeni || duzenlenen != null) OgrenciDialog(
        mevcut = duzenlenen,
        onKaydet = { o -> kapsam.launch { dao.ogrenciKaydet(o.copy(kulupId = v.kulup.id)); KulupDoldurucu.doldur(depo.db, v.kulup.id) } },
        onSil = { duzenlenen?.let { o -> kapsam.launch { dao.ogrenciSil(o.id); KulupDoldurucu.doldur(depo.db, v.kulup.id) } } },
        onKapat = { yeni = false; duzenlenen = null },
    )
    if (yapistir) YapistirDialog(onOku = { metin ->
        val l = OgrenciListesi.metinden(metin)
        if (l.isEmpty()) hata = "Yapıştırılan metinde öğrenci bulunamadı." else bulunan = l
    }, onKapat = { yapistir = false })
    bulunan?.let { liste ->
        val yeniler = liste.filter { b -> v.ogrenciler.none { o -> (b.okulNo.isNotEmpty() && o.okulNo == b.okulNo) || o.adSoyad == b.adSoyad } }
        IceAktarmaDialog(liste, yeniler.size, onEkle = {
            kapsam.launch {
                dao.ogrencileriEkle(yeniler.map { KulupOgrencisi(kulupId = v.kulup.id, okulNo = it.okulNo, adSoyad = it.adSoyad, sinif = it.sinif) })
                KulupDoldurucu.doldur(depo.db, v.kulup.id) // katılımcı sayıları güncellenir
                snackbar.showSnackbar("${yeniler.size} öğrenci eklendi")
            }
        }, onKapat = { bulunan = null })
    }
    hata?.let { m -> BilgiDialog("Liste okunamadı", m) { hata = null } }
}

@Composable
private fun PlanSekmesi(v: KulupVerisi, onBelge: (String) -> Unit) {
    val dao = LocalDepo.current.db.kulupDao()
    val kapsam = rememberCoroutineScope()
    var duzenlenen by remember { mutableStateOf<KulupPlanSatiri?>(null) }
    var yeniden by remember { mutableStateOf(false) }
    val db = LocalDepo.current.db
    fun olustur() = kapsam.launch { KulupDoldurucu.doldur(db, v.kulup.id, planiYenile = true) }
    val plan = v.plan.sortedBy { KulupBelgeleri.ayinSirasi(it.ay) * 10 + (it.hafta ?: 0) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (plan.isEmpty()) {
            item {
                BilgiKarti {
                    Text("Yıllık çalışma planı henüz yok", fontWeight = FontWeight.SemiBold)
                    Text("Eylül–Haziran için aylık çalışmalar, amaçlar ve belirli gün ve haftalarla bir taslak hazırlanır " +
                        "(${KulupPlanUretici.sablonAdi(v.kulup.ad)} şablonu). Sonra her ayı düzenleyebilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { olustur() }, modifier = Modifier.padding(top = 4.dp)) { Text("Planı oluştur") }
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onBelge("plan") }) {
                        Icon(Icons.Outlined.Description, contentDescription = null)
                        Text("Planı görüntüle", Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(onClick = { yeniden = true }) { Text("Yeniden oluştur") }
                }
                Text("Bir aya dokunarak düzenleyebilirsiniz.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
            items(plan, key = { it.id }) { s ->
                Card(Modifier.fillMaxWidth().clickable { duzenlenen = s }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(KulupBelgeleri.ayAdi(s.ay), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        s.etkinlik.lines().filter { it.isNotBlank() }.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                        if (s.hedef.isNotBlank()) Text("Amaç: ${s.hedef}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (s.belirliGun.isNotBlank()) Text(s.belirliGun.lines().joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    duzenlenen?.let { s ->
        PlanAyiDialog(s, onKaydet = { kapsam.launch { dao.planSatiriKaydet(it); KulupDoldurucu.doldur(db, v.kulup.id) } }, onKapat = { duzenlenen = null })
    }
    if (yeniden) OnayDialog("Planı yeniden oluştur", "Plandaki değişiklikleriniz silinecek; plan ve plandan hazırlanan etkinlikler yeniden oluşturulacak.", onayMetni = "Oluştur",
        onOnay = { olustur() }, onKapat = { yeniden = false })
}

@Composable
private fun EtkinliklerSekmesi(v: KulupVerisi) {
    val db = LocalDepo.current.db
    val dao = db.kulupDao()
    val kapsam = rememberCoroutineScope()
    val bugun = LocalDate.now(LocalZaman.current)
    var duzenlenen by remember { mutableStateOf<KulupEtkinlik?>(null) }
    var yeni by remember { mutableStateOf(false) }
    var yeniden by remember { mutableStateOf(false) }
    val gun by remember(v.kulup.id) { db.ayarDao().izle(KulupDoldurucu.gunAnahtari(v.kulup.id)) }.collectAsStateWithLifecycle(initialValue = null)
    val kulupGunu = gun?.toIntOrNull()?.coerceIn(1, 5) ?: DayOfWeek.THURSDAY.value
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            BilgiKarti {
                Text("Etkinlikler yıllık plandan hazırlandı", fontWeight = FontWeight.SemiBold)
                Text("Her ayın çalışmaları o ayın kulüp günlerine yerleştirildi; tatiller atlandı. Raporlar bu kayıtlardan oluşur. " +
                    "İsterseniz bir etkinliğe dokunup düzeltebilir ya da yeni ekleyebilirsiniz.", style = MaterialTheme.typography.bodySmall)
                SecimAlani("Kulüp günü", Bicim.GUN_UZUN[kulupGunu - 1], (1..5).map { Bicim.GUN_UZUN[it - 1] to it }, onSec = { g ->
                    kapsam.launch {
                        KulupDoldurucu.kulupGunuKaydet(db, v.kulup.id, DayOfWeek.of(g))
                        KulupDoldurucu.doldur(db, v.kulup.id)
                    }
                })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    OutlinedButton(onClick = { yeniden = true }) { Text("Plandan yeniden oluştur") }
                    OutlinedButton(onClick = { yeni = true }) { Text("Ekle") }
                }
            }
        }
        if (v.etkinlikler.isEmpty()) item { BosDurum("Henüz etkinlik kaydı yok") }
        items(v.etkinlikler, key = { it.id }) { e ->
            Card(Modifier.fillMaxWidth().clickable { duzenlenen = e }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(Bicim.tarihGunlu(e.tarih), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(e.baslik, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (e.aciklama.isNotBlank()) Text(e.aciklama, style = MaterialTheme.typography.bodyMedium)
                    com.okulevrak.app.kulup.EtkinlikOnerileri.urunTuru(e.baslik)?.let {
                        Text("${it.ad} hazırlanır: dokunup açın", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(listOfNotNull(
                        e.katilimciSayisi.takeIf { it > 0 }?.let { "$it öğrenci" },
                        e.toplumHizmetiSaati.takeIf { it > 0 }?.let { "$it saat toplum hizmeti" },
                    ).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (yeniden) OnayDialog("Etkinlikleri yeniden oluştur", "Plandan hazırlanan etkinlikler plana göre yeniden oluşturulacak; elle eklediğiniz etkinlikler kalır.",
        onayMetni = "Oluştur", onOnay = { kapsam.launch { KulupDoldurucu.doldur(db, v.kulup.id) } }, onKapat = { yeniden = false })
    if (yeni || duzenlenen != null) EtkinlikDialog(
        mevcut = duzenlenen,
        varsayilanTarih = bugun,
        varsayilanKatilim = v.ogrenciler.size,
        kulupAd = v.kulup.ad,
        plan = v.plan,
        onKaydet = { e -> kapsam.launch { dao.etkinlikKaydet(e.copy(kulupId = v.kulup.id)) } },
        onSil = { duzenlenen?.let { e -> kapsam.launch { dao.etkinlikSil(e.id) } } },
        onKapat = { yeni = false; duzenlenen = null },
    )
}

@Composable
private fun RaporlarSekmesi(v: KulupVerisi, onBelge: (String) -> Unit) {
    val bugun = LocalDate.now(LocalZaman.current)
    val aylar = generateSequence(YearMonth.from(v.yil.baslangic)) { it.plusMonths(1) }.takeWhile { it <= YearMonth.from(v.yil.bitis) }.toList()
    var ay by rememberSaveable { mutableStateOf(YearMonth.from(bugun).coerceIn(aylar.first(), aylar.last()).toString()) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Belgeler önce uygulamada görüntülenir; isterseniz PDF ya da Word olarak indirilir. Raporlar etkinlik kayıtlarından hazırlanır.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { Text("Yönetmelik belgeleri", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
        item { BelgeKarti("Yıllık çalışma planı (EK-7/b)", "Müdür onayına sunulan plan: tarih, amaç, yapılacak etkinlikler") { onBelge("plan") } }
        item { BelgeKarti("Öğrenci listesi", "Kulüp ve toplum hizmetine katılan öğrenciler; sosyal etkinlikler kuruluna verilir") { onBelge("liste") } }
        item { BelgeKarti("Toplantı tutanakları (karar defteri)", "Her ayın ilk kulüp toplantısı; temsilci seçimi, gündem ve kararlar") { onBelge("tutanak") } }
        item { BelgeKarti("Veli izin belgeleri (EK-5)", "Her öğrenci için hazır; sayfada iki belge") { onBelge("veli") } }
        item { BelgeKarti("Katılım belgeleri (EK-1)", "Bütün kulüp öğrencilerine, müdür imzalı") { onBelge("katilim") } }
        item { BelgeKarti("Başarı belgeleri (EK-2)", "Üstün gayret gösteren öğrencilere; öğrencileri siz seçersiniz") { onBelge("basari") } }
        item { Text("Faaliyet raporları", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp)) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Aylık faaliyet raporu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val secili = YearMonth.parse(ay)
                    SecimAlani("Ay", "${KulupBelgeleri.ayAdi(secili.monthValue)} ${secili.year}",
                        aylar.map { "${KulupBelgeleri.ayAdi(it.monthValue)} ${it.year}" to it.toString() }, onSec = { ay = it })
                    Button(onClick = { onBelge("ay-$ay") }) { Text("Raporu görüntüle") }
                }
            }
        }
        item { BelgeKarti("1. dönem faaliyet raporu", "Eylül – Ocak") { onBelge("donem1") } }
        item { BelgeKarti("2. dönem faaliyet raporu", "Şubat – Haziran") { onBelge("donem2") } }
        item { BelgeKarti("Yıl sonu faaliyet raporu", "Bütün yıl, kulüp temsilcisi ve öğrenci listesiyle") { onBelge("yil") } }
    }
}

@Composable
private fun BelgeKarti(baslik: String, aciklama: String, onAc: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onAc)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            com.okulevrak.app.ui.YuvarlakSimge(Icons.Outlined.Description, MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(baslik, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(aciklama, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
