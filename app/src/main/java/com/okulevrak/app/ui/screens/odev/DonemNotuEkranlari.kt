package com.okulevrak.app.ui.screens.odev

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okulevrak.app.data.model.DonemNotu
import com.okulevrak.app.data.model.DonemOlcegi
import com.okulevrak.app.data.model.EgitimYili
import com.okulevrak.app.data.model.ProjeDegerlendirmesi
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.data.model.TemaSinavi
import com.okulevrak.app.domain.OnBesOlcek
import com.okulevrak.app.domain.DonemHesabi
import com.okulevrak.app.domain.DonemNotuHesaplayici
import com.okulevrak.app.domain.NotAyrintisi
import com.okulevrak.app.domain.ProjeOdevi
import com.okulevrak.app.domain.YaziliSinavlari
import com.okulevrak.app.domain.ProjeOlcegi
import com.okulevrak.app.data.model.OdevDurumu
import com.okulevrak.app.data.model.OdevKontrolu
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
fun DonemNotlariSekmesi(
    sinifId: Long, snackbar: SnackbarHostState,
    onOlcek: (tur: Int, ogrenciId: Long?, donem: Int) -> Unit = { _, _, _ -> },
    onProjeOlcek: (odevId: Long?, ogrenciId: Long?) -> Unit = { _, _ -> },
) {
    val baglam = androidx.compose.ui.platform.LocalContext.current
    val depo = LocalDepo.current
    val dao = depo.db.odevDao()
    val kopyala = rememberKopyalayici(snackbar)
    val kapsam = rememberCoroutineScope()
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val o = yil
    var donem by remember { mutableStateOf(1) }
    var duzenle by remember { mutableStateOf<Pair<com.okulevrak.app.data.model.SinifOgrencisi, DonemOlcegi>?>(null) }
    var sinavAcik by remember { mutableStateOf(false) }
    var sinavTema by remember { mutableStateOf(2) }
    var yaziliAcik by remember { mutableStateOf(false) }
    var yaziliNo by remember { mutableStateOf(1) }
    var projeDegerlendir by remember { mutableStateOf<ProjeGirisi?>(null) }

    val ogrenciler by remember(sinifId) { dao.ogrenciler(sinifId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val tumSinavlar by remember(o?.id, donem) { o?.let { dao.temaSinavlari(it.id, donem) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val sinavlar = tumSinavlar.filter { s -> ogrenciler.any { it.id == s.ogrenciId } }

    // Notlar açılışta, dönem değişince ve bir tema sınavı puanı girilince/değişince yeniden hesaplanır.
    LaunchedEffect(o?.id, sinifId, donem, sinavlar) {
        o?.let { DonemNotuHesaplayici.yenile(dao, it, sinifId, donem) }
    }
    val notlar by remember(o?.id, donem) { o?.let { dao.donemNotlari(it.id, donem) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val projeler by remember(o?.id, sinifId, donem) {
        o?.let { y -> DonemHesabi.donemAraligi(y, donem).let { dao.sinifinProjeleri(y.id, sinifId, it.start, it.endInclusive) } }
            ?: flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    // Notu oluşturan faktörler: kayıtlar, sınavlar ve notlar değişince yeniden okunur.
    val ayrintilar by produceState<Map<Long, NotAyrintisi>>(emptyMap(), o?.id, sinifId, donem, notlar, sinavlar, ogrenciler) {
        value = o?.let { DonemNotuHesaplayici.ayrintilar(dao, it, sinifId, donem) } ?: emptyMap()
    }

    val yaziliKayitlari by remember(o?.id, donem) { o?.let { depo.db.ayarDao().onekle(YaziliSinavlari.onek(it.id, donem)) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val yazililar = YaziliSinavlari.coz(yaziliKayitlari)

    val eokulSatirlari = ogrenciler.map { ogr ->
        val perf1 = notlar.firstOrNull { it.ogrenciId == ogr.id && it.olcek == DonemOlcegi.PERFORMANS_ODEV }
        val perf2 = notlar.firstOrNull { it.ogrenciId == ogr.id && it.olcek == DonemOlcegi.DERS_ICI }
        val proje = projeler.firstOrNull { it.ogrenciId == ogr.id }
        EokulSatiri(
            okulNo = ogr.okulNo,
            adSoyad = ogr.adSoyad,
            yazili1 = yazililar[ogr.id to 1],
            yazili2 = yazililar[ogr.id to 2],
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
                "2. performans (ders içi): yarısı tema sınavları (50 üzerinden, ortalama), yarısı ders içi davranış " +
                "(50 puanla başlar; geç gelme, akışı bozma, uyuma, öğretmene ve arkadaşa saygısızlık eşit ağırlıklıdır, " +
                "her olumsuz kayıt 2 puan düşürür, her tür en çok 10 puan). Notlar kayıtlardan hesaplanır; toplam girilmez. Proje notu yalnız 2. dönemde, öğrencinin kartındaki \"Not gir\" düğmesiyle 20 ölçüte göre girilir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Card(colors = CardDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Değerlendirme ölçekleri", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Ölçek belgesi açılır; oradan görüntüler, PDF ya da Word olarak indirirsiniz. Öğrencinin kendi dökümü için aşağıda öğrencinin kartındaki düğmeleri kullanın.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onOlcek(1, null, donem) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("1. Performans", maxLines = 1) }
                        OutlinedButton(onClick = { onOlcek(2, null, donem) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("2. Performans", maxLines = 1) }
                        if (donem == 2) OutlinedButton(onClick = { onProjeOlcek(null, null) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Proje", maxLines = 1) }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tema sınavı puanları", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Her sınav 50 puan üzerinden girilir; $donem. dönemdeki sınavların ortalaması 2. performansın yarısıdır. " +
                                "Girilen ${sinavlar.size} puan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { sinavAcik = !sinavAcik }) { Text(if (sinavAcik) "Kapat" else "Sınav notu gir") }
                    }
                    if (sinavAcik) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..7).forEach { t -> FilterChip(selected = sinavTema == t, onClick = { sinavTema = t }, label = { Text("Tema $t") }) }
                        }
                    }
                }
            }
        }
        if (sinavAcik) {
            items(ogrenciler, key = { "sinav-${it.id}" }) { ogr ->
                val kayit = sinavlar.firstOrNull { it.ogrenciId == ogr.id && it.temaNo == sinavTema }
                SinavSatiri(
                    ogr = ogr, puan = kayit?.puan,
                    onPuan = { yeni ->
                        val y = o ?: return@SinavSatiri
                        kapsam.launch {
                            if (yeni == null) dao.temaSinaviSil(y.id, ogr.id, sinavTema)
                            else dao.temaSinaviKaydet(TemaSinavi(yilId = y.id, ogrenciId = ogr.id, temaNo = sinavTema, donem = donem, puan = yeni))
                        }
                    },
                )
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Yazılı sınav notları", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("$donem. dönemde 2 yazılı; her biri 100 üzerinden girilir ve e-Okul tablosuna yazılır. " +
                                "Girilen ${yazililar.keys.count { (_, n) -> n in 1..YaziliSinavlari.ADET }} not.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { yaziliAcik = !yaziliAcik }) { Text(if (yaziliAcik) "Kapat" else "Yazılı notu gir") }
                    }
                    if (yaziliAcik) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..YaziliSinavlari.ADET).forEach { n -> FilterChip(selected = yaziliNo == n, onClick = { yaziliNo = n }, label = { Text("$n. yazılı") }) }
                        }
                    }
                }
            }
        }
        if (yaziliAcik) {
            items(ogrenciler, key = { "yazili-${it.id}" }) { ogr ->
                SinavSatiri(
                    ogr = ogr, puan = yazililar[ogr.id to yaziliNo], enCok = YaziliSinavlari.EN_COK,
                    onPuan = { yeni ->
                        val y = o ?: return@SinavSatiri
                        val anahtar = YaziliSinavlari.anahtar(y.id, donem, yaziliNo, ogr.id)
                        kapsam.launch {
                            if (yeni == null) depo.db.ayarDao().sil(anahtar) else depo.db.ayarDao().kaydet(com.okulevrak.app.data.model.Ayar(anahtar, yeni.toString()))
                        }
                    },
                )
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("e-Okul'a girilecek notlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    EokulTablosu(eokulSatirlari, projeVar = donem == 2)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        val metin = buildString {
                            append("Okul No\tAd Soyad\t1. Yazılı\t2. Yazılı\t1. Perf.\t2. Perf." + (if (donem == 2) "\tProje" else "") + "\n")
                            eokulSatirlari.forEach { r ->
                                append("${r.okulNo}\t${r.adSoyad}\t${r.yazili1 ?: ""}\t${r.yazili2 ?: ""}\t${r.perf1 ?: ""}\t${r.perf2 ?: ""}" + (if (donem == 2) "\t${r.proje ?: ""}" else "") + "\n")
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
            val ay = ayrintilar[ogr.id]
            Card(colors = CardDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${ogr.okulNo} · ${ogr.adSoyad}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Yazılı sınavlar", style = MaterialTheme.typography.bodyMedium)
                        Text("1. yazılı ${yazililar[ogr.id to 1] ?: "—"} · 2. yazılı ${yazililar[ogr.id to 2] ?: "—"}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    NotSatiri("1. performans (performans ödevi)", perf1, onTikla = { duzenle = ogr to DonemOlcegi.PERFORMANS_ODEV })
                    if (ay != null) birinciAyrintisi(ay).forEach { AyrintiSatiri(it) }
                    Spacer(Modifier.height(6.dp))
                    NotSatiri("2. performans (ders içi)", perf2, onTikla = { duzenle = ogr to DonemOlcegi.DERS_ICI })
                    if (ay != null) ikinciAyrintisi(ay).forEach { AyrintiSatiri(it) }
                    Spacer(Modifier.height(6.dp))
                    if (donem == 2) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Proje", style = MaterialTheme.typography.bodyMedium)
                            Text(if (proje == null) "Proje notu girilmedi" else "20 ölçütün düzey toplamı (0–100)",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(proje?.let { "${ProjeOlcegi.puanTam(ProjeOlcegi.duzeyleriOku(it.duzeyler))} · ${ProjeOlcegi.derece(ProjeOlcegi.puanTam(ProjeOlcegi.duzeyleriOku(it.duzeyler)).toDouble())}" } ?: "—",
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = {
                            val y = o ?: return@TextButton
                            kapsam.launch {
                                val odevId = proje?.odevId ?: ProjeOdevi.hazirla(dao, y, sinifId, donem, ogr.id, LocalDate.now())
                                val konu = dao.atamalar(odevId).first().firstOrNull { it.ogrenciId == ogr.id }?.konu
                                projeDegerlendir = ProjeGirisi(ogr, odevId, konu?.takeIf { it.isNotBlank() })
                            }
                        }) { Text(if (proje == null) "Not gir" else "Düzenle") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onOlcek(1, ogr.id, donem) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("1. Perf. ölçeği", maxLines = 1) }
                        OutlinedButton(onClick = { onOlcek(2, ogr.id, donem) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("2. Perf. ölçeği", maxLines = 1) }
                        if (donem == 2) OutlinedButton(onClick = { onProjeOlcek(proje?.odevId, if (proje != null) ogr.id else null) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Proje ölçeği", maxLines = 1) }
                    }
                }
            }
        }
    }

    projeDegerlendir?.let { g ->
        val mevcut = projeler.firstOrNull { it.ogrenciId == g.ogr.id && it.odevId == g.odevId }
        ProjeOlcekDialog(
            g.ogr.adSoyad, g.konu, mevcut,
            onKaydet = { d, y ->
                kapsam.launch {
                    dao.projeDegerlendirmesiKaydet(ProjeDegerlendirmesi(g.odevId, g.ogr.id, ProjeOlcegi.duzeyleriYaz(d), y))
                    // Ölçekle puanlanan proje teslim edilmiş sayılır.
                    val durum = dao.odevKontrolleri(g.odevId).first().firstOrNull { it.ogrenciId == g.ogr.id }?.durum
                    if (durum == null || durum == OdevDurumu.YAPMADI) dao.odevKontroluKaydet(OdevKontrolu(g.odevId, g.ogr.id, OdevDurumu.YAPTI))
                    com.okulevrak.app.bildirim.HatirlatmaPlanlayici(baglam, depo).planla()
                }
                projeDegerlendir = null
            },
            onSil = { kapsam.launch { dao.projeDegerlendirmesiSil(g.odevId, g.ogr.id) }; projeDegerlendir = null },
            onYazdir = { onProjeOlcek(g.odevId, g.ogr.id); projeDegerlendir = null },
            onKapat = { projeDegerlendir = null },
        )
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

/** Proje notu girilen öğrenci ve bağlı olduğu proje ödevi. */
private data class ProjeGirisi(val ogr: SinifOgrencisi, val odevId: Long, val konu: String?)

/** Notu oluşturan faktörlerden bir satır: başlık, "alınan/en çok", kırılan puan ve açıklama. */
private class AyrintiMetni(val baslik: String, val puan: String, val aciklama: String)

@Composable
private fun AyrintiSatiri(m: AyrintiMetni) {
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text(m.baslik, style = MaterialTheme.typography.bodySmall)
            if (m.aciklama.isNotBlank()) Text(m.aciklama, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(m.puan, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

private fun yuzde(o: Double?) = o?.let { "%" + Math.round(it * 100) }

private fun sayi(d: Double) = if (d == Math.floor(d)) d.toInt().toString() else String.format(java.util.Locale("tr"), "%.1f", d)

/** 1. performansın faktörleri: her kaynaktan alınan ve kırılan puan. */
private fun birinciAyrintisi(a: NotAyrintisi): List<AyrintiMetni> {
    if (!a.birinciVar) return listOf(AyrintiMetni("Tahta, ödev ve kitap kaydı yok", "", "Not yazılması için en az bir kaynakta kayıt gerekir."))
    return OnBesOlcek.Kaynak.entries.map { k ->
        val veri = when (k) {
            OnBesOlcek.Kaynak.TAHTA -> if (a.tahtaKalkis == 0) null else
                "${a.tahtaKalkis} kalkış, ${a.tahtaPuani}/${3 * a.tahtaKalkis} puan" + (if (a.ozgunSoru > 0) ", ${a.ozgunSoru} özgün soru (+${a.ozgunSoru * OnBesOlcek.OZGUN_SORU_PUANI})" else "")
            OnBesOlcek.Kaynak.ODEV -> if (a.odevSayilan == 0) null else "${a.odevSayilan} ödevde ${sayi(a.odevPuani)} tam yapılmış"
            OnBesOlcek.Kaynak.KITAP -> if (a.kitapSayilan == 0) null else "${a.kitapSayilan} kontrolde ${a.kitapGetirdi} getirdi"
        }
        val ad = when (k) {
            OnBesOlcek.Kaynak.TAHTA -> "Tahtaya kalkma ve soru çözme"
            OnBesOlcek.Kaynak.ODEV -> "Ödev kontrolü"
            OnBesOlcek.Kaynak.KITAP -> "Kitap kontrolü"
        }
        val aciklama = if (veri == null) "Kayıt yok: Orta (3) sayıldı" else "$veri · ${yuzde(a.kaynakOrani(k))} → düzey ${a.kaynakDuzeyi(k)}"
        AyrintiMetni(ad, "${a.kaynakPuani(k)}/${a.kaynakEnCok(k)}" + (if (a.kaynakKirilan(k) > 0) " (−${a.kaynakKirilan(k)})" else ""), aciklama)
    }
}

/** 2. performansın faktörleri: tema sınavları ve davranıştan kırılan puanlar. */
private fun ikinciAyrintisi(a: NotAyrintisi): List<AyrintiMetni> {
    val sinav = if (a.sinavlar.isEmpty()) AyrintiMetni("Tema sonu sınavları", "—", "Sınav puanı girilmedi (Sınav notu gir)")
    else AyrintiMetni("Tema sonu sınavları", "${a.sinavPuani}/${OnBesOlcek.SINAV_EN_COK}",
        a.sinavlar.joinToString(" · ") { "Tema ${it.first}: ${it.second}" } + " (ortalama)")
    val kesinti = OnBesOlcek.OLUMSUZ_TURLER.indices.filter { a.kayitSayilari[it] > 0 }
        .joinToString(" · ") { "${NotAyrintisi.TUR_ADLARI[it]} ${a.kayitSayilari[it]} kayıt (−${a.turKirilan(it)})" }
    val davranis = AyrintiMetni("Ders içi davranış", "${a.davranisPuani}/${OnBesOlcek.DAVRANIS_EN_COK}" + (if (a.davranisKirilan > 0) " (−${a.davranisKirilan})" else ""),
        kesinti.ifBlank { "Olumsuz kayıt yok" })
    return listOf(sinav, davranis)
}

/** e-Okul'a girilecek bir öğrencinin notları (boşsa null). */
private data class EokulSatiri(val okulNo: String, val adSoyad: String, val yazili1: Int?, val yazili2: Int?, val perf1: Int?, val perf2: Int?, val proje: Int?)

/** Kopyalanacak tablonun ekrandaki görünümü: okul no, ad, 1. perf., 2. perf., proje. */
@Composable
private fun EokulTablosu(satirlar: List<EokulSatiri>, projeVar: Boolean) {
    val hucre: @Composable (String, Modifier) -> Unit = { metin, m ->
        Text(metin, style = MaterialTheme.typography.bodySmall, modifier = m, maxLines = 1)
    }
    Column {
        Row(Modifier.fillMaxWidth()) {
            hucre("No", Modifier.weight(0.6f))
            hucre("Ad Soyad", Modifier.weight(1.8f))
            hucre("1.Yaz.", Modifier.weight(0.8f))
            hucre("2.Yaz.", Modifier.weight(0.8f))
            hucre("1.Prf.", Modifier.weight(0.8f))
            hucre("2.Prf.", Modifier.weight(0.8f))
            if (projeVar) hucre("Proje", Modifier.weight(0.8f))
        }
        satirlar.forEach { r ->
            Row(Modifier.fillMaxWidth()) {
                hucre(r.okulNo, Modifier.weight(0.6f))
                hucre(r.adSoyad, Modifier.weight(1.8f))
                hucre(r.yazili1?.toString() ?: "—", Modifier.weight(0.8f))
                hucre(r.yazili2?.toString() ?: "—", Modifier.weight(0.8f))
                hucre(r.perf1?.toString() ?: "—", Modifier.weight(0.8f))
                hucre(r.perf2?.toString() ?: "—", Modifier.weight(0.8f))
                if (projeVar) hucre(r.proje?.toString() ?: "—", Modifier.weight(0.8f))
            }
        }
    }
}

@Composable
private fun NotSatiri(baslik: String, n: DonemNotu?, onTikla: () -> Unit, ayrinti: String? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(baslik, style = MaterialTheme.typography.bodyMedium)
            if (ayrinti != null) Text(ayrinti, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

/** Bir öğrencinin seçili temadaki sınav puanı (0–50); boş bırakılırsa kayıt silinir. */
@Composable
private fun SinavSatiri(ogr: SinifOgrencisi, puan: Int?, onPuan: (Int?) -> Unit, enCok: Int = OnBesOlcek.SINAV_EN_COK) {
    var metin by remember(ogr.id, puan) { mutableStateOf(puan?.toString() ?: "") }
    Card(colors = CardDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${ogr.okulNo} · ${ogr.adSoyad}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            OutlinedTextField(
                value = metin,
                onValueChange = { yeni ->
                    val temiz = yeni.filter { it.isDigit() }.take(enCok.toString().length)
                    val sayi = temiz.toIntOrNull()?.coerceAtMost(enCok)
                    metin = sayi?.toString() ?: ""
                    onPuan(sayi)
                },
                singleLine = true,
                suffix = { Text("/$enCok") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(110.dp),
            )
        }
    }
}
