package com.ivanx519.galleriaalexa.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanx519.galleriaalexa.data.models.FotoGaleria
import com.ivanx519.galleriaalexa.data.models.IndiceMese
import com.ivanx519.galleriaalexa.data.network.BotApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val DIMENSIONE_PAGINA = 60
private const val COLONNE_MIN = 2
private const val COLONNE_MAX = 6
private const val COLONNE_DEFAULT = 3

data class GalleriaUiState(
    val caricamentoIniziale: Boolean = true,
    val erroreIniziale: Boolean = false,
    val foto: List<FotoGaleria> = emptyList(),
    val totale: Int = 0,
    val caricandoAltro: Boolean = false,
    val mesi: List<IndiceMese> = emptyList(),
    val colonne: Int = COLONNE_DEFAULT,
    // Selezione multipla in griglia (pressione lunga per attivarla).
    val modalitaSelezione: Boolean = false,
    val selezionate: Set<String> = emptySet(),
    val richiestaConfermaMultipla: Boolean = false,
    // Vista a schermo intero — indice dentro "foto", null = chiusa.
    val indiceVisualizzatore: Int? = null,
    val richiestaConfermaSingola: Boolean = false,
    val eliminando: Boolean = false,
    // Incrementato a ogni salto dello scrubber — la UI lo osserva per
    // riportare lo scroll della griglia in cima (la lista è ricominciata da
    // un offset diverso, la vecchia posizione di scroll non ha più senso).
    val saltoContatore: Int = 0,
    // true = questa istanza mostra solo le foto preferite (griglia "❤️
    // Preferiti" da Home) — la UI lo usa per titolo/scrubber, vedi avvia().
    val soloPreferiti: Boolean = false,
)

class GalleriaViewModel : ViewModel() {
    private val _state = MutableStateFlow(GalleriaUiState())
    val state: StateFlow<GalleriaUiState> = _state.asStateFlow()

    // Prossimo offset da richiedere — separato dallo stato pubblico perché
    // non serve alla UI, solo alla logica di paginazione interna.
    private var offsetSuccessivo = 0
    private var soloPreferiti = false
    private var avviato = false

    // Contatore incrementato a ogni (ri)caricamento da zero (primo avvio o
    // salto dello scrubber) — bug reale segnalato dal vivo il 24/08/2026:
    // saltare a un mese vecchio mentre un "carica altro" dello scroll
    // infinito era già in volo (partito PRIMA del salto, sulla lista
    // recente) poteva far arrivare quella risposta DOPO il salto e
    // accodarla alla lista appena saltata — foto recenti "riapparivano"
    // dopo essere saltati a un mese vecchio. Ogni coroutine di caricamento
    // cattura la generazione all'avvio e scarta il risultato se nel
    // frattempo è cambiata (un salto l'ha superata).
    private var generazione = 0

    /** Chiamato una volta sola dalla schermata (LaunchedEffect(Unit)) — non
     * da init{}, perché la modalità "solo preferiti" deve essere nota PRIMA
     * del primo caricamento (altrimenti partirebbe la galleria intera e
     * andrebbe ricaricata da capo). In modalità preferiti lo scrubber resta
     * spento: l'indice mesi è calcolato sulla libreria intera, le posizioni
     * non combaciano con la lista filtrata. */
    fun avvia(soloPreferiti: Boolean) {
        if (avviato) return
        avviato = true
        this.soloPreferiti = soloPreferiti
        _state.update { it.copy(soloPreferiti = soloPreferiti) }
        caricaPrimaPagina()
        if (!soloPreferiti) {
            viewModelScope.launch {
                val mesi = BotApi.indiceMesi()
                if (mesi != null) _state.update { it.copy(mesi = mesi) }
            }
        }
    }

    private fun caricaPrimaPagina() {
        val gen = ++generazione
        offsetSuccessivo = 0
        _state.update { it.copy(caricamentoIniziale = true, erroreIniziale = false) }
        viewModelScope.launch {
            val pagina = BotApi.listaFotoPaginata(offset = 0, limit = DIMENSIONE_PAGINA, soloPreferiti = soloPreferiti)
            if (gen != generazione) return@launch
            if (pagina == null) {
                _state.update { it.copy(caricamentoIniziale = false, erroreIniziale = true) }
                return@launch
            }
            offsetSuccessivo = pagina.foto.size
            _state.update {
                it.copy(caricamentoIniziale = false, foto = pagina.foto, totale = pagina.totale)
            }
        }
    }

