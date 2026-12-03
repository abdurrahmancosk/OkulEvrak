package com.okulevrak.app.ui.screens.odev

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.model.TahtaKaydi
import com.okulevrak.app.data.model.TahtaSonucu
import com.okulevrak.app.domain.TahtaSecici
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.theme.OkulTema
import com.okulevrak.app.ui.theme.RenkCifti
import kotlinx.coroutines.launch
import java.time.LocalDate

fun TahtaSonucu.etiket(): String = when (this) {
    TahtaSonucu.COZDU -> "Çözdü"
    TahtaSonucu.YARDIMLA -> "Yardımla çözdü"
    TahtaSonucu.KISMEN -> "Çözemedi, doğruları var"
    TahtaSonucu.COZEMEDI -> "Hiç çözemedi / saçmaladı"
    TahtaSonucu.ISTEMEDI -> "Çözmek istemedi"
    TahtaSonucu.ATLANDI -> "Atlandı"
    TahtaSonucu.DERSTE_YOK -> "Derste yok"
}

/** Puan alan beş sonuç, listedeki sırayla. */
val TAHTA_PUANLILAR = listOf(TahtaSonucu.COZDU, TahtaSonucu.YARDIMLA, TahtaSonucu.KISMEN, TahtaSonucu.COZEMEDI, TahtaSonucu.ISTEMEDI)

@Composable
fun renk(s: TahtaSonucu): RenkCifti = OkulTema.renkler.sira(
    when (s) {
        TahtaSonucu.COZDU -> 5
        TahtaSonucu.YARDIMLA -> 1
        TahtaSonucu.KISMEN -> 6
        TahtaSonucu.COZEMEDI -> 4
        TahtaSonucu.ISTEMEDI -> 3
        TahtaSonucu.ATLANDI, TahtaSonucu.DERSTE_YOK -> 7
    },
)

private fun sonucMetni(s: TahtaSonucu?) = when {
    s == null -> "Sonuç bekliyor"
    s.puan != null -> "${s.etiket()} · ${s.puan} puan"
    else -> s.etiket()
}

