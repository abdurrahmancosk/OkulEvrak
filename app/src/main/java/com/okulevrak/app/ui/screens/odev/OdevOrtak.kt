package com.okulevrak.app.ui.screens.odev

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.okulevrak.app.belge.AdBicimi
import com.okulevrak.app.data.model.DavranisTuru
import com.okulevrak.app.data.model.KitapDurumu
import com.okulevrak.app.data.model.OdevDurumu
import com.okulevrak.app.data.model.SinifOgrencisi
import com.okulevrak.app.domain.OdevTakvimi.etiket
import com.okulevrak.app.domain.OdevTakvimi.simge
import com.okulevrak.app.ui.theme.OkulTema
import com.okulevrak.app.ui.theme.RenkCifti
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Öğrenciler e-Okul listesindeki gibi okul numarasına göre (numarası olmayanlar sonda, ada göre). */
fun sirala(l: List<SinifOgrencisi>): List<SinifOgrencisi> =
    l.sortedWith(compareBy({ it.okulNo.toIntOrNull() ?: Int.MAX_VALUE }, { it.adSoyad }))

fun adi(o: SinifOgrencisi) = AdBicimi.duzelt(o.adSoyad)

/** Numarasıyla ad ("576 · Yiğit SUCU"); numara yoksa yalnız ad. */
fun nolu(o: SinifOgrencisi) = if (o.okulNo.isBlank()) adi(o) else "${o.okulNo} · ${adi(o)}"

/** Listelerde adın solundaki okul numarası (numara yoksa sıra no). */
@Composable
fun NoKutusu(o: SinifOgrencisi, sira: Int, genislik: androidx.compose.ui.unit.Dp = 48.dp) {
    if (o.okulNo.isNotBlank()) {
        Text(o.okulNo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(genislik), maxLines = 1)
    } else {
        Text("$sira.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(genislik))
    }
}

private val KISA = DateTimeFormatter.ofPattern("dd.MM")
fun kisaTarih(t: LocalDate): String = t.format(KISA)

@Composable
fun renk(d: OdevDurumu): RenkCifti = OkulTema.renkler.sira(
    when (d) {
        OdevDurumu.YAPTI -> 5
        OdevDurumu.YARIM -> 6
        OdevDurumu.YAPMADI -> 4
        OdevDurumu.KONTROLDE_YOK -> 7
        OdevDurumu.VERILISTE_YOK -> 3
    },
)

@Composable
fun renk(d: KitapDurumu): RenkCifti = OkulTema.renkler.sira(
    when (d) {
        KitapDurumu.GETIRDI -> 5
        KitapDurumu.GETIRMEDI -> 4
        KitapDurumu.OKULDA_YOK -> 7
    },
)

@Composable
fun renk(d: DavranisTuru): RenkCifti = OkulTema.renkler.sira(
    when (d) {
        DavranisTuru.AKISI_BOZDU -> 4
        DavranisTuru.GEC_GELDI -> 6
        DavranisTuru.UYUDU -> 3
        DavranisTuru.SOZ_ALDI -> 1
        DavranisTuru.OZGUN_SORU_SORDU -> 2
        DavranisTuru.OGRETMENE_SAYGISIZ -> 0
        DavranisTuru.ARKADASA_SAYGISIZ -> 5
    },
)

/** Bir seçenek düğmesi: seçiliyse durumun renginde dolu, değilse çerçeveli. */
@Composable
fun Secenek(metin: String, secili: Boolean, r: RenkCifti, onTikla: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onTikla,
        shape = RoundedCornerShape(50),
        color = if (secili) r.vurgu else cs.surfaceContainerLowest,
        modifier = Modifier.border(1.dp, if (secili) r.vurgu else cs.outlineVariant, RoundedCornerShape(50)),
    ) {
        Text(metin, Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelLarge,
            fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium, color = if (secili) Color.White else cs.onSurface)
    }
}