    /** Chiamato quando lo scroll si avvicina alla fine della lista già
     * caricata — carica il blocco successivo e lo accoda. */
    fun caricaAltroSeServe() {
        val s = _state.value
        if (s.caricandoAltro || s.caricamentoIniziale) return
        if (s.foto.size >= s.totale) return
        val gen = generazione
        val offsetRichiesto = offsetSuccessivo
        _state.update { it.copy(caricandoAltro = true) }
        viewModelScope.launch {
            val pagina = BotApi.listaFotoPaginata(offset = offsetRichiesto, limit = DIMENSIONE_PAGINA, soloPreferiti = soloPreferiti)
            // Se nel frattempo è partito un salto dello scrubber (o un nuovo
            // caricamento da zero), questa risposta appartiene alla lista
            // VECCHIA — scartarla, altrimenti si accoda alla lista nuova e
            // sembra che lo scroll "torni indietro" alle foto recenti.
            if (gen != generazione) return@launch
            if (pagina != null) {
                offsetSuccessivo = offsetRichiesto + pagina.foto.size
                _state.update { it.copy(caricandoAltro = false, foto = it.foto + pagina.foto) }
            } else {
                _state.update { it.copy(caricandoAltro = false) }
            }
        }
    }

    /** Salto dello scrubber a un mese — ricomincia la paginazione da quel
     * punto (non tiene le pagine caricate prima, stesso principio del primo
     * caricamento ma da un offset diverso). Semplificazione consapevole:
     * scorrere ALL'INDIETRO (verso foto più recenti) dopo un salto richiede
     * un nuovo salto invece di "continuare da dove si era" — accettabile
     * per un salto rapido, non per lo scroll normale. */
    fun saltaAOffset(offset: Int) {
        val gen = ++generazione
        offsetSuccessivo = offset
        _state.update {
            it.copy(
                caricamentoIniziale = true, erroreIniziale = false, foto = emptyList(),
                saltoContatore = it.saltoContatore + 1,
            )
        }
        viewModelScope.launch {
            val pagina = BotApi.listaFotoPaginata(offset = offset, limit = DIMENSIONE_PAGINA, soloPreferiti = soloPreferiti)
            if (gen != generazione) return@launch
            if (pagina == null) {
                _state.update { it.copy(caricamentoIniziale = false, erroreIniziale = true) }
                return@launch
            }
            offsetSuccessivo = offset + pagina.foto.size
            _state.update {
                it.copy(caricamentoIniziale = false, foto = pagina.foto, totale = pagina.totale)
            }
        }
    }

    fun impostaColonne(nuove: Int) {
        val clampate = nuove.coerceIn(COLONNE_MIN, COLONNE_MAX)
        if (clampate != _state.value.colonne) _state.update { it.copy(colonne = clampate) }
    }

    // ── Selezione multipla ──

    fun avviaSelezione(nome: String) {
        _state.update { it.copy(modalitaSelezione = true, selezionate = setOf(nome)) }
    }

    fun toggleSelezione(nome: String) {
        _state.update { s ->
            val nuove = if (nome in s.selezionate) s.selezionate - nome else s.selezionate + nome
            if (nuove.isEmpty()) {
                s.copy(modalitaSelezione = false, selezionate = emptySet())
            } else {
                s.copy(selezionate = nuove)
            }
        }
    }

    fun annullaSelezione() {
        _state.update { it.copy(modalitaSelezione = false, selezionate = emptySet()) }
    }

    /** "Seleziona tutto" — solo sulle foto già caricate (stesso principio
     * della selezione singola, che lavora sulla lista in memoria). */
    fun selezionaTutto() {
        _state.update { it.copy(modalitaSelezione = true, selezionate = it.foto.map { f -> f.nome }.toSet()) }
    }

    /** Rimuove dai preferiti tutte le foto selezionate — solo per la
     * schermata "❤️ Preferiti" (soloPreferiti). A differenza
     * dell'eliminazione non serve conferma: togliere un preferito è
     * un'azione reversibile e a basso rischio (nessun dato viene perso). */
    fun rimuoviSelezionateDaiPreferiti() {
        val nomi = _state.value.selezionate.toList()
        if (nomi.isEmpty()) return
        _state.update { it.copy(modalitaSelezione = false, selezionate = emptySet()) }
        viewModelScope.launch {
            for (nome in nomi) BotApi.impostaFotoPreferita(nome, false)
            _state.update { s ->
                s.copy(
                    foto = s.foto.filterNot { it.nome in nomi },
                    totale = (s.totale - nomi.size).coerceAtLeast(0),
                )
            }
        }
    }

