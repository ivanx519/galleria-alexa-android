package com.ivanx519.galleriaalexa.data.network

import com.ivanx519.galleriaalexa.data.models.FotoAccaddeOggi
import com.ivanx519.galleriaalexa.data.models.FotoGaleria
import com.ivanx519.galleriaalexa.data.models.IndiceMese
import com.ivanx519.galleriaalexa.data.models.PaginaFoto
import com.ivanx519.galleriaalexa.data.models.PaginaVideo
import com.ivanx519.galleriaalexa.data.models.RisultatoDuplicati
import com.ivanx519.galleriaalexa.data.models.RisultatoUpload
import com.ivanx519.galleriaalexa.data.models.VideoGaleria
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

// Stesso backend usato dalla skill Alexa "Limone" (server.py, vedi repo
// alexa-skill) — stesso URL e stesso token vanno configurati in entrambi.
// Usa HTTPS: se il tuo server non ha già un dominio con certificato, un
// servizio gratuito come nip.io (wildcard DNS che punta al tuo IP) evita
// di dover aggiungere "usesCleartextTraffic" nel manifest Android.
private const val BOT_URL = "https://YOUR-DOMAIN.example.com/foto-slideshow-api"
private const val BOT_TOKEN = "CHANGE-ME-your-own-secret-token"
private val JSON_TYPE = "application/json".toMediaType()

object BotApi {
    val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // Client dedicato per l'upload di foto/video — qui il collo di bottiglia è
    // la SCRITTURA del corpo della richiesta (il file), non la lettura della
    // risposta, quindi ad allungarsi è "writeTimeout", non "readTimeout" (a
    // differenza del pattern "clientFoto" delle app sorelle, pensato per
    // risposte lente lato server su chiamate Gemini, non per corpi pesanti
    // in upload). Un video da telefono può metterci minuti su rete lenta.
    private val clientUpload = client.newBuilder()
        .writeTimeout(10, TimeUnit.MINUTES)
        .readTimeout(2, TimeUnit.MINUTES)
        .build()

    val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun authRequest(path: String): Request.Builder =
        Request.Builder()
            .url("$BOT_URL$path")
            .addHeader("Authorization", "Bearer $BOT_TOKEN")

