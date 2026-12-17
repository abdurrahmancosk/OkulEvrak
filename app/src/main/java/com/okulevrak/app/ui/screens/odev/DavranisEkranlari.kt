package com.okulevrak.app.ui.screens.odev

import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.Depo
import com.okulevrak.app.data.model.DavranisKaydi
import com.okulevrak.app.data.model.DavranisTuru
import com.okulevrak.app.domain.OdevTakvimi
import com.okulevrak.app.domain.OdevTakvimi.isaret
import com.okulevrak.app.domain.OdevTakvimi.kisaAd
import com.okulevrak.app.domain.OdevTakvimi.listeAdi
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.TarihSecDialog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

fun DavranisTuru.simgesi(): ImageVector = when (this) {
    DavranisTuru.AKISI_BOZDU -> Icons.Outlined.DoNotDisturbOn
    DavranisTuru.GEC_GELDI -> Icons.Outlined.Schedule
    DavranisTuru.UYUDU -> Icons.Outlined.Bedtime
    DavranisTuru.SOZ_ALDI -> Icons.Outlined.RecordVoiceOver
    DavranisTuru.OZGUN_SORU_SORDU -> Icons.Outlined.Lightbulb
    DavranisTuru.OGRETMENE_SAYGISIZ, DavranisTuru.ARKADASA_SAYGISIZ -> Icons.Outlined.SentimentDissatisfied
}

/** Sınıfın o günkü ilk dersi (yoksa null): sekmeden "bugün" işaretlenirken kullanılır. */
suspend fun gununIlkDersi(depo: Depo, sinifId: Long, tarih: LocalDate): Int? =
    depo.yilVerisi.first()?.let { v -> OdevTakvimi.gununDersleri(v, sinifId, tarih).firstOrNull() }

// =====================================================================================================================
// Bir dersin listeleri: dersin akışını bozanlar · derse geç gelenler · derste uyuyanlar
// =====================================================================================================================

