package com.okulevrak.app.ui.screens.odev

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.bildirim.HatirlatmaPlanlayici
import com.okulevrak.app.data.model.KitapDurumu
import com.okulevrak.app.data.model.KitapKontrolKaydi
import com.okulevrak.app.data.model.KitapKontrolu
import com.okulevrak.app.data.model.Odev
import com.okulevrak.app.data.model.OdevDurumu
import com.okulevrak.app.data.model.OdevAtamasi
import com.okulevrak.app.data.model.OdevKontrolu
import com.okulevrak.app.data.model.OdevTuru
import com.okulevrak.app.data.model.ProjeDegerlendirmesi
import com.okulevrak.app.domain.OdevTakvimi.ad
import com.okulevrak.app.domain.OdevTakvimi.kisa
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.domain.OdevTakvimi
import com.okulevrak.app.domain.SinifDersi
import com.okulevrak.app.kulup.OgrenciListesi
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.OnayDialog
import com.okulevrak.app.ui.TarihSecDialog
import com.okulevrak.app.ui.YuvarlakSimge
import com.okulevrak.app.ui.theme.OkulTema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

// =====================================================================================================================
// Ödev sekmesi: sınıflar
// =====================================================================================================================

@Composable
fun OdevSiniflariEkrani(onSinif: (Long) -> Unit) {
    val depo = LocalDepo.current
    val bugun = LocalDate.now(LocalZaman.current)
    val siniflar by depo.dersVerilenSiniflar.collectAsStateWithLifecycle(initialValue = null)
    val odevler by depo.yilinOdevleri.collectAsStateWithLifecycle(initialValue = emptyList())
    val kontroller by depo.yilinOdevKontrolleri.collectAsStateWithLifecycle(initialValue = emptyList())
    val sayilar by depo.db.odevDao().ogrenciSayilari().collectAsStateWithLifecycle(initialValue = emptyList())
    val snackbar = remember { SnackbarHostState() }
    val yukle = rememberListeYukleyici(siniflar.orEmpty(), null, snackbar)

    EkranIskeleti(
        baslik = "Sınıf takibi",
        snackbar = snackbar,
        eylemler = { IconButton(onClick = yukle.dosya) { Icon(Icons.Outlined.FileUpload, contentDescription = "Öğrenci listelerini yükle") } },
    ) { ic ->
        val l = siniflar ?: return@EkranIskeleti
        if (l.isEmpty()) {
            BosDurum("Ders verdiğiniz sınıf yok", "Ders programı yüklenince sınıflarınız burada görünür.", Modifier.padding(ic))
            return@EkranIskeleti
        }
        val isaretli = kontroller.map { it.odevId }.toSet()
        LazyColumn(Modifier.fillMaxSize().padding(ic), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (sayilar.isEmpty()) {
                item {
                    BilgiKarti {
                        Text("Önce öğrenci listelerini yükleyin", fontWeight = FontWeight.SemiBold)
                        Text("e-Okul'dan aldığınız sınıf listelerini (Excel) seçin; öğrenciler sınıflarına kendiliğinden dağıtılır. " +
                            "Listeler yalnızca bu telefonda tutulur.", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            Button(onClick = yukle.dosya) { Text("Listeleri yükle") }
                            OutlinedButton(onClick = yukle.yapistir) { Text("Yapıştır") }
                        }
                    }
                }
            }
            items(l, key = { it.id }) { s ->
                val sOdev = odevler.filter { it.sinifId == s.id }
                val bugunku = sOdev.count { it.teslim == bugun }
                val bekleyen = OdevTakvimi.kontrolBekleyen(sOdev, isaretli, bugun).count { it.teslim != bugun }
                SinifKarti(s, sayilar.firstOrNull { it.sinifId == s.id }?.sayi ?: 0, sOdev.size, bugunku, bekleyen) { onSinif(s.id) }
            }
        }
    }
    yukle.Dialoglar()
}

@Composable
private fun SinifKarti(s: Sinif, ogrenci: Int, odev: Int, bugunku: Int, bekleyen: Int, onTikla: () -> Unit) {
    val r = OkulTema.renkler.sinif(s.ad)
    val cs = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onTikla),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(76.dp).height(76.dp).background(r.zemin), contentAlignment = Alignment.Center) {
                Text(s.ad, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = r.zeminUstu)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (ogrenci == 0) "Öğrenci listesi yok" else "$ogrenci öğrenci · $odev ödev",
                    style = MaterialTheme.typography.bodyLarge, color = if (ogrenci == 0) cs.onSurfaceVariant else cs.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (bugunku > 0) Rozet("Bugün kontrol: $bugunku", cs.secondary, cs.onSecondary)
                    if (bekleyen > 0) Rozet("Kontrol bekleyen: $bekleyen", cs.errorContainer, cs.onErrorContainer)
                }
            }
        }
    }
}

@Composable
fun Rozet(metin: String, zemin: androidx.compose.ui.graphics.Color, yazi: androidx.compose.ui.graphics.Color) {
    Surface(shape = RoundedCornerShape(50), color = zemin) {
        Text(metin, Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold, color = yazi)
    }
}

// =====================================================================================================================
// Sınıf sayfası: Ödevler · Kitap · Ders içi · Tahtaya kalkma · Öğrenciler
// =====================================================================================================================

@Composable
fun SinifOdevEkrani(
    sinifId: Long,
    ilkSekme: Int,
    onGeri: () -> Unit,
    onOdevVer: () -> Unit,
    onOdevAc: (Long) -> Unit,
    onKitapAc: (Long) -> Unit,
    onDavranis: (LocalDate, Int?, com.okulevrak.app.data.model.DavranisTuru) -> Unit = { _, _, _ -> },
    onDonemOlcek: (tur: Int, ogrenciId: Long?, donem: Int) -> Unit = { _, _, _ -> },
    onProjeOlcek: (odevId: Long?, ogrenciId: Long?) -> Unit = { _, _ -> },
) {
    val depo = LocalDepo.current
    val siniflar by depo.dersVerilenSiniflar.collectAsStateWithLifecycle(initialValue = emptyList())
    val sinif = siniflar.firstOrNull { it.id == sinifId }
    var sekme by rememberSaveable { mutableStateOf(ilkSekme) }
    val snackbar = remember { SnackbarHostState() }
    EkranIskeleti(baslik = sinif?.ad ?: "Sınıf", geri = onGeri, snackbar = snackbar) { ic ->
        Column(Modifier.fillMaxSize().padding(ic)) {
            androidx.compose.material3.ScrollableTabRow(selectedTabIndex = sekme, edgePadding = 0.dp) {
                listOf("Ödevler", "Kitap", "Ders içi", "Tahtaya kalkma", "Öğrenciler", "Dönem notları").forEachIndexed { i, a ->
                    Tab(selected = sekme == i, onClick = { sekme = i }, text = { Text(a) })
                }
            }
            when (sekme) {
                0 -> OdevlerSekmesi(sinifId, onOdevVer, onOdevAc, onOgrenciler = { sekme = 4 })
                1 -> KitapSekmesi(sinifId, onKitapAc, onOgrenciler = { sekme = 4 })
                2 -> DavranisSekmesi(sinifId, onDavranis, onOgrenciler = { sekme = 4 })
                3 -> TahtaSekmesi(sinifId, onOgrenciler = { sekme = 4 })
                4 -> OgrencilerSekmesi(sinifId, siniflar, snackbar)
                else -> DonemNotlariSekmesi(sinifId, snackbar, onDonemOlcek, onProjeOlcek)
            }
        }
    }
}

