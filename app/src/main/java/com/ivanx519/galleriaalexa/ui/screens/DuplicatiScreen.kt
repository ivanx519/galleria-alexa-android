package com.ivanx519.galleriaalexa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.ivanx519.galleriaalexa.data.network.BotApi

/** "🗂️ Possibili duplicati" (24/08/2026) — mostra i gruppi di foto simili e
 * gli screenshot trovati dall'ultimo giro di rileva_duplicati.py (script
 * offline sul server). SOLO SEGNALAZIONE: questa schermata non elimina mai
 * da sola, tocca sempre a Ivan scegliere cosa tenere e confermare — stessa
 * regola di tutte le altre eliminazioni in questo progetto. */
@Composable
fun DuplicatiScreen(navController: NavController, viewModel: DuplicatiViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(if (state.selezionati.isNotEmpty()) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Text("←", fontSize = 20.sp)
                }
                Text(
                    if (state.selezionati.isEmpty()) "🗂️ Possibili duplicati" else "${state.selezionati.size} selezionate",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    modifier = Modifier.weight(1f),
                )
                if (state.selezionati.isNotEmpty()) {
                    IconButton(onClick = viewModel::richiediElimina) {
                        Text("🗑️", fontSize = 17.sp)
                    }
                }
            }

            when {
                state.caricamento -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                state.errore -> Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("Non riesco a contattare il server, riprova tra poco.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.generato == null -> Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "Il controllo duplicati non è ancora mai stato lanciato sul server.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                state.gruppiDuplicati.isEmpty() && state.screenshot.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Nessun possibile duplicato o screenshot trovato — libreria pulita! 🎉", textAlign = TextAlign.Center)
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (state.gruppiDuplicati.isNotEmpty()) {
                        item { SezioneHeader("📎 Gruppi di foto simili") }
                        itemsIndexed(state.gruppiDuplicati) { indice, gruppo ->
                            GruppoDuplicati(
                                numero = indice + 1,
                                foto = gruppo,
                                selezionati = state.selezionati,
                                onToggle = viewModel::toggleSelezione,
                            )
                        }
                    }
                    if (state.screenshot.isNotEmpty()) {
                        item { SezioneHeader("📱 Screenshot (${state.screenshot.size})") }
                        item {
                            GrigliaSelezionabile(
                                foto = state.screenshot,
                                selezionati = state.selezionati,
                                onToggle = viewModel::toggleSelezione,
                            )
                        }
                    }
                }
            }
        }

        if (state.richiestaConferma) {
            val n = state.selezionati.size
            ConfermaEliminaDuplicatiDialog(
                titolo = if (n == 1) "Eliminare questa foto?" else "Eliminare $n foto?",
                onAnnulla = viewModel::annullaConferma,
                onConfermaGalleria = { viewModel.confermaElimina(ancheOriginale = false) },
                onConfermaDefinitiva = { viewModel.confermaElimina(ancheOriginale = true) },
            )
        }
    }
}

@Composable
private fun SezioneHeader(testo: String) {
    Text(
        testo,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

@Composable
private fun GruppoDuplicati(
    numero: Int,
    foto: List<String>,
    selezionati: Set<String>,
    onToggle: (String) -> Unit,
) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(
            "Gruppo $numero · ${foto.size} foto simili",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 4.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
            items(foto) { nome ->
                MiniaturaSelezionabile(nome = nome, selezionata = nome in selezionati, onToggle = { onToggle(nome) })
            }
        }
    }
}

@Composable
private fun GrigliaSelezionabile(foto: List<String>, selezionati: Set<String>, onToggle: (String) -> Unit) {
    // LazyVerticalGrid dentro una LazyColumn: altezza fissa calcolata in base
    // al numero di righe, per evitare grid infinite dentro liste infinite
    // (non supportato senza un contenitore ad altezza vincolata).
    val colonne = 4
    val righe = (foto.size + colonne - 1) / colonne
    LazyVerticalGrid(
        columns = GridCells.Fixed(colonne),
        modifier = Modifier
            .fillMaxWidth()
            .height((righe * 90).dp)
            .padding(horizontal = 10.dp),
    ) {
        gridItems(foto) { nome ->
            MiniaturaSelezionabile(nome = nome, selezionata = nome in selezionati, onToggle = { onToggle(nome) }, dimensione = 84)
        }
    }
}

@Composable
private fun MiniaturaSelezionabile(nome: String, selezionata: Boolean, onToggle: () -> Unit, dimensione: Int = 100) {
    Box(
        modifier = Modifier
            .size(dimensione.dp)
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = onToggle, onLongClick = {}),
    ) {
        AsyncImage(
            model = BotApi.urlMiniatura(nome),
            contentDescription = nome,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (selezionata) {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)))
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(if (selezionata) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center,
        ) {
            if (selezionata) Text("✓", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// Mirror compatto di ConfermaEliminaDialog (GalleriaScreen.kt) — duplicato
// invece di condiviso: è un composable privato lì, e per una schermata così
// piccola non vale la pena promuoverlo a componente pubblico riutilizzabile.
@Composable
private fun ConfermaEliminaDuplicatiDialog(
    titolo: String,
    onAnnulla: () -> Unit,
    onConfermaGalleria: () -> Unit,
    onConfermaDefinitiva: () -> Unit,
) {
    Dialog(onDismissRequest = onAnnulla) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(20.dp),
        ) {
            Text(titolo, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .combinedClickable(onClick = onConfermaGalleria, onLongClick = {})
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("🗑️ Solo dalla galleria", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Text(
                "L'originale resta salvato sul server",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(12.dp))
                    .combinedClickable(onClick = onConfermaDefinitiva, onLongClick = {})
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("⚠️ Elimina anche l'originale", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Text(
                "Definitivo, non recuperabile",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Annulla",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onAnnulla, onLongClick = {}),
            )
        }
    }
}
