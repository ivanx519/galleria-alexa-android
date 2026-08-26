package com.ivanx519.galleriaalexa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.ivanx519.galleriaalexa.data.models.FotoGaleria
import com.ivanx519.galleriaalexa.data.network.BotApi
import com.ivanx519.galleriaalexa.ui.util.condividiFile
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun GalleriaScreen(navController: NavController, soloPreferiti: Boolean = false, viewModel: GalleriaViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val gridState = rememberLazyGridState()

    // Deve partire PRIMA del primo caricamento (non da init{} del ViewModel):
    // la modalità "solo preferiti" va nota fin dalla prima chiamata al
    // server, altrimenti caricherebbe la galleria intera per poi doverla
    // ricaricare da capo filtrata.
    LaunchedEffect(Unit) { viewModel.avvia(soloPreferiti) }

    LaunchedEffect(gridState) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index to gridState.layoutInfo.totalItemsCount }
            .collect { (ultimoVisibile, totaleItem) ->
                if (ultimoVisibile != null && totaleItem > 0 && ultimoVisibile >= totaleItem - 8) {
                    viewModel.caricaAltroSeServe()
                }
            }
    }
    // Dopo un salto dello scrubber la lista ricomincia da un offset diverso
    // — la vecchia posizione di scroll non ha più senso, si torna in cima.
    LaunchedEffect(state.saltoContatore) {
        if (state.saltoContatore > 0) gridState.scrollToItem(0)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GalleriaTopBar(
                navController = navController,
                titolo = if (state.soloPreferiti) "❤️ Preferiti" else "📷 Foto",
                soloPreferiti = state.soloPreferiti,
                selezionateCount = state.selezionate.size,
                modalitaSelezione = state.modalitaSelezione,
                onAnnullaSelezione = viewModel::annullaSelezione,
                onEliminaSelezionate = viewModel::richiediEliminaMultipla,
                onSelezionaTutto = viewModel::selezionaTutto,
                onRimuoviDaiPreferiti = viewModel::rimuoviSelezionateDaiPreferiti,
            )

            when {
                state.caricamentoIniziale -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }

                state.erroreIniziale -> Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Non riesco a contattare il server, riprova tra poco.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    var accumuloZoom by remember { mutableFloatStateOf(1f) }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(state.colonne),
                        state = gridState,
                        contentPadding = PaddingValues(bottom = 24.dp, end = 22.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, _, zoom, _ ->
                                    accumuloZoom *= zoom
                                    if (accumuloZoom > 1.15f) {
                                        viewModel.impostaColonne(state.colonne - 1)
                                        accumuloZoom = 1f
                                    } else if (accumuloZoom < 0.87f) {
                                        viewModel.impostaColonne(state.colonne + 1)
                                        accumuloZoom = 1f
                                    }
                                }
                            },
                    ) {
                        var gruppoCorrente: String? = null
                        state.foto.forEachIndexed { indice, foto ->
                            if (foto.data != gruppoCorrente) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "header_${foto.data}") {
                                    DateHeader(foto.data)
                                }
                                gruppoCorrente = foto.data
                            }
                            item(key = foto.nome) {
                                ThumbnailCell(
                                    foto = foto,
                                    selezionata = foto.nome in state.selezionate,
                                    modalitaSelezione = state.modalitaSelezione,
                                    onTap = {
                                        if (state.modalitaSelezione) {
                                            viewModel.toggleSelezione(foto.nome)
                                        } else {
                                            viewModel.apriVisualizzatore(indice)
                                        }
                                    },
                                    onLongPress = {
                                        if (!state.modalitaSelezione) viewModel.avviaSelezione(foto.nome)
                                    },
                                )
                            }
                        }
                        if (state.caricandoAltro) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "footer_carico") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }

                    if (state.mesi.isNotEmpty()) {
                        Scrubber(
                            mesi = state.mesi,
                            onSalta = viewModel::saltaAOffset,
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                        )
                    }
                }
            }
        }

        if (state.richiestaConfermaMultipla) {
            val n = state.selezionate.size
            ConfermaEliminaDialog(
                titolo = if (n == 1) "Eliminare questa foto?" else "Eliminare $n foto?",
                corpo = if (n == 1) "Scegli come eliminarla:" else "Scegli come eliminarle:",
                pluraleOriginali = n > 1,
                onAnnulla = viewModel::annullaConfermaMultipla,
                onConfermaGalleria = { viewModel.confermaEliminaMultipla(ancheOriginale = false) },
                onConfermaDefinitiva = { viewModel.confermaEliminaMultipla(ancheOriginale = true) },
            )
        }

        val indiceVisualizzatore = state.indiceVisualizzatore
        if (indiceVisualizzatore != null) {
            VisualizzatoreFoto(
                foto = state.foto,
                indice = indiceVisualizzatore,
                totale = state.totale,
                richiestaConferma = state.richiestaConfermaSingola,
                onChiudi = viewModel::chiudiVisualizzatore,
                onCambiaIndice = viewModel::apriVisualizzatore,
                onToggleFavorita = viewModel::toggleFavoritaCorrente,
                onRichiediElimina = viewModel::richiediEliminaSingola,
                onAnnullaElimina = viewModel::annullaConfermaSingola,
                onConfermaEliminaGalleria = { viewModel.confermaEliminaSingola(ancheOriginale = false) },
                onConfermaEliminaDefinitiva = { viewModel.confermaEliminaSingola(ancheOriginale = true) },
            )
        }
    }
}