    fun richiediEliminaMultipla() {
        if (_state.value.selezionate.isNotEmpty()) _state.update { it.copy(richiestaConfermaMultipla = true) }
    }

    fun annullaConfermaMultipla() {
        _state.update { it.copy(richiestaConfermaMultipla = false) }
    }

    fun confermaEliminaMultipla(ancheOriginale: Boolean) {
        val nomi = _state.value.selezionate.toList()
        _state.update { it.copy(richiestaConfermaMultipla = false, eliminando = true) }
        viewModelScope.launch {
            for (nome in nomi) BotApi.eliminaFoto(nome, ancheOriginale)
            _state.update { s ->
                s.copy(
                    eliminando = false,
                    modalitaSelezione = false,
                    selezionate = emptySet(),
                    foto = s.foto.filterNot { it.nome in nomi },
                    totale = (s.totale - nomi.size).coerceAtLeast(0),
                )
            }
        }
    }

    // ── Vista a schermo intero ──

    fun apriVisualizzatore(indice: Int) {
        _state.update { it.copy(indiceVisualizzatore = indice) }
    }

    fun chiudiVisualizzatore() {
        _state.update { it.copy(indiceVisualizzatore = null) }
    }

    /** ❤️/♡ nella vista a schermo intero. Aggiornamento ottimista (cambia
     * subito in UI, ripristinato se il server non conferma) — sicuro qui,
     * a differenza dello schermo Echo Show, perché questo è solo stato
     * Compose locale, nessun rischio di comandi APL da sincronizzare. In
     * modalità "solo preferiti", togliere il cuore fa sparire la foto dalla
     * lista (come un'eliminazione, ma lato server resta solo il flag). */
    fun toggleFavoritaCorrente() {
        val indice = _state.value.indiceVisualizzatore ?: return
        val foto = _state.value.foto.getOrNull(indice) ?: return
        val nuovoValore = !foto.preferita

        if (soloPreferiti && !nuovoValore) {
            _state.update { s ->
                val nuovaLista = s.foto.filterNot { it.nome == foto.nome }
                val nuovoIndice = when {
                    nuovaLista.isEmpty() -> null
                    indice < nuovaLista.size -> indice
                    else -> nuovaLista.size - 1
                }
                s.copy(foto = nuovaLista, totale = (s.totale - 1).coerceAtLeast(0), indiceVisualizzatore = nuovoIndice)
            }
            viewModelScope.launch { BotApi.impostaFotoPreferita(foto.nome, false) }
            return
        }

        _state.update { s -> s.copy(foto = s.foto.mapIndexed { i, f -> if (i == indice) f.copy(preferita = nuovoValore) else f }) }
        viewModelScope.launch {
            val ok = BotApi.impostaFotoPreferita(foto.nome, nuovoValore)
            if (!ok) {
                _state.update { s -> s.copy(foto = s.foto.mapIndexed { i, f -> if (i == indice) f.copy(preferita = !nuovoValore) else f }) }
            }
        }
    }

    fun richiediEliminaSingola() {
        _state.update { it.copy(richiestaConfermaSingola = true) }
    }

    fun annullaConfermaSingola() {
        _state.update { it.copy(richiestaConfermaSingola = false) }
    }

    fun confermaEliminaSingola(ancheOriginale: Boolean) {
        val indice = _state.value.indiceVisualizzatore ?: return
        val foto = _state.value.foto.getOrNull(indice) ?: return
        _state.update { it.copy(richiestaConfermaSingola = false, eliminando = true) }
        viewModelScope.launch {
            BotApi.eliminaFoto(foto.nome, ancheOriginale)
            _state.update { s ->
                val nuovaLista = s.foto.filterNot { it.nome == foto.nome }
                // Resta sulla stessa posizione (che ora è la foto successiva),
                // oppure chiude se era l'ultima.
                val nuovoIndice = when {
                    nuovaLista.isEmpty() -> null
                    indice < nuovaLista.size -> indice
                    else -> nuovaLista.size - 1
                }
                s.copy(
                    eliminando = false,
                    foto = nuovaLista,
                    totale = (s.totale - 1).coerceAtLeast(0),
                    indiceVisualizzatore = nuovoIndice,
                )
            }
        }
    }
}
