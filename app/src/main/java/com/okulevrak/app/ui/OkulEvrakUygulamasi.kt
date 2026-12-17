package com.okulevrak.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.okulevrak.app.data.Depo
import com.okulevrak.app.ui.screens.BugunEkrani
import com.okulevrak.app.ui.screens.DersAyrintiEkrani
import com.okulevrak.app.ui.screens.plan.PlanDetayEkrani
import com.okulevrak.app.ui.screens.plan.PlanListesiEkrani
import com.okulevrak.app.ui.screens.diger.BildirimEkrani
import com.okulevrak.app.ui.screens.diger.DersSaatleriEkrani
import com.okulevrak.app.ui.screens.diger.DigerEkrani
import com.okulevrak.app.ui.screens.diger.HesapTablolariEkrani
import com.okulevrak.app.ui.screens.diger.HesapTablosuEkrani
import com.okulevrak.app.ui.screens.diger.DersKagidiEkrani
import com.okulevrak.app.ui.screens.diger.DersKagitlariEkrani
import com.okulevrak.app.ui.screens.diger.TutanakEkrani
import com.okulevrak.app.ui.screens.diger.TutanaklarEkrani
import com.okulevrak.app.ui.screens.diger.GorunumEkrani
import com.okulevrak.app.ui.screens.diger.YedekEkrani
import com.okulevrak.app.ui.screens.gunlukplan.GunlukPlanEkrani
import com.okulevrak.app.ui.screens.gunlukplan.KagitEkrani
import com.okulevrak.app.gunlukplan.CalismaKagitlari
import com.okulevrak.app.ui.screens.kulup.KulupBelgeEkrani
import com.okulevrak.app.ui.screens.kulup.KulupDetayEkrani
import com.okulevrak.app.ui.screens.kulup.KulupListesiEkrani
import com.okulevrak.app.ui.screens.diger.DigerSayfa
import com.okulevrak.app.ui.screens.diger.NobetEkrani
import com.okulevrak.app.ui.screens.diger.PaketEkrani
import com.okulevrak.app.ui.screens.diger.ProfilEkrani
import com.okulevrak.app.ui.screens.diger.SiniflarEkrani
import com.okulevrak.app.ui.screens.diger.YilEkrani
import com.okulevrak.app.ui.screens.program.ProgramDetayEkrani
import com.okulevrak.app.ui.screens.program.ProgramListesiEkrani
import com.okulevrak.app.ui.screens.odev.KitapKontrolEkrani
import com.okulevrak.app.ui.screens.odev.OdevKontrolEkrani
import com.okulevrak.app.ui.screens.odev.OdevSiniflariEkrani
import com.okulevrak.app.ui.screens.odev.OdevVerEkrani
import com.okulevrak.app.ui.screens.odev.SinifOdevEkrani
import java.time.LocalDate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class Sekme(val rota: String, val etiket: String, val ikon: ImageVector) {
    BUGUN("bugun", "Bugün", Icons.Outlined.Today),
    PLAN("plan", "Plan", Icons.Outlined.MenuBook),
    ODEV("odev", "Sınıflarım", Icons.AutoMirrored.Outlined.Assignment),
    KULUP("kulup", "Kulüp", Icons.Outlined.Groups),
    DIGER("diger", "Diğer", Icons.Outlined.MoreHoriz),
}