@Composable
fun DavranisEkrani(sinifId: Long, tarih: LocalDate, dersNo: Int?, ilkTur: DavranisTuru, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val kapsam = rememberCoroutineScope()
    val siniflar by depo.dersVerilenSiniflar.collectAsStateWithLifecycle(initialValue = emptyList())
    val sinifAd = siniflar.firstOrNull { it.id == sinifId }?.ad.orEmpty()
    var gun by remember { mutableStateOf(tarih) }
    var ders by remember { mutableStateOf(dersNo) }
    var tur by rememberSaveable { mutableStateOf(ilkTur) }
    var tarihSec by remember { mutableStateOf(false) }
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val ogrenciler by remember { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val kayitlar by remember(gun, ders) { dao.dersinDavranislari(sinifId, gun, ders) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val isaretli = kayitlar.filter { it.tur == tur }.map { it.ogrenciId }.toSet()

    EkranIskeleti(baslik = "Ders içi · $sinifAd", geri = onGeri) { ic ->
        Column(Modifier.fillMaxSize().padding(ic)) {
            ScrollableTabRow(selectedTabIndex = tur.ordinal, edgePadding = 8.dp) {
                DavranisTuru.entries.forEach { t ->
                    val n = kayitlar.count { it.tur == t }
                    Tab(selected = tur == t, onClick = { tur = t }, text = { Text(t.kisaAd + if (n > 0) " ($n)" else "", maxLines = 1) })
                }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
                item {
                    BilgiKarti(renk = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.clickable { tarihSec = true }) {
                        Text(tur.listeAdi, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(Bicim.tarihGunlu(gun) + (ders?.let { " · $it. ders" } ?: ""), style = MaterialTheme.typography.bodyMedium)
                        Text("Öğrencinin adına dokunarak işaretleyin; yeniden dokununca işaret kalkar.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (ogrenciler.isEmpty()) {
                        Text("Bu sınıfın öğrenci listesi yok. Ödev sekmesinde sınıfı açıp \"Öğrenciler\"den yükleyin.",
                            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider()
                }
                itemsIndexed(sirala(ogrenciler), key = { _, o -> o.id }) { i, o ->
                    val secili = o.id in isaretli
                    val y = yil
                    val degistir = {
                        if (y != null) kapsam.launch {
                            if (secili) dao.davranisSil(o.id, gun, ders, tur)
                            else dao.davranisEkle(DavranisKaydi(yilId = y.id, sinifId = sinifId, ogrenciId = o.id, tarih = gun, dersNo = ders, tur = tur))
                        }
                    }
                    Row(Modifier.fillMaxWidth().clickable { degistir() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        NoKutusu(o, i + 1)
                        Column(Modifier.weight(1f)) {
                            Text(adi(o), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            val diger = kayitlar.filter { it.ogrenciId == o.id && it.tur != tur }.map { it.tur.kisaAd.lowercase() }
                            if (diger.isNotEmpty()) Text("Bu derste: " + diger.joinToString(), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Secenek(tur.isaret, secili, renk(tur)) { degistir() }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
    if (tarihSec) TarihSecDialog(gun, onSec = { t ->
        kapsam.launch { ders = gununIlkDersi(depo, sinifId, t); gun = t }
    }, onKapat = { tarihSec = false })
}

// =====================================================================================================================
// Sınıf sayfasındaki "Ders içi" sekmesi: her tür ayrı liste
// =====================================================================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DavranisSekmesi(sinifId: Long, onAc: (LocalDate, Int?, DavranisTuru) -> Unit, onOgrenciler: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val bugun = LocalDate.now(LocalZaman.current)
    val kapsam = rememberCoroutineScope()
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val y = yil ?: return
    val hepsi by remember(y.id) { dao.davranislar(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val ogrenciler by remember { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var tur by rememberSaveable { mutableStateOf(DavranisTuru.AKISI_BOZDU) }
    val kayitlar = hepsi.filter { it.tur == tur }
    val adlar = ogrenciler.associateBy { it.id }
    val cs = MaterialTheme.colorScheme

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DavranisTuru.entries.forEach { t ->
                    val n = hepsi.count { it.tur == t }
                    FilterChip(selected = tur == t, onClick = { tur = t }, label = { Text(t.kisaAd + if (n > 0) " ($n)" else "") },
                        leadingIcon = { Icon(t.simgesi(), contentDescription = null) })
                }
            }
        }
        item {
            Button(onClick = { kapsam.launch { onAc(bugun, gununIlkDersi(depo, sinifId, bugun), tur) } }) {
                Icon(tur.simgesi(), contentDescription = null)
                Text("Bugün işaretle", Modifier.padding(start = 8.dp))
            }
        }
        if (ogrenciler.isEmpty()) item {
            BilgiKarti(renk = cs.tertiaryContainer) {
                Text("Bu sınıfın öğrenci listesi yok", fontWeight = FontWeight.SemiBold)
                Text("Listeler için öğrencileri \"Öğrenciler\" sekmesinden yükleyin.", style = MaterialTheme.typography.bodySmall)
                androidx.compose.material3.TextButton(onClick = onOgrenciler) { Text("Öğrencilere git") }
            }
        }
        if (kayitlar.isEmpty()) {
            item { BosDurum(tur.listeAdi, "Henüz kayıt yok. Derste ders kartındaki \"${tur.kisaAd}\" düğmesiyle ya da \"Bugün işaretle\" ile işaretleyin.") }
        } else {
            val sayilar = kayitlar.groupBy { it.ogrenciId }.toList().sortedWith(compareByDescending<Pair<Long, List<DavranisKaydi>>> { it.second.size }
                .thenBy { adlar[it.first]?.okulNo?.toIntOrNull() ?: Int.MAX_VALUE })
            item {
                Card(colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tur.listeAdi, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        sayilar.forEach { (id, l) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(adlar[id]?.let(::nolu) ?: "?", style = MaterialTheme.typography.bodyLarge)
                                    Text(l.sortedBy { it.tarih }.joinToString { kisaTarih(it.tarih) }, style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                val r = renk(tur)
                                androidx.compose.material3.Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(50), color = r.zemin) {
                                    Text("${l.size} kez", Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = r.zeminUstu,
                                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
            item { Text("Dersler", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
            items(kayitlar.groupBy { it.tarih to it.dersNo }.toList(), key = { "${it.first}" }) { (anahtar, l) ->
                Card(
                    Modifier.fillMaxWidth().clickable { onAc(anahtar.first, anahtar.second, tur) },
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(Bicim.tarihGunlu(anahtar.first) + (anahtar.second?.let { " · $it. ders" } ?: ""), style = MaterialTheme.typography.labelLarge,
                            color = cs.primary, fontWeight = FontWeight.Bold)
                        Text(sirala(l.mapNotNull { adlar[it.ogrenciId] }).joinToString { nolu(it) }, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/**
 * Ders ayrıntısında "Ders içi kayıtlar": olumsuz (akışı bozan, geç gelen, uyuyan, iki saygısızlık) ve olumlu (söz aldı,
 * özgün soru) kayıtlar iki grupta, metni kesilmeyen çipler olarak; kayıt sayısı çipin yanında görünür.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DersDavranisDugmeleri(sinifId: Long, tarih: LocalDate, dersNo: Int, onAc: (DavranisTuru) -> Unit) {
    val dao = LocalDepo.current.db.odevDao()
    val kayitlar by remember(sinifId, tarih, dersNo) { dao.dersinDavranislari(sinifId, tarih, dersNo) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val cs = MaterialTheme.colorScheme
    val olumsuz = listOf(DavranisTuru.AKISI_BOZDU, DavranisTuru.GEC_GELDI, DavranisTuru.UYUDU, DavranisTuru.OGRETMENE_SAYGISIZ, DavranisTuru.ARKADASA_SAYGISIZ)
    val olumlu = listOf(DavranisTuru.SOZ_ALDI, DavranisTuru.OZGUN_SORU_SORDU)
    @Composable
    fun Grup(ad: String, turler: List<DavranisTuru>, zemin: androidx.compose.ui.graphics.Color, yazi: androidx.compose.ui.graphics.Color) {
        Text(ad, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            turler.forEach { t ->
                val n = kayitlar.count { it.tur == t }
                val sekil = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                Text(
                    t.kisaAd + if (n > 0) " ($n)" else "",
                    Modifier.clip(sekil).background(zemin).let { if (n > 0) it.border(1.5.dp, yazi, sekil) else it }
                        .clickable { onAc(t) }.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge, color = yazi, fontWeight = if (n > 0) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Grup("Olumsuz", olumsuz, cs.errorContainer, cs.onErrorContainer)
        Spacer(Modifier.height(2.dp))
        Grup("Olumlu", olumlu, cs.tertiaryContainer, cs.onTertiaryContainer)
    }
}
