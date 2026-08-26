package com.ivanx519.galleriaalexa.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import java.io.File
import java.io.FileOutputStream

@Composable
fun CaricaScreen(navController: NavController, viewModel: CaricaViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(50),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val nuoviFile = uris.mapNotNull { uri -> copiaInCache(context, uri) }
        viewModel.impostaSelezione(nuoviFile)
    }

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
            Text("Carica", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        if (state.file.isEmpty()) {
            SchermataVuota(
                onScegli = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
            )
        } else {
            SchermataSelezione(
                state = state,
                onRimuovi = viewModel::rimuovi,
                onCarica = viewModel::avviaCaricamento,
                onNuovoGiro = viewModel::reset,
            )
        }
    }
}

@Composable
private fun SchermataVuota(onScegli: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 30.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .padding(vertical = 34.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🖼️", fontSize = 30.sp, modifier = Modifier.padding(bottom = 12.dp))
        Text("Nessun file selezionato", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
        Text(
            "Scegli una o più foto/video dalla galleria del telefono",
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onScegli)
                .padding(horizontal = 22.dp, vertical = 11.dp),
        ) {
            Text("Scegli dalla galleria", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
    Text(
        "Puoi selezionare foto e video insieme, anche più di uno alla volta.",
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
    )
}

@Composable
private fun SchermataSelezione(
    state: CaricaUiState,
    onRimuovi: (String) -> Unit,
    onCarica: () -> Unit,
    onNuovoGiro: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(state.file, key = { it.id }) { voce ->
                Miniatura(voce = voce, inCorso = state.inCorso, onRimuovi = { onRimuovi(voce.id) })
            }
        }

        if (state.inCorso || state.completato) {
            val fatti = state.file.count { it.stato == StatoFile.FATTO || it.stato == StatoFile.ERRORE }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (state.completato) "Caricamento completato" else "Caricamento in corso",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    )
                    Text("$fatti di ${state.file.size}", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LinearProgressIndicator(
                    progress = { if (state.file.isEmpty()) 0f else fatti / state.file.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (state.inCorso) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.primary,
                )
                .let { if (state.inCorso || state.completato) it else it.clickable(onClick = onCarica) }
                .let { if (state.completato) it.clickable(onClick = onNuovoGiro) else it }
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                when {
                    state.completato -> "Fatto — carica altri file"
                    state.inCorso -> "Caricamento in corso…"
                    else -> "Carica ${state.file.size} file"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun Miniatura(voce: FileDaCaricare, inCorso: Boolean, onRimuovi: () -> Unit) {
    val coloreSfondo = coloreDaNome(voce.nome)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(coloreSfondo),
    ) {
        if (voce.tipo == TipoMedia.VIDEO) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Text("▶", color = Color.White, fontSize = 18.sp) }
        }

        // Stato di avanzamento, visibile solo durante/dopo il caricamento.
        when (voce.stato) {
            StatoFile.IN_CORSO -> BadgeStato("…", MaterialTheme.colorScheme.primary)
            StatoFile.FATTO -> BadgeStato("✓", MaterialTheme.colorScheme.primary)
            StatoFile.ERRORE -> BadgeStato("!", MaterialTheme.colorScheme.error)
            StatoFile.IN_ATTESA -> {}
        }

        Text(
            voce.nome,
            fontSize = 9.sp,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )

        if (!inCorso) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(onClick = onRimuovi),
                contentAlignment = Alignment.Center,
            ) { Text("×", color = Color.White, fontSize = 11.sp) }
        }
    }
}

@Composable
private fun BadgeStato(simbolo: String, colore: Color) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.3f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(26.dp).clip(CircleShape).background(colore),
            contentAlignment = Alignment.Center,
        ) { Text(simbolo, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
    }
}

/** Colore pseudo-casuale ma stabile per nome file — solo per distinguere
 * visivamente le miniature nella griglia (niente vera anteprima immagine in
 * questa prima versione, coerente col mockup approvato). */
private fun coloreDaNome(nome: String): Color {
    val palette = listOf(
        Color(0xFF7C8FA6), Color(0xFFA67C7C), Color(0xFF7CA688),
        Color(0xFF94897C), Color(0xFF7C93A6), Color(0xFFA68F7C),
    )
    return palette[(nome.hashCode().let { if (it < 0) -it else it }) % palette.size]
}

/** Copia il contenuto dell'Uri scelta dal Photo Picker in un file temporaneo
 * in cacheDir — le Uri del picker sono temporanee/revocabili, non vanno
 * tenute per uso differito (l'upload può avvenire più tardi, dopo che
 * l'utente ha eventualmente lasciato la schermata). */
private fun copiaInCache(context: Context, uri: Uri): FileDaCaricare? = runCatching {
    val mimeType = context.contentResolver.getType(uri) ?: ""
    val tipo = if (mimeType.startsWith("video/")) TipoMedia.VIDEO else TipoMedia.FOTO
    val nomeOriginale = nomeDaUri(context, uri) ?: "file_${System.currentTimeMillis()}"

    val tmp = File(context.cacheDir, "upload_${System.currentTimeMillis()}_${System.nanoTime()}_$nomeOriginale")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(tmp).use { output -> input.copyTo(output) }
    } ?: return null

    FileDaCaricare(file = tmp, nome = nomeOriginale, tipo = tipo)
}.getOrNull()

private fun nomeDaUri(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val indice = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (indice >= 0 && cursor.moveToFirst()) return cursor.getString(indice)
    }
    return null
}
