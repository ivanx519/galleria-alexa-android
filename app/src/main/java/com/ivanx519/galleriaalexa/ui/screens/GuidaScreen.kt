package com.ivanx519.galleriaalexa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

private data class Comando(val frasi: List<String>, val descrizione: String)
private data class Sezione(val emoji: String, val titolo: String, val comandi: List<Comando>)

// Frasi allineate 1:1 a interaction_model.json (skill "Limone") — se il
// modello cambia, aggiornare anche qui. Gli intent AMAZON.* built-in
// (Next/Previous/Pause/Resume) non hanno samples propri nel modello: le
// frasi mostrate sono quelle standard fornite da Alexa in italiano.
private val SEZIONI = listOf(
    Sezione(
        emoji = "🖼️",
        titolo = "Aprire la galleria",
        comandi = listOf(
            Comando(listOf("Alexa, apri limone"), "Avvia la skill e mostra subito le foto"),
            Comando(listOf("mostra le foto", "mostrami le foto", "fammi vedere la galleria"), "Slideshow foto, mescolate"),
            Comando(listOf("mostra i video", "mostrami i video"), "Slideshow solo video"),
            Comando(listOf("mostra foto e video", "fammi vedere foto e video"), "Slideshow misto foto+video"),
        ),
    ),
    Sezione(
        emoji = "🔍",
        titolo = "Cercare per data o luogo",
        comandi = listOf(
            Comando(listOf("mostra dicembre", "mostra {mese}"), "Foto di quel mese, tutti gli anni"),
            Comando(listOf("mostra dicembre 2023"), "Foto di quel mese in un anno preciso"),
            Comando(listOf("mostra Villaspeciosa", "mostra {luogo}"), "Foto scattate in quel luogo"),
            Comando(listOf("cerca {luogo o mese}"), "Stessa ricerca, forma alternativa"),
            Comando(listOf("mostra i video di dicembre 2023"), "Ricerca ristretta ai soli video"),
            Comando(listOf("mostra le foto e i video di dicembre 2023"), "Ricerca su entrambi insieme"),
        ),
    ),
    Sezione(
        emoji = "▶️",
        titolo = "Controlli durante lo slideshow",
        comandi = listOf(
            Comando(listOf("avanti", "prossima", "prossimo"), "Foto o video successivo"),
            Comando(listOf("indietro", "precedente"), "Foto o video precedente"),
            Comando(listOf("pausa", "fermati"), "Ferma l'avanzamento automatico"),
            Comando(listOf("riprendi", "continua"), "Riparte da dove si era fermato"),
        ),
    ),
    Sezione(
        emoji = "🔊",
        titolo = "Audio (solo video e foto+video)",
        comandi = listOf(
            Comando(listOf("muto", "silenzia", "metti muto"), "Toglie l'audio al video in corso"),
            Comando(listOf("audio", "riattiva l'audio"), "Rimette l'audio"),
        ),
    ),
    Sezione(
        emoji = "❤️",
        titolo = "Preferiti",
        comandi = listOf(
            Comando(listOf("aggiungi a preferiti", "metti nei preferiti", "segna come preferito"), "Segna come preferita la foto/il video a schermo"),
            Comando(listOf("togli dai preferiti", "rimuovi dai preferiti"), "Toglie dai preferiti"),
        ),
    ),
    Sezione(
        emoji = "👆",
        titolo = "Sullo schermo (a tocco, non a voce)",
        comandi = listOf(
            Comando(listOf("‹  ›"), "Frecce ai lati per andare avanti/indietro"),
            Comando(listOf("⏸  ▶"), "Pausa e riprendi"),
            Comando(listOf("♡ / ❤"), "Segna o togli dai preferiti la foto/il video a schermo"),
            Comando(listOf("Muto / Audio"), "Solo su video e foto+video"),
            Comando(listOf("tocca lo schermo"), "Mostra o nasconde questi controlli"),
        ),
    ),
)

@Composable
fun GuidaScreen(navController: NavController) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                "‹",
                fontSize = 24.sp,
                modifier = Modifier
                    .clickable { navController.popBackStack() }
                    .padding(end = 14.dp),
            )
            Text("Guida ai comandi", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(SEZIONI) { sezione -> SezioneGuida(sezione) }
            item { Spacer(modifier = Modifier.padding(bottom = 24.dp)) }
        }
    }
}

@Composable
private fun SezioneGuida(sezione: Sezione) {
    Column(modifier = Modifier.padding(top = 20.dp, bottom = 4.dp)) {
        Text(
            "${sezione.emoji}  ${sezione.titolo}",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sezione.comandi.forEach { comando -> RigaComando(comando) }
        }
    }
}

@Composable
private fun RigaComando(comando: Comando) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp),
    ) {
        comando.frasi.forEachIndexed { indice, frase ->
            Text(
                "“$frase”",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = if (indice == 0) 0.dp else 2.dp),
            )
        }
        Text(
            comando.descrizione,
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 5.dp),
        )
    }
}
