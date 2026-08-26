package com.ivanx519.galleriaalexa.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanx519.galleriaalexa.data.network.BotApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class TipoMedia { FOTO, VIDEO }
enum class StatoFile { IN_ATTESA, IN_CORSO, FATTO, ERRORE }

/** "file" è già una copia temporanea in cacheDir (mai l'Uri diretta del Photo
 * Picker — vedi CaricaScreen: le Uri del picker sono temporanee/revocabili,
 * vanno copiate SUBITO al momento della selezione, non tenute per uso
 * differito). "id" usa il percorso del file temporaneo: unico per costruzione. */
data class FileDaCaricare(
    val file: File,
    val nome: String,
    val tipo: TipoMedia,
    val stato: StatoFile = StatoFile.IN_ATTESA,
) {
    val id: String get() = file.absolutePath
}

data class CaricaUiState(
    val file: List<FileDaCaricare> = emptyList(),
    val inCorso: Boolean = false,
    val completato: Boolean = false,
)

class CaricaViewModel : ViewModel() {
    private val _state = MutableStateFlow(CaricaUiState())
    val state: StateFlow<CaricaUiState> = _state.asStateFlow()

    fun impostaSelezione(nuoviFile: List<FileDaCaricare>) {
        if (_state.value.inCorso) return
        _state.value = CaricaUiState(file = _state.value.file + nuoviFile)
    }

    fun rimuovi(id: String) {
        val attuale = _state.value
        if (attuale.inCorso) return
        val daRimuovere = attuale.file.find { it.id == id } ?: return
        daRimuovere.file.delete()
        _state.value = attuale.copy(file = attuale.file.filterNot { it.id == id })
    }

    fun reset() {
        // Non elimina i file temporanei già caricati con successo (già rimossi
        // uno a uno durante avviaCaricamento) — qui pulisce solo lo stato UI.
        _state.value = CaricaUiState()
    }

    /** Upload in SEQUENZA, mai in parallelo — un file alla volta, per non
     * saturare banda/VPS con più upload concorrenti da telefono (vedi piano
     * dell'app). Ogni file processato viene rimosso dal disco subito dopo,
     * riuscito o no — è solo una copia temporanea di appoggio. */
    fun avviaCaricamento() {
        val attuale = _state.value
        if (attuale.inCorso || attuale.file.isEmpty()) return
        _state.value = attuale.copy(inCorso = true)

        viewModelScope.launch {
            val elenco = _state.value.file.toMutableList()
            for (i in elenco.indices) {
                elenco[i] = elenco[i].copy(stato = StatoFile.IN_CORSO)
                _state.value = _state.value.copy(file = elenco.toList())

                val voce = elenco[i]
                val risultato = if (voce.tipo == TipoMedia.VIDEO) {
                    BotApi.caricaVideo(voce.file, voce.nome)
                } else {
                    BotApi.caricaFoto(voce.file, voce.nome)
                }

                elenco[i] = voce.copy(stato = if (risultato != null) StatoFile.FATTO else StatoFile.ERRORE)
                _state.value = _state.value.copy(file = elenco.toList())
                voce.file.delete()
            }
            _state.value = _state.value.copy(inCorso = false, completato = true)
        }
    }
}
