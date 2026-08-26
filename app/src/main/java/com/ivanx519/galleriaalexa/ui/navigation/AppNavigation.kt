package com.ivanx519.galleriaalexa.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ivanx519.galleriaalexa.ui.screens.AccaddeOggiScreen
import com.ivanx519.galleriaalexa.ui.screens.CaricaScreen
import com.ivanx519.galleriaalexa.ui.screens.DuplicatiScreen
import com.ivanx519.galleriaalexa.ui.screens.GalleriaScreen
import com.ivanx519.galleriaalexa.ui.screens.GuidaScreen
import com.ivanx519.galleriaalexa.ui.screens.HomeScreen
import com.ivanx519.galleriaalexa.ui.screens.ImpostazioniScreen
import com.ivanx519.galleriaalexa.ui.screens.VideoGalleriaScreen

object Routes {
    const val HOME = "home"
    const val IMPOSTAZIONI = "impostazioni"
    const val CARICA = "carica"
    const val GALLERIA = "galleria"
    const val GALLERIA_VIDEO = "galleria_video"
    const val GALLERIA_PREFERITI = "galleria_preferiti"
    const val ACCADDE_OGGI = "accadde_oggi"
    const val DUPLICATI = "duplicati"
    const val GUIDA = "guida"
}

@Composable
fun GalleriaAlexaApp() {
    val navController = rememberNavController()

    Scaffold(contentWindowInsets = WindowInsets(0)) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.HOME) { HomeScreen(navController) }
            composable(Routes.IMPOSTAZIONI) { ImpostazioniScreen(navController) }
            composable(Routes.CARICA) { CaricaScreen(navController) }
            composable(Routes.GALLERIA) { GalleriaScreen(navController) }
            composable(Routes.GALLERIA_VIDEO) { VideoGalleriaScreen(navController) }
            composable(Routes.GALLERIA_PREFERITI) { GalleriaScreen(navController, soloPreferiti = true) }
            composable(Routes.ACCADDE_OGGI) { AccaddeOggiScreen(navController) }
            composable(Routes.DUPLICATI) { DuplicatiScreen(navController) }
            composable(Routes.GUIDA) { GuidaScreen(navController) }
        }
    }
}
