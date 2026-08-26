package com.ivanx519.galleriaalexa.ui.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.ivanx519.galleriaalexa.data.network.BotApi
import java.io.File

/** Scarica la foto/il video in cache e apre il menu di condivisione nativo
 * Android (WhatsApp, Telegram, ecc.) — idea 4, 24/08/2026. Un content:// non
 * può puntare a un URL remoto, serve prima un file locale: da qui il giro
 * scarica-poi-condividi invece di passare direttamente l'URL. Silenzioso se
 * il download fallisce (rete assente) — niente dialog d'errore per un'azione
 * "extra" come questa, l'utente può semplicemente riprovare. */
suspend fun condividiFile(context: Context, url: String, nome: String, mimeType: String) {
    val cartella = File(context.cacheDir, "condivisi").apply { mkdirs() }
    val destinazione = File(cartella, nome)
    val ok = BotApi.scaricaFile(url, destinazione)
    if (!ok) return
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", destinazione)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
}
