package com.ivanx519.galleriaalexa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.ivanx519.galleriaalexa.data.models.FotoAccaddeOggi
import com.ivanx519.galleriaalexa.data.network.BotApi
import java.time.Year

/** "📅 Accadde oggi" (24/08/2026) — foto scattate lo stesso giorno di oggi
 * in anni passati. Solo visualizzazione (niente elimina/preferiti/zoom/
 * scrubber della Galleria principale): è un giro veloce per "vedere se oggi
 * c'era qualcosa di particolare", non una gestione — lista tipicamente
 * piccola (poche foto a fronte di anni di libreria), niente paginazione. */
@Composable
fun AccaddeOggiScreen(navController: NavController, viewModel: AccaddeOggiViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Text("←", fontSize = 20.sp)
                }
                Text("📅 Accadde oggi", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            }

            when {
                state.caricamento -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                state.errore -> Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("Non riesco a contattare il server, riprova tra poco.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.foto.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "Nessuna foto scattata in questo giorno negli anni passati.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    var annoCorrente: String? = null
                    state.foto.forEachIndexed { indice, foto ->
                        if (foto.anno != annoCorrente) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "header_${foto.anno}") {
                                AnnoHeader(foto.anno)
                            }
                            annoCorrente = foto.anno
                        }
                        item(key = foto.nome) {
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .padding(1.dp)
                                    .clickable { viewModel.apriVisualizzatore(indice) },
                            ) {
                                AsyncImage(
                                    model = BotApi.urlMiniatura(foto.nome),
                                    contentDescription = foto.anno,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }

        val indiceVisualizzatore = state.indiceVisualizzatore
        if (indiceVisualizzatore != null) {
            VisualizzatoreAccaddeOggi(
                foto = state.foto,
                indice = indiceVisualizzatore,
                onChiudi = viewModel::chiudiVisualizzatore,
                onCambiaIndice = viewModel::apriVisualizzatore,
            )
        }
    }
}

@Composable
private fun AnnoHeader(anno: String) {
    val etichetta = anno.toIntOrNull()?.let { a ->
        val diff = Year.now().value - a
        when {
            diff <= 0 -> anno
            diff == 1 -> "1 anno fa · $anno"
            else -> "$diff anni fa · $anno"
        }
    } ?: "Data sconosciuta"
    Text(
        text = etichetta,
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
private fun VisualizzatoreAccaddeOggi(
    foto: List<FotoAccaddeOggi>,
    indice: Int,
    onChiudi: () -> Unit,
    onCambiaIndice: (Int) -> Unit,
) {
    val elemento = foto.getOrNull(indice) ?: return
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onChiudi) { Text("✕", color = Color.White, fontSize = 18.sp) }
                Text(
                    "${indice + 1} di ${foto.size} · ${elemento.anno}",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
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
                    contentDescription = elemento.anno,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
