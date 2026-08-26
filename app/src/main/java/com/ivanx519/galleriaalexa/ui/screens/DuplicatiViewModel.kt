package com.ivanx519.galleriaalexa.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanx519.galleriaalexa.data.network.BotApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DuplicatiUiState(
    val caricamento: Boolean = true,
    val errore: Boolean = false,
    val generato: Long? = null,
    val gruppiDuplicati: List<List<String>> = emptyList(),
    val screenshot: List<String> = emptyList(),
    // Selezione: SOLO segnalazione, l'eliminazione la conferma sempre Ivan
    // con l'apposito dialog — questa schermata non cancella mai da sola.
    val selezionati: Set<String> = emptySet(),
    val richiestaConferma: Boolean = false,
    val eliminando: Boolean = false,
)

class DuplicatiViewModel : ViewModel() {
    private val _state = MutableStateFlow(DuplicatiUiState())
    val state: StateFlow<DuplicatiUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val risultato = BotApi.duplicati()
            _state.update {
                if (risultato != null) {
                    it.copy(
                        caricamento = false,
                        generato = risultato.generato,
                        gruppiDuplicati = risultato.gruppiDuplicati,
                        screenshot = risultato.screenshot,
                    )
                } else {
                    it.copy(caricamento = false, errore = true)
                }
            }
        }
    }

    fun toggleSelezione(nome: String) {
        _state.update { s ->
            val nuovi = if (nome in s.selezionati) s.selezionati - nome else s.selezionati + nome
            s.copy(selezionati = nuovi)
        }
    }

    fun richiediElimina() {
        if (_state.value.selezionati.isNotEmpty()) _state.update { it.copy(richiestaConferma = true) }
    }

    fun annullaConferma() {
        _state.update { it.copy(richiestaConferma = false) }
    }

    fun confermaElimina(ancheOriginale: Boolean) {
        val nomi = _state.value.selezionati.toList()
        _state.update { it.copy(richiestaConferma = false, eliminando = true) }
        viewModelScope.launch {
            for (nome in nomi) BotApi.eliminaFoto(nome, ancheOriginale)
            _state.update { s ->
                s.copy(
                    eliminando = false,
                    selezionati = emptySet(),
                    gruppiDuplicati = s.gruppiDuplicati
                        .map { gruppo -> gruppo.filterNot { it in nomi } }
                        .filter { it.size > 1 },
                    screenshot = s.screenshot.filterNot { it in nomi },
                )
            }
        }
    }
}
