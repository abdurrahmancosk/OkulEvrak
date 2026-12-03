package com.okulevrak.sozhakki.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okulevrak.sozhakki.veri.Depo
import com.okulevrak.sozhakki.veri.OgrenciDurumu
import com.okulevrak.sozhakki.veri.Sonuc
import com.okulevrak.sozhakki.veri.Soz
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SinifEkrani(depo: Depo, sinifId: Long, onGeri: () -> Unit, ilkSekme: Int = 0) {
    val sinif by depo.sinif(sinifId).collectAsState(initial = null)
    val durumlar by remember(sinifId) { depo.durumlar(sinifId) }.collectAsState(initial = null)
    val sozler by remember(sinifId) { depo.sozler(sinifId) }.collectAsState(initial = emptyList())
    var oturumId by remember { mutableLongStateOf(-1L) }
    val yoklar by remember(oturumId) { if (oturumId < 0) flowOf(emptyList()) else depo.yoklar(oturumId) }
        .collectAsState(initial = emptyList())
    val kapsam = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var sekme by rememberSaveable { mutableStateOf(ilkSekme) }
    var menu by remember { mutableStateOf(false) }
    var adDegistir by remember { mutableStateOf(false) }
    var ogrenciEkle by remember { mutableStateOf(false) }
    var bitirSor by remember { mutableStateOf(false) }

    // Ekran açılınca ders başlar (ya da süren ders devam eder)
    LaunchedEffect(sinifId) { oturumId = depo.ders(sinifId).id }
    fun dersiYenile() = kapsam.launch { oturumId = depo.ders(sinifId).id }

    val bekleyen = sozler.lastOrNull { it.sonuc == Sonuc.BEKLIYOR }

    Iskelet(
        baslik = sinif?.ad ?: "",
        altBaslik = durumlar?.let { "${it.size} öğrenci" },
        onGeri = onGeri,
        snackbar = snackbar,
        eylemler = {
            TextButton(onClick = { bitirSor = true }) { Text("Dersi bitir", color = Color.White) }
            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Diğer") }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Sınıfın adını değiştir") }, onClick = { menu = false; adDegistir = true })
                DropdownMenuItem(text = { Text("Öğrenci ekle") }, onClick = { menu = false; ogrenciEkle = true })
            }
        },
    ) { ic ->
        val d = durumlar ?: return@Iskelet
        Column(Modifier.fillMaxSize().padding(ic)) {
            PrimaryTabRow(selectedTabIndex = sekme) {
                Tab(sekme == 0, onClick = { sekme = 0 }, text = { Text("Ders") })
                Tab(sekme == 1, onClick = { sekme = 1 }, text = { Text("Kayıtlar") })
            }
            if (d.isEmpty()) {
                BosDurum("Bu sınıfta öğrenci yok", "Menüden öğrenci ekleyebilirsiniz.")
                return@Column
            }
            when (sekme) {
                0 -> DersBolumu(depo, sinifId, oturumId, d, yoklar.toSet(), bekleyen, sozler, snackbar, ::dersiYenile)
                else -> KayitlarBolumu(depo, sinifId, d, sozler)
            }
        }
    }

    if (bitirSor) OnayDialog(
        "Ders bitirilsin mi?",
        "\"Derste yok\" işaretleri kalkar; sınıfı yeniden açtığınızda yeni ders başlar. Kayıtlar silinmez.",
        "Dersi bitir",
        onOnay = { kapsam.launch { depo.dersiBitir(sinifId); onGeri() } },
        onKapat = { bitirSor = false },
    )
    if (adDegistir) MetinDialog("Sınıfın adı", sinif?.ad.orEmpty(), onKaydet = { kapsam.launch { depo.sinifAdiDegistir(sinifId, it) } }) {
        adDegistir = false
    }
    if (ogrenciEkle) OgrenciEkleDialog(onKaydet = { no, ad -> kapsam.launch { depo.ogrenciEkle(sinifId, no, ad) } }) { ogrenciEkle = false }
}