@Composable
private fun OdevlerSekmesi(sinifId: Long, onOdevVer: () -> Unit, onOdevAc: (Long) -> Unit, onOgrenciler: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val bugun = LocalDate.now(LocalZaman.current)
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val y = yil ?: return
    val odevlerHepsi by remember(y.id) { dao.odevler(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val kontroller by remember(y.id) { dao.sinifinOdevKontrolleri(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val ogrenciler by remember { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val atamalar by remember(y.id) { dao.sinifinAtamalari(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var cizelge by rememberSaveable { mutableStateOf(false) }
    var turSecimi by rememberSaveable { mutableStateOf<OdevTuru?>(null) }
    val sirali = sirala(ogrenciler)
    val harita = kontroller.associateBy { it.odevId to it.ogrenciId }
    val odevAtamalari = atamalar.groupBy { it.odevId }
    val odevler = odevlerHepsi.filter { turSecimi == null || it.tur == turSecimi }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onOdevVer) {
                    Icon(Icons.AutoMirrored.Outlined.Assignment, contentDescription = null)
                    Text("Ödev ver", Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.weight(1f))
                FilterChip(selected = !cizelge, onClick = { cizelge = false }, label = { Text("Liste") })
                FilterChip(selected = cizelge, onClick = { cizelge = true }, label = { Text("Çizelge") })
            }
        }
        if (odevlerHepsi.any { it.tur != OdevTuru.EV }) item {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(selected = turSecimi == null, onClick = { turSecimi = null }, label = { Text("Hepsi") }) }
                items(OdevTuru.entries.filter { t -> odevlerHepsi.any { it.tur == t } }) { t ->
                    val n = odevlerHepsi.count { it.tur == t }
                    FilterChip(selected = turSecimi == t, onClick = { turSecimi = t }, label = { Text("${turKisaAdi(t)} ($n)") })
                }
            }
        }
        if (ogrenciler.isEmpty()) item { OgrenciYokKarti(onOgrenciler) }
        if (odevler.isEmpty()) {
            item { BosDurum("Henüz ödev yok", "Derste verdiğiniz ödevi \"Ödev ver\" ile kaydedin; teslim günü ders saatinde hatırlatılır.") }
        } else if (cizelge && sirali.isNotEmpty()) {
            val sutunlar = odevler.sortedBy { it.verilis }.map { it.id to it.teslim }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val turler = odevler.associate { it.id to it.tur }
                        Cizelge(sirali, sutunlar, { o, s -> harita[o to s]?.durum }, ::odevSimgesi, { renk(it) }, onOdevAc,
                            kapsamda = { o, s -> odevAtamalari[o]?.let { l -> l.any { it.ogrenciId == s } } ?: true },
                            sutunAlt = { turler[it]?.kisa },
                            sonSutun = { o ->
                                val l = kontroller.filter { it.ogrenciId == o.id }
                                "${l.count { it.durum == OdevDurumu.YAPTI }}/${l.count { it.durum != OdevDurumu.KONTROLDE_YOK && it.durum != OdevDurumu.VERILISTE_YOK }}"
                            })
                        Text("Sütunlar teslim günleridir; dokununca o ödevin listesi açılır. Toplam: yaptığı / sorumlu olduğu ödev.\n" +
                            OdevTakvimi.ODEV_ACIKLAMA, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(odevler, key = { it.id }) { o ->
                val k = kontroller.filter { it.odevId == o.id }
                OdevKarti(o, k, OdevTakvimi.sorumlular(ogrenciler, odevAtamalari[o.id].orEmpty()).size, odevAtamalari[o.id] != null, bugun) { onOdevAc(o.id) }
            }
        }
    }
}

@Composable
private fun OgrenciYokKarti(onOgrenciler: () -> Unit) {
    BilgiKarti(renk = MaterialTheme.colorScheme.tertiaryContainer) {
        Text("Bu sınıfın öğrenci listesi yok", fontWeight = FontWeight.SemiBold)
        Text("Kontrol listesi için öğrencileri \"Öğrenciler\" sekmesinden yükleyin (e-Okul listesi ya da elle).",
            style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = onOgrenciler) { Text("Öğrencilere git") }
    }
}

@Composable
fun OdevKarti(o: Odev, kontroller: List<OdevKontrolu>, ogrenciSayisi: Int, secilenlere: Boolean, bugun: LocalDate, onTikla: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bekliyor = !o.teslim.isAfter(bugun) && kontroller.isEmpty()
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onTikla),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Teslim: ${Bicim.gun(o.teslim)} ${kisaTarih(o.teslim)}" + (o.teslimDersNo?.let { " · $it. ders" } ?: ""),
                    style = MaterialTheme.typography.labelLarge, color = cs.primary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                when {
                    o.teslim == bugun && kontroller.isEmpty() -> Rozet("Bugün kontrol", cs.secondary, cs.onSecondary)
                    bekliyor -> Rozet("Kontrol bekliyor", cs.errorContainer, cs.onErrorContainer)
                }
            }
            if (o.tur != OdevTuru.EV || secilenlere) {
                Text(o.tur.ad + if (secilenlere) " · $ogrenciSayisi öğrenciye" else "", style = MaterialTheme.typography.labelLarge,
                    color = cs.tertiary, fontWeight = FontWeight.SemiBold)
            }
            Text(o.icerik, style = MaterialTheme.typography.bodyLarge, maxLines = 4, overflow = TextOverflow.Ellipsis)
            Text("Verildi: ${Bicim.tarih(o.verilis)}" + (o.verilisDersNo?.let { " · $it. ders" } ?: ""),
                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            if (kontroller.isNotEmpty()) {
                Ozet(OdevDurumu.entries.map { d -> d to kontroller.count { it.durum == d } }, (ogrenciSayisi - kontroller.size).coerceAtLeast(0),
                    ::odevSimgesi) { renk(it) }
            }
        }
    }
}

