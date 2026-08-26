package com.ivanx519.galleriaalexa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.ivanx519.galleriaalexa.ui.navigation.Routes

@Composable
fun HomeScreen(navController: NavController, viewModel: HomeViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
        ) {
            Text(
                text = "Galleria Alexa",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            // Indicatore "accadde oggi" — sempre visibile quando c'è
            // qualcosa (non dietro un interruttore: su richiesta di Ivan,
            // 24/08/2026, un numero silenzioso non ha bisogno di essere
            // nascosto). Niente commento vocale sulla skill, solo qui.
            val accaddeOggi = (state as? HomeUiState.Pronto)?.accaddeOggi ?: 0
            if (accaddeOggi > 0) {
                Text(
                    "📅 oggi: $accaddeOggi",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable { navController.navigate(Routes.ACCADDE_OGGI) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        when (val s = state) {
            is HomeUiState.Caricamento -> Box(
                modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }

            is HomeUiState.Errore -> Column(
                modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Non riesco a contattare il server, riprova tra poco.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            is HomeUiState.Pronto -> {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        emoji = "📷", numero = s.foto, etichetta = "foto in libreria",
                        onClick = { navController.navigate(Routes.GALLERIA) },
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        emoji = "🎬", numero = s.video, etichetta = "video in libreria",
                        onClick = { navController.navigate(Routes.GALLERIA_VIDEO) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 16.dp),
                ) {
                    ActionItem(
                        emoji = "❤️",
                        titolo = "Preferiti",
                        sottotitolo = "Le foto che hai segnato — anche dallo schermo Echo Show",
                        onClick = { navController.navigate(Routes.GALLERIA_PREFERITI) },
                    )
                    ActionItem(
                        emoji = "🗂️",
                        titolo = "Possibili duplicati",
                        sottotitolo = "Foto simili e screenshot da rivedere",
                        onClick = { navController.navigate(Routes.DUPLICATI) },
                    )
                    ActionItem(
                        emoji = "⚙️",
                        titolo = "Impostazioni",
                        sottotitolo = "Durata di ogni foto nello slideshow",
                        onClick = { navController.navigate(Routes.IMPOSTAZIONI) },
                    )
                    ActionItem(
                        emoji = "📖",
                        titolo = "Guida ai comandi",
                        sottotitolo = "Tutte le frasi vocali e i controlli a schermo",
                        onClick = { navController.navigate(Routes.GUIDA) },
                    )
                    ActionItem(
                        emoji = "⬆️",
                        titolo = "Carica foto e video",
                        sottotitolo = "Aggiungi contenuti dalla galleria del telefono",
                        onClick = { navController.navigate(Routes.CARICA) },
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("💡")
                        Text(
                            "Le foto e i video caricati vengono elaborati sul server (compressi, con data e luogo) — possono volerci alcuni minuti prima di vederli nella galleria su Alexa.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    emoji: String,
    numero: Int,
    etichetta: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, if (onClick != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(16.dp),
    ) {
        Text(emoji, fontSize = 22.sp, modifier = Modifier.padding(bottom = 10.dp))
        Text("%,d".format(numero).replace(",", "."), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(etichetta, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ActionItem(emoji: String, titolo: String, sottotitolo: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, fontSize = 17.sp) }

        Column(modifier = Modifier.weight(1f)) {
            Text(titolo, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            Text(sottotitolo, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
