package com.ivanx519.galleriaalexa.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanx519.galleriaalexa.data.network.BotApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DurataOpzione(val secondi: Int, val etichetta: String)

// Stessa scelta 5/10/15/30/60/300 sec del pannello impostazioni tolto dallo
// schermo dell'Echo Show il 24/08/2026 — l'app ne prende il posto.
val OPZIONI_DURATA = listOf(
    DurataOpzione(5, "5 sec"),
    DurataOpzione(10, "10 sec"),
    DurataOpzione(15, "15 sec"),
    DurataOpzione(30, "30 sec"),
    DurataOpzione(60, "1 min"),
    DurataOpzione(300, "5 min"),
)

sealed class ImpostazioniUiState {
    data object Caricamento : ImpostazioniUiState()
    data object Errore : ImpostazioniUiState()
    data class Pronto(
        val durataSecondi: Int,
        val accaddeOggiSchermo: Boolean,
        val salvataggioInCorso: Boolean = false,
        val confermaVisibile: Boolean = false,
    ) : ImpostazioniUiState()
}

class ImpostazioniViewModel : ViewModel() {
    private val _state = MutableStateFlow<ImpostazioniUiState>(ImpostazioniUiState.Caricamento)
    val state: StateFlow<ImpostazioniUiState> = _state.asStateFlow()

    init { carica() }

    private fun carica() {
        viewModelScope.launch {
            val durata = BotApi.leggiDurata()
            val accaddeOggiSchermo = BotApi.leggiAccaddeOggiSchermo()
            _state.value = if (durata != null && accaddeOggiSchermo != null) {
                ImpostazioniUiState.Pronto(durataSecondi = durata, accaddeOggiSchermo = accaddeOggiSchermo)
            } else {
                ImpostazioniUiState.Errore
            }
        }
    }

    /** Accende/spegne subito al tocco, stesso comportamento immediato di
     * "scegli" per la durata — nessun tasto conferma separato. */
    fun toggleAccaddeOggiSchermo() {
        val attuale = _state.value as? ImpostazioniUiState.Pronto ?: return
        val nuovoValore = !attuale.accaddeOggiSchermo
        _state.value = attuale.copy(accaddeOggiSchermo = nuovoValore)
        viewModelScope.launch {
            val ok = BotApi.impostaAccaddeOggiSchermo(nuovoValore)
            if (!ok) {
                // Rollback silenzioso se il server non ha accettato — niente
                // dialog d'errore per un toggle, l'utente può solo riprovare.
                val corrente = _state.value as? ImpostazioniUiState.Pronto ?: return@launch
                if (corrente.accaddeOggiSchermo == nuovoValore) {
                    _state.value = corrente.copy(accaddeOggiSchermo = !nuovoValore)
                }
            }
        }
    }

    /** Salva SUBITO al tocco (nessun tasto "conferma" separato — stesso
     * comportamento del pannello che questa schermata sostituisce). */
    fun scegli(secondi: Int) {
        val attuale = _state.value as? ImpostazioniUiState.Pronto ?: return
        if (attuale.salvataggioInCorso) return
        _state.value = attuale.copy(durataSecondi = secondi, salvataggioInCorso = true, confermaVisibile = false)
        viewModelScope.launch {
            val ok = BotApi.impostaDurata(secondi)
            val corrente = _state.value as? ImpostazioniUiState.Pronto ?: return@launch
            _state.value = corrente.copy(salvataggioInCorso = false, confermaVisibile = ok)
            if (ok) {
                delay(2200)
                // Non nascondere la conferma se nel frattempo l'utente ha già
                // scelto un'altra durata (quella nuova gestirà la propria).
                val ancora = _state.value as? ImpostazioniUiState.Pronto ?: return@launch
                if (ancora.durataSecondi == secondi && ancora.confermaVisibile) {
                    _state.value = ancora.copy(confermaVisibile = false)
                }
            }
        }
    }
}
