package com.okulevrak.app.ui.screens.odev

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.DonemNotu
import com.okulevrak.app.data.model.DonemOlcegi
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.ProjeDegerlendirmesi
import com.okulevrak.app.domain.DonemHesabi
import com.okulevrak.app.domain.DonemNotuHesaplayici
import com.okulevrak.app.domain.ProjeOlcegi
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.rememberKopyalayici
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Dönem notları: 1. performans (performans ödevi), 2. performans (ders içi) ve proje.
 * Notlar yalnızca kontrol listelerinden hesaplanır; toplam girilmez. e-Okul'a bu iki performans notu ve proje girilir.
 */
@Composable
fun DonemNotlariSekmesi(sinifId: Long, snackbar: SnackbarHostState) {
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val kopyala = rememberKopyalayici(snackbar)
    val kapsam = rememberCoroutineScope()
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val o = yil
    var donem by remember { mutableStateOf(1) }
    var duzenle by remember { mutableStateOf<Pair<com.okulevrak.app.data.model.SinifOgrencisi, DonemOlcegi>?>(null) }

    LaunchedEffect(o?.id, sinifId, donem) {
        o?.let { DonemNotuHesaplayici.yenile(dao, it, sinifId, donem) }
    }

    val ogrenciler by remember(sinifId) { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val notlar by remember(o?.id, donem) { o?.let { dao.donemNotlari(it.id, donem) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val projeler by remember(o?.id, sinifId, donem) {
        o?.let { y -> DonemHesabi.donemAraligi(y, donem).let { dao.sinifinProjeleri(y.id, sinifId, it.start, it.endInclusive) } }
            ?: flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val eokulSatirlari = ogrenciler.map { ogr ->
        val perf1 = notlar.firstOrNull { it.ogrenciId == ogr.id && it.olcek == DonemOlcegi.PERFORMANS_ODEV }
        val perf2 = notlar.firstOrNull { it.ogrenciId == ogr.id && it.olcek == DonemOlcegi.DERS_ICI }
        val proje = projeler.firstOrNull { it.ogrenciId == ogr.id }
        EokulSatiri(
            okulNo = ogr.okulNo,
            adSoyad = ogr.adSoyad,
            perf1 = perf1?.toplam,
            perf2 = perf2?.toplam,
            proje = proje?.let { ProjeOlcegi.puanTam(ProjeOlcegi.duzeyleriOku(it.duzeyler)) },
        )
    }

    LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2).forEach { d ->
                    FilterChip(selected = donem == d, onClick = { donem = d }, label = { Text("$d. dönem") })
                }
            }
        }
        item {
            Text("1. performans (performans ödevi): tahtaya kalkma ve özgün soru %50, ödev kontrolü %30, kitap kontrolü %20. " +
                "2. performans (ders içi): geç gelme, akışı bozma, uyuma, öğretmene ve arkadaşa saygısızlık eşit paylı. " +
                "Notlar kayıtlardan hesaplanır; toplam girilmez.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Card(colors = CardDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("e-Okul'a girilecek notlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    EokulTablosu(eokulSatirlari)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        val metin = buildString {
                            append("Okul No\tAd Soyad\t1. Perf.\t2. Perf.\tProje\n")
                            eokulSatirlari.forEach { r ->
                                append("${r.okulNo}\t${r.adSoyad}\t${r.perf1 ?: ""}\t${r.perf2 ?: ""}\t${r.proje ?: ""}\n")
                            }
                        }
                        kopyala(metin, "e-Okul metni panoya kopyalandı")
                    }) { Text("e-Okul metnini kopyala") }
                }
            }
        }
        item {
            OutlinedButton(onClick = { kapsam.launch { o?.let { DonemNotuHesaplayici.yenile(dao, it, sinifId, donem) } } }) { Text("Notları yenile") }
        }

        items(ogrenciler, key = { it.id }) { ogr ->
            val perf1 = notlar.firstOrNull { it.ogrenciId == ogr.id && it.olcek == DonemOlcegi.PERFORMANS_ODEV }
            val perf2 = notlar.firstOrNull { it.ogrenciId == ogr.id && it.olcek == DonemOlcegi.DERS_ICI }
            val proje = projeler.firstOrNull { it.ogrenciId == ogr.id }
            Card(colors = CardDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${ogr.okulNo} · ${ogr.adSoyad}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    NotSatiri("1. performans (performans ödevi)", perf1, onTikla = { duzenle = ogr to DonemOlcegi.PERFORMANS_ODEV })
                    NotSatiri("2. performans (ders içi)", perf2, onTikla = { duzenle = ogr to DonemOlcegi.DERS_ICI })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Proje", style = MaterialTheme.typography.bodyMedium)
                        Text(proje?.let { "${ProjeOlcegi.puanTam(ProjeOlcegi.duzeyleriOku(it.duzeyler))} · ${ProjeOlcegi.derece(ProjeOlcegi.puanTam(ProjeOlcegi.duzeyleriOku(it.duzeyler)).toDouble())}" } ?: "—",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    duzenle?.let { (ogr, olcek) ->
        val mevcut = notlar.firstOrNull { it.ogrenciId == ogr.id && it.olcek == olcek }
        NotDuzenleDialog(
            baslik = "${ogr.adSoyad} · ${if (olcek == DonemOlcegi.PERFORMANS_ODEV) "1. performans" else "2. performans"}",
            mevcut = mevcut,
            onEokul = { islendi ->
                val y = o ?: return@NotDuzenleDialog
                kapsam.launch { DonemNotuHesaplayici.eokulIsaretle(dao, y.id, donem, ogr.id, olcek, islendi) }
            },
            onKapat = { duzenle = null },
        )
    }
}

/** e-Okul'a girilecek bir öğrencinin notları (boşsa null). */
private data class EokulSatiri(val okulNo: String, val adSoyad: String, val perf1: Int?, val perf2: Int?, val proje: Int?)

/** Kopyalanacak tablonun ekrandaki görünümü: okul no, ad, 1. perf., 2. perf., proje. */
@Composable
private fun EokulTablosu(satirlar: List<EokulSatiri>) {
    val hucre: @Composable (String, Modifier) -> Unit = { metin, m ->
        Text(metin, style = MaterialTheme.typography.bodySmall, modifier = m, maxLines = 1)
    }
    Column {
        Row(Modifier.fillMaxWidth()) {
            hucre("No", Modifier.weight(0.7f))
            hucre("Ad Soyad", Modifier.weight(2.4f))
            hucre("1. Perf.", Modifier.weight(0.9f))
            hucre("2. Perf.", Modifier.weight(0.9f))
            hucre("Proje", Modifier.weight(0.8f))
        }
        satirlar.forEach { r ->
            Row(Modifier.fillMaxWidth()) {
                hucre(r.okulNo, Modifier.weight(0.7f))
                hucre(r.adSoyad, Modifier.weight(2.4f))
                hucre(r.perf1?.toString() ?: "—", Modifier.weight(0.9f))
                hucre(r.perf2?.toString() ?: "—", Modifier.weight(0.9f))
                hucre(r.proje?.toString() ?: "—", Modifier.weight(0.8f))
            }
        }
    }
}

@Composable
private fun NotSatiri(baslik: String, n: DonemNotu?, onTikla: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(baslik, style = MaterialTheme.typography.bodyMedium)
        }
        Text(n?.let { "${it.toplam} · ${ProjeOlcegi.derece(it.toplam.toDouble())}${if (it.eokulIslendi) " ✓" else ""}" } ?: "—",
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        TextButton(onClick = onTikla) { Text("Düzenle") }
    }
}

@Composable
private fun NotDuzenleDialog(baslik: String, mevcut: DonemNotu?, onEokul: (Boolean) -> Unit, onKapat: () -> Unit) {
    var islendi by remember { mutableStateOf(mevcut?.eokulIslendi ?: false) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(baslik) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Not: ${mevcut?.toplam ?: "—"} · ${mevcut?.let { ProjeOlcegi.derece(it.toplam.toDouble()) } ?: ""}",
                    style = MaterialTheme.typography.bodyMedium)
                Text("Not kontrol listelerinden hesaplanır; elle değiştirilemez.", style = MaterialTheme.typography.bodySmall)
                FilterChip(selected = islendi, onClick = { islendi = !islendi; onEokul(islendi) }, label = { Text("e-Okul'a işlendi") })
            }
        },
        confirmButton = { TextButton(onClick = onKapat) { Text("Tamam") } },
    )
}
