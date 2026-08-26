package com.ivanx519.galleriaalexa.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.ivanx519.galleriaalexa.data.models.IndiceMese
import com.ivanx519.galleriaalexa.data.models.VideoGaleria
import com.ivanx519.galleriaalexa.ui.util.condividiFile
import kotlinx.coroutines.launch
import com.ivanx519.galleriaalexa.data.network.BotApi
import kotlin.math.roundToInt

// Mirror di GalleriaScreen.kt (foto) — stessa struttura griglia/date/
// zoom/selezione/scrubber, vedi lì per i commenti sulle scelte di
// implementazione. Unica differenza sostanziale: il visualizzatore usa
// VideoView invece di AsyncImage (serve riprodurre, non solo mostrare), e
// niente swipe a gesture lì — avrebbe rubato i tocchi ai controlli nativi
// play/pausa di VideoView (MediaController), sostituito con due pulsanti
// ‹ Precedente / Successivo ›.
@Composable
fun VideoGalleriaScreen(navController: NavController, viewModel: VideoGalleriaViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val gridState = rememberLazyGridState()

    LaunchedEffect(gridState) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index to gridState.layoutInfo.totalItemsCount }
            .collect { (ultimoVisibile, totaleItem) ->
                if (ultimoVisibile != null && totaleItem > 0 && ultimoVisibile >= totaleItem - 8) {
                    viewModel.caricaAltroSeServe()
                }
            }
    }
    LaunchedEffect(state.saltoContatore) {
        if (state.saltoContatore > 0) gridState.scrollToItem(0)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            VideoTopBar(
                navController = navController,
                selezionatiCount = state.selezionati.size,
                modalitaSelezione = state.modalitaSelezione,
                onAnnullaSelezione = viewModel::annullaSelezione,
                onEliminaSelezionati = viewModel::richiediEliminaMultipla,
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
                        state.video.forEachIndexed { indice, video ->
                            if (video.data != gruppoCorrente) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "header_${video.data}") {
                                    VideoDateHeader(video.data)
                                }
                                gruppoCorrente = video.data
                            }
                            item(key = video.nome) {
                                VideoThumbnailCell(
                                    video = video,
                                    selezionato = video.nome in state.selezionati,
                                    modalitaSelezione = state.modalitaSelezione,
                                    onTap = {
                                        if (state.modalitaSelezione) {
                                            viewModel.toggleSelezione(video.nome)
                                        } else {
                                            viewModel.apriVisualizzatore(indice)
                                        }
                                    },
                                    onLongPress = {
                                        if (!state.modalitaSelezione) viewModel.avviaSelezione(video.nome)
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
                        VideoScrubber(
                            mesi = state.mesi,
                            onSalta = viewModel::saltaAOffset,
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                        )
                    }
                }
            }
        }

        if (state.richiestaConfermaMultipla) {
            val n = state.selezionati.size
            ConfermaEliminaVideoDialog(
                titolo = if (n == 1) "Eliminare questo video?" else "Eliminare $n video?",
                corpo = if (n == 1) "Scegli come eliminarlo:" else "Scegli come eliminarli:",
                onAnnulla = viewModel::annullaConfermaMultipla,
                onConfermaGalleria = { viewModel.confermaEliminaMultipla(ancheOriginale = false) },
                onConfermaDefinitiva = { viewModel.confermaEliminaMultipla(ancheOriginale = true) },
            )
        }

        val indiceVisualizzatore = state.indiceVisualizzatore
        if (indiceVisualizzatore != null) {
            VisualizzatoreVideo(
                video = state.video,
                indice = indiceVisualizzatore,
                totale = state.totale,
                richiestaConferma = state.richiestaConfermaSingola,
                onChiudi = viewModel::chiudiVisualizzatore,
                onCambiaIndice = viewModel::apriVisualizzatore,
                onRichiediElimina = viewModel::richiediEliminaSingola,
                onAnnullaElimina = viewModel::annullaConfermaSingola,
                onConfermaEliminaGalleria = { viewModel.confermaEliminaSingola(ancheOriginale = false) },
                onConfermaEliminaDefinitiva = { viewModel.confermaEliminaSingola(ancheOriginale = true) },
            )
        }
    }
}