@Composable
fun OkulEvrakUygulamasi(depo: Depo, nav: NavHostController = rememberNavController(), baslangic: String = Sekme.BUGUN.rota) {
    val girdi by nav.currentBackStackEntryAsState()
    val aktifRota = girdi?.destination?.route.orEmpty()

    val tahtaModu = remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalDepo provides depo, LocalTahtaModu provides tahtaModu) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!tahtaModu.value) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest, tonalElevation = 0.dp,
                    modifier = Modifier.shadow(8.dp)) {
                    Sekme.entries.forEach { s ->
                        NavigationBarItem(
                            selected = aktifRota == s.rota || aktifRota.startsWith(s.rota + "/") ||
                                (s == Sekme.BUGUN && aktifRota.startsWith("ders/")),
                            onClick = {
                                nav.navigate(s.rota) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(s.ikon, contentDescription = null) },
                            label = { Text(s.etiket, fontWeight = FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            },
        ) { ic ->
            NavHost(nav, startDestination = baslangic, modifier = Modifier.padding(ic)) {
                composable(Sekme.BUGUN.rota) {
                    BugunEkrani(
                        onDersAc = { t, no -> nav.navigate("ders/$t/$no") },
                        onGunlukPlan = { t, no -> nav.navigate("gunlukplan/$t/$no") },
                    )
                }
                composable(
                    "ders/{tarih}/{no}",
                    arguments = listOf(navArgument("tarih") { type = NavType.StringType }, navArgument("no") { type = NavType.IntType }),
                ) { e ->
                    DersAyrintiEkrani(
                        tarih = LocalDate.parse(e.arguments!!.getString("tarih")),
                        dersNo = e.arguments!!.getInt("no"),
                        onGeri = { nav.popBackStack() },
                        onPlanAc = { planId, hafta -> nav.navigate("plan/$planId?hafta=$hafta") },
                        onGunlukPlan = { nav.navigate("gunlukplan/${e.arguments!!.getString("tarih")}/${e.arguments!!.getInt("no")}") },
                        onOdevVer = { sinifId -> nav.navigate("odev/ver/$sinifId?tarih=${e.arguments!!.getString("tarih")}&ders=${e.arguments!!.getInt("no")}") },
                        onOdevAc = { nav.navigate("odev/kontrol/$it") },
                        onKitapAc = { nav.navigate("odev/kitap/$it") },
                        onSinifOdev = { nav.navigate("odev/sinif/$it") },
                        onDavranis = { sinifId, tur -> nav.navigate("odev/davranis/$sinifId?tarih=${e.arguments!!.getString("tarih")}&ders=${e.arguments!!.getInt("no")}&tur=${tur.name}") },
                        onKagit = { ders, tur -> nav.navigate("gunlukplan/kagit/$ders/${tur.name}?tarih=${e.arguments!!.getString("tarih")}&no=${e.arguments!!.getInt("no")}") },
                        onHazirlikKagidi = { kod -> nav.navigate("diger/derskagidi/$kod?tarih=${e.arguments!!.getString("tarih")}&no=${e.arguments!!.getInt("no")}") },
                        onKitap = { nav.navigate("gunlukplan/kitap/$it") },
                    )
                }
                composable(
                    "gunlukplan/{tarih}/{no}",
                    arguments = listOf(navArgument("tarih") { type = NavType.StringType }, navArgument("no") { type = NavType.IntType }),
                ) { e ->
                    GunlukPlanEkrani(
                        tarih = LocalDate.parse(e.arguments!!.getString("tarih")),
                        dersNo = e.arguments!!.getInt("no"),
                        onGeri = { nav.popBackStack() },
                        onKagit = { ders, tur -> nav.navigate("gunlukplan/kagit/$ders/${tur.name}?tarih=${e.arguments!!.getString("tarih")}&no=${e.arguments!!.getInt("no")}") },
                        onHazirlikKagidi = { kod -> nav.navigate("diger/derskagidi/$kod?tarih=${e.arguments!!.getString("tarih")}&no=${e.arguments!!.getInt("no")}") },
                        onBosSayfa = { nav.navigate("gunlukplan/bos/${e.arguments!!.getString("tarih")}/${e.arguments!!.getInt("no")}") },
                        onKitap = { nav.navigate("gunlukplan/kitap/$it") },
                    )
                }
                composable("gunlukplan/kitap/{kod}", arguments = listOf(navArgument("kod") { type = NavType.StringType })) { e ->
                    com.okulevrak.app.ui.screens.gunlukplan.KitapEkrani(kod = e.arguments!!.getString("kod")!!, onGeri = { nav.popBackStack() })
                }
                composable(
                    "gunlukplan/bos/{tarih}/{no}",
                    arguments = listOf(navArgument("tarih") { type = NavType.StringType }, navArgument("no") { type = NavType.IntType }),
                ) { e ->
                    val t = e.arguments!!.getString("tarih")!!
                    val no = e.arguments!!.getInt("no")
                    var sinifId by remember { mutableStateOf<Long?>(null) }
                    val depo = LocalDepo.current
                    LaunchedEffect(t) { sinifId = depo.gunProgrami(LocalDate.parse(t)).first()?.dersler?.firstOrNull { it.saat.no == no }?.sinifDers?.sinifId }
                    DersKagidiEkrani(
                        kod = "bos", kaynak = com.okulevrak.app.ui.screens.diger.BOS_SAYFA_KAGIDI,
                        onGeri = { nav.popBackStack() }, tarih = LocalDate.parse(t), dersNo = no.takeIf { it > 0 },
                        onHizli = { h ->
                            val id = sinifId ?: return@DersKagidiEkrani
                            when (h) {
                                com.okulevrak.app.ui.screens.diger.HizliGecis.TAHTA -> nav.navigate("odev/sinif/$id?sekme=3")
                                com.okulevrak.app.ui.screens.diger.HizliGecis.ODEV -> nav.navigate("odev/sinif/$id?sekme=0")
                                com.okulevrak.app.ui.screens.diger.HizliGecis.DAVRANIS -> nav.navigate("odev/davranis/$id?tarih=$t&ders=$no&tur=AKISI_BOZDU")
                            }
                        },
                    )
                }
                composable(
                    "gunlukplan/kagit/{ders}/{tur}?tarih={tarih}&no={no}",
                    arguments = listOf(
                        navArgument("ders") { type = NavType.StringType }, navArgument("tur") { type = NavType.StringType },
                        navArgument("tarih") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("no") { type = NavType.IntType; defaultValue = -1 },
                    ),
                ) { e ->
                    val dersId = e.arguments!!.getString("ders")!!
                    val tur = CalismaKagitlari.Tur.valueOf(e.arguments!!.getString("tur")!!)
                    val t = e.arguments!!.getString("tarih")
                    val no = e.arguments!!.getInt("no")
                    if (t == null) KagitEkrani(dersId = dersId, tur = tur, onGeri = { nav.popBackStack() })
                    else {
                        // Hazır planın (9–12. sınıf) kâğıtları da şubeye özel not alınabilen aynı ekranda açılır
                        val baglam = LocalContext.current
                        val depo = LocalDepo.current
                        var sinifId by remember { mutableStateOf<Long?>(null) }
                        LaunchedEffect(t) { sinifId = depo.gunProgrami(LocalDate.parse(t)).first()?.dersler?.firstOrNull { it.saat.no == no }?.sinifDers?.sinifId }
                        val logoSurum by com.okulevrak.app.belge.BelgeLogolari.surum.collectAsState()
                        val kaynak = remember(dersId, logoSurum) {
                            com.okulevrak.app.ui.screens.diger.KagitKaynagi(
                                baslik = CalismaKagitlari.gorunenAd(dersId, CalismaKagitlari.Tur.OGRENCI).removeSuffix(".pdf").removeSuffix(" Öğrenci kâğıdı"),
                                kimlik = dersId,
                                ad = { a -> CalismaKagitlari.gorunenAd(dersId, if (a) CalismaKagitlari.Tur.CEVAP else CalismaKagitlari.Tur.OGRENCI).removeSuffix(".pdf") },
                                pdf = { a ->
                                    val baslik = runCatching { com.okulevrak.app.gunlukplan.KagitBasligi.bilgi(baglam, depo) }.getOrNull()
                                    CalismaKagitlari.dosya(baglam, dersId, if (a) CalismaKagitlari.Tur.CEVAP else CalismaKagitlari.Tur.OGRENCI, baslik)
                                },
                                surum = logoSurum,
                            )
                        }
                        DersKagidiEkrani(
                            kod = dersId, kaynak = kaynak, baslangicAnahtar = tur == CalismaKagitlari.Tur.CEVAP,
                            onBosSayfa = if (no > 0) ({ nav.navigate("gunlukplan/bos/$t/$no") }) else null,
                            onGeri = { nav.popBackStack() }, tarih = LocalDate.parse(t), dersNo = no.takeIf { it > 0 },
                            onHizli = { h ->
                                val id = sinifId ?: return@DersKagidiEkrani
                                when (h) {
                                    com.okulevrak.app.ui.screens.diger.HizliGecis.TAHTA -> nav.navigate("odev/sinif/$id?sekme=3")
                                    com.okulevrak.app.ui.screens.diger.HizliGecis.ODEV -> nav.navigate("odev/sinif/$id?sekme=0")
                                    com.okulevrak.app.ui.screens.diger.HizliGecis.DAVRANIS -> nav.navigate("odev/davranis/$id?tarih=$t&ders=$no&tur=AKISI_BOZDU")
                                }
                            },
                        )
                    }
                }
                composable(Sekme.PLAN.rota) {
                    PlanListesiEkrani(onAc = { id, hafta -> nav.navigate("plan/$id" + (hafta?.let { "?hafta=$it" } ?: "")) })
                }
                composable(
                    "plan/{id}?hafta={hafta}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType },
                        navArgument("hafta") { type = NavType.IntType; defaultValue = -1 },
                    ),
                ) { e ->
                    PlanDetayEkrani(
                        planId = e.arguments!!.getLong("id"),
                        hafta = e.arguments!!.getInt("hafta").takeIf { it > 0 },
                        onGeri = { nav.popBackStack() },
                    )
                }
                composable(DigerSayfa.PROGRAM.rota) { ProgramListesiEkrani(onGeri = { nav.popBackStack() }, onAc = { nav.navigate("diger/program/$it") }) }
                composable(
                    "diger/program/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { e ->
                    ProgramDetayEkrani(surumId = e.arguments!!.getLong("id"), onGeri = { nav.popBackStack() })
                }
                composable(Sekme.ODEV.rota) { OdevSiniflariEkrani(onSinif = { nav.navigate("odev/sinif/$it") }) }
                composable(
                    "odev/sinif/{id}?sekme={sekme}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }, navArgument("sekme") { type = NavType.IntType; defaultValue = 0 }),
                ) { e ->
                    val id = e.arguments!!.getLong("id")
                    SinifOdevEkrani(
                        sinifId = id, ilkSekme = e.arguments!!.getInt("sekme"), onGeri = { nav.popBackStack() },
                        onOdevVer = { nav.navigate("odev/ver/$id") },
                        onOdevAc = { nav.navigate("odev/kontrol/$it") },
                        onKitapAc = { nav.navigate("odev/kitap/$it") },
                        onDavranis = { t, d, tur -> nav.navigate("odev/davranis/$id?tarih=$t&ders=${d ?: -1}&tur=${tur.name}") },
                        onDonemOlcek = { tur, ogr, donem -> nav.navigate("odev/donemolcek/$id/$tur?ogrenci=${ogr ?: -1L}&donem=$donem") },
                        onProjeOlcek = { odev, ogr -> nav.navigate("odev/olcek/${odev ?: -1L}?ogrenci=${ogr ?: -1L}") },
                    )
                }
                composable(
                    "odev/donemolcek/{sinif}/{tur}?ogrenci={ogrenci}&donem={donem}",
                    arguments = listOf(
                        navArgument("sinif") { type = NavType.LongType },
                        navArgument("tur") { type = NavType.IntType },
                        navArgument("ogrenci") { type = NavType.LongType; defaultValue = -1L },
                        navArgument("donem") { type = NavType.IntType; defaultValue = 1 },
                    ),
                ) { e ->
                    val a = e.arguments!!
                    com.okulevrak.app.ui.screens.odev.DonemOlcekBelgeEkrani(
                        tur = a.getInt("tur"), sinifId = a.getLong("sinif"), donem = a.getInt("donem"),
                        ogrenciId = a.getLong("ogrenci").takeIf { it > 0 }, onGeri = { nav.popBackStack() },
                    )
                }
                composable(
                    "odev/davranis/{sinif}?tarih={tarih}&ders={ders}&tur={tur}",
                    arguments = listOf(
                        navArgument("sinif") { type = NavType.LongType },
                        navArgument("tarih") { type = NavType.StringType },
                        navArgument("ders") { type = NavType.IntType; defaultValue = -1 },
                        navArgument("tur") { type = NavType.StringType; defaultValue = "AKISI_BOZDU" },
                    ),
                ) { e ->
                    val a = e.arguments!!
                    com.okulevrak.app.ui.screens.odev.DavranisEkrani(
                        sinifId = a.getLong("sinif"),
                        tarih = LocalDate.parse(a.getString("tarih")),
                        dersNo = a.getInt("ders").takeIf { it > 0 },
                        ilkTur = com.okulevrak.app.data.model.DavranisTuru.valueOf(a.getString("tur")!!),
                        onGeri = { nav.popBackStack() },
                    )
                }
                composable("odev/kontrol/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                    val id = e.arguments!!.getLong("id")
                    OdevKontrolEkrani(odevId = id, onGeri = { nav.popBackStack() }, onDuzenle = { sinifId -> nav.navigate("odev/ver/$sinifId?odev=$id") },
                        onOlcek = { ogr -> nav.navigate("odev/olcek/$id?ogrenci=${ogr ?: -1L}") })
                }
                composable("odev/olcek/{id}?ogrenci={ogrenci}", arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("ogrenci") { type = NavType.LongType; defaultValue = -1L },
                )) { e ->
                    com.okulevrak.app.ui.screens.odev.ProjeOlcekBelgeEkrani(e.arguments!!.getLong("id"),
                        e.arguments!!.getLong("ogrenci").takeIf { it > 0 }, onGeri = { nav.popBackStack() })
                }
                composable("odev/kitap/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                    KitapKontrolEkrani(kontrolId = e.arguments!!.getLong("id"), onGeri = { nav.popBackStack() })
                }
                composable(
                    "odev/ver/{sinif}?tarih={tarih}&ders={ders}&odev={odev}",
                    arguments = listOf(
                        navArgument("sinif") { type = NavType.LongType },
                        navArgument("tarih") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("ders") { type = NavType.IntType; defaultValue = -1 },
                        navArgument("odev") { type = NavType.LongType; defaultValue = -1L },
                    ),
                ) { e ->
                    val a = e.arguments!!
                    OdevVerEkrani(
                        sinifId = a.getLong("sinif"),
                        odevId = a.getLong("odev").takeIf { it > 0 },
                        tarih = a.getString("tarih")?.let(LocalDate::parse),
                        dersNo = a.getInt("ders").takeIf { it > 0 },
                        onGeri = { nav.popBackStack() },
                    )
                }
                composable(Sekme.KULUP.rota) { KulupListesiEkrani(onAc = { nav.navigate("kulup/$it") }) }
                composable("kulup/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                    val id = e.arguments!!.getLong("id")
                    KulupDetayEkrani(kulupId = id, onGeri = { nav.popBackStack() }, onBelge = { tur -> nav.navigate("kulup/$id/belge/$tur") })
                }
                composable(
                    "kulup/{id}/belge/{tur}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }, navArgument("tur") { type = NavType.StringType }),
                ) { e ->
                    KulupBelgeEkrani(kulupId = e.arguments!!.getLong("id"), tur = e.arguments!!.getString("tur")!!, onGeri = { nav.popBackStack() })
                }
                composable(Sekme.DIGER.rota) { DigerEkrani(onAc = { nav.navigate(it.rota) }) }
                composable(DigerSayfa.PROFIL.rota) { ProfilEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.YIL.rota) { YilEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.SAATLER.rota) { DersSaatleriEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.SINIFLAR.rota) { SiniflarEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.BILDIRIM.rota) { BildirimEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.NOBET.rota) { NobetEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.GORUNUM.rota) { GorunumEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.YEDEK.rota) { YedekEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.TUTANAK.rota) { TutanaklarEkrani(onGeri = { nav.popBackStack() }, onAc = { nav.navigate("diger/tutanak/$it") }) }
                composable("diger/tutanak/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                    TutanakEkrani(id = e.arguments!!.getLong("id"), onGeri = { nav.popBackStack() })
                }
                composable(DigerSayfa.HESAP_TABLOSU.rota) { HesapTablolariEkrani(onGeri = { nav.popBackStack() }, onAc = { nav.navigate("diger/hesaptablosu/$it") }) }
                composable("diger/hesaptablosu/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                    HesapTablosuEkrani(id = e.arguments!!.getString("id")!!, onGeri = { nav.popBackStack() })
                }
                composable(DigerSayfa.DERS_KAGITLARI.rota) { DersKagitlariEkrani(onGeri = { nav.popBackStack() }, onAc = { nav.navigate("diger/derskagidi/$it") }) }
                composable(
                    "diger/derskagidi/{kod}?tarih={tarih}&no={no}",
                    arguments = listOf(
                        navArgument("kod") { type = NavType.StringType },
                        navArgument("tarih") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("no") { type = NavType.IntType; defaultValue = -1 },
                    ),
                ) { e ->
                    val t = e.arguments!!.getString("tarih")
                    val no = e.arguments!!.getInt("no")
                    var sinifId by remember { mutableStateOf<Long?>(null) }
                    val depo = LocalDepo.current
                    LaunchedEffect(t) { if (t != null) sinifId = depo.gunProgrami(LocalDate.parse(t)).first()?.dersler?.firstOrNull { it.saat.no == no }?.sinifDers?.sinifId }
                    DersKagidiEkrani(
                        kod = e.arguments!!.getString("kod")!!, onGeri = { nav.popBackStack() },
                        onBosSayfa = if (t != null && no > 0) ({ nav.navigate("gunlukplan/bos/$t/$no") }) else null,
                        tarih = t?.let { LocalDate.parse(it) }, dersNo = no.takeIf { it > 0 },
                        onHizli = { h ->
                            val id = sinifId ?: return@DersKagidiEkrani
                            when (h) {
                                com.okulevrak.app.ui.screens.diger.HizliGecis.TAHTA -> nav.navigate("odev/sinif/$id?sekme=3")
                                com.okulevrak.app.ui.screens.diger.HizliGecis.ODEV -> nav.navigate("odev/sinif/$id?sekme=0")
                                com.okulevrak.app.ui.screens.diger.HizliGecis.DAVRANIS -> nav.navigate("odev/davranis/$id?tarih=$t&ders=$no&tur=AKISI_BOZDU")
                            }
                        },
                    )
                }
                composable(DigerSayfa.PAKET.rota) {
                    PaketEkrani(
                        onGeri = { nav.popBackStack() },
                        onTamam = {
                            nav.navigate(Sekme.BUGUN.rota) {
                                popUpTo(nav.graph.findStartDestination().id) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                    )
                }
            }
        }
    }
}
