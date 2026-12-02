package com.okulevrak.app.ui.screens.diger

import android.database.sqlite.SQLiteConstraintException
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.withTransaction
import com.okulevrak.app.data.model.Ders
import com.okulevrak.app.data.model.Mufredat
import com.okulevrak.app.data.model.Seviye
import com.okulevrak.app.data.model.Sinif
import com.okulevrak.app.data.model.SinifDers
import com.okulevrak.app.data.model.SinifDersAyrinti
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.SecimAlani
import com.okulevrak.app.ui.sirala
import com.okulevrak.app.ui.screens.plan.PlanSecDialog
import com.okulevrak.app.data.model.OkulTuru
import com.okulevrak.app.data.plan.PlanAtayici
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

val Seviye.etiket: String
    get() = when (this) {
        Seviye.HZ -> "Hazırlık"
        Seviye.S9 -> "9. sınıf"
        Seviye.S10 -> "10. sınıf"
        Seviye.S11 -> "11. sınıf"
        Seviye.S12 -> "12. sınıf"
    }

val Mufredat.etiket: String
    get() = when (this) {
        Mufredat.MAARIF -> "Maarif Modeli (öğrenme çıktısı)"
        Mufredat.ESKI -> "Eski müfredat (kazanım)"
    }

private fun dersEtiketi(d: Ders) = "${d.ad} (${d.kod}, ${if (d.mufredat == Mufredat.ESKI) "eski" else "Maarif"})"

