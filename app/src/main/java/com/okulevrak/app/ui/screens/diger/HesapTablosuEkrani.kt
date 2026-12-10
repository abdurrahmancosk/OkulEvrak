package com.okulevrak.app.ui.screens.diger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okulevrak.app.tablo.Adres
import com.okulevrak.app.tablo.GrafikAyari
import com.okulevrak.app.tablo.Hesap
import com.okulevrak.app.tablo.SATIR_SAYISI
import com.okulevrak.app.tablo.SUTUN_SAYISI
import com.okulevrak.app.tablo.Sonuc
import com.okulevrak.app.tablo.Tablo
import com.okulevrak.app.tablo.TabloDeposu
import com.okulevrak.app.tablo.goster
import com.okulevrak.app.tablo.sayiMi
import com.okulevrak.app.tablo.sayiYaz
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ============================================================ tablo listesi

@Composable
fun HesapTablolariEkrani(onGeri: () -> Unit, onAc: (String) -> Unit) {
    val depo = LocalDepo.current
    val kapsam = rememberCoroutineScope()
    val dep = remember { TabloDeposu(depo.db.ayarDao()) }
    var liste by remember { mutableStateOf<List<TabloDeposu.Ozet>?>(null) }
    LaunchedEffect(Unit) { liste = dep.liste() }
    var yeni by remember { mutableStateOf(false) }
    var silinecek by remember { mutableStateOf<TabloDeposu.Ozet?>(null) }

    EkranIskeleti(
        baslik = "Hesap tabloları", geri = onGeri,
        fab = { ExtendedFloatingActionButton(onClick = { yeni = true }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Yeni tablo") }) },
    ) { ic ->
        val l = liste
        LazyColumn(Modifier.fillMaxSize().padding(ic), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(
                    "Formüllü tablo ve grafik; internet gerekmez. Hücreye =A1*2+3 gibi formül yazın; TOPLA, ORTALAMA, MAK, MİN, ADET, KAREKÖK, MUTLAK, YUVARLA, EĞİM, KESİM işlevleri vardır.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (l != null && l.isEmpty()) item { Text("Henüz tablo yok. \"Yeni tablo\" ile başlayın.", Modifier.padding(top = 24.dp)) }
            items(l ?: emptyList(), key = { it.id }) { t ->
                Card(onClick = { onAc(t.id) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), elevation = CardDefaults.cardElevation(1.dp)) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.TableChart, null, tint = MaterialTheme.colorScheme.primary)
                        Text(t.ad, Modifier.weight(1f).padding(start = 12.dp), fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { silinecek = t }) { Icon(Icons.Outlined.Delete, "Sil") }
                    }
                }
            }
        }
    }

    if (yeni) {
        var ad by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { yeni = false }, title = { Text("Yeni tablo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(ad, { ad = it }, label = { Text("Ad (boş bırakılabilir)") }, singleLine = true)
                    Text("Nasıl başlayalım?", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = {
                        kapsam.launch {
                            val t = Tablo(UUID.randomUUID().toString().take(8), ad.ifBlank { "Boş tablo" })
                            dep.kaydet(t, System.currentTimeMillis()); yeni = false; onAc(t.id)
                        }
                    }) { Text("Boş tablo") }
                    TextButton(onClick = {
                        kapsam.launch {
                            val t = Tablo.dogrusalSablon(UUID.randomUUID().toString().take(8), ad.ifBlank { "y = mx + n değer tablosu" })
                            dep.kaydet(t, System.currentTimeMillis()); yeni = false; onAc(t.id)
                        }
                    }) { Text("Doğrusal ilişki (y = mx + n) şablonu") }
                }
            },
            confirmButton = {}, dismissButton = { TextButton(onClick = { yeni = false }) { Text("Vazgeç") } },
        )
    }
    silinecek?.let { s ->
        AlertDialog(
            onDismissRequest = { silinecek = null }, title = { Text("Tablo silinsin mi?") }, text = { Text("\"${s.ad}\" kalıcı olarak silinir.") },
            confirmButton = { TextButton(onClick = { kapsam.launch { dep.sil(s.id); liste = dep.liste(); silinecek = null } }) { Text("Sil") } },
            dismissButton = { TextButton(onClick = { silinecek = null }) { Text("Vazgeç") } },
        )
    }
}

// ============================================================ tablo düzenleyici

private val HUCRE_GEN = 76.dp
private val HUCRE_YUK = 40.dp
private val SATIR_NO_GEN = 40.dp