@Composable
private fun KitapSekmesi(sinifId: Long, onKitapAc: (Long) -> Unit, onOgrenciler: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val bugun = LocalDate.now(LocalZaman.current)
    val kapsam = rememberCoroutineScope()
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val y = yil ?: return
    val kontroller by remember(y.id) { dao.kitapKontrolleri(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val kayitlar by remember(y.id) { dao.sinifinKitapKayitlari(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val ogrenciler by remember { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var cizelge by rememberSaveable { mutableStateOf(false) }
    val sirali = sirala(ogrenciler)
    val harita = kayitlar.associateBy { it.kontrolId to it.ogrenciId }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { kapsam.launch { onKitapAc(kitapKontroluAc(depo, y.id, sinifId, bugun, null)) } }) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null)
                    Text("Bugün kontrol et", Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.weight(1f))
                FilterChip(selected = !cizelge, onClick = { cizelge = false }, label = { Text("Liste") })
                FilterChip(selected = cizelge, onClick = { cizelge = true }, label = { Text("Çizelge") })
            }
        }
        if (ogrenciler.isEmpty()) item { OgrenciYokKarti(onOgrenciler) }
        if (kontroller.isEmpty()) {
            item { BosDurum("Henüz kitap kontrolü yok", "Derste \"Bugün kontrol et\" ile kitabını getirmeyenleri işaretleyin.") }
        } else if (cizelge && sirali.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Cizelge(sirali, kontroller.sortedBy { it.tarih }.map { it.id to it.tarih }, { k, o -> harita[k to o]?.durum }, ::kitapSimgesi,
                            { renk(it) }, onKitapAc,
                            sonSutun = { o ->
                                val k = kayitlar.filter { it.ogrenciId == o.id && it.durum != KitapDurumu.OKULDA_YOK }
                                "${k.count { it.durum == KitapDurumu.GETIRDI }}/${k.size}"
                            })
                        Text("Sütunlar kontrol günleridir; dokununca o kontrol açılır. Toplam: getirdiği / okulda olduğu kontrol.\n" +
                            OdevTakvimi.KITAP_ACIKLAMA, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(kontroller, key = { it.id }) { k ->
                val l = kayitlar.filter { it.kontrolId == k.id }
                Card(
                    Modifier.fillMaxWidth().clickable { onKitapAc(k.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(Bicim.tarihGunlu(k.tarih) + (k.dersNo?.let { " · $it. ders" } ?: ""), style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                        if (k.not.isNotBlank()) Text(k.not, style = MaterialTheme.typography.bodyMedium)
                        Ozet(KitapDurumu.entries.map { d -> d to l.count { it.durum == d } }, (ogrenciler.size - l.size).coerceAtLeast(0),
                            ::kitapSimgesi) { renk(it) }
                    }
                }
            }
        }
    }
}

/** Sınıfın o günkü kitap kontrolünü açar; yoksa oluşturur. */
suspend fun kitapKontroluAc(depo: com.okulevrak.app.data.Depo, yilId: Long, sinifId: Long, tarih: LocalDate, dersNo: Int?): Long {
    val dao = depo.db.odevDao()
    dao.gununKitapKontrolu(sinifId, tarih)?.let { return it.id }
    return dao.kitapKontroluKaydet(KitapKontrolu(yilId = yilId, sinifId = sinifId, tarih = tarih, dersNo = dersNo))
}

@Composable
private fun OgrencilerSekmesi(sinifId: Long, siniflar: List<Sinif>, snackbar: SnackbarHostState) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val kapsam = rememberCoroutineScope()
    val ogrenciler by remember { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val yukle = rememberListeYukleyici(siniflar, sinifId, snackbar)
    var duzenlenen by remember { mutableStateOf<SinifOgrencisi?>(null) }
    var yeni by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            BilgiKarti {
                Text("${ogrenciler.size} öğrenci", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("e-Okul'dan aldığınız sınıf listesini (Excel) seçin ya da listeyi kopyalayıp yapıştırın. Liste yalnızca bu telefonda kalır.",
                    style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Button(onClick = yukle.dosya) { Text("Dosyadan") }
                    OutlinedButton(onClick = yukle.yapistir) { Text("Yapıştır") }
                    OutlinedButton(onClick = { yeni = true }) { Text("Ekle") }
                }
            }
        }
        itemsIndexed(sirala(ogrenciler), key = { _, o -> o.id }) { i, o ->
            Row(Modifier.fillMaxWidth().clickable { duzenlenen = o }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                NoKutusu(o, i + 1)
                Text(adi(o), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
            HorizontalDivider()
        }
    }
    yukle.Dialoglar()
    if (yeni || duzenlenen != null) OgrenciDuzenleDialog(
        mevcut = duzenlenen,
        onKaydet = { ad, no -> kapsam.launch { com.okulevrak.app.domain.SinifOgrencileri.kaydet(depo.db, (duzenlenen ?: SinifOgrencisi(sinifId = sinifId, okulNo = "", adSoyad = "")).copy(adSoyad = ad, okulNo = no)) } },
        onSil = { duzenlenen?.let { o -> kapsam.launch { dao.ogrenciSil(o.id) } } },
        onKapat = { yeni = false; duzenlenen = null },
    )
}

@Composable
private fun OgrenciDuzenleDialog(mevcut: SinifOgrencisi?, onKaydet: (String, String) -> Unit, onSil: () -> Unit, onKapat: () -> Unit) {
    var ad by remember { mutableStateOf(mevcut?.adSoyad.orEmpty()) }
    var no by remember { mutableStateOf(mevcut?.okulNo.orEmpty()) }
    var sil by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(if (mevcut == null) "Öğrenci ekle" else "Öğrenci") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ad, { ad = it }, label = { Text("Adı soyadı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(no, { no = it }, label = { Text("Okul no") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (mevcut != null) TextButton(onClick = { sil = true }) { Text("Öğrenciyi sil", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(enabled = ad.isNotBlank(), onClick = { onKaydet(ad.trim(), no.trim()); onKapat() }) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
    if (sil) OnayDialog("Öğrenciyi sil", "Öğrencinin bütün ödev ve kitap kontrol işaretleri de silinecek.",
        onOnay = { onSil(); onKapat() }, onKapat = { sil = false })
}

/** e-Okul listesini dosyadan ya da yapıştırarak okuyup sınıflara dağıtan yükleyici. */
class ListeYukleyici(val dosya: () -> Unit, val yapistir: () -> Unit, val Dialoglar: @Composable () -> Unit)

@Composable
fun rememberListeYukleyici(siniflar: List<Sinif>, sinifId: Long?, snackbar: SnackbarHostState): ListeYukleyici {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var bulunan by remember { mutableStateOf<Map<Long, List<OgrenciListesi.Ogrenci>>?>(null) }
    var bulunanSayi by remember { mutableStateOf(0) }
    var yapistir by remember { mutableStateOf(false) }
    var hata by remember { mutableStateOf<String?>(null) }

    fun isle(l: List<OgrenciListesi.Ogrenci>) {
        if (l.isEmpty()) { hata = "Listede öğrenci bulunamadı."; return }
        val d = OdevTakvimi.dagit(l, siniflar, sinifId)
        if (d.isEmpty()) {
            hata = if (sinifId != null) "Listedeki öğrenciler bu sınıfa ait görünmüyor (${l.map { it.sinif }.distinct().take(3).joinToString()})."
            else "Listedeki sınıflar (${l.map { it.sinif }.distinct().take(4).joinToString()}) ders verdiğiniz sınıflarla eşleşmedi."
            return
        }
        bulunanSayi = l.size
        bulunan = d
    }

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
            }.onSuccess(::isle).onFailure { hata = it.message ?: "Liste okunamadı" }
        }
    }

    return ListeYukleyici(
        dosya = { dosyaSec.launch(arrayOf("*/*")) },
        yapistir = { yapistir = true },
        Dialoglar = {
            if (yapistir) YapistirmaDialog(onOku = { isle(OgrenciListesi.metinden(it)) }, onKapat = { yapistir = false })
            bulunan?.let { d ->
                var mevcut by remember(d) { mutableStateOf<Map<Long, List<SinifOgrencisi>>>(emptyMap()) }
                LaunchedEffect(d) { mevcut = d.keys.associateWith { dao.ogrencileriGetir(it) } }
                fun yeniler(id: Long) = d.getValue(id).filter { b ->
                    mevcut[id].orEmpty().none { o -> (b.okulNo.isNotEmpty() && o.okulNo == b.okulNo) || o.adSoyad.equals(b.adSoyad, true) }
                }
                val toplam = d.keys.sumOf { yeniler(it).size }
                AlertDialog(
                    onDismissRequest = { bulunan = null },
                    title = { Text("$bulunanSayi öğrenci bulundu") },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            d.forEach { (id, l) ->
                                val ad = siniflar.firstOrNull { it.id == id }?.ad ?: "?"
                                val y = yeniler(id).size
                                Text("$ad: ${l.size} öğrenci" + if (y < l.size) " ($y yeni)" else "", fontWeight = FontWeight.SemiBold)
                            }
                            if (bulunanSayi > d.values.sumOf { it.size }) {
                                Text("${bulunanSayi - d.values.sumOf { it.size }} öğrencinin sınıfı ders verdiğiniz sınıflarla eşleşmedi; eklenmeyecek.",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(enabled = toplam > 0, onClick = {
                            kapsam.launch {
                                d.keys.forEach { id ->
                                    val bas = com.okulevrak.app.domain.TahtaSecici.baslangic(dao.ogrencileriGetir(id), dao.sinifinTahtaKayitlari(id))
                                    dao.ogrencileriEkle(yeniler(id).map { SinifOgrencisi(sinifId = id, okulNo = it.okulNo, adSoyad = it.adSoyad, tahtaBaslangic = bas) })
                                }
                                bulunan = null
                                snackbar.showSnackbar("$toplam öğrenci eklendi")
                            }
                        }) { Text("$toplam öğrenciyi ekle") }
                    },
                    dismissButton = { TextButton(onClick = { bulunan = null }) { Text("Vazgeç") } },
                )
            }
            hata?.let { m ->
                AlertDialog(onDismissRequest = { hata = null }, title = { Text("Liste okunamadı") }, text = { Text(m) },
                    confirmButton = { TextButton(onClick = { hata = null }) { Text("Tamam") } })
            }
        },
    )
}

@Composable
private fun YapistirmaDialog(onOku: (String) -> Unit, onKapat: () -> Unit) {
    var metin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Listeyi yapıştır") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("e-Okul'daki sınıf listesini seçip kopyalayın ve buraya yapıştırın. Her satırda okul no ve ad soyad olmalı.",
                    style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(metin, { metin = it }, minLines = 6, modifier = Modifier.fillMaxWidth().height(240.dp),
                    placeholder = { Text("1234  Ayşe Yılmaz  9-C") })
            }
        },
        confirmButton = { TextButton(enabled = metin.isNotBlank(), onClick = { onOku(metin); onKapat() }) { Text("Oku") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

// =====================================================================================================================
// Ödev kontrol listesi
// =====================================================================================================================

@Composable
fun OdevKontrolEkrani(odevId: Long, onGeri: () -> Unit, onDuzenle: (sinifId: Long) -> Unit, onOlcek: (ogrenciId: Long?) -> Unit = {}) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val odev by remember { dao.odev(odevId) }.collectAsStateWithLifecycle(initialValue = null)
    val o = odev
    val ogrenciler by remember(o?.sinifId) { o?.let { dao.ogrenciler(it.sinifId) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val kontroller by remember { dao.odevKontrolleri(odevId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val atamalar by remember { dao.atamalar(odevId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val siniflar by depo.dersVerilenSiniflar.collectAsStateWithLifecycle(initialValue = emptyList())
    var sil by remember { mutableStateOf(false) }
    val durum = kontroller.associate { it.ogrenciId to it.durum }
    val sorumlu = OdevTakvimi.sorumlular(ogrenciler, atamalar)
    val konular = atamalar.associate { it.ogrenciId to it.konu }
    val degerlendirmeler by remember { dao.projeDegerlendirmeleri(odevId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val puanlar = degerlendirmeler.associate { it.ogrenciId to it }
    var olcekOgrenci by remember { mutableStateOf<SinifOgrencisi?>(null) }

    EkranIskeleti(
        baslik = (o?.tur?.takeIf { it != OdevTuru.EV }?.ad ?: "Ödev kontrolü") + (o?.let { s -> siniflar.firstOrNull { it.id == s.sinifId }?.ad?.let { " · $it" } } ?: ""),
        geri = onGeri,
        eylemler = {
            if (o != null) {
                IconButton(onClick = { onDuzenle(o.sinifId) }) { Icon(Icons.Outlined.Edit, contentDescription = "Ödevi düzenle") }
                IconButton(onClick = { sil = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Ödevi sil") }
            }
        },
    ) { ic ->
        if (o == null) return@EkranIskeleti
        val sirali = sirala(sorumlu)
        LazyColumn(Modifier.fillMaxSize().padding(ic), contentPadding = PaddingValues(16.dp)) {
            item {
                BilgiKarti(renk = MaterialTheme.colorScheme.primaryContainer) {
                    if (o.tur != OdevTuru.EV || atamalar.isNotEmpty()) {
                        Text(o.tur.ad + if (atamalar.isNotEmpty()) " · ${sorumlu.size} öğrenciye verildi" else " · bütün sınıf",
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                    Text(o.icerik, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Verildi: ${Bicim.tarihGunlu(o.verilis)}" + (o.verilisDersNo?.let { " · $it. ders" } ?: ""), style = MaterialTheme.typography.bodySmall)
                    Text("Teslim: ${Bicim.tarihGunlu(o.teslim)}" + (o.teslimDersNo?.let { " · $it. ders" } ?: ""), style = MaterialTheme.typography.bodySmall)
                    if (o.tur == OdevTuru.PROJE) {
                        Text("Sonuç en geç ${Bicim.tarihGunlu(com.okulevrak.app.domain.ProjeOlcegi.duyuruSonGunu(o.teslim))} tarihine kadar öğrenciye duyurulur ve e-Okul'a işlenir (teslimden sonraki 10 işgünü).",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (o.tur == OdevTuru.PROJE) {
                    TextButton(onClick = { onOlcek(null) }) { Text("Boş ölçek formunu göster / yazdır") }
                }
                Spacer(Modifier.height(10.dp))
                Ozet(OdevDurumu.entries.map { d -> d to kontroller.count { it.durum == d } }, sorumlu.count { it.id !in durum },
                    ::odevSimgesi) { renk(it) }
                if (sorumlu.isNotEmpty() && sorumlu.any { it.id !in durum }) {
                    TextButton(onClick = {
                        kapsam.launch {
                            dao.odevKontrolleriKaydet(sorumlu.filter { it.id !in durum }.map { OdevKontrolu(odevId, it.id, OdevDurumu.YAPTI) })
                        }
                    }) { Text("İşaretlenmeyenlerin hepsi: + Yaptı") }
                }
                if (ogrenciler.isEmpty()) {
                    Text("Bu sınıfın öğrenci listesi yok. Ödev sekmesinde sınıfı açıp \"Öğrenciler\"den yükleyin.",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
                }
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }
            itemsIndexed(sirali, key = { _, s -> s.id }) { i, s ->
                val dg = puanlar[s.id]
                val alt = listOfNotNull(
                    konular[s.id]?.takeIf { it.isNotBlank() }?.let { "Konu: $it" },
                    dg?.let { "Puan: " + com.okulevrak.app.domain.ProjeOlcegi.ozet(com.okulevrak.app.domain.ProjeOlcegi.puan(com.okulevrak.app.domain.ProjeOlcegi.duzeyleriOku(it.duzeyler))) },
                    if (o.tur == OdevTuru.PROJE && durum[s.id] == OdevDurumu.YAPMADI && dg == null) "Teslim etmedi: özürsüzse puanlanmaz, e-Okul'a “G” yazılır" else null,
                ).joinToString("\n").ifBlank { null }
                OgrenciSatiri(i + 1, s, OdevDurumu.entries, durum[s.id], ::odevSecenekMetni, { renk(it) }, alt = alt) { yeni ->
                    kapsam.launch {
                        if (yeni == null) dao.odevKontroluSil(odevId, s.id) else dao.odevKontroluKaydet(OdevKontrolu(odevId, s.id, yeni))
                    }
                }
                if (o.tur == OdevTuru.PROJE) {
                    TextButton(onClick = { olcekOgrenci = s }, modifier = Modifier.padding(start = 40.dp)) {
                        Text(if (dg == null) "Ölçekle değerlendir" else "Değerlendirmeyi düzenle")
                    }
                }
                HorizontalDivider()
            }
        }
    }
    olcekOgrenci?.let { ogr ->
        ProjeOlcekDialog(adi(ogr), konular[ogr.id]?.takeIf { it.isNotBlank() }, puanlar[ogr.id],
            onKaydet = { d, y ->
                kapsam.launch {
                    dao.projeDegerlendirmesiKaydet(ProjeDegerlendirmesi(odevId, ogr.id, com.okulevrak.app.domain.ProjeOlcegi.duzeyleriYaz(d), y))
                    // Ölçekle puanlanan proje teslim edilmiş sayılır
                    if (durum[ogr.id] == null || durum[ogr.id] == OdevDurumu.YAPMADI) dao.odevKontroluKaydet(OdevKontrolu(odevId, ogr.id, OdevDurumu.YAPTI))
                }
                olcekOgrenci = null
            },
            onSil = { kapsam.launch { dao.projeDegerlendirmesiSil(odevId, ogr.id) }; olcekOgrenci = null },
            onYazdir = { onOlcek(ogr.id); olcekOgrenci = null },
            onKapat = { olcekOgrenci = null })
    }
    if (sil) OnayDialog("Ödevi sil", "Ödev ve kontrol listesindeki bütün işaretler silinecek.", onOnay = {
        kapsam.launch {
            dao.odevSil(odevId)
            HatirlatmaPlanlayici(baglam, depo).planla()
            onGeri()
        }
    }, onKapat = { sil = false })
}

// =====================================================================================================================
// Kitap kontrol listesi
// =====================================================================================================================

fun turKisaAdi(t: OdevTuru) = when (t) {
    OdevTuru.EV -> "Ödev"
    OdevTuru.PERFORMANS -> "Performans"
    OdevTuru.PROJE -> "Proje"
}

@Composable
fun KitapKontrolEkrani(kontrolId: Long, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val kapsam = rememberCoroutineScope()
    val kontrol by remember { dao.kitapKontrolu(kontrolId) }.collectAsStateWithLifecycle(initialValue = null)
    val k = kontrol
    val ogrenciler by remember(k?.sinifId) { k?.let { dao.ogrenciler(it.sinifId) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val kayitlar by remember { dao.kitapKayitlari(kontrolId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val siniflar by depo.dersVerilenSiniflar.collectAsStateWithLifecycle(initialValue = emptyList())
    var sil by remember { mutableStateOf(false) }
    var tarihSec by remember { mutableStateOf(false) }
    val durum = kayitlar.associate { it.ogrenciId to it.durum }

    EkranIskeleti(
        baslik = "Kitap kontrolü" + (k?.let { s -> siniflar.firstOrNull { it.id == s.sinifId }?.ad?.let { " · $it" } } ?: ""),
        geri = onGeri,
        eylemler = { IconButton(onClick = { sil = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Kontrolü sil") } },
    ) { ic ->
        if (k == null) return@EkranIskeleti
        LazyColumn(Modifier.fillMaxSize().padding(ic), contentPadding = PaddingValues(16.dp)) {
            item {
                BilgiKarti(renk = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.clickable { tarihSec = true }) {
                    Text(Bicim.tarihGunlu(k.tarih) + (k.dersNo?.let { " · $it. ders" } ?: ""), style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    Text("Kitabını getirmeyenleri işaretleyin; sonra kalanların hepsine \"+ Getirdi\" verebilirsiniz.", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(10.dp))
                Ozet(KitapDurumu.entries.map { d -> d to kayitlar.count { it.durum == d } }, (ogrenciler.size - kayitlar.size).coerceAtLeast(0),
                    ::kitapSimgesi) { renk(it) }
                if (ogrenciler.isNotEmpty() && kayitlar.size < ogrenciler.size) {
                    TextButton(onClick = {
                        kapsam.launch {
                            dao.kitapKayitlariKaydet(ogrenciler.filter { it.id !in durum }.map { KitapKontrolKaydi(kontrolId, it.id, KitapDurumu.GETIRDI) })
                        }
                    }) { Text("İşaretlenmeyenlerin hepsi: + Getirdi") }
                }
                if (ogrenciler.isEmpty()) {
                    Text("Bu sınıfın öğrenci listesi yok. Ödev sekmesinde sınıfı açıp \"Öğrenciler\"den yükleyin.",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
                }
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }
            itemsIndexed(sirala(ogrenciler), key = { _, s -> s.id }) { i, s ->
                OgrenciSatiri(i + 1, s, KitapDurumu.entries, durum[s.id], ::kitapSecenekMetni, { renk(it) }) { yeni ->
                    kapsam.launch {
                        if (yeni == null) dao.kitapKaydiSil(kontrolId, s.id) else dao.kitapKaydiKaydet(KitapKontrolKaydi(kontrolId, s.id, yeni))
                    }
                }
                HorizontalDivider()
            }
        }
    }
    if (sil) OnayDialog("Kitap kontrolünü sil", "Bu günün kitap kontrolü ve işaretleri silinecek.", onOnay = {
        kapsam.launch { dao.kitapKontroluSil(kontrolId); onGeri() }
    }, onKapat = { sil = false })
    if (tarihSec && k != null) TarihSecDialog(k.tarih, onSec = { t -> kapsam.launch { dao.kitapKontroluKaydet(k.copy(tarih = t, dersNo = null)) } },
        onKapat = { tarihSec = false })
}

// =====================================================================================================================
// Ödev verme / düzenleme
// =====================================================================================================================

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun OdevVerEkrani(sinifId: Long, odevId: Long?, tarih: LocalDate?, dersNo: Int?, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val bugun = LocalDate.now(LocalZaman.current)
    val cs = MaterialTheme.colorScheme
    val siniflar by depo.dersVerilenSiniflar.collectAsStateWithLifecycle(initialValue = emptyList())
    val sinifAd = siniflar.firstOrNull { it.id == sinifId }?.ad.orEmpty()
    val ogrenciler by remember { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())

    var yuklendi by remember { mutableStateOf(odevId == null) }
    var icerik by rememberSaveable { mutableStateOf("") }
    var tur by rememberSaveable { mutableStateOf(OdevTuru.EV) }
    var secilenlere by rememberSaveable { mutableStateOf(false) }
    /** Seçilen öğrenciler → konu (boş olabilir). */
    val secili = remember { androidx.compose.runtime.mutableStateMapOf<Long, String>() }
    var verilis by remember { mutableStateOf(tarih ?: bugun) }
    var verilisDers by remember { mutableStateOf(dersNo) }
    var teslim by remember { mutableStateOf<SinifDersi?>(null) }
    var teslimElle by remember { mutableStateOf(false) }
    var mevcut by remember { mutableStateOf<Odev?>(null) }
    var sec by remember { mutableStateOf<String?>(null) }
    val seviye = siniflar.firstOrNull { it.id == sinifId }?.seviye
    /** Proje konusu seçilecek öğrenciler (tek öğrenci ya da seçililerin hepsi). */
    var konuHedef by remember { mutableStateOf<List<Long>?>(null) }
    val konuListesi by remember(seviye) { seviye?.let { dao.projeKonulari(it) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(odevId) {
        if (odevId != null) {
            dao.odev(odevId).first()?.let { o ->
                mevcut = o; icerik = o.icerik; tur = o.tur; verilis = o.verilis; verilisDers = o.verilisDersNo
                teslim = o.teslimDersNo?.let { SinifDersi(o.teslim, it) } ?: SinifDersi(o.teslim, 0)
                teslimElle = true
                val a = dao.atamalar(odevId).first()
                secilenlere = a.isNotEmpty()
                a.forEach { secili[it.ogrenciId] = it.konu }
            }
            yuklendi = true
        } else if (verilisDers == null) {
            depo.yilVerisi.first()?.let { v -> verilisDers = OdevTakvimi.gununDersleri(v, sinifId, verilis).firstOrNull() }
        }
    }
    // Teslim günü: ev ödevinde sınıfın bir sonraki dersi; performans ve projede daha ileri (öğretmen değiştirmediyse)
    LaunchedEffect(verilis, teslimElle, tur) {
        if (!teslimElle) depo.yilVerisi.first()?.let { v -> teslim = OdevTakvimi.varsayilanTeslim(v, sinifId, verilis, tur) }
    }
    val bireysel = secilenlere || tur == OdevTuru.PROJE
    val baslikAdi = if (tur == OdevTuru.EV) "Ödev" else tur.ad

    EkranIskeleti(baslik = (if (odevId == null) "$baslikAdi ver · " else "Düzenle · ") + sinifAd, geri = onGeri) { ic ->
        if (!yuklendi) return@EkranIskeleti
        Column(Modifier.fillMaxSize().padding(ic).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OdevTuru.entries.forEach { t ->
                    FilterChip(selected = tur == t, onClick = { tur = t }, label = { Text(when (t) {
                        OdevTuru.EV -> "Ev ödevi"
                        else -> t.ad
                    }) })
                }
            }
            OutlinedTextField(icerik, { icerik = it }, label = { Text(if (tur == OdevTuru.EV) "Ödev" else "Konu / açıklama") }, minLines = 3,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(when (tur) {
                    OdevTuru.EV -> "Ör. Ders kitabı s. 45, 1–10. sorular"
                    OdevTuru.PERFORMANS -> "Ör. Günlük hayatta oran-orantı: araştırma ve sunum"
                    OdevTuru.PROJE -> "Ör. Okulumuzun enerji tüketimi: veri toplama ve grafik"
                }) })
            TarihSatiri(Icons.AutoMirrored.Outlined.Assignment, "Verildiği gün",
                Bicim.tarihGunlu(verilis) + (verilisDers?.let { " · $it. ders" } ?: "")) { sec = "verilis" }
            val t = teslim
            TarihSatiri(Icons.Outlined.NotificationsActive, "Kontrol (teslim) günü",
                if (t == null) "Seçin" else Bicim.tarihGunlu(t.tarih) + (t.dersNo.takeIf { it > 0 }?.let { " · $it. ders" } ?: "")) { sec = "teslim" }
            Text(
                if (t != null && t.dersNo > 0) "O gün $sinifAd dersi başlarken \"ödevi kontrol et\" bildirimi gelir; dersin kartında da uyarı görünür."
                else "Bu gün $sinifAd ile dersiniz görünmüyor; ödev, Ödev sekmesinde o gün \"kontrol\" olarak görünür.",
                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
            )

            // Kime verildi
            Text("Kime", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !bireysel, enabled = tur != OdevTuru.PROJE, onClick = { secilenlere = false }, label = { Text("Bütün sınıf") })
                FilterChip(selected = bireysel, onClick = { secilenlere = true }, label = { Text("Seçilen öğrenciler" + if (secili.isNotEmpty()) " (${secili.size})" else "") })
            }
            if (tur == OdevTuru.PROJE) {
                Text("Proje ödevi her öğrenciye verilmez: projeyi alan öğrencileri seçin, her birine konusunu listeden seçin ya da yazın.",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Text("Son teslim: 15 Nisan'ı içine alan hafta (isterseniz yukarıdan değiştirebilirsiniz).",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            if (bireysel) {
                if (ogrenciler.isEmpty()) {
                    Text("Bu sınıfın öğrenci listesi yok; önce Öğrenciler bölümünden yükleyin.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { ogrenciler.forEach { o -> if (o.id !in secili) secili[o.id] = "" } }) { Text("Hepsini seç") }
                        TextButton(onClick = { secili.clear() }, enabled = secili.isNotEmpty()) { Text("Seçimi temizle") }
                    }
                    if (tur == OdevTuru.PROJE && seviye != null) {
                        TextButton(onClick = { konuHedef = secili.keys.toList() }, enabled = secili.isNotEmpty()) {
                            Text("Seçili ${secili.size} öğrenciye aynı konuyu ver")
                        }
                        val tekrar = secili.values.filter { it.isNotBlank() }.groupingBy { it }.eachCount().filter { it.value > 1 }
                        if (tekrar.isNotEmpty()) {
                            Text("Aynı konu birden fazla öğrenciye verilmiş: " + tekrar.entries.joinToString("; ") { "“${it.key}” (${it.value})" },
                                style = MaterialTheme.typography.bodySmall, color = cs.tertiary)
                        }
                    }
                    Column {
                        sirala(ogrenciler).forEachIndexed { i, o ->
                            val s = o.id in secili
                            Row(Modifier.fillMaxWidth().clickable { if (s) secili.remove(o.id) else secili[o.id] = "" }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(checked = s, onCheckedChange = { c -> if (c) secili[o.id] = "" else secili.remove(o.id) })
                                NoKutusu(o, i + 1)
                                Text(adi(o), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            }
                            if (s && tur == OdevTuru.PROJE && seviye != null) {
                                val konu = secili[o.id].orEmpty()
                                Row(Modifier.fillMaxWidth().padding(start = 48.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (konu.isBlank()) "Konu seçilmedi" else konu, style = MaterialTheme.typography.bodyMedium,
                                        color = if (konu.isBlank()) cs.onSurfaceVariant else cs.primary, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { konuHedef = listOf(o.id) }) { Text(if (konu.isBlank()) "Konu seç" else "Değiştir") }
                                }
                            } else if (s && tur != OdevTuru.EV) {
                                OutlinedTextField(secili[o.id].orEmpty(), { secili[o.id] = it }, label = { Text("Konusu (isteğe bağlı)") }, singleLine = true,
                                    modifier = Modifier.fillMaxWidth().padding(start = 48.dp, bottom = 6.dp))
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
            Button(
                enabled = icerik.isNotBlank() && t != null && (!bireysel || secili.isNotEmpty()),
                onClick = {
                    val tt = t ?: return@Button
                    kapsam.launch {
                        val yil = depo.aktifYil.first() ?: return@launch
                        val kayit = (mevcut ?: Odev(yilId = yil.id, sinifId = sinifId, icerik = "", verilis = verilis, teslim = tt.tarih)).copy(
                            icerik = icerik.trim(), tur = tur, verilis = verilis, verilisDersNo = verilisDers, teslim = tt.tarih,
                            teslimDersNo = tt.dersNo.takeIf { it > 0 },
                        )
                        val id = dao.odevKaydet(kayit).takeIf { it > 0 } ?: kayit.id
                        dao.atamalariSil(id)
                        if (bireysel) dao.atamalariKaydet(secili.map { (oid, konu) -> OdevAtamasi(id, oid, konu.trim()) })
                        HatirlatmaPlanlayici(baglam, depo).planla()
                        onGeri()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Kaydet") }
            if (bireysel && secili.isEmpty()) {
                Text("Kaydetmek için en az bir öğrenci seçin.", style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
        }
    }
    konuHedef?.let { hedef ->
        if (seviye != null) {
            val ilk = hedef.firstOrNull()?.let { ogrenciler.firstOrNull { o -> o.id == it } }
            KonuSecDialog(seviye, if (hedef.size == 1 && ilk != null) adi(ilk) else "${hedef.size} öğrenci için", konuListesi,
                onEkle = { ad -> kapsam.launch { dao.projeKonusuEkle(com.okulevrak.app.data.model.ProjeKonusu(seviye = seviye, ad = ad)) } },
                onSilKonu = { k -> kapsam.launch { dao.projeKonusuSil(k.id) } },
                onSec = { konu -> hedef.forEach { secili[it] = konu }; konuHedef = null }, onKapat = { konuHedef = null })
        }
    }
    when (sec) {
        "verilis" -> TarihSecDialog(verilis, onSec = { yeni ->
            verilis = yeni
            kapsam.launch { depo.yilVerisi.first()?.let { v -> verilisDers = OdevTakvimi.gununDersleri(v, sinifId, yeni).firstOrNull() } }
        }, onKapat = { sec = null })
        "teslim" -> TarihSecDialog(teslim?.tarih ?: verilis.plusDays(1), onSec = { yeni ->
            teslimElle = true
            kapsam.launch {
                val no = depo.yilVerisi.first()?.let { v -> OdevTakvimi.gununDersleri(v, sinifId, yeni).firstOrNull() } ?: 0
                teslim = SinifDersi(yeni, no)
            }
        }, onKapat = { sec = null })
    }
}

@Composable
private fun TarihSatiri(simge: androidx.compose.ui.graphics.vector.ImageVector, etiket: String, deger: String, onTikla: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth().clickable(onClick = onTikla), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            YuvarlakSimge(simge, cs.primaryContainer, cs.onPrimaryContainer)
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(etiket, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                Text(deger, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text("Değiştir", style = MaterialTheme.typography.labelLarge, color = cs.primary)
        }
    }
}

// =====================================================================================================================
// Ders ayrıntısındaki ödev bölümü
// =====================================================================================================================

/**
 * Derse girince: bugün kontrol edilecek (ya da kontrolü kalmış) ödevler için uyarı; ödev verme, ödev ve kitap kontrol
 * listeleri.
 */
@Composable
fun DersOdevBolumu(
    sinifId: Long,
    sinifAd: String,
    tarih: LocalDate,
    dersNo: Int,
    onOdevVer: () -> Unit,
    onOdevAc: (Long) -> Unit,
    onKitapAc: (Long) -> Unit,
    onSinif: () -> Unit,
    onDavranis: (com.okulevrak.app.data.model.DavranisTuru) -> Unit = {},
) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val kapsam = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val y = yil ?: return
    val odevler by remember(y.id) { dao.odevler(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val kontroller by remember(y.id) { dao.sinifinOdevKontrolleri(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val ogrenciler by remember(sinifId) { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val isaretli = kontroller.map { it.odevId }.toSet()
    val isaretSayisi = kontroller.groupingBy { it.odevId }.eachCount()
    val atamalar by remember(y.id) { dao.sinifinAtamalari(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val odevAtamalari = atamalar.groupBy { it.odevId }
    val bugunku = odevler.filter { it.teslim == tarih }
    val kalan = OdevTakvimi.kontrolBekleyen(odevler, isaretli, tarih).filter { it.teslim != tarih }
    val verilen = odevler.filter { it.verilis == tarih }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Ödev ve kitap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        (bugunku + kalan).forEach { o ->
            val n = isaretSayisi[o.id] ?: 0
            val sorumluSayisi = OdevTakvimi.sorumlular(ogrenciler, odevAtamalari[o.id].orEmpty()).size
            val kontrolEdildi = n > 0 && n >= sorumluSayisi
            val turAdi = if (o.tur == OdevTuru.EV) "ödev" else o.tur.ad.lowercase(java.util.Locale.forLanguageTag("tr"))
            Card(
                Modifier.fillMaxWidth().clickable { onOdevAc(o.id) },
                colors = CardDefaults.cardColors(containerColor = if (kontrolEdildi) cs.surfaceContainerHigh else cs.secondaryContainer),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    YuvarlakSimge(Icons.Outlined.NotificationsActive, if (kontrolEdildi) cs.surfaceVariant else cs.secondary,
                        if (kontrolEdildi) cs.onSurfaceVariant else cs.onSecondary)
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(when {
                            kontrolEdildi -> turAdi.replaceFirstChar { it.uppercase() } + " kontrol edildi"
                            n > 0 -> "Kontrol sürüyor: $n/$sorumluSayisi öğrenci işaretli"
                            o.teslim == tarih -> "Bugün kontrol edilecek $turAdi var"
                            else -> "Kontrol edilmemiş $turAdi (${kisaTarih(o.teslim)})"
                        }, fontWeight = FontWeight.Bold, color = if (kontrolEdildi) cs.onSurfaceVariant else cs.onSecondaryContainer)
                        Text(o.icerik, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text("Verildi: ${Bicim.tarih(o.verilis)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(if (kontrolEdildi) "Aç" else "Kontrol et", color = cs.primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
        verilen.forEach { o ->
            Text("Bu derste verilen ${if (o.tur == OdevTuru.EV) "ödev" else o.tur.ad.lowercase(java.util.Locale.forLanguageTag("tr"))}: ${o.icerik.lines().first()} → ${Bicim.gun(o.teslim)} ${kisaTarih(o.teslim)}",
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onOdevAc(o.id) }.padding(4.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onOdevVer, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Outlined.Assignment, contentDescription = null)
                Text("Ödev ver", Modifier.padding(start = 6.dp))
            }
            FilledTonalButton(onClick = { kapsam.launch { onKitapAc(kitapKontroluAc(depo, y.id, sinifId, tarih, dersNo)) } }, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null)
                Text("Kitap kontrolü", Modifier.padding(start = 6.dp))
            }
        }
        Text("Ders içi listeler", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        DersDavranisDugmeleri(sinifId, tarih, dersNo, onDavranis)
        OutlinedButton(onClick = onSinif, modifier = Modifier.fillMaxWidth()) { Text("$sinifAd kontrol listeleri") }
    }
}
