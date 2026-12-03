package com.okulevrak.app.ui.screens.program

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.withTransaction
import com.okulevrak.app.data.model.ProgramSurumu
import com.okulevrak.app.domain.ProgramZamani
import com.okulevrak.app.ui.Bicim
import com.okulevrak.app.ui.BosDurum
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import com.okulevrak.app.ui.LocalZaman
import com.okulevrak.app.ui.SecimAlani
import com.okulevrak.app.ui.TarihSecDialog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun ProgramListesiEkrani(onGeri: () -> Unit, onAc: (Long) -> Unit) {
    val zaman = LocalZaman.current
    val bugun = { LocalDate.now(zaman) }
    val depo = LocalDepo.current
    val yil by depo.aktifYil.collectAsStateWithLifecycle(initialValue = null)
    val surumler by remember {
        depo.aktifYil.flatMapLatest { y -> y?.let { depo.db.programDao().surumler(it.id) } ?: flowOf(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    var yeni by remember { mutableStateOf(false) }

    val araliklar = ProgramZamani.araliklar(surumler).reversed()
    val gecerli = ProgramZamani.gecerliSurum(surumler, bugun())

    EkranIskeleti(
        baslik = "Ders programı",
        geri = onGeri,
        fab = {
            if (yil != null) {
                ExtendedFloatingActionButton(
                    onClick = { yeni = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Yeni sürüm") },
                )
            }
        },
    ) { ic ->
        if (araliklar.isEmpty()) {
            BosDurum(
                "Henüz ders programı yok",
                if (yil == null) "Önce Diğer › Kurulum paketi içe aktar ya da eğitim yılı tanımlayın."
                else "“Yeni sürüm” ile programınızı girin. Okul yeni program verdiğinde yeni sürüm ekleyin; eskileri geçmiş günler için saklanır.",
                Modifier.padding(ic),
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(ic),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        "Her sürüm, bir sonraki sürümün başladığı güne kadar geçerlidir. Geçmiş günler kendi dönemindeki programla gösterilir.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(araliklar, key = { it.surum.id }) { a ->
                    Card(Modifier.fillMaxWidth().clickable { onAc(a.surum.id) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Program ${a.surum.belgeNo}", style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (a.surum.id == gecerli?.id) AssistChip(onClick = { onAc(a.surum.id) }, label = { Text("Geçerli") })
                                if (a.surum.tahmini) {
                                    Spacer(Modifier.width(8.dp))
                                    AssistChip(onClick = { onAc(a.surum.id) }, label = { Text("Tahmini") })
                                }
                            }
                            Text(Bicim.aralik(a.baslangic, a.bitis), style = MaterialTheme.typography.bodyMedium)
                            a.surum.not?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    val y = yil
    if (yeni && y != null) {
        YeniSurumDialog(
            surumler = surumler,
            varsayilanKaynak = gecerli ?: surumler.firstOrNull(),
            ilkTarih = maxOf(bugun(), y.baslangic),
            onKapat = { yeni = false },
            onOlustur = { belgeNo, baslangic, kaynak, tahmini ->
                val surum = ProgramSurumu(yilId = y.id, belgeNo = belgeNo, baslangic = baslangic, tahmini = tahmini)
                depo.db.withTransaction {
                    val id = depo.db.programDao().surumEkle(surum)
                    if (kaynak != null) depo.db.programDao().hucreleriKopyala(kaynak.id, id)
                    id
                }
            },
            onOlusturuldu = { id -> yeni = false; onAc(id) },
        )
    }
}

@Composable
private fun YeniSurumDialog(
    surumler: List<ProgramSurumu>,
    varsayilanKaynak: ProgramSurumu?,
    ilkTarih: LocalDate,
    onKapat: () -> Unit,
    onOlustur: suspend (String, LocalDate, ProgramSurumu?, Boolean) -> Long,
    onOlusturuldu: (Long) -> Unit,
) {
    val kapsam = rememberCoroutineScope()
    var belgeNo by remember { mutableStateOf("") }
    var baslangic by remember { mutableStateOf(ilkTarih) }
    var kaynak by remember { mutableStateOf(varsayilanKaynak) }
    var tahmini by remember { mutableStateOf(false) }
    var tarihSec by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text("Yeni program sürümü") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(belgeNo, { belgeNo = it }, label = { Text("Belge no (ör. 121-5)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { tarihSec = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Başlangıç: ${Bicim.tarih(baslangic)}")
                }
                SecimAlani(
                    etiket = "Şu sürümden kopyala",
                    secili = kaynak?.let { "${it.belgeNo} (${Bicim.tarih(it.baslangic)})" } ?: "Boş başla",
                    secenekler = listOf<Pair<String, ProgramSurumu?>>("Boş başla" to null) +
                        surumler.map { "${it.belgeNo} (${Bicim.tarih(it.baslangic)})" to it },
                    onSec = { kaynak = it },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(tahmini, { tahmini = it })
                    Text("Tahmini (asıl belge elimde yok)")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = belgeNo.isNotBlank(),
                onClick = {
                    kapsam.launch { onOlusturuldu(onOlustur(belgeNo.trim(), baslangic, kaynak, tahmini)) }
                },
            ) { Text("Oluştur") }
        },
        dismissButton = { TextButton(onClick = onKapat) { Text("Vazgeç") } },
    )
    if (tarihSec) TarihSecDialog(baslangic, { baslangic = it }, { tarihSec = false })
}