@Composable
private fun VideoTopBar(
    navController: NavController,
    selezionatiCount: Int,
    modalitaSelezione: Boolean,
    onAnnullaSelezione: () -> Unit,
    onEliminaSelezionati: () -> Unit,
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
            IconButton(onClick = onAnnullaSelezione) { Text("✕", fontSize = 18.sp) }
            Text(
                "$selezionatiCount selezionati",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onEliminaSelezionati) { Text("🗑️", fontSize = 17.sp) }
        } else {
            IconButton(onClick = { navController.popBackStack() }) { Text("←", fontSize = 20.sp) }
            Text("🎬 Video", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun VideoDateHeader(testo: String) {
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
private fun VideoThumbnailCell(
    video: VideoGaleria,
    selezionato: Boolean,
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
            model = BotApi.urlMiniaturaVideo(video.nome),
            contentDescription = video.data,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Indicatore "è un video" — non c'è modo di distinguerlo da una foto
        // guardando solo la miniatura (è un fotogramma come un altro).
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center,
        ) { Text("▶", color = Color.White, fontSize = 12.sp) }
        if (selezionato) {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)))
        }
        if (modalitaSelezione) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (selezionato) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                if (selezionato) Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VideoScrubber(mesi: List<IndiceMese>, onSalta: (Int) -> Unit, modifier: Modifier = Modifier) {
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
                        // Vedi commento nello Scrubber foto (GalleriaScreen.kt) sul
                        // perché va ricalcolato qui e non letto da "indiceBucket".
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

@Composable
private fun ConfermaEliminaVideoDialog(
    titolo: String,
    corpo: String,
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

@Composable
private fun VisualizzatoreVideo(
    video: List<VideoGaleria>,
    indice: Int,
    totale: Int,
    richiestaConferma: Boolean,
    onChiudi: () -> Unit,
    onCambiaIndice: (Int) -> Unit,
    onRichiediElimina: () -> Unit,
    onAnnullaElimina: () -> Unit,
    onConfermaEliminaGalleria: () -> Unit,
    onConfermaEliminaDefinitiva: () -> Unit,
) {
    val elemento = video.getOrNull(indice) ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onChiudi) { Text("✕", color = Color.White, fontSize = 18.sp) }
                Text(
                    "${indice + 1} di $totale",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                IconButton(onClick = {
                    scope.launch { condividiFile(context, BotApi.urlBinarioVideo(elemento.nome), elemento.nome, "video/mp4") }
                }) { Text("📤", fontSize = 16.sp) }
                IconButton(onClick = onRichiediElimina) { Text("🗑️", fontSize = 17.sp) }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // key(elemento.nome) tramite AndroidView "update": ricrea la
                // sorgente ogni volta che cambia il video corrente (prev/succ).
                AndroidView(
                    factory = { context ->
                        VideoView(context).apply {
                            val mc = MediaController(context)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                        }
                    },
                    update = { videoView ->
                        videoView.setVideoURI(Uri.parse(BotApi.urlBinarioVideo(elemento.nome)))
                        videoView.start()
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Niente swipe qui (a differenza della vista foto): rubrebbe i
            // tocchi ai controlli nativi play/pausa/seek di VideoView.
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "‹ Precedente",
                    color = if (indice > 0) Color.White else Color.White.copy(alpha = 0.3f),
                    fontSize = 13.sp,
                    modifier = Modifier.combinedClickable(
                        onClick = { if (indice > 0) onCambiaIndice(indice - 1) },
                        onLongClick = {},
                    ),
                )
                Text(
                    "Successivo ›",
                    color = if (indice < video.size - 1) Color.White else Color.White.copy(alpha = 0.3f),
                    fontSize = 13.sp,
                    modifier = Modifier.combinedClickable(
                        onClick = { if (indice < video.size - 1) onCambiaIndice(indice + 1) },
                        onLongClick = {},
                    ),
                )
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(elemento.nome, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                Text(elemento.data, color = Color.White, fontSize = 12.sp)
            }
        }

        if (richiestaConferma) {
            ConfermaEliminaVideoDialog(
                titolo = "Eliminare questo video?",
                corpo = "Scegli come eliminarlo:",
                onAnnulla = onAnnullaElimina,
                onConfermaGalleria = onConfermaEliminaGalleria,
                onConfermaDefinitiva = onConfermaEliminaDefinitiva,
            )
        }
    }
}
