package com.ivanx519.galleriaalexa.data.models

/** Risultato di un upload riuscito — vedi BotApi.caricaFoto/caricaVideo. */
data class RisultatoUpload(
    val nome: String,
    val dimensioneByte: Long,
)

/** Una foto nella griglia della Galleria — "data" è già formattata
 * ("17 Settembre 2019" o "Data sconosciuta") e serve sia da didascalia sia
 * da chiave di raggruppamento: due foto consecutive con la stessa "data"
 * finiscono nello stesso gruppo (vedi GalleriaViewModel). */
data class FotoGaleria(
    val nome: String,
    val data: String,
    val preferita: Boolean = false,
)

/** Una pagina di risultati da GET /api/foto/lista?offset&limit. */
data class PaginaFoto(
    val totale: Int,
    val foto: List<FotoGaleria>,
)

/** Una voce dell'indice mesi (GET /api/foto/indice-mesi o
 * /api/video/indice-mesi — stessa forma per entrambi) — usata dallo
 * scrubber per sapere a che offset inizia un mese, senza dover scaricare
 * tutte le foto/i video per calcolarlo. */
data class IndiceMese(
    val meseAnno: String,
    val offset: Int,
)

/** Un video nella griglia della Galleria — mirror di FotoGaleria. */
data class VideoGaleria(
    val nome: String,
    val data: String,
    val preferita: Boolean = false,
)

/** Una pagina di risultati da GET /api/video/lista?offset&limit. */
data class PaginaVideo(
    val totale: Int,
    val video: List<VideoGaleria>,
)

/** Una foto trovata da GET /api/foto/accadde-oggi — "anno" è quello dello
 * scatto (non l'anno corrente), usato per raggruppare "3 anni fa" ecc. */
data class FotoAccaddeOggi(
    val nome: String,
    val anno: String,
)

/** Risultato di GET /api/foto/duplicati (ultimo giro di rileva_duplicati.py,
 * script offline). "generato" è l'epoch secondi di quando è stato calcolato,
 * null se lo script non è mai stato lanciato. */
data class RisultatoDuplicati(
    val generato: Long?,
    val gruppiDuplicati: List<List<String>>,
    val screenshot: List<String>,
)
