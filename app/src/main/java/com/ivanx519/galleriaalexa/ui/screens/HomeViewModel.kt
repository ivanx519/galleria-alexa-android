package com.ivanx519.galleriaalexa.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanx519.galleriaalexa.data.network.BotApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class HomeUiState {
    data object Caricamento : HomeUiState()
    data object Errore : HomeUiState()
    data class Pronto(val foto: Int, val video: Int, val accaddeOggi: Int) : HomeUiState()
}

class HomeViewModel : ViewModel() {
    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Caricamento)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init { refresh() }

    /** Richiamato anche ogni volta che si torna alla Home (es. dopo un
     * caricamento) — senza questo il conteggio resterebbe quello del primo
     * avvio finché l'app non viene riaperta da zero. */
    fun refresh() {
        viewModelScope.launch {
            val foto = BotApi.contaFoto()
            val video = BotApi.contaVideo()
            // "Accadde oggi" è solo un indicatore secondario — se la
            // chiamata fallisce non deve bloccare tutta la Home, resta 0.
            val accaddeOggi = BotApi.accaddeOggi()?.size ?: 0
            _state.value = if (foto != null && video != null) {
                HomeUiState.Pronto(foto = foto, video = video, accaddeOggi = accaddeOggi)
            } else {
                HomeUiState.Errore
            }
        }
    }
}
