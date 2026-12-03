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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import com.okulevrak.app.data.model.Ayar
import com.okulevrak.app.data.model.DonemNotu
import com.okulevrak.app.data.model.DonemOlcegi
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.ProjeDegerlendirmesi
import com.okulevrak.app.domain.DonemHesabi
import com.okulevrak.app.domain.DonemNotuHesaplayici
import com.okulevrak.app.domain.OnBesOlcek
import com.okulevrak.app.domain.ProjeOlcegi
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.rememberKopyalayici
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Dönem notları: 1. performans (performans ödevi), 2. performans (ders içi) ve proje.
 * Notlar kontrol listelerinden hesaplanır; öğretmen toplam girerse ölçüt düzeyleri ona göre dağıtılır.
 * e-Okul'a yalnızca bu iki performans notu ve proje girilir.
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

    val ayarDao = depo.db.ayarDao()
    val etkiAyarlari = DonemNotuHesaplayici.VeriKaynagi.entries.associateWith { k ->
        ayarDao.izle(k.anahtar).collectAsStateWithLifecycle(initialValue = null).value?.toIntOrNull()
            ?: DonemNotuHesaplayici.VARSAYILAN_ETKI
    }

    LaunchedEffect(o?.id, sinifId, donem, etkiAyarlari) {
        o?.let { DonemNotuHesaplayici.yenile(dao, it, sinifId, donem, etkiAyarlari) }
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
            Text("Performans ödevi (1. perf.) kontrol listelerinden hesaplanır. Ders içi (2. perf.) geç gelme ve akış kayıtlarından hesaplanır. " +
                "Toplam girerseniz ölçüt düzeyleri ona göre dağıtılır.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { Text("Veri etkisi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
        item {
            Text("Her verinin notu ne kadar etkileyeceğini seçin. %0 veri yok sayılır ve ölçütler toplama göre dağılır; %100 veri tam uygulanır.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(DonemNotuHesaplayici.VeriKaynagi.entries.toList()) { kaynak ->
            EtkiKaydiragi(kaynak.baslik, etkiAyarlari[kaynak] ?: 100) { yeni ->
                kapsam.launch { ayarDao.kaydet(Ayar(kaynak.anahtar, yeni.toString())) }
            }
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
            OutlinedButton(onClick = { kapsam.launch { o?.let { DonemNotuHesaplayici.yenile(dao, it, sinifId, donem, etkiAyarlari) } } }) { Text("Notları yenile") }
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
            onKaydet = { toplam ->
                val y = o ?: return@NotDuzenleDialog
                kapsam.launch {
                    DonemNotuHesaplayici.toplamGir(dao, y, sinifId, donem, ogr.id, olcek, toplam, etkiAyarlari)
                }
                duzenle = null
            },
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
private fun EtkiKaydiragi(baslik: String, deger: Int, onBitti: (Int) -> Unit) {
    var konum by remember(deger) { mutableStateOf(deger.toFloat()) }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(baslik, style = MaterialTheme.typography.bodyMedium)
            Text("%${konum.toInt()}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = konum,
            onValueChange = { konum = (it / 10f).roundToInt() * 10f },
            onValueChangeFinished = { onBitti(konum.toInt()) },
            valueRange = 0f..100f,
            steps = 9,
        )
    }
}

@Composable
private fun NotSatiri(baslik: String, n: DonemNotu?, onTikla: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(baslik, style = MaterialTheme.typography.bodyMedium)
            if (n != null) Text(if (n.elleGirildi) "Öğretmen toplamı" else "Veriye göre", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(n?.let { "${it.toplam} · ${ProjeOlcegi.derece(it.toplam.toDouble())}${if (it.eokulIslendi) " ✓" else ""}" } ?: "—",
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        TextButton(onClick = onTikla) { Text("Düzenle") }
    }
}

@Composable
private fun NotDuzenleDialog(
    baslik: String, mevcut: DonemNotu?, onKaydet: (Int?) -> Unit, onEokul: (Boolean) -> Unit, onKapat: () -> Unit,
) {
    var metin by remember { mutableStateOf(if (mevcut?.elleGirildi == true) mevcut.toplam.toString() else "") }
    var islendi by remember { mutableStateOf(mevcut?.eokulIslendi ?: false) }
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(baslik) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Toplam not (20–100). Boş bırakırsanız veriye göre hesaplanır.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = metin, onValueChange = { metin = it.filter(Char::isDigit).take(3) },
                    label = { Text("Toplam") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FilterChip(selected = islendi, onClick = { islendi = !islendi; onEokul(islendi) }, label = { Text("e-Okul'a işlendi") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val t = metin.toIntOrNull()?.coerceIn(OnBesOlcek.EN_AZ_PUAN, OnBesOlcek.EN_COK_PUAN)
                onKaydet(t)
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Kapat") } },
    )
}
