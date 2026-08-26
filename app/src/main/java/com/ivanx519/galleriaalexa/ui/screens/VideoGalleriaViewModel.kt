package com.ivanx519.galleriaalexa.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanx519.galleriaalexa.data.models.IndiceMese
import com.ivanx519.galleriaalexa.data.models.VideoGaleria
import com.ivanx519.galleriaalexa.data.network.BotApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val DIMENSIONE_PAGINA = 40
private const val COLONNE_MIN = 2
private const val COLONNE_MAX = 6
private const val COLONNE_DEFAULT = 3

// Mirror esatto di GalleriaViewModel (foto) — vedi lì per i commenti
// completi sulle scelte (generazione anti-race, semplificazione del salto
// scrubber, ecc.), qui non ripetuti per brevità.
data class VideoGalleriaUiState(
    val caricamentoIniziale: Boolean = true,
    val erroreIniziale: Boolean = false,
    val video: List<VideoGaleria> = emptyList(),
    val totale: Int = 0,
    val caricandoAltro: Boolean = false,
    val mesi: List<IndiceMese> = emptyList(),
    val colonne: Int = COLONNE_DEFAULT,
    val modalitaSelezione: Boolean = false,
    val selezionati: Set<String> = emptySet(),
    val richiestaConfermaMultipla: Boolean = false,
    val indiceVisualizzatore: Int? = null,
    val richiestaConfermaSingola: Boolean = false,
    val eliminando: Boolean = false,
    val saltoContatore: Int = 0,
)

class VideoGalleriaViewModel : ViewModel() {
    private val _state = MutableStateFlow(VideoGalleriaUiState())
    val state: StateFlow<VideoGalleriaUiState> = _state.asStateFlow()

    private var offsetSuccessivo = 0
    private var generazione = 0

    init {
        caricaPrimaPagina()
        viewModelScope.launch {
            val mesi = BotApi.indiceMesiVideo()
            if (mesi != null) _state.update { it.copy(mesi = mesi) }
        }
    }

    private fun caricaPrimaPagina() {
        val gen = ++generazione
        offsetSuccessivo = 0
        _state.update { it.copy(caricamentoIniziale = true, erroreIniziale = false) }
        viewModelScope.launch {
            val pagina = BotApi.listaVideoPaginata(offset = 0, limit = DIMENSIONE_PAGINA)
            if (gen != generazione) return@launch
            if (pagina == null) {
                _state.update { it.copy(caricamentoIniziale = false, erroreIniziale = true) }
                return@launch
            }
            offsetSuccessivo = pagina.video.size
            _state.update {
                it.copy(caricamentoIniziale = false, video = pagina.video, totale = pagina.totale)
            }
        }
    }

    fun caricaAltroSeServe() {
        val s = _state.value
        if (s.caricandoAltro || s.caricamentoIniziale) return
        if (s.video.size >= s.totale) return
        val gen = generazione
        val offsetRichiesto = offsetSuccessivo
        _state.update { it.copy(caricandoAltro = true) }
        viewModelScope.launch {
            val pagina = BotApi.listaVideoPaginata(offset = offsetRichiesto, limit = DIMENSIONE_PAGINA)
            if (gen != generazione) return@launch
            if (pagina != null) {
                offsetSuccessivo = offsetRichiesto + pagina.video.size
                _state.update { it.copy(caricandoAltro = false, video = it.video + pagina.video) }
            } else {
                _state.update { it.copy(caricandoAltro = false) }
            }
        }
    }

    fun saltaAOffset(offset: Int) {
        val gen = ++generazione
        offsetSuccessivo = offset
        _state.update {
            it.copy(
                caricamentoIniziale = true, erroreIniziale = false, video = emptyList(),
                saltoContatore = it.saltoContatore + 1,
            )
        }
        viewModelScope.launch {
            val pagina = BotApi.listaVideoPaginata(offset = offset, limit = DIMENSIONE_PAGINA)
            if (gen != generazione) return@launch
            if (pagina == null) {
                _state.update { it.copy(caricamentoIniziale = false, erroreIniziale = true) }
                return@launch
            }
            offsetSuccessivo = offset + pagina.video.size
            _state.update {
                it.copy(caricamentoIniziale = false, video = pagina.video, totale = pagina.totale)
            }
        }
    }

    fun impostaColonne(nuove: Int) {
        val clampate = nuove.coerceIn(COLONNE_MIN, COLONNE_MAX)
        if (clampate != _state.value.colonne) _state.update { it.copy(colonne = clampate) }
    }

    fun avviaSelezione(nome: String) {
        _state.update { it.copy(modalitaSelezione = true, selezionati = setOf(nome)) }
    }

    fun toggleSelezione(nome: String) {
        _state.update { s ->
            val nuovi = if (nome in s.selezionati) s.selezionati - nome else s.selezionati + nome
            if (nuovi.isEmpty()) {
                s.copy(modalitaSelezione = false, selezionati = emptySet())
            } else {
                s.copy(selezionati = nuovi)
            }
        }
    }

    fun annullaSelezione() {
        _state.update { it.copy(modalitaSelezione = false, selezionati = emptySet()) }
    }

    fun richiediEliminaMultipla() {
        if (_state.value.selezionati.isNotEmpty()) _state.update { it.copy(richiestaConfermaMultipla = true) }
    }

    fun annullaConfermaMultipla() {
        _state.update { it.copy(richiestaConfermaMultipla = false) }
    }

    fun confermaEliminaMultipla(ancheOriginale: Boolean) {
        val nomi = _state.value.selezionati.toList()
        _state.update { it.copy(richiestaConfermaMultipla = false, eliminando = true) }
        viewModelScope.launch {
            for (nome in nomi) BotApi.eliminaVideo(nome, ancheOriginale)
            _state.update { s ->
                s.copy(
                    eliminando = false,
                    modalitaSelezione = false,
                    selezionati = emptySet(),
                    video = s.video.filterNot { it.nome in nomi },
                    totale = (s.totale - nomi.size).coerceAtLeast(0),
                )
            }
        }
    }

    fun apriVisualizzatore(indice: Int) {
        _state.update { it.copy(indiceVisualizzatore = indice) }
    }

    fun chiudiVisualizzatore() {
        _state.update { it.copy(indiceVisualizzatore = null) }
    }

    fun richiediEliminaSingola() {
        _state.update { it.copy(richiestaConfermaSingola = true) }
    }

    fun annullaConfermaSingola() {
        _state.update { it.copy(richiestaConfermaSingola = false) }
    }

    fun confermaEliminaSingola(ancheOriginale: Boolean) {
        val indice = _state.value.indiceVisualizzatore ?: return
        val video = _state.value.video.getOrNull(indice) ?: return
        _state.update { it.copy(richiestaConfermaSingola = false, eliminando = true) }
        viewModelScope.launch {
            BotApi.eliminaVideo(video.nome, ancheOriginale)
            _state.update { s ->
                val nuovaLista = s.video.filterNot { it.nome == video.nome }
                val nuovoIndice = when {
                    nuovaLista.isEmpty() -> null
                    indice < nuovaLista.size -> indice
                    else -> nuovaLista.size - 1
                }
                s.copy(
                    eliminando = false,
                    video = nuovaLista,
                    totale = (s.totale - 1).coerceAtLeast(0),
                    indiceVisualizzatore = nuovoIndice,
                )
            }
        }
    }
}
