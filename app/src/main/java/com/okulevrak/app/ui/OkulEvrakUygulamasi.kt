package com.okulevrak.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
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
import com.okulevrak.app.ui.screens.YakindaEkrani
import com.okulevrak.app.ui.screens.diger.DersSaatleriEkrani
import com.okulevrak.app.ui.screens.diger.DigerEkrani
import com.okulevrak.app.ui.screens.diger.DigerSayfa
import com.okulevrak.app.ui.screens.diger.PaketEkrani
import com.okulevrak.app.ui.screens.diger.ProfilEkrani
import com.okulevrak.app.ui.screens.diger.SiniflarEkrani
import com.okulevrak.app.ui.screens.diger.YilEkrani
import com.okulevrak.app.ui.screens.program.ProgramDetayEkrani
import com.okulevrak.app.ui.screens.program.ProgramListesiEkrani

enum class Sekme(val rota: String, val etiket: String, val ikon: ImageVector) {
    BUGUN("bugun", "Bugün", Icons.Outlined.Today),
    PLAN("plan", "Plan", Icons.Outlined.MenuBook),
    PROGRAM("program", "Program", Icons.Outlined.CalendarMonth),
    KULUP("kulup", "Kulüp", Icons.Outlined.Groups),
    DIGER("diger", "Diğer", Icons.Outlined.MoreHoriz),
}

@Composable
fun OkulEvrakUygulamasi(depo: Depo, nav: NavHostController = rememberNavController(), baslangic: String = Sekme.BUGUN.rota) {
    val girdi by nav.currentBackStackEntryAsState()
    val aktifRota = girdi?.destination?.route.orEmpty()

    CompositionLocalProvider(LocalDepo provides depo) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar {
                    Sekme.entries.forEach { s ->
                        NavigationBarItem(
                            selected = aktifRota == s.rota || aktifRota.startsWith(s.rota + "/"),
                            onClick = {
                                nav.navigate(s.rota) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(s.ikon, contentDescription = null) },
                            label = { Text(s.etiket) },
                        )
                    }
                }
            },
        ) { ic ->
            NavHost(nav, startDestination = baslangic, modifier = Modifier.padding(ic)) {
                composable(Sekme.BUGUN.rota) { BugunEkrani() }
                composable(Sekme.PLAN.rota) { YakindaEkrani("Yıllık plan", "Aşama 3–4") }
                composable(Sekme.PROGRAM.rota) { ProgramListesiEkrani(onAc = { nav.navigate("program/$it") }) }
                composable(
                    "program/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { e ->
                    ProgramDetayEkrani(surumId = e.arguments!!.getLong("id"), onGeri = { nav.popBackStack() })
                }
                composable(Sekme.KULUP.rota) { YakindaEkrani("Kulüpler", "Aşama 9") }
                composable(Sekme.DIGER.rota) { DigerEkrani(onAc = { nav.navigate(it.rota) }) }
                composable(DigerSayfa.PROFIL.rota) { ProfilEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.YIL.rota) { YilEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.SAATLER.rota) { DersSaatleriEkrani(onGeri = { nav.popBackStack() }) }
                composable(DigerSayfa.SINIFLAR.rota) { SiniflarEkrani(onGeri = { nav.popBackStack() }) }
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
