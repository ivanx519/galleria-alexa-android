package com.ivanx519.galleriaalexa.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanx519.galleriaalexa.data.models.FotoAccaddeOggi
import com.ivanx519.galleriaalexa.data.network.BotApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccaddeOggiUiState(
    val caricamento: Boolean = true,
    val errore: Boolean = false,
    val foto: List<FotoAccaddeOggi> = emptyList(),
    // Vista a schermo intero — indice dentro "foto", null = chiusa. Solo
    // visualizzazione qui (niente elimina/preferiti): è un giro veloce per
    // "vedere se oggi c'era qualcosa di particolare", non una gestione.
    val indiceVisualizzatore: Int? = null,
)

class AccaddeOggiViewModel : ViewModel() {
    private val _state = MutableStateFlow(AccaddeOggiUiState())
    val state: StateFlow<AccaddeOggiUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val foto = BotApi.accaddeOggi()
            _state.update {
                if (foto != null) it.copy(caricamento = false, foto = foto)
                else it.copy(caricamento = false, errore = true)
            }
        }
    }

    fun apriVisualizzatore(indice: Int) {
        _state.update { it.copy(indiceVisualizzatore = indice) }
    }

    fun chiudiVisualizzatore() {
        _state.update { it.copy(indiceVisualizzatore = null) }
    }
}