private val KISAYOLLAR = listOf("=", "+", "-", "*", "/", "^", "(", ")", ";", ":", ",", "$", "TOPLA(", "ORTALAMA(", "MAK(", "MİN(", "ADET(", "KAREKÖK(", "MUTLAK(", "YUVARLA(", "EĞİM(", "KESİM(", "EĞER(")

@Composable
fun HesapTablosuEkrani(id: String, onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val kapsam = rememberCoroutineScope()
    val dep = remember { TabloDeposu(depo.db.ayarDao()) }
    var tablo by remember { mutableStateOf<Tablo?>(null) }
    var surum by remember { mutableIntStateOf(0) }
    var secili by remember { mutableStateOf(Adres(0, 0)) }
    var duzenle by remember { mutableStateOf("") }
    var grafikte by remember { mutableStateOf(false) }
    var doldur by remember { mutableStateOf<String?>(null) }      // "asagi" | "saga" | "seri" | "ad"
    LaunchedEffect(id) { tablo = dep.yukle(id)?.also { duzenle = it.ham(secili) } }

    val t = tablo
    fun kaydet() { val x = tablo ?: return; surum++; kapsam.launch { dep.kaydet(x, System.currentTimeMillis()) } }
    fun uygula() { val x = tablo ?: return; if (duzenle.trim() != x.ham(secili)) { x.yaz(secili, duzenle); kaydet() } }
    fun sec(a: Adres) { uygula(); secili = a; duzenle = tablo?.ham(a) ?: "" }

    EkranIskeleti(
        baslik = t?.ad ?: "Hesap tablosu", geri = { uygula(); onGeri() },
        eylemler = {
            IconButton(onClick = { doldur = "ad" }) { Icon(Icons.Outlined.Edit, "Adı değiştir") }
            IconButton(onClick = { uygula(); grafikte = !grafikte }) { Icon(if (grafikte) Icons.Outlined.TableChart else Icons.Outlined.ShowChart, if (grafikte) "Tabloya dön" else "Grafik") }
        },
    ) { ic ->
        if (t == null) return@EkranIskeleti
        val hesap = remember(surum, t) { t.hesap() }
        Column(Modifier.fillMaxSize().padding(ic)) {
            if (grafikte) {
                GrafikBolumu(t, hesap) { g -> t.grafik = g; kaydet() }
            } else {
                // formül çubuğu
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(secili.toString(), Modifier.width(44.dp), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    OutlinedTextField(
                        value = duzenle, onValueChange = { duzenle = it }, modifier = Modifier.weight(1f), singleLine = true,
                        placeholder = { Text("Sayı, metin ya da =formül") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { uygula(); if (secili.satir + 1 < SATIR_SAYISI) sec(Adres(secili.satir + 1, secili.sutun)) }),
                    )
                    IconButton(onClick = { uygula() }) { Icon(Icons.Filled.Check, "Onayla", tint = MaterialTheme.colorScheme.primary) }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KISAYOLLAR.forEach { k -> SuggestionChip(onClick = { duzenle += k }, label = { Text(k) }) }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SuggestionChip(onClick = { uygula(); doldur = "asagi" }, label = { Text("Aşağı doldur") })
                    SuggestionChip(onClick = { uygula(); doldur = "saga" }, label = { Text("Sağa doldur") })
                    SuggestionChip(onClick = { uygula(); doldur = "seri" }, label = { Text("Sayı dizisi") })
                    SuggestionChip(onClick = { t.temizle(secili); duzenle = ""; kaydet() }, label = { Text("Hücreyi sil") })
                }
                Izgara(t, hesap, secili, onSec = { sec(it) })
            }
        }

        when (doldur) {
            "asagi", "saga" -> SayiSor(
                baslik = if (doldur == "asagi") "Aşağı doldur" else "Sağa doldur",
                aciklama = "${secili} hücresi, formülü göreli kaydırarak kopyalanır.",
                alanlar = listOf("Kaç hücreye?" to "9"),
                onTamam = { v ->
                    val n = (v[0].toIntOrNull() ?: 0).coerceIn(0, 199)
                    if (doldur == "asagi") t.asagiDoldur(secili, n) else t.sagaDoldur(secili, n)
                    doldur = null; kaydet()
                }, onKapat = { doldur = null },
            )
            "seri" -> SayiSor(
                baslik = "Sayı dizisi", aciklama = "${secili} hücresinden aşağıya doğru yazılır (ör. 1, 3, 5, 7, …).",
                alanlar = listOf("İlk sayı" to "1", "Artış" to "1", "Kaç sayı?" to "10"),
                onTamam = { v ->
                    val ilk = sayiMi(v[0]) ?: 0.0; val art = sayiMi(v[1]) ?: 1.0; val n = (v[2].toIntOrNull() ?: 0).coerceIn(0, 200)
                    t.seriYaz(secili, ilk, art, n); doldur = null; duzenle = t.ham(secili); kaydet()
                }, onKapat = { doldur = null },
            )
            "ad" -> {
                var ad by remember { mutableStateOf(t.ad) }
                AlertDialog(
                    onDismissRequest = { doldur = null }, title = { Text("Tablo adı") },
                    text = { OutlinedTextField(ad, { ad = it }, singleLine = true) },
                    confirmButton = { TextButton(onClick = { if (ad.isNotBlank()) t.ad = ad.trim(); doldur = null; kaydet() }) { Text("Tamam") } },
                    dismissButton = { TextButton(onClick = { doldur = null }) { Text("Vazgeç") } },
                )
            }
        }
    }
}