/** Sınıf adından seviye tahmini: "HZ-A" → Hazırlık, "10-B" → 10. sınıf. */
fun seviyeTahmini(ad: String): Seviye? {
    val a = ad.trim().uppercase()
    return when {
        a.startsWith("HZ") || a.startsWith("HAZ") -> Seviye.HZ
        a.startsWith("12") -> Seviye.S12
        a.startsWith("11") -> Seviye.S11
        a.startsWith("10") -> Seviye.S10
        a.startsWith("9") -> Seviye.S9
        else -> null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun SiniflarEkrani(onGeri: () -> Unit) {
    val depo = LocalDepo.current
    val kapsam = rememberCoroutineScope()
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val liste by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.sinifDersDao().ayrintilar(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val dersler by depo.db.dersDao().tumu().collectAsStateWithLifecycle(initialValue = emptyList())
    val planlar by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.planDao().planlar(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    var planSec by remember { mutableStateOf<SinifDersAyrinti?>(null) }
    var ekle by remember { mutableStateOf(false) }
    var duzenle by remember { mutableStateOf<SinifDersAyrinti?>(null) }

    EkranIskeleti(
        baslik = "Sınıflar ve dersler",
        geri = onGeri,
        fab = {
            if (yil != null) {
                ExtendedFloatingActionButton(onClick = { ekle = true }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Ekle") })
            }
        },
    ) { ic ->
        if (liste.isEmpty()) {
            BosDurum("Henüz sınıf yok", "Girdiğiniz her sınıf ve ders için bir kayıt ekleyin (ör. 9-C · Matematik · haftada 6 saat).",
                Modifier.padding(ic))
            return@EkranIskeleti
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(ic),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(liste.sirala(), key = { it.id }) { sd ->
                Card(Modifier.fillMaxWidth().clickable { duzenle = sd }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(sd.etiket, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${sd.seviye.etiket} · haftada ${sd.haftalikSaat} saat · ${sd.dersKod}")
                        Text(sd.mufredat.etiket, style = MaterialTheme.typography.bodySmall)
                        Text("Yıllık plan: " + (planlar.firstOrNull { it.id == sd.yillikPlanId }?.baslik ?: "yok"),
                            style = MaterialTheme.typography.bodySmall)
                        sd.kitap?.let { Text("Kitap: $it", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }
    }

    val y = yil
    if (ekle && y != null) {
        EkleDialog(
            dersler = dersler,
            onKaydet = { sinifAd, seviye, dersSecimi, yeniDers, saat ->
                runCatching {
                    depo.db.withTransaction {
                        val sinifId = depo.db.sinifDao().adlaGetir(sinifAd)?.id
                            ?: depo.db.sinifDao().ekle(Sinif(ad = sinifAd, seviye = seviye))
                        val dersId = dersSecimi?.id ?: depo.db.dersDao().ekle(yeniDers!!)
                        depo.db.sinifDersDao().ekle(SinifDers(yilId = y.id, sinifId = sinifId, dersId = dersId,
                            yillikPlanId = null, haftalikSaat = saat))
                    }
                }.mapCatching { sdId ->
                    // Uygun MEB planı varsa hemen bağla (bulunamazsa sessizce geç)
                    val okulTuru = depo.db.profilDao().getir()?.okulTuru ?: OkulTuru.ANADOLU
                    runCatching { PlanAtayici(depo.db, depo.katalog).varsayilaniBagla(sdId, y.id, okulTuru) }
                }.exceptionOrNull()?.let { e ->
                    if (e is SQLiteConstraintException) "Bu sınıfa bu ders zaten eklenmiş." else (e.message ?: "Kaydedilemedi.")
                }
            },
            onKapat = { ekle = false },
        )
    }
    planSec?.let { sd -> PlanSecDialog(sd, planlar, onKapat = { planSec = null }) }
    duzenle?.let { sd ->
        DuzenleDialog(
            sd = sd,
            planAdi = planlar.firstOrNull { it.id == sd.yillikPlanId }?.baslik,
            onPlanDegistir = { planSec = sd; duzenle = null },
            onKaydet = { saat, kitap ->
                kapsam.launch {
                    depo.db.sinifDersDao().getir(sd.id)?.let { depo.db.sinifDersDao().guncelle(it.copy(haftalikSaat = saat)) }
                    depo.db.dersDao().tumunuGetir().firstOrNull { it.id == sd.dersId }?.let {
                        depo.db.dersDao().guncelle(it.copy(kitap = kitap.trim().ifEmpty { null }))
                    }
                }
            },
            onSil = { kapsam.launch { depo.db.sinifDersDao().sil(sd.id) } },
            onKapat = { duzenle = null },
        )
    }
}

@Composable
private fun EkleDialog(
    dersler: List<Ders>,
    onKaydet: suspend (String, Seviye, Ders?, Ders?, Int) -> String?,
    onKapat: () -> Unit,
) {
    val kapsam = rememberCoroutineScope()
    var sinifAd by remember { mutableStateOf("") }
    var seviye by remember { mutableStateOf(Seviye.S9) }
    var ders by remember { mutableStateOf(dersler.firstOrNull()) }
    var yeniDers by remember { mutableStateOf(dersler.isEmpty()) }
    var kod by remember { mutableStateOf("MAT") }
    var ad by remember { mutableStateOf("Matematik") }
    var mufredat by remember { mutableStateOf(Mufredat.MAARIF) }
    var kitap by remember { mutableStateOf("") }
    var saat by remember { mutableStateOf("6") }
    var hata by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sinifAd) { seviyeTahmini(sinifAd)?.let { seviye = it } }
    val saatSayi = saat.toIntOrNull()
    val gecerli = sinifAd.isNotBlank() && saatSayi != null && saatSayi in 1..40 &&
        (if (yeniDers) kod.isNotBlank() && ad.isNotBlank() else ders != null)

    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Sınıf ve ders ekle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(sinifAd, { sinifAd = it.uppercase() }, label = { Text("Sınıf (ör. 10-A, HZ-B)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SecimAlani(
                    etiket = "Seviye",
                    secili = seviye.etiket,
                    secenekler = Seviye.entries.map { it.etiket to it },
                    onSec = { seviye = it },
                )
                SecimAlani(
                    etiket = "Ders",
                    secili = if (yeniDers) "Yeni ders…" else ders?.let(::dersEtiketi).orEmpty(),
                    secenekler = dersler.map<Ders, Pair<String, Ders?>> { dersEtiketi(it) to it } + ("Yeni ders…" to null),
                    onSec = { secim -> if (secim == null) yeniDers = true else { ders = secim; yeniDers = false } },
                )
                if (yeniDers) {
                    OutlinedTextField(kod, { kod = it.uppercase() }, label = { Text("Programdaki kısa kod (ör. MAT)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(ad, { ad = it }, label = { Text("Ders adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Mufredat.entries.forEach { m ->
                        Row(Modifier.fillMaxWidth().clickable { mufredat = m }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(mufredat == m, { mufredat = m })
                            Text(m.etiket)
                        }
                    }
                    OutlinedTextField(kitap, { kitap = it }, label = { Text("Ders kitabı (isteğe bağlı)") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(saat, { saat = it.filter(Char::isDigit) }, label = { Text("Haftalık ders saati") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                hata?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = gecerli, onClick = {
                kapsam.launch {
                    val yeni = if (yeniDers) Ders(kod = kod.trim(), ad = ad.trim(), mufredat = mufredat,
                        kitap = kitap.trim().ifEmpty { null }) else null
                    hata = onKaydet(sinifAd.trim(), seviye, if (yeniDers) null else ders, yeni, saatSayi!!)
                    if (hata == null) onKapat()
                }
            }) { Text("Ekle") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}

@Composable
private fun DuzenleDialog(
    sd: SinifDersAyrinti,
    planAdi: String?,
    onPlanDegistir: () -> Unit,
    onKaydet: (Int, String) -> Unit,
    onSil: () -> Unit,
    onKapat: () -> Unit,
) {
    val depo = LocalDepo.current
    var saat by remember { mutableStateOf(sd.haftalikSaat.toString()) }
    var kitap by remember { mutableStateOf(sd.kitap.orEmpty()) }
    var silOnay by remember { mutableStateOf(false) }
    var programdaki by remember { mutableIntStateOf(0) }
    LaunchedEffect(sd.id) { programdaki = depo.db.sinifDersDao().programdakiSaat(sd.id) }
    val saatSayi = saat.toIntOrNull()

    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(sd.etiket) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(saat, { saat = it.filter(Char::isDigit) }, label = { Text("Haftalık ders saati") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(kitap, { kitap = it }, label = { Text("Ders kitabı") }, modifier = Modifier.fillMaxWidth())
                Text("Kitap bilgisi bu dersi alan bütün sınıflar için ortaktır.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Yıllık plan: ${planAdi ?: "yok"}", style = MaterialTheme.typography.bodyMedium)
                androidx.compose.material3.OutlinedButton(onClick = onPlanDegistir, modifier = Modifier.fillMaxWidth()) {
                    Text("Yıllık planı değiştir")
                }
                if (!silOnay) {
                    TextButton(onClick = { silOnay = true }) { Text("Bu kaydı sil", color = MaterialTheme.colorScheme.error) }
                } else {
                    Text(
                        if (programdaki > 0) "Ders programlarındaki $programdaki saat de silinecek. Emin misiniz?" else "Emin misiniz?",
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = { onSil(); onKapat() }) { Text("Evet, sil", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = saatSayi != null && saatSayi in 1..40, onClick = { onKaydet(saatSayi!!, kitap); onKapat() }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
}