/** Kontrol listesinde bir öğrencinin satırı: ad ve durum seçenekleri (seçili olana yeniden dokunmak işareti kaldırır). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> OgrenciSatiri(
    sira: Int,
    o: SinifOgrencisi,
    secenekler: List<T>,
    secili: T?,
    metin: (T) -> String,
    renk: @Composable (T) -> RenkCifti,
    alt: String? = null,
    onSec: (T?) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NoKutusu(o, sira)
            Column(Modifier.weight(1f)) {
                Text(adi(o), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (!alt.isNullOrBlank()) Text(alt, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        FlowRow(Modifier.padding(start = 48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            secenekler.forEach { s -> Secenek(metin(s), s == secili, renk(s)) { onSec(if (s == secili) null else s) } }
        }
    }
}

fun odevSecenekMetni(d: OdevDurumu) = when (d) {
    OdevDurumu.YAPTI -> "+ Yaptı"
    OdevDurumu.YARIM -> "½ Yarım"
    OdevDurumu.YAPMADI -> "− Yapmadı"
    else -> d.etiket
}

fun kitapSecenekMetni(d: KitapDurumu) = when (d) {
    KitapDurumu.GETIRDI -> "+ Getirdi"
    KitapDurumu.GETIRMEDI -> "− Getirmedi"
    KitapDurumu.OKULDA_YOK -> d.etiket
}

/** Durum sayıları ("+ 20 · ½ 3 · − 4 · işaretsiz 5"). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Ozet(sayilar: List<Pair<T, Int>>, isaretsiz: Int, metin: (T) -> String, renk: @Composable (T) -> RenkCifti) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        sayilar.filter { it.second > 0 }.forEach { (d, n) ->
            val r = renk(d)
            Surface(shape = RoundedCornerShape(50), color = r.zemin) {
                Text("${metin(d)} $n", Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelLarge,
                    color = r.zeminUstu, fontWeight = FontWeight.SemiBold)
            }
        }
        if (isaretsiz > 0) {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text("İşaretsiz $isaretsiz", Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * Kontrol çizelgesi: satırlarda öğrenciler, sütunlarda ödevler (ya da kitap kontrolleri); hücrede kısa işaret.
 * Sütun başlığına dokunulunca o kontrol açılır.
 */
@Composable
fun <T> Cizelge(
    ogrenciler: List<SinifOgrencisi>,
    sutunlar: List<Pair<Long, LocalDate>>,
    durum: (sutunId: Long, ogrenciId: Long) -> T?,
    simge: (T) -> String,
    renk: @Composable (T) -> RenkCifti,
    onSutun: (Long) -> Unit,
    sonSutun: ((SinifOgrencisi) -> String)? = null,
    /** Öğrenci o sütundan sorumlu değilse (ör. proje ödevi verilmemiş) hücre boş kalır. */
    kapsamda: (sutunId: Long, ogrenciId: Long) -> Boolean = { _, _ -> true },
    /** Sütun başlığında tarihin altındaki kısa not (ör. "Proje"). */
    sutunAlt: (Long) -> String? = { null },
) {
    val cs = MaterialTheme.colorScheme
    val hucre = 40.dp
    val satir = 36.dp
    val baslikYuksekligi = if (sutunlar.any { sutunAlt(it.first) != null }) 44.dp else satir
    Row {
        Column {
            Box(Modifier.height(baslikYuksekligi).width(170.dp), contentAlignment = Alignment.CenterStart) {
                Text("No  Öğrenci", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            ogrenciler.forEachIndexed { i, o ->
                Row(Modifier.height(satir).width(170.dp).background(if (i % 2 == 0) cs.surfaceContainer else Color.Transparent).padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(o.okulNo, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = cs.primary,
                        modifier = Modifier.width(36.dp), maxLines = 1)
                    Text(adi(o), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            Row {
                sutunlar.forEach { (id, t) ->
                    Box(Modifier.size(hucre, baslikYuksekligi).clip(RoundedCornerShape(6.dp)).clickable { onSutun(id) }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(kisaTarih(t), style = MaterialTheme.typography.labelSmall, color = cs.primary, fontWeight = FontWeight.Bold)
                            sutunAlt(id)?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = cs.tertiary, maxLines = 1) }
                        }
                    }
                }
                if (sonSutun != null) {
                    Box(Modifier.size(72.dp, baslikYuksekligi), contentAlignment = Alignment.Center) {
                        Text("Toplam", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            ogrenciler.forEachIndexed { i, o ->
                Row(Modifier.background(if (i % 2 == 0) cs.surfaceContainer else Color.Transparent)) {
                    sutunlar.forEach { (id, _) ->
                        val d = durum(id, o.id)
                        Box(Modifier.size(hucre, satir), contentAlignment = Alignment.Center) {
                            if (d != null) {
                                val r = renk(d)
                                Box(Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(r.zemin), contentAlignment = Alignment.Center) {
                                    Text(simge(d), color = r.zeminUstu, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                }
                            } else if (kapsamda(id, o.id)) {
                                Text("·", color = cs.outline)
                            }
                        }
                    }
                    if (sonSutun != null) {
                        Box(Modifier.size(72.dp, satir), contentAlignment = Alignment.Center) {
                            Text(sonSutun(o), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

fun odevSimgesi(d: OdevDurumu) = d.simge
fun kitapSimgesi(d: KitapDurumu) = d.simge
