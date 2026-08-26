package com.ivanx519.galleriaalexa.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
fun ImpostazioniScreen(navController: NavController, viewModel: ImpostazioniViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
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
                    "‹",
                    fontSize = 24.sp,
                    modifier = Modifier
                        .clickable { navController.popBackStack() }
                        .padding(end = 14.dp),
                )
                Text("Impostazioni", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .clickable { navController.navigate(Routes.ACCADDE_OGGI) }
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
                ) { Text("📅", fontSize = 17.sp) }

                Column(modifier = Modifier.weight(1f)) {
                    Text("Accadde oggi", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Text(
                        "Le foto scattate in questo giorno negli anni passati",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            when (val s = state) {
                is ImpostazioniUiState.Caricamento -> Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }

                is ImpostazioniUiState.Errore -> Text(
                    "Non riesco a contattare il server, riprova tra poco.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                )

                is ImpostazioniUiState.Pronto -> {
                    Text(
                        "DURATA PER FOTO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OPZIONI_DURATA.forEach { opzione ->
                            DurataChip(
                                etichetta = opzione.etichetta,
                                selezionata = opzione.secondi == s.durataSecondi,
                                onClick = { viewModel.scegli(opzione.secondi) },
                            )
                        }
                    }

                    Text(
                        "Quanto resta a schermo ogni foto durante lo slideshow automatico sull'Echo Show. Si applica anche alla parte \"foto\" della modalità mista.",
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp),
                    )

                    Text(
                        "ACCADDE OGGI SU ALEXA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 28.dp, bottom = 12.dp),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .padding(horizontal = 15.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(vertical = 11.dp)) {
                            Text("Mostra queste foto per prime", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text(
                                "Quando apri le foto, i video o foto+video sull'Echo Show, quelle di oggi negli anni passati si vedono per prime — mai una parola detta, solo l'ordine.",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = s.accaddeOggiSchermo,
                            onCheckedChange = { viewModel.toggleAccaddeOggiSchermo() },
                        )
                    }
                }
            }
        }

        val confermaVisibile = (state as? ImpostazioniUiState.Pronto)?.confermaVisibile ?: false
        val durataConfermata = (state as? ImpostazioniUiState.Pronto)?.durataSecondi
        AnimatedVisibility(
            visible = confermaVisibile,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(
                    "Durata salvata — ${OPZIONI_DURATA.find { it.secondi == durataConfermata }?.etichetta ?: ""}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun DurataChip(etichetta: String, selezionata: Boolean, onClick: () -> Unit) {
    val colori = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selezionata) colori.primaryContainer else colori.surface)
            .border(
                width = 1.5.dp,
                color = if (selezionata) colori.primary else colori.outline,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
    ) {
        Text(
            etichetta,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selezionata) colori.primary else colori.onSurface,
        )
    }
}