// ---------------------------------------------------------------------------------------------------------------- ders

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DersBolumu(
    depo: Depo,
    sinifId: Long,
    oturumId: Long,
    durumlar: List<OgrenciDurumu>,
    yoklar: Set<Long>,
    bekleyen: Soz?,
    sozler: List<Soz>,
    snackbar: SnackbarHostState,
    dersiYenile: () -> Unit,
) {
    val kapsam = rememberCoroutineScope()
    var parmak by rememberSaveable(sinifId) { mutableStateOf(setOf<Long>()) }
    var atlananlar by rememberSaveable(sinifId) { mutableStateOf(setOf<Long>()) }
    // Bu soru parmak kaldıranlar arasından mı, bütün sınıftan mı soruluyor
    var sinifTan by rememberSaveable(sinifId) { mutableStateOf(false) }
    val tumSinif = durumlar.map { it.ogrenci.id }.toSet()
    fun havuz() = if (sinifTan) tumSinif else parmak
    var menuOgrenci by remember { mutableStateOf<Long?>(null) }
    var uyari by remember { mutableStateOf<Pair<OgrenciDurumu, Int>?>(null) }
    val cs = MaterialTheme.colorScheme

    fun hata(e: Throwable) = kapsam.launch { snackbar.showSnackbar(e.message ?: "İşlem yapılamadı") }

    fun rastgele(haric: Set<Long>) = kapsam.launch {
        runCatching { depo.rastgeleSozVer(sinifId, havuz(), haric) }
            .onSuccess {
                if (it == null) snackbar.showSnackbar(if (sinifTan) "Seçilecek başka öğrenci kalmadı" else "Parmak kaldıran başka öğrenci kalmadı")
            }
            .onFailure(::hata)
    }

    fun dogrudan(id: Long) = kapsam.launch { runCatching { depo.sozVer(sinifId, id) }.onFailure(::hata); dersiYenile() }

    fun dogrudanSor(o: OgrenciDurumu) = kapsam.launch {
        val onde = depo.dogrudanUyari(sinifId, o.ogrenci.id, parmak)
        if (onde == null) dogrudan(o.ogrenci.id) else uyari = o to onde
    }

    // Sonuç bekleyen öğrenci: önce durumu işlenmeli
    if (bekleyen != null) {
        val o = durumlar.firstOrNull { it.ogrenci.id == bekleyen.ogrenciId } ?: return
        BekleyenKart(
            o,
            sinifTan = sinifTan,
            onDogru = { kapsam.launch { depo.sonucGir(bekleyen.id, Sonuc.DOGRU); parmak = emptySet(); atlananlar = emptySet(); sinifTan = false } },
            onYanlis = { kapsam.launch { depo.sonucGir(bekleyen.id, Sonuc.YANLIS); parmak = emptySet(); atlananlar = emptySet(); sinifTan = false } },
            onAtla = {
                kapsam.launch {
                    depo.atla(bekleyen.id)
                    val yeni = atlananlar + o.ogrenci.id
                    atlananlar = yeni
                    if ((havuz() - yeni - yoklar).isNotEmpty()) rastgele(yeni)
                }
            },
            onYok = {
                kapsam.launch {
                    depo.dersteYok(bekleyen.id)
                    dersiYenile()
                    if ((havuz() - atlananlar - yoklar - o.ogrenci.id).isNotEmpty()) rastgele(atlananlar + o.ogrenci.id)
                }
            },
        )
        return
    }

    val buDers = sozler.count { it.sonuc != Sonuc.BEKLIYOR && it.oturumId == oturumId }
    Column(Modifier.fillMaxSize()) {
        Text(
            "Parmak kaldıranlara dokunup \"Söz ver\"e basın ya da \"Sınıftan rastgele\" ile bütün sınıftan seçin. Basılı tutarak doğrudan söz verebilir ya da \"Derste yok\" işaretleyebilirsiniz.",
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
        )
        LazyVerticalGrid(
            GridCells.Adaptive(112.dp),
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(durumlar, key = { it.ogrenci.id }) { o ->
                val id = o.ogrenci.id
                val yok = id in yoklar
                val secili = id in parmak && !yok
                Box {
                    OgrenciKutusu(
                        o, secili, yok,
                        Modifier.combinedClickable(
                            onClick = { if (!yok) parmak = if (secili) parmak - id else parmak + id },
                            onLongClick = { menuOgrenci = id },
                        ),
                    )
                    DropdownMenu(menuOgrenci == id, onDismissRequest = { menuOgrenci = null }) {
                        DropdownMenuItem(text = { Text("Söz ver") }, onClick = { menuOgrenci = null; dogrudanSor(o) })
                        DropdownMenuItem(
                            text = { Text(if (yok) "Derste var" else "Derste yok") },
                            onClick = {
                                menuOgrenci = null
                                parmak = parmak - id
                                kapsam.launch { depo.yoklukDegistir(sinifId, id, !yok); dersiYenile() }
                            },
                        )
                    }
                }
            }
        }
        HorizontalDivider()
        Column(Modifier.fillMaxWidth().padding(12.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val etkin = parmak - yoklar
            val tek = etkin.singleOrNull()?.let { t -> durumlar.firstOrNull { it.ogrenci.id == t } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { sinifTan = false; if (tek != null) dogrudanSor(tek) else rastgele(emptySet()) },
                    enabled = etkin.isNotEmpty(),
                    modifier = Modifier.weight(1.3f).height(64.dp),
                ) {
                    Text(
                        when {
                            etkin.isEmpty() -> "Söz ver"
                            tek != null -> "Söz ver: ${adYaz(tek.ogrenci.adSoyad)}"
                            else -> "Söz ver (${etkin.size} parmak)"
                        },
                        fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                    )
                }
                FilledTonalButton(
                    onClick = { sinifTan = true; atlananlar = emptySet(); rastgele(emptySet()) },
                    enabled = (tumSinif - yoklar).isNotEmpty(),
                    modifier = Modifier.weight(1f).height(64.dp),
                ) {
                    Text("Sınıftan rastgele", fontSize = 16.sp, maxLines = 2, textAlign = TextAlign.Center)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Bu derste $buDers söz" + if (yoklar.isNotEmpty()) " · ${yoklar.size} öğrenci derste yok" else "",
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                )
                if (parmak.isNotEmpty()) TextButton(onClick = { parmak = emptySet() }) { Text("Seçimi temizle") }
                TextButton(enabled = sozler.isNotEmpty(), onClick = { kapsam.launch { depo.geriAl(sinifId) } }) { Text("Son sonucu geri al") }
            }
        }
    }

    uyari?.let { (o, onde) ->
        AlertDialog(
            onDismissRequest = { uyari = null },
            title = { Text("Fark 2'yi aşacak") },
            text = {
                Text("${adYaz(o.ogrenci.adSoyad)}, ${if (parmak.isEmpty()) "sınıfta" else "parmak kaldıranlar arasında"} en az söz alandan " +
                    "$onde söz önde. Yine de söz verilsin mi?")
            },
            confirmButton = { TextButton(onClick = { uyari = null; dogrudan(o.ogrenci.id) }) { Text("Söz ver") } },
            dismissButton = { TextButton(onClick = { uyari = null }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun OgrenciKutusu(o: OgrenciDurumu, secili: Boolean, yok: Boolean, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier.fillMaxWidth().heightIn(min = 96.dp).alpha(if (yok) 0.45f else 1f),
        shape = RoundedCornerShape(12.dp),
        color = if (secili) cs.primaryContainer else cs.surfaceContainerLowest,
        border = if (secili) BorderStroke(3.dp, cs.primary) else BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(o.ogrenci.okulNo, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                if (secili) Text("✋", fontSize = 14.sp)
            }
            Text(adYaz(o.ogrenci.adSoyad), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
            Spacer(Modifier.weight(1f, fill = false))
            if (yok) Text("Derste yok", style = MaterialTheme.typography.labelSmall, color = Eksi)
            else Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${o.soz} söz", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text("+${o.arti}", style = MaterialTheme.typography.labelMedium, color = Arti)
                Text("−${o.eksi}", style = MaterialTheme.typography.labelMedium, color = Eksi)
            }
        }
    }
}

@Composable
private fun BekleyenKart(o: OgrenciDurumu, sinifTan: Boolean, onDogru: () -> Unit, onYanlis: () -> Unit, onAtla: () -> Unit, onYok: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.primaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (sinifTan) "Sınıftan rastgele seçildi" else "Söz hakkı", style = MaterialTheme.typography.labelLarge, color = cs.onPrimaryContainer)
                Text(adYaz(o.ogrenci.adSoyad), fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, color = cs.onPrimaryContainer)
                Text("No: ${o.ogrenci.okulNo}", style = MaterialTheme.typography.titleMedium, color = cs.onPrimaryContainer)
                Text("Şimdiye kadar ${o.soz} söz · +${o.arti} · −${o.eksi}", style = MaterialTheme.typography.bodyMedium,
                    color = cs.onPrimaryContainer)
            }
        }
        Text("Cevabın sonucunu girin. Sonuç girilmeden yeni soruya geçilmez.", style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onDogru, Modifier.weight(1f).height(88.dp), colors = ButtonDefaults.buttonColors(containerColor = Arti)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("+", fontSize = 36.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp)
                    Text("Doğru", fontSize = 14.sp)
                }
            }
            Button(onClick = onYanlis, Modifier.weight(1f).height(88.dp), colors = ButtonDefaults.buttonColors(containerColor = Eksi)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("−", fontSize = 36.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp)
                    Text("Yanlış / cevap yok", fontSize = 13.sp, maxLines = 1)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onAtla, Modifier.weight(1f).height(56.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Atla", fontWeight = FontWeight.SemiBold)
                    Text("sayılmaz", style = MaterialTheme.typography.labelSmall)
                }
            }
            OutlinedButton(onClick = onYok, Modifier.weight(1f).height(56.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Derste yok", fontWeight = FontWeight.SemiBold)
                    Text("bu derste seçilmez", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------- kayıtlar

@Composable
private fun KayitlarBolumu(depo: Depo, sinifId: Long, durumlar: List<OgrenciDurumu>, sozler: List<Soz>) {
    val cs = MaterialTheme.colorScheme
    var acik by remember { mutableStateOf<Long?>(null) }
    val sonuclanan = sozler.filter { it.sonuc != Sonuc.BEKLIYOR }
    val enAz = durumlar.minOf { it.soz }
    val enCok = durumlar.maxOf { it.soz }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Toplam ${sonuclanan.size} söz", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("+ ${sonuclanan.count { it.sonuc == Sonuc.DOGRU }} doğru", color = Arti)
                        Text("− ${sonuclanan.count { it.sonuc == Sonuc.YANLIS }} yanlış / cevap yok", color = Eksi)
                    }
                    Text("En az söz alan: $enAz, en çok söz alan: $enCok", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    if (enCok > enAz) Text("Turuncu satırlar en az söz alan öğrencilerdir.", style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().background(cs.surfaceVariant).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("No", Modifier.width(48.dp), style = MaterialTheme.typography.labelMedium)
                Text("Adı Soyadı", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                Text("Söz", Modifier.width(40.dp), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                Text("+", Modifier.width(32.dp), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                Text("−", Modifier.width(32.dp), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
        items(durumlar, key = { it.ogrenci.id }) { o ->
            val geride = enCok > enAz && o.soz == enAz
            Row(
                Modifier.fillMaxWidth().clickable { acik = o.ogrenci.id }
                    .background(if (geride) cs.secondaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(o.ogrenci.okulNo, Modifier.width(48.dp), style = MaterialTheme.typography.bodySmall)
                Column(Modifier.weight(1f)) {
                    Text(adYaz(o.ogrenci.adSoyad), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    o.sonSoz?.let { Text("Son söz: ${kisaTarih(it)}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant) }
                }
                Text("${o.soz}", Modifier.width(40.dp), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text("${o.arti}", Modifier.width(32.dp), color = Arti, textAlign = TextAlign.Center)
                Text("${o.eksi}", Modifier.width(32.dp), color = Eksi, textAlign = TextAlign.Center)
            }
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
        }
    }
    acik?.let { id ->
        val o = durumlar.firstOrNull { it.ogrenci.id == id }
        if (o == null) acik = null else OgrenciKayitDialog(depo, sinifId, o, sozler.filter { it.ogrenciId == id && it.sonuc != Sonuc.BEKLIYOR }) { acik = null }
    }
}

@Composable
private fun OgrenciKayitDialog(depo: Depo, sinifId: Long, o: OgrenciDurumu, kayitlar: List<Soz>, onKapat: () -> Unit) {
    val kapsam = rememberCoroutineScope()
    var silSor by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = {
            Column {
                Text(adYaz(o.ogrenci.adSoyad))
                Text("No: ${o.ogrenci.okulNo} · ${o.soz} söz · +${o.arti} · −${o.eksi}", style = MaterialTheme.typography.bodyMedium)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (o.ogrenci.baslangic > 0) Text("Sınıfa sonradan eklendi; söz sayısı ${o.ogrenci.baslangic}'den başladı.",
                    style = MaterialTheme.typography.bodySmall)
                if (kayitlar.isEmpty()) Text("Henüz söz almadı.")
                kayitlar.asReversed().forEach { k ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tarihSaat(k.zaman), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        val dogru = k.sonuc == Sonuc.DOGRU
                        TextButton(onClick = { kapsam.launch { depo.kayitSonucu(k.id, if (dogru) Sonuc.YANLIS else Sonuc.DOGRU) } }) {
                            Text(if (dogru) "+" else "−", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (dogru) Arti else Eksi)
                        }
                        IconButton(onClick = { kapsam.launch { depo.kayitSil(k.id) } }) { Icon(Icons.Outlined.Delete, "Kaydı sil") }
                    }
                }
                if (kayitlar.isNotEmpty()) Text("+ ya da − işaretine dokunarak sonucu değiştirebilirsiniz.", style = MaterialTheme.typography.labelSmall)
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("Elle kayıt ekle:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { kapsam.launch { depo.elleEkle(sinifId, o.ogrenci.id, Sonuc.DOGRU) } }) { Text("+ Doğru", color = Arti) }
                    OutlinedButton(onClick = { kapsam.launch { depo.elleEkle(sinifId, o.ogrenci.id, Sonuc.YANLIS) } }) { Text("− Yanlış", color = Eksi) }
                }
                TextButton(onClick = { silSor = true }) { Text("Öğrenciyi sınıftan çıkar", color = Eksi) }
            }
        },
        confirmButton = { TextButton(onClick = onKapat) { Text("Kapat") } },
    )
    if (silSor) OnayDialog(
        "Öğrenci çıkarılsın mı?",
        "${adYaz(o.ogrenci.adSoyad)} sınıftan çıkarılacak ve bütün söz kayıtları silinecek.",
        "Çıkar",
        onOnay = { kapsam.launch { depo.ogrenciSil(o.ogrenci.id); onKapat() } },
        onKapat = { silSor = false },
    )
}

// ---------------------------------------------------------------------------------------------------------------- diyaloglar

@Composable
fun MetinDialog(baslik: String, ilk: String, onKaydet: (String) -> Unit, onKapat: () -> Unit) {
    var metin by remember { mutableStateOf(ilk) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(baslik) },
        text = { OutlinedTextField(metin, { metin = it }, singleLine = true) },
        confirmButton = { TextButton(enabled = metin.isNotBlank(), onClick = { onKaydet(metin); onKapat() }) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

@Composable
private fun OgrenciEkleDialog(onKaydet: (String, String) -> Unit, onKapat: () -> Unit) {
    var no by remember { mutableStateOf("") }
    var ad by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Öğrenci ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(no, { no = it.filter(Char::isDigit) }, label = { Text("Okul no") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(ad, { ad = it }, label = { Text("Adı soyadı") }, singleLine = true)
                Text("Söz sayısı, sınıfın en az söz alan öğrencisinin sayısından başlar.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(enabled = ad.isNotBlank(), onClick = { onKaydet(no, ad); onKapat() }) { Text("Ekle") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}
