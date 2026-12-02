package com.okulevrak.app.ui.screens.diger

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.okulevrak.app.data.paket.KurulumPaketi
import com.okulevrak.app.data.paket.PaketHatasi
import com.okulevrak.app.data.paket.PaketYukleyici
import com.okulevrak.app.ui.BilgiKarti
import com.okulevrak.app.ui.EkranIskeleti
import com.okulevrak.app.ui.LocalDepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Kurulum paketi içe aktarma. "Önce görüntüle" ilkesi: dosya seçilince içeriğin özeti gösterilir,
 * kullanıcı onaylamadan hiçbir şey kaydedilmez.
 */
@Composable
fun PaketEkrani(onGeri: () -> Unit, onTamam: () -> Unit) {
    val depo = LocalDepo.current
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()

    var paket by remember { mutableStateOf<KurulumPaketi?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }
    var yilVar by remember { mutableStateOf(false) }
    var calisiyor by remember { mutableStateOf(false) }

    val secici = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        kapsam.launch {
            hata = null; paket = null
            try {
                val metin = withContext(Dispatchers.IO) {
                    baglam.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                } ?: throw PaketHatasi("Dosya açılamadı.")
                val p = withContext(Dispatchers.Default) { KurulumPaketi.ayristir(metin) }
                // Yalnızca o yılda gerçekten veri varsa uyar (ilk açılışta oluşan boş yıl için değil)
                yilVar = depo.db.yilDao().adlaGetir(p.yil.ad)?.let { y ->
                    depo.db.programDao().surumleriGetir(y.id).isNotEmpty() ||
                        depo.db.sinifDersDao().ayrintilariGetir(y.id).isNotEmpty() ||
                        depo.db.tatilDao().tatillerGetir(y.id).isNotEmpty()
                } ?: false
                paket = p
            } catch (e: PaketHatasi) {
                hata = e.message
            } catch (e: Exception) {
                hata = "Dosya okunamadı: ${e.message}"
            }
        }
    }

    EkranIskeleti(baslik = "Kurulum paketi", geri = onGeri) { ic ->
        Column(
            Modifier.fillMaxSize().padding(ic).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Kurulum paketi; profil, eğitim yılı, tatiller, ders saatleri, sınıflar, ders programları, nöbet ve " +
                    "kulüp bilgilerini tek dosyada taşır. Dosyayı seçtiğinizde önce içeriği gösterilir; " +
                    "onaylamadan hiçbir şey kaydedilmez.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(
                onClick = { secici.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !calisiyor,
            ) { Text(if (paket == null) "Dosya seç" else "Başka dosya seç") }

            hata?.let {
                BilgiKarti(renk = MaterialTheme.colorScheme.errorContainer) {
                    Text("Paket okunamadı", fontWeight = FontWeight.SemiBold)
                    Text(it)
                }
            }

            paket?.let { p ->
                PaketOnizleme(
                    paket = p,
                    yilVar = yilVar,
                    calisiyor = calisiyor,
                    onVazgec = { paket = null },
                    onIceAktar = {
                        calisiyor = true
                        kapsam.launch {
                            try {
                                PaketYukleyici(depo.db, depo.katalog).yukle(p)
                                onTamam()
                            } catch (e: Exception) {
                                hata = "İçe aktarılamadı: ${e.message}"
                            } finally {
                                calisiyor = false
                            }
                        }
                    },
                )
            }
        }
    }
}

/** Paketin içe aktarılmadan önce gösterilen özeti. */
@Composable
fun PaketOnizleme(
    paket: KurulumPaketi,
    yilVar: Boolean,
    calisiyor: Boolean,
    onVazgec: () -> Unit,
    onIceAktar: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BilgiKarti {
            Text("Paketin içeriği", style = MaterialTheme.typography.titleMedium)
            paket.ozet().forEach { (etiket, deger) ->
                Column(Modifier.padding(top = 4.dp)) {
                    Text(etiket, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(deger, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (yilVar) {
            BilgiKarti(renk = MaterialTheme.colorScheme.tertiaryContainer) {
                Text("Dikkat", fontWeight = FontWeight.SemiBold)
                Text("Uygulamada ${paket.yil.ad} eğitim yılı zaten var. İçe aktarınca bu yılın tatilleri, ders saatleri, " +
                    "sınıf-ders kayıtları, ders programları, nöbet ve kulüp bilgileri paketteki hâliyle değiştirilir.")
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onVazgec, modifier = Modifier.weight(1f), enabled = !calisiyor) { Text("Vazgeç") }
            Button(onClick = onIceAktar, modifier = Modifier.weight(1f), enabled = !calisiyor) {
                if (calisiyor) CircularProgressIndicator(Modifier.width(20.dp), strokeWidth = 2.dp) else Text("İçe aktar")
            }
        }
    }
}