@Composable
private fun SayiSor(baslik: String, aciklama: String, alanlar: List<Pair<String, String>>, onTamam: (List<String>) -> Unit, onKapat: () -> Unit) {
    val degerler = remember { mutableStateOf(alanlar.map { it.second }) }
    AlertDialog(
        onDismissRequest = onKapat, title = { Text(baslik) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(aciklama, style = MaterialTheme.typography.bodySmall)
                alanlar.forEachIndexed { i, (etiket, _) ->
                    OutlinedTextField(degerler.value[i], { y -> degerler.value = degerler.value.toMutableList().also { it[i] = y } }, label = { Text(etiket) }, singleLine = true)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onTamam(degerler.value) }) { Text("Tamam") } },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

@Composable
private fun Izgara(t: Tablo, hesap: Hesap, secili: Adres, onSec: (Adres) -> Unit) {
    val yatay = rememberScrollState()
    val cizgi = MaterialTheme.colorScheme.outlineVariant
    val baslikRenk = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(Modifier.fillMaxSize().horizontalScroll(yatay)) {
        Column(Modifier.fillMaxSize()) {
            Row {
                Box(Modifier.size(SATIR_NO_GEN, 28.dp).background(baslikRenk).border(0.5.dp, cizgi))
                for (c in 0 until SUTUN_SAYISI) {
                    Box(Modifier.size(HUCRE_GEN, 28.dp).background(if (c == secili.sutun) MaterialTheme.colorScheme.primaryContainer else baslikRenk).border(0.5.dp, cizgi), contentAlignment = Alignment.Center) {
                        Text(Adres.sutunAdi(c), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            LazyColumn(Modifier.weight(1f)) {
                items(SATIR_SAYISI) { r ->
                    Row {
                        Box(Modifier.size(SATIR_NO_GEN, HUCRE_YUK).background(if (r == secili.satir) MaterialTheme.colorScheme.primaryContainer else baslikRenk).border(0.5.dp, cizgi), contentAlignment = Alignment.Center) {
                            Text("${r + 1}", fontSize = 12.sp)
                        }
                        for (c in 0 until SUTUN_SAYISI) {
                            val a = Adres(r, c)
                            val s = hesap.deger(a)
                            val sec = a == secili
                            Box(
                                Modifier.size(HUCRE_GEN, HUCRE_YUK)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(if (sec) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(0.5.dp, cizgi))
                                    .clickable { onSec(a) }.padding(horizontal = 4.dp),
                                contentAlignment = if (s is Sonuc.Sayi) Alignment.CenterEnd else Alignment.CenterStart,
                            ) {
                                Text(
                                    s.goster(), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Clip,
                                    color = if (s is Sonuc.Hata) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================ grafik

private class Veri(val etiketler: List<String>, val xler: List<Double>, val yler: List<Double>, val xSayisal: Boolean)

private fun veriAl(t: Tablo, hesap: Hesap, g: GrafikAyari): Veri? {
    val ya = Adres.aralik(g.y) ?: return null
    val xa = if (g.x.isBlank()) null else Adres.aralik(g.x) ?: return null
    if (xa != null && xa.size != ya.size) return null
    val et = ArrayList<String>(); val xs = ArrayList<Double>(); val ys = ArrayList<Double>()
    var sayisal = true
    ya.forEachIndexed { i, a ->
        val y = hesap.deger(a) as? Sonuc.Sayi ?: return@forEachIndexed
        val xS = xa?.let { hesap.deger(it[i]) }
        val x = (xS as? Sonuc.Sayi)?.v
        if (xa != null && x == null && (xS == null || xS is Sonuc.Bos)) return@forEachIndexed
        if (xa != null && x == null) sayisal = false
        et += xS?.goster()?.takeIf { it.isNotEmpty() } ?: (i + 1).toString()
        xs += x ?: (xs.size + 1).toDouble(); ys += y.v
    }
    if (ys.isEmpty()) return null
    return Veri(et, xs, ys, sayisal)
}

/** Sütunlarda en az 2 uzunluğunda sayı bloklarını arar; ilk iki bloktan x ve y aralığı önerir. */
private fun otomatikAralik(hesap: Hesap): Pair<String, String> {
    data class Blok(val sutun: Int, val bas: Int, val son: Int)
    val bloklar = ArrayList<Blok>()
    for (c in 0 until SUTUN_SAYISI) {
        var r = 0
        while (r < SATIR_SAYISI) {
            if (hesap.deger(Adres(r, c)) is Sonuc.Sayi) {
                var s = r; while (s + 1 < SATIR_SAYISI && hesap.deger(Adres(s + 1, c)) is Sonuc.Sayi) s++
                if (s > r) bloklar += Blok(c, r, s)
                r = s + 1
            } else r++
        }
        if (bloklar.size >= 2) break
    }
    fun ad(b: Blok) = "${Adres(b.bas, b.sutun)}:${Adres(b.son, b.sutun)}"
    return when {
        bloklar.size >= 2 && bloklar[0].bas == bloklar[1].bas && bloklar[0].son == bloklar[1].son -> ad(bloklar[0]) to ad(bloklar[1])
        bloklar.isNotEmpty() -> "" to ad(bloklar[0])
        else -> "" to ""
    }
}

@Composable
private fun GrafikBolumu(t: Tablo, hesap: Hesap, onDegis: (GrafikAyari) -> Unit) {
    var g by remember(t) { mutableStateOf(t.grafik) }
    fun degis(y: GrafikAyari) { g = y; onDegis(y) }
    LaunchedEffect(t) {
        if (g.x.isBlank() && g.y.isBlank()) { val (x, y) = otomatikAralik(hesap); if (y.isNotBlank()) degis(g.copy(x = x, y = y)) }
    }
    val veri = remember(g, hesap) { veriAl(t, hesap, g) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("sutun" to "Sütun", "cizgi" to "Çizgi", "nokta" to "Nokta", "daire" to "Daire").forEach { (k, ad) ->
                FilterChip(selected = g.tur == k, onClick = { degis(g.copy(tur = k)) }, label = { Text(ad) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(g.x, { degis(g.copy(x = it.uppercase())) }, Modifier.weight(1f), label = { Text("x (bağımsız) aralığı") }, placeholder = { Text("A5:A14") }, singleLine = true)
            OutlinedTextField(g.y, { degis(g.copy(y = it.uppercase())) }, Modifier.weight(1f), label = { Text("y (bağımlı) aralığı") }, placeholder = { Text("B5:B14") }, singleLine = true)
        }
        OutlinedTextField(g.baslik, { degis(g.copy(baslik = it)) }, Modifier.fillMaxWidth(), label = { Text("Grafik başlığı") }, singleLine = true)
        if (g.tur == "nokta" || g.tur == "cizgi") Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(g.dogru, { degis(g.copy(dogru = it)) }); Text("  En uygun doğruyu çiz (y = mx + n)")
        }
        if (veri == null) {
            Text("Grafik için x ve y aralıklarında sayı bulunmalı (ör. B5:B14). x'i boş bırakırsanız sıra numarası kullanılır.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        } else {
            if (g.baslik.isNotBlank()) Text(g.baslik, fontWeight = FontWeight.Bold)
            GrafikCizimi(g, veri)
            if ((g.tur == "nokta" || g.tur == "cizgi") && g.dogru && veri.xSayisal) DogruBilgisi(veri)
            if (g.tur == "daire") DaireAciklama(veri)
        }
    }
}

private val RENKLER = listOf(Color(0xFF2B4C9B), Color(0xFFE8833A), Color(0xFF2E9E86), Color(0xFFC0392B), Color(0xFF8E5BB5), Color(0xFFD4A82A), Color(0xFF4A90C2), Color(0xFF7A8B3A))

private class Dogru(val m: Double, val n: Double, val r2: Double)

private fun enUygunDogru(v: Veri): Dogru? {
    if (v.xler.size < 2) return null
    val mx = v.xler.average(); val my = v.yler.average()
    val sxx = v.xler.sumOf { (it - mx) * (it - mx) }; if (sxx == 0.0) return null
    val sxy = v.xler.indices.sumOf { (v.xler[it] - mx) * (v.yler[it] - my) }
    val syy = v.yler.sumOf { (it - my) * (it - my) }
    val m = sxy / sxx; val n = my - m * mx
    return Dogru(m, n, if (syy == 0.0) 1.0 else sxy * sxy / (sxx * syy))
}

@Composable
private fun DogruBilgisi(v: Veri) {
    val d = enUygunDogru(v) ?: return
    val isaret = if (d.n < 0) "−" else "+"
    Text("En uygun doğru: y = ${sayiYaz(round4(d.m))}x $isaret ${sayiYaz(abs(round4(d.n)))}    (R² = ${sayiYaz(round4(d.r2))})", fontWeight = FontWeight.SemiBold)
    if (d.r2 > 0.9999) Text("Noktalar bir doğru üzerindedir: ilişki doğrusaldır. Eğim ${sayiYaz(round4(d.m))}, y eksenini ${sayiYaz(round4(d.n))} noktasında keser.", style = MaterialTheme.typography.bodySmall)
}

private fun round4(d: Double) = Math.round(d * 10000.0) / 10000.0

@Composable
private fun DaireAciklama(v: Veri) {
    val toplam = v.yler.filter { it > 0 }.sum(); if (toplam <= 0) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        v.yler.forEachIndexed { i, y ->
            if (y <= 0) return@forEachIndexed
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).background(RENKLER[i % RENKLER.size]))
                Text("  ${v.etiketler[i]}: ${sayiYaz(y)}  (%${sayiYaz(Math.round(y / toplam * 1000.0) / 10.0)})")
            }
        }
    }
}

private fun guzelAdim(aralik: Double): Double {
    val ham = aralik / 5; val us = floor(log10(ham)); val f = ham / 10.0.pow(us)
    return (when { f <= 1 -> 1.0; f <= 2 -> 2.0; f <= 5 -> 5.0; else -> 10.0 }) * 10.0.pow(us)
}

@Composable
private fun GrafikCizimi(g: GrafikAyari, v: Veri) {
    val olcer = rememberTextMeasurer()
    val eksen = MaterialTheme.colorScheme.outline
    val izgara = MaterialTheme.colorScheme.outlineVariant
    val yazi = MaterialTheme.colorScheme.onSurface
    val dogru = if ((g.tur == "nokta" || g.tur == "cizgi") && g.dogru && v.xSayisal) enUygunDogru(v) else null
    Canvas(Modifier.fillMaxWidth().height(if (g.tur == "daire") 260.dp else 300.dp).background(MaterialTheme.colorScheme.surface).border(0.5.dp, izgara)) {
        if (g.tur == "daire") daireCiz(v) else eksenliCiz(g.tur, v, dogru, olcer, eksen, izgara, yazi)
    }
}

private fun DrawScope.yaz(olcer: TextMeasurer, s: String, x: Float, y: Float, renk: Color, ortala: Boolean = false, sag: Boolean = false) {
    val stil = TextStyle(fontSize = 11.sp, color = renk)
    val r = olcer.measure(s, stil)
    val sol = when { ortala -> x - r.size.width / 2f; sag -> x - r.size.width.toFloat(); else -> x }
    drawText(r, topLeft = Offset(sol, y - r.size.height / 2f))
}

private fun DrawScope.daireCiz(v: Veri) {
    val toplam = v.yler.filter { it > 0 }.sum(); if (toplam <= 0) return
    val cap = min(size.width, size.height) * 0.86f
    val sol = (size.width - cap) / 2f; val ust = (size.height - cap) / 2f
    var baslangic = -90f
    v.yler.forEachIndexed { i, y ->
        if (y <= 0) return@forEachIndexed
        val acı = (y / toplam * 360.0).toFloat()
        drawArc(RENKLER[i % RENKLER.size], baslangic, acı, true, Offset(sol, ust), Size(cap, cap))
        drawArc(Color.White, baslangic, acı, true, Offset(sol, ust), Size(cap, cap), style = Stroke(2f))
        baslangic += acı
    }
}

private fun DrawScope.eksenliCiz(tur: String, v: Veri, dogru: Dogru?, olcer: TextMeasurer, eksen: Color, izgara: Color, yazi: Color) {
    val sol = 52f; val alt = 34f; val ust = 14f; val sag = 16f
    val w = size.width - sol - sag; val h = size.height - alt - ust
    // y aralığı
    var y0 = v.yler.min(); var y1 = v.yler.max()
    if (tur == "sutun") { y0 = min(y0, 0.0); y1 = max(y1, 0.0) }
    if (dogru != null && v.xSayisal) {
        val ya = dogru.m * v.xler.min() + dogru.n; val yb = dogru.m * v.xler.max() + dogru.n
        y0 = min(y0, min(ya, yb)); y1 = max(y1, max(ya, yb))
    }
    if (y0 == y1) { y0 -= 1; y1 += 1 }
    val ya = guzelAdim(y1 - y0); val yMin = floor(y0 / ya) * ya; val yMax = ceil(y1 / ya) * ya
    fun py(y: Double) = (ust + h - (y - yMin) / (yMax - yMin) * h).toFloat()
    // x ölçeği
    val sayisal = v.xSayisal && tur != "sutun"
    var xMin = 0.0; var xMax = 1.0; var xa = 1.0
    if (sayisal) {
        var a = v.xler.min(); var b = v.xler.max(); if (a == b) { a -= 1; b += 1 }
        xa = guzelAdim(b - a); xMin = floor(a / xa) * xa; xMax = ceil(b / xa) * xa
    }
    val n = v.yler.size
    fun px(i: Int): Float = if (sayisal) (sol + ((v.xler[i] - xMin) / (xMax - xMin) * w)).toFloat() else sol + w * (i + 0.5f) / n
    fun pxDeger(x: Double): Float = (sol + ((x - xMin) / (xMax - xMin) * w)).toFloat()
    // ızgara ve y etiketleri
    var t = yMin
    while (t <= yMax + ya * 1e-6) {
        val yy = py(t); drawLine(if (abs(t) < ya * 1e-6) eksen else izgara, Offset(sol, yy), Offset(sol + w, yy), 1f)
        yaz(olcer, sayiYaz(Math.round(t / ya * 1e6) / 1e6 * ya), sol - 6f, yy, yazi, sag = true); t += ya
    }
    drawLine(eksen, Offset(sol, ust), Offset(sol, ust + h), 2f)
    if (sayisal) {
        var xt = xMin
        while (xt <= xMax + xa * 1e-6) {
            val xx = pxDeger(xt)
            drawLine(izgara, Offset(xx, ust), Offset(xx, ust + h), 1f)
            yaz(olcer, sayiYaz(Math.round(xt / xa * 1e6) / 1e6 * xa), xx, ust + h + 14f, yazi, ortala = true); xt += xa
        }
        if (xMin < 0 && xMax > 0) drawLine(eksen, Offset(pxDeger(0.0), ust), Offset(pxDeger(0.0), ust + h), 2f)
    } else {
        for (i in 0 until n) {
            val et = v.etiketler[i]; if (n > 12 && i % ceil(n / 12.0).toInt() != 0) continue
            yaz(olcer, et.take(8), px(i), ust + h + 14f, yazi, ortala = true)
        }
    }
    val renk = RENKLER[0]
    when (tur) {
        "sutun" -> {
            val bw = w / n * 0.62f; val sifir = py(0.0)
            for (i in 0 until n) {
                val yy = py(v.yler[i]); val sx = px(i) - bw / 2
                drawRect(renk, Offset(sx, min(yy, sifir)), Size(bw, abs(sifir - yy)))
                yaz(olcer, sayiYaz(v.yler[i]), px(i), min(yy, sifir) - 9f, yazi, ortala = true)
            }
        }
        "cizgi" -> {
            for (i in 0 until n - 1) drawLine(renk, Offset(px(i), py(v.yler[i])), Offset(px(i + 1), py(v.yler[i + 1])), 4f, StrokeCap.Round)
            for (i in 0 until n) drawCircle(renk, 6f, Offset(px(i), py(v.yler[i])))
        }
        else -> for (i in 0 until n) drawCircle(renk, 7f, Offset(px(i), py(v.yler[i])))
    }
    if (dogru != null && sayisal) {
        val d0 = v.xler.min(); val d1 = v.xler.max()
        val a = Offset(pxDeger(d0), py(dogru.m * d0 + dogru.n)); val b = Offset(pxDeger(d1), py(dogru.m * d1 + dogru.n))
        drawLine(RENKLER[1], a, b, 3f)
    }
}