@Composable
private fun GalleriaTopBar(
    navController: NavController,
    titolo: String,
    soloPreferiti: Boolean,
    selezionateCount: Int,
    modalitaSelezione: Boolean,
    onAnnullaSelezione: () -> Unit,
    onEliminaSelezionate: () -> Unit,
    onSelezionaTutto: () -> Unit,
    onRimuoviDaiPreferiti: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(if (modalitaSelezione) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (modalitaSelezione) {
            IconButton(onClick = onAnnullaSelezione) {
                Text("✕", fontSize = 18.sp)
            }
            Text(
                "$selezionateCount selezionate",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            // Rimozione bulk dai preferiti, solo nella schermata "❤️
            // Preferiti" — nella galleria intera non avrebbe senso (richiesta
            // di Ivan, 26/08/2026).
            if (soloPreferiti) {
                IconButton(onClick = onRimuoviDaiPreferiti) {
                    Text("💔", fontSize = 17.sp)
                }
            }
            IconButton(onClick = onEliminaSelezionate) {
                Text("🗑️", fontSize = 17.sp)
            }
        } else {
            IconButton(onClick = { navController.popBackStack() }) {
                Text("←", fontSize = 20.sp)
            }
            Text(titolo, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            if (soloPreferiti) {
                IconButton(onClick = onSelezionaTutto) {
                    Text("☑️", fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun DateHeader(testo: String) {
    Text(
        text = testo,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

@Composable
private fun ThumbnailCell(
    foto: FotoGaleria,
    selezionata: Boolean,
    modalitaSelezione: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress),
    ) {
        AsyncImage(
            model = BotApi.urlMiniatura(foto.nome),
            contentDescription = foto.data,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (foto.preferita) {
            Text(
                "❤",
                color = Color.White,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
            )
        }
        if (selezionata) {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)))
        }
        if (modalitaSelezione) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (selezionata) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                if (selezionata) Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Scrubber(mesi: List<com.ivanx519.galleriaalexa.data.models.IndiceMese>, onSalta: (Int) -> Unit, modifier: Modifier = Modifier) {
    var altezzaTrackPx by remember { mutableFloatStateOf(1f) }
    var trascinando by remember { mutableStateOf(false) }
    var frazioneY by remember { mutableFloatStateOf(0f) }
    val indiceBucket = (frazioneY * (mesi.size - 1)).roundToInt().coerceIn(0, mesi.size - 1)

    Box(
        modifier = modifier
            .width(28.dp)
            .onSizeChanged { altezzaTrackPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(mesi) {
                detectDragGestures(
                    onDragStart = { offset: Offset ->
                        trascinando = true
                        frazioneY = (offset.y / altezzaTrackPx).coerceIn(0f, 1f)
                    },
                    onDrag = { change, _ ->
                        frazioneY = (change.position.y / altezzaTrackPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        trascinando = false
                        // Bug reale (24/08/2026): "indiceBucket" qui sopra è
                        // un val calcolato una volta per ricomposizione, ma
                        // questa callback vive dentro la coroutine di
                        // pointerInput(mesi), che NON si riavvia a ogni
                        // ricomposizione — restava congelata al valore
                        // iniziale (indice 0, foto più recenti), quindi il
                        // rilascio saltava sempre in cima indipendentemente
                        // da dove si trascinava. Fix: ricalcolare l'indice
                        // qui, leggendo "frazioneY" (uno state var vero,
                        // sempre aggiornato) invece del val congelato.
                        val indiceFresco = (frazioneY * (mesi.size - 1)).roundToInt().coerceIn(0, mesi.size - 1)
                        onSalta(mesi[indiceFresco].offset)
                    },
                    onDragCancel = { trascinando = false },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .align(Alignment.CenterEnd)
                .padding(vertical = 12.dp)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f), RoundedCornerShape(2.dp)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(x = 0, y = (frazioneY * altezzaTrackPx).roundToInt() - 20) }
                .size(width = 8.dp, height = 32.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)),
        )
        if (trascinando) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(x = -46, y = (frazioneY * altezzaTrackPx).roundToInt() - 14) }
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp, 10.dp, 2.dp, 10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(mesi[indiceBucket].meseAnno, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// Due pulsanti di eliminazione distinti (richiesta di Ivan, 24/08/2026): uno
// sicuro (solo copie, originale intatto) e uno definitivo (cancella anche
// l'originale, irreversibile) — non un AlertDialog standard, che ha spazio
// solo per due azioni (conferma/annulla), qui ne servono tre. Quella
// definitiva è sotto, col bordo invece del riempimento pieno, apposta per
// non farla sembrare "l'azione principale" e premerla per sbaglio.
@Composable
private fun ConfermaEliminaDialog(
    titolo: String,
    corpo: String,
    pluraleOriginali: Boolean,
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
            Spacer(modifier = Modifier.height(6.dp))
            Text(corpo, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                if (pluraleOriginali) "Definitivo, gli originali non sono recuperabili" else "Definitivo, l'originale non è recuperabile",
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

@Composable
private fun VisualizzatoreFoto(
    foto: List<FotoGaleria>,
    indice: Int,
    totale: Int,
    richiestaConferma: Boolean,
    onChiudi: () -> Unit,
    onCambiaIndice: (Int) -> Unit,
    onToggleFavorita: () -> Unit,
    onRichiediElimina: () -> Unit,
    onAnnullaElimina: () -> Unit,
    onConfermaEliminaGalleria: () -> Unit,
    onConfermaEliminaDefinitiva: () -> Unit,
) {
    val elemento = foto.getOrNull(indice) ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onChiudi) {
                    Text("✕", color = Color.White, fontSize = 18.sp)
                }
                Text(
                    "${indice + 1} di $totale",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                IconButton(onClick = onToggleFavorita) {
                    Text(if (elemento.preferita) "❤" else "♡", color = Color.White, fontSize = 20.sp)
                }
                IconButton(onClick = {
                    scope.launch { condividiFile(context, BotApi.urlBinario(elemento.nome), elemento.nome, "image/jpeg") }
                }) {
                    Text("📤", fontSize = 16.sp)
                }
                IconButton(onClick = onRichiediElimina) {
                    Text("🗑️", fontSize = 17.sp)
                }
            }

            var trascinamentoOrizzontale by remember(indice) { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .pointerInput(indice) {
                        detectDragGestures(
                            onDragStart = { trascinamentoOrizzontale = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                trascinamentoOrizzontale += dragAmount.x
                            },
                            onDragEnd = {
                                val soglia = 100f
                                when {
                                    trascinamentoOrizzontale < -soglia && indice < foto.size - 1 -> onCambiaIndice(indice + 1)
                                    trascinamentoOrizzontale > soglia && indice > 0 -> onCambiaIndice(indice - 1)
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = BotApi.urlBinario(elemento.nome),
                    contentDescription = elemento.data,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(elemento.nome, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                Text(elemento.data, color = Color.White, fontSize = 12.sp)
            }
        }

        if (richiestaConferma) {
            ConfermaEliminaDialog(
                titolo = "Eliminare questa foto?",
                corpo = "Scegli come eliminarla:",
                pluraleOriginali = false,
                onAnnulla = onAnnullaElimina,
                onConfermaGalleria = onConfermaEliminaGalleria,
                onConfermaDefinitiva = onConfermaEliminaDefinitiva,
            )
        }
    }
}