@Composable
private fun SonucDugmesi(s: TahtaSonucu, onTikla: () -> Unit) {
    val r = renk(s)
    Surface(onClick = onTikla, shape = RoundedCornerShape(14.dp), color = r.zemin, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.etiket(), Modifier.weight(1f), color = r.zeminUstu, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("${s.puan} puan", color = r.zeminUstu, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

// =====================================================================================================================
// Tahtaya öğrenci kaldır (ders ayrıntısında ve sınıf sayfasında)
// =====================================================================================================================

/**
 * Rastgele (herkese eşit dağılan) öğrenci seçer. Seçilen öğrencinin durumu işlenmeden yenisi seçilemez; işlenmemiş kayıt
 * başka derste ya da ekranda da en üstte görünür.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TahtaBolumu(sinifId: Long, tarih: LocalDate, dersNo: Int?, modifier: Modifier = Modifier) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val kapsam = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val y = yil ?: return
    val ogrenciler by remember(sinifId) { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val kayitlar by remember(y.id, sinifId) { dao.tahtaKayitlari(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var mesaj by remember { mutableStateOf<String?>(null) }
    var yokDialog by remember { mutableStateOf(false) }
    val bekleyen = TahtaSecici.bekleyen(kayitlar)
    val bekleyenOgr = bekleyen?.let { b -> ogrenciler.firstOrNull { it.id == b.ogrenciId } }
    val yok = TahtaSecici.dersteOlmayanlar(kayitlar, tarih, dersNo)
    val bu = kayitlar.filter { it.tarih == tarih && it.dersNo == dersNo && it.sonuc != TahtaSonucu.DERSTE_YOK }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Tahtaya öğrenci kaldır", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (bekleyen != null && bekleyenOgr != null) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.primaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (bekleyen.tarih != tarih || bekleyen.dersNo != dersNo) {
                        Text("Önceki dersten işlenmemiş: ${Bicim.tarihGunlu(bekleyen.tarih)}" + (bekleyen.dersNo?.let { " · $it. ders" } ?: ""),
                            style = MaterialTheme.typography.labelLarge, color = cs.error, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Tahtaya kalkacak", style = MaterialTheme.typography.labelLarge, color = cs.onPrimaryContainer)
                    Text(bekleyenOgr.okulNo.ifBlank { "" }, style = MaterialTheme.typography.titleLarge, color = cs.primary, fontWeight = FontWeight.Bold)
                    Text(adi(bekleyenOgr), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                        color = cs.onPrimaryContainer, textAlign = TextAlign.Start)
                    Text("Önce bu öğrencinin durumunu işleyin; sonra yeni öğrenci seçebilirsiniz.", style = MaterialTheme.typography.bodySmall,
                        color = cs.onPrimaryContainer)
                    TAHTA_PUANLILAR.forEach { s -> SonucDugmesi(s) { kapsam.launch { TahtaSecici.sonucla(dao, bekleyen.id, s) } } }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { kapsam.launch { TahtaSecici.sonucla(dao, bekleyen.id, TahtaSonucu.ATLANDI) } }, modifier = Modifier.weight(1f)) {
                            Text("Atla")
                        }
                        OutlinedButton(onClick = { kapsam.launch { TahtaSecici.sonucla(dao, bekleyen.id, TahtaSonucu.DERSTE_YOK) } }, modifier = Modifier.weight(1f)) {
                            Text("Derste yok")
                        }
                    }
                    Text("Atla: bu soruda başka öğrenci seçilir, bu öğrenci sonraki soruda yine seçilebilir. Derste yok: öğrenci bu derste bir daha seçilmez.",
                        style = MaterialTheme.typography.bodySmall, color = cs.onPrimaryContainer)
                }
            }
        } else {
            Button(onClick = {
                mesaj = null
                kapsam.launch {
                    when (val r = TahtaSecici.kaldir(dao, y.id, sinifId, tarih, dersNo)) {
                        TahtaSecici.Sonuc.OgrenciYok -> mesaj = "Bu sınıfın öğrenci listesi yok. Sınıfı açıp Öğrenciler bölümünden yükleyin."
                        TahtaSecici.Sonuc.HerkesYok -> mesaj = "Bu derste seçilecek öğrenci kalmadı."
                        is TahtaSecici.Sonuc.Bekleyen, is TahtaSecici.Sonuc.Secildi -> Unit
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Shuffle, contentDescription = null)
                Text("Tahtaya öğrenci kaldır", Modifier.padding(start = 8.dp))
            }
        }
        mesaj?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.error) }
        if (ogrenciler.isNotEmpty()) {
            OutlinedButton(onClick = { yokDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Bu derste olmayanlar" + if (yok.isNotEmpty()) " (${yok.size})" else "")
            }
        }
        val kalkanlar = bu
        if (kalkanlar.isNotEmpty()) {
            Text("Bu derste kalkanlar", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            kalkanlar.forEach { k ->
                val o = ogrenciler.firstOrNull { it.id == k.ogrenciId } ?: return@forEach
                val r = k.sonuc?.let { renk(it) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(nolu(o), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Surface(shape = RoundedCornerShape(50), color = r?.zemin ?: cs.surfaceContainerHigh) {
                        Text(sonucMetni(k.sonuc), Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium,
                            color = r?.zeminUstu ?: cs.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    if (yokDialog) {
        AlertDialog(
            onDismissRequest = { yokDialog = false },
            title = { Text("Bu derste olmayanlar") },
            text = {
                LazyColumn {
                    itemsIndexed(sirala(ogrenciler), key = { _, o -> o.id }) { _, o ->
                        val v = o.id in yok
                        Row(Modifier.fillMaxWidth().clickable {
                            kapsam.launch { TahtaSecici.dersteYok(dao, y.id, sinifId, o.id, tarih, dersNo, !v) }
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = v, onCheckedChange = { c -> kapsam.launch { TahtaSecici.dersteYok(dao, y.id, sinifId, o.id, tarih, dersNo, c) } })
                            Text(nolu(o), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { yokDialog = false }) { Text("Tamam") } },
        )
    }
}

// =====================================================================================================================
// Sınıf sayfasındaki "Tahtaya kalkma" sekmesi
// =====================================================================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TahtaSekmesi(sinifId: Long, onOgrenciler: () -> Unit) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val kapsam = rememberCoroutineScope()
    val bugun = LocalDate.now(LocalZaman.current)
    val cs = MaterialTheme.colorScheme
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val y = yil ?: return
    val ogrenciler by remember(sinifId) { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val kayitlar by remember(y.id, sinifId) { dao.tahtaKayitlari(y.id, sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var bugunDers by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(sinifId) { bugunDers = gununIlkDersi(depo, sinifId, bugun) }
    var secilen by remember { mutableStateOf<SinifOgrencisi?>(null) }
    var duzenlenen by remember { mutableStateOf<TahtaKaydi?>(null) }
    val sirali = sirala(ogrenciler)
    val ozetler = TahtaSecici.ozetler(sirali, kayitlar)
    val soru = kayitlar.count { it.sonuc?.puan != null }
    val adlar = ogrenciler.associateBy { it.id }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest)) {
                TahtaBolumu(sinifId, bugun, bugunDers, Modifier.padding(14.dp))
            }
        }
        if (ogrenciler.isEmpty()) item {
            BilgiKarti(renk = cs.tertiaryContainer) {
                Text("Bu sınıfın öğrenci listesi yok", fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onOgrenciler) { Text("Öğrencilere git") }
            }
        }
        if (soru > 0) item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val ort = if (ogrenciler.isEmpty()) 0.0 else soru.toDouble() / ogrenciler.size
                    Text("Toplam $soru soru · öğrenci başına ortalama ${"%.1f".format(java.util.Locale.forLanguageTag("tr"), ort)} kalkış",
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TAHTA_PUANLILAR.forEach { s ->
                            val n = kayitlar.count { it.sonuc == s }
                            if (n > 0) {
                                val r = renk(s)
                                Surface(shape = RoundedCornerShape(50), color = r.zemin) {
                                    Text("${s.etiket()} $n", Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = r.zeminUstu,
                                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (ozetler.isNotEmpty()) {
            item { Text("Öğrenciler", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
            itemsIndexed(ozetler, key = { _, o -> "o${o.ogrenci.id}" }) { i, o ->
                Row(Modifier.fillMaxWidth().clickable { secilen = o.ogrenci }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    NoKutusu(o.ogrenci, i + 1)
                    Column(Modifier.weight(1f)) {
                        Text(adi(o.ogrenci), style = MaterialTheme.typography.bodyLarge)
                        Text("${o.kalkis} kez kalktı" + (o.sonKalkis?.let { " · son: ${kisaTarih(it)}" } ?: ""), style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(o.puanMetni, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(o.yuzde?.let { "100 üzerinden $it" } ?: "", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
                HorizontalDivider()
            }
        }
        val gecmis = kayitlar.filter { it.sonuc != TahtaSonucu.DERSTE_YOK }.reversed()
        if (gecmis.isNotEmpty()) {
            item { Text("Geçmiş", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
            items(gecmis.groupBy { it.tarih to it.dersNo }.toList(), key = { "g${it.first}" }) { (anahtar, l) ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(Bicim.tarihGunlu(anahtar.first) + (anahtar.second?.let { " · $it. ders" } ?: ""), style = MaterialTheme.typography.labelLarge,
                            color = cs.primary, fontWeight = FontWeight.Bold)
                        l.forEach { k ->
                            val o = adlar[k.ogrenciId] ?: return@forEach
                            val r = k.sonuc?.let { renk(it) }
                            Row(Modifier.fillMaxWidth().clickable { duzenlenen = k }, verticalAlignment = Alignment.CenterVertically) {
                                Text(nolu(o), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Surface(shape = RoundedCornerShape(50), color = r?.zemin ?: cs.surfaceContainerHigh) {
                                    Text(sonucMetni(k.sonuc), Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium,
                                        color = r?.zeminUstu ?: cs.onSurface, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    secilen?.let { o ->
        val ozet = ozetler.firstOrNull { it.ogrenci.id == o.id }
        AlertDialog(
            onDismissRequest = { secilen = null },
            title = { Text(nolu(o)) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Text(if (ozet == null || ozet.kalkis == 0) "Henüz puanlı kalkışı yok." else
                            "${ozet.kalkis} kalkış · ${ozet.puanMetni} · 100 üzerinden ${ozet.yuzde}", style = MaterialTheme.typography.titleSmall)
                    }
                    val k = kayitlar.filter { it.ogrenciId == o.id && it.sonuc != TahtaSonucu.DERSTE_YOK }.reversed()
                    items(k.size) { i ->
                        val kk = k[i]
                        Text(Bicim.tarihGunlu(kk.tarih) + (kk.dersNo?.let { " · $it. ders" } ?: "") + "\n" + sonucMetni(kk.sonuc),
                            Modifier.fillMaxWidth().clickable { duzenlenen = kk; secilen = null }.padding(vertical = 4.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                    item {
                        Text("Elle kayıt ekle (bugün):", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                    }
                    items(TAHTA_PUANLILAR.size) { i ->
                        val s = TAHTA_PUANLILAR[i]
                        SonucDugmesi(s) {
                            kapsam.launch {
                                dao.tahtaKaydiKaydet(TahtaKaydi(yilId = y.id, sinifId = sinifId, ogrenciId = o.id, tarih = bugun, dersNo = bugunDers, sonuc = s))
                                secilen = null
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { secilen = null }) { Text("Kapat") } },
        )
    }
    duzenlenen?.let { k ->
        val o = adlar[k.ogrenciId]
        AlertDialog(
            onDismissRequest = { duzenlenen = null },
            title = { Text(o?.let { nolu(it) } ?: "Kayıt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(Bicim.tarihGunlu(k.tarih) + (k.dersNo?.let { " · $it. ders" } ?: "") + " · " + sonucMetni(k.sonuc), style = MaterialTheme.typography.bodyMedium)
                    TAHTA_PUANLILAR.forEach { s -> SonucDugmesi(s) { kapsam.launch { TahtaSecici.sonucla(dao, k.id, s); duzenlenen = null } } }
                    OutlinedButton(onClick = { kapsam.launch { TahtaSecici.sonucla(dao, k.id, TahtaSonucu.ATLANDI); duzenlenen = null } }, modifier = Modifier.fillMaxWidth()) {
                        Text("Atlandı olarak işaretle")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { kapsam.launch { dao.tahtaKaydiSil(k.id); duzenlenen = null } }) { Text("Kaydı sil") } },
            dismissButton = { TextButton(onClick = { duzenlenen = null }) { Text("Kapat") } },
        )
    }
}