    /** Conteggio foto in libreria — Home. Null se la chiamata fallisce. */
    suspend fun contaFoto(): Int? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = client.newCall(authRequest("/api/foto/lista").build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            json.parseToJsonElement(raw).jsonObject["totale"]?.jsonPrimitive?.intOrNull
        }.getOrNull()
    }

    /** Conteggio video in libreria — Home. Null se la chiamata fallisce. */
    suspend fun contaVideo(): Int? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = client.newCall(authRequest("/api/video/lista").build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            json.parseToJsonElement(raw).jsonObject["totale"]?.jsonPrimitive?.intOrNull
        }.getOrNull()
    }

    /** URL della miniatura (piccola, per la griglia) — token in query string
     * come per le immagini APL della skill: AsyncImage/Coil fa una GET
     * semplice, senza poter aggiungere un header Authorization. */
    fun urlMiniatura(nome: String): String =
        "$BOT_URL/api/foto/miniatura/${URLEncoder.encode(nome, "UTF-8")}?token=$BOT_TOKEN"

    /** URL della foto a piena risoluzione — vista a schermo intero. */
    fun urlBinario(nome: String): String =
        "$BOT_URL/api/foto/binario/${URLEncoder.encode(nome, "UTF-8")}?token=$BOT_TOKEN"

    /** Pagina di foto per la griglia, in ordine cronologico (più recenti
     * prima) — schermata Galleria. Con "soloPreferiti=true" filtra alle
     * sole foto preferite (griglia "❤️ Preferiti" in Home). Null se la
     * chiamata fallisce. */
    suspend fun listaFotoPaginata(offset: Int, limit: Int, soloPreferiti: Boolean = false): PaginaFoto? = withContext(Dispatchers.IO) {
        runCatching {
            val path = "/api/foto/lista?offset=$offset&limit=$limit" + if (soloPreferiti) "&solo_preferiti=true" else ""
            val raw = client.newCall(authRequest(path).build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            val root = json.parseToJsonElement(raw).jsonObject
            val totale = root["totale"]?.jsonPrimitive?.intOrNull ?: return@withContext null
            val foto = root["foto"]?.jsonArray?.map {
                val o = it.jsonObject
                FotoGaleria(
                    nome = o["nome"]?.jsonPrimitive?.contentOrNull ?: "",
                    data = o["data"]?.jsonPrimitive?.contentOrNull ?: "Data sconosciuta",
                    preferita = o["preferita"]?.jsonPrimitive?.booleanOrNull ?: false,
                )
            } ?: emptyList()
            PaginaFoto(totale = totale, foto = foto)
        }.getOrNull()
    }

    /** Imposta/toglie il preferito su una foto — ritorna true se il server
     * l'ha confermato. */
    suspend fun impostaFotoPreferita(nome: String, preferita: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject { put("preferita", preferita) }.toString()
            val body = payload.toRequestBody(JSON_TYPE)
            val req = authRequest("/api/foto/${URLEncoder.encode(nome, "UTF-8")}/preferita").post(body).build()
            client.newCall(req).execute().use { r -> r.isSuccessful }
        }.getOrDefault(false)
    }

    /** Indice mese->posizione per lo scrubber — schermata Galleria. Poche
     * decine/centinaia di voci, si scarica una volta sola all'apertura.
     * Null se la chiamata fallisce. */
    /** Foto scattate lo stesso giorno di oggi in anni passati — indicatore
     * "📅 oggi" in Home. Lista già ordinata per anno decrescente. Null se
     * la chiamata fallisce. */
    /** Ultimo risultato di rileva_duplicati.py (script offline sul server,
     * va rilanciato a mano) — schermata "Possibili duplicati". Null se la
     * chiamata fallisce (diverso da "mai lanciato", che torna liste vuote
     * con successo). */
    suspend fun duplicati(): RisultatoDuplicati? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = client.newCall(authRequest("/api/foto/duplicati").build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            val root = json.parseToJsonElement(raw).jsonObject
            RisultatoDuplicati(
                generato = root["generato"]?.jsonPrimitive?.longOrNull,
                gruppiDuplicati = root["gruppi_duplicati"]?.jsonArray?.map { gruppo ->
                    gruppo.jsonArray.mapNotNull { it.jsonPrimitive.contentOrNull }
                } ?: emptyList(),
                screenshot = root["screenshot"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList(),
            )
        }.getOrNull()
    }

    suspend fun accaddeOggi(): List<FotoAccaddeOggi>? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = client.newCall(authRequest("/api/foto/accadde-oggi").build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            json.parseToJsonElement(raw).jsonObject["foto"]?.jsonArray?.map {
                val o = it.jsonObject
                FotoAccaddeOggi(
                    nome = o["nome"]?.jsonPrimitive?.contentOrNull ?: "",
                    anno = o["anno"]?.jsonPrimitive?.contentOrNull ?: "",
                )
            } ?: emptyList()
        }.getOrNull()
    }

    suspend fun indiceMesi(): List<IndiceMese>? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = client.newCall(authRequest("/api/foto/indice-mesi").build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            json.parseToJsonElement(raw).jsonObject["mesi"]?.jsonArray?.map {
                val o = it.jsonObject
                IndiceMese(
                    meseAnno = o["mese_anno"]?.jsonPrimitive?.contentOrNull ?: "",
                    offset = o["offset"]?.jsonPrimitive?.intOrNull ?: 0,
                )
            }
        }.getOrNull()
    }

    /** Elimina una foto — per default solo la copia servita + miniatura,
     * l'originale resta sul server (recuperabile a mano). Con
     * "ancheOriginale=true" cancella ANCHE l'originale — irreversibile.
     * Ritorna true se il server l'ha confermato. */
    suspend fun eliminaFoto(nome: String, ancheOriginale: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val path = "/api/foto/${URLEncoder.encode(nome, "UTF-8")}" +
                if (ancheOriginale) "?anche_originale=true" else ""
            val req = authRequest(path).delete().build()
            client.newCall(req).execute().use { r -> r.isSuccessful }
        }.getOrDefault(false)
    }

    // ── Video (mirror delle funzioni foto qui sopra) ──

    /** URL della miniatura video (frame estratto, sempre .jpg anche se il
     * video è .mp4 — vedi _genera_miniatura in ridimensiona_video.py). */
    fun urlMiniaturaVideo(nome: String): String {
        val nomeMiniatura = nome.substringBeforeLast('.', nome) + ".jpg"
        return "$BOT_URL/api/video/miniatura/${URLEncoder.encode(nomeMiniatura, "UTF-8")}?token=$BOT_TOKEN"
    }

    /** URL del video a piena risoluzione — vista a schermo intero. */
    fun urlBinarioVideo(nome: String): String =
        "$BOT_URL/api/video/binario/${URLEncoder.encode(nome, "UTF-8")}?token=$BOT_TOKEN"

    /** Pagina di video per la griglia, in ordine cronologico — schermata
     * Galleria Video. Con "soloPreferiti=true" filtra ai soli video
     * preferiti. Null se la chiamata fallisce. */
    suspend fun listaVideoPaginata(offset: Int, limit: Int, soloPreferiti: Boolean = false): PaginaVideo? = withContext(Dispatchers.IO) {
        runCatching {
            val path = "/api/video/lista?offset=$offset&limit=$limit" + if (soloPreferiti) "&solo_preferiti=true" else ""
            val raw = client.newCall(authRequest(path).build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            val root = json.parseToJsonElement(raw).jsonObject
            val totale = root["totale"]?.jsonPrimitive?.intOrNull ?: return@withContext null
            val video = root["video"]?.jsonArray?.map {
                val o = it.jsonObject
                VideoGaleria(
                    nome = o["nome"]?.jsonPrimitive?.contentOrNull ?: "",
                    data = o["data"]?.jsonPrimitive?.contentOrNull ?: "Data sconosciuta",
                    preferita = o["preferita"]?.jsonPrimitive?.booleanOrNull ?: false,
                )
            } ?: emptyList()
            PaginaVideo(totale = totale, video = video)
        }.getOrNull()
    }

    /** Imposta/toglie il preferito su un video — ritorna true se il server
     * l'ha confermato. */
    suspend fun impostaVideoPreferito(nome: String, preferita: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject { put("preferita", preferita) }.toString()
            val body = payload.toRequestBody(JSON_TYPE)
            val req = authRequest("/api/video/${URLEncoder.encode(nome, "UTF-8")}/preferita").post(body).build()
            client.newCall(req).execute().use { r -> r.isSuccessful }
        }.getOrDefault(false)
    }

    /** Indice mese->posizione per lo scrubber video. Null se la chiamata fallisce. */
    suspend fun indiceMesiVideo(): List<IndiceMese>? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = client.newCall(authRequest("/api/video/indice-mesi").build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            json.parseToJsonElement(raw).jsonObject["mesi"]?.jsonArray?.map {
                val o = it.jsonObject
                IndiceMese(
                    meseAnno = o["mese_anno"]?.jsonPrimitive?.contentOrNull ?: "",
                    offset = o["offset"]?.jsonPrimitive?.intOrNull ?: 0,
                )
            }
        }.getOrNull()
    }

    /** Elimina un video — per default solo la copia servita + miniatura;
     * con "ancheOriginale=true" cancella ANCHE l'originale (irreversibile). */
    suspend fun eliminaVideo(nome: String, ancheOriginale: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val path = "/api/video/${URLEncoder.encode(nome, "UTF-8")}" +
                if (ancheOriginale) "?anche_originale=true" else ""
            val req = authRequest(path).delete().build()
            client.newCall(req).execute().use { r -> r.isSuccessful }
        }.getOrDefault(false)
    }

    /** Scarica un file (foto/video, URL già con token in query) in
     * "destinazione" — per la condivisione (idea 4, 24/08/2026): il menu di
     * condivisione nativo Android vuole un file locale, non un URL remoto.
     * Nessun header di autenticazione qui: gli URL binario/miniatura usano
     * già il token in query string (stesso schema di AsyncImage/Coil). */
    suspend fun scaricaFile(url: String, destinazione: File): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@withContext false
                val corpo = r.body ?: return@withContext false
                destinazione.outputStream().use { out -> corpo.byteStream().copyTo(out) }
            }
            true
        }.getOrDefault(false)
    }

    /** Durata attuale del timer (secondi) — schermata Impostazioni. */
    suspend fun leggiDurata(): Int? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = client.newCall(authRequest("/api/impostazioni").build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            json.parseToJsonElement(raw).jsonObject["durata_secondi"]?.jsonPrimitive?.intOrNull
        }.getOrNull()
    }

    /** Cambia la durata del timer (secondi) — ritorna true se il server l'ha accettata. */
    suspend fun impostaDurata(secondi: Int): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            // JsonElement.toString() produce già JSON valido e compatto, non serve
            // encodeToString con un serializer esplicito per un oggetto così semplice.
            val payload = buildJsonObject { put("durata_secondi", secondi) }.toString()
            val body = payload.toRequestBody(JSON_TYPE)
            client.newCall(authRequest("/api/impostazioni").post(body).build()).execute().use { r ->
                r.isSuccessful
            }
        }.getOrDefault(false)
    }

    /** Se attivo, le foto/video di "accadde oggi" (anni passati) si vedono
     * per prime aprendo la galleria su Alexa (25/08/2026, mai a voce) —
     * schermata Impostazioni. Default false lato server se non ancora
     * impostato. */
    suspend fun leggiAccaddeOggiSchermo(): Boolean? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = client.newCall(authRequest("/api/impostazioni").build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                r.body?.string() ?: return@withContext null
            }
            json.parseToJsonElement(raw).jsonObject["accadde_oggi_schermo"]?.jsonPrimitive?.booleanOrNull
        }.getOrNull()
    }

    /** Accende/spegne l'anteposizione — stesso principio di impostaDurata:
     * il server unisce questo campo a quelli già salvati, non li sovrascrive. */
    suspend fun impostaAccaddeOggiSchermo(attivo: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject { put("accadde_oggi_schermo", attivo) }.toString()
            val body = payload.toRequestBody(JSON_TYPE)
            client.newCall(authRequest("/api/impostazioni").post(body).build()).execute().use { r ->
                r.isSuccessful
            }
        }.getOrDefault(false)
    }

    /** Carica una foto sul server — schermata Carica. Null se fallisce. */
    suspend fun caricaFoto(file: File, nomeOriginale: String): RisultatoUpload? =
        carica("/api/foto/upload", file, nomeOriginale)

    /** Carica un video sul server — schermata Carica. Null se fallisce. */
    suspend fun caricaVideo(file: File, nomeOriginale: String): RisultatoUpload? =
        carica("/api/video/upload", file, nomeOriginale)

    private suspend fun carica(path: String, file: File, nomeOriginale: String): RisultatoUpload? =
        withContext(Dispatchers.IO) {
            runCatching {
                val estensione = nomeOriginale.substringAfterLast('.', "").lowercase()
                val mediaType = when (estensione) {
                    "jpg", "jpeg" -> "image/jpeg"
                    "png" -> "image/png"
                    "heic" -> "image/heic"
                    "webp" -> "image/webp"
                    "mp4" -> "video/mp4"
                    "mov" -> "video/quicktime"
                    else -> "application/octet-stream"
                }.toMediaTypeOrNull()

                // RequestBody dal File su disco (mai un ByteArray caricato tutto in
                // RAM) — il chiamante deve aver già copiato il contenuto dell'URI del
                // Photo Picker in un file temporaneo, vedi commento su questo punto
                // nel piano dell'app (le URI del picker sono temporanee/revocabili).
                val corpo = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", nomeOriginale, file.asRequestBody(mediaType))
                    .build()

                val raw = clientUpload.newCall(
                    authRequest(path).post(corpo).build()
                ).execute().use { r ->
                    if (!r.isSuccessful) return@withContext null
                    r.body?.string() ?: return@withContext null
                }
                val root = json.parseToJsonElement(raw).jsonObject
                val nome = root["nome"]?.jsonPrimitive?.contentOrNull ?: return@withContext null
                val dimensione = root["dimensione_byte"]?.jsonPrimitive?.longOrNull ?: 0L
                RisultatoUpload(nome = nome, dimensioneByte = dimensione)
            }.getOrNull()
        }
}
