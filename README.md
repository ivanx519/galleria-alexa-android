# Galleria Alexa

App Android companion per la skill Alexa "Limone" (repo separato
`alexa-skill` nello stesso progetto — cornice digitale foto/video su Echo
Show). Gestisce la libreria dal telefono invece che solo da voce/tocco
sullo schermo dell'Echo Show.

Richiede lo stesso backend (`server.py`) descritto nel repo dello skill —
vedi quel README per come installarlo.

## Schermate

| Schermata | Cosa fa |
|---|---|
| **Home** | Conteggio foto/video in libreria, accesso rapido alle altre sezioni |
| **Galleria foto/video** | Sfoglio a griglia per data, zoom pinch per cambiare colonne, scrubber laterale per saltare a un mese, ricerca, preferiti, selezione multipla con eliminazione |
| **Preferiti** | Stessa galleria filtrata sui preferiti, con "seleziona tutto" e rimozione in blocco |
| **Duplicati** | Foto identiche rilevate via hash percettivo |
| **Accadde oggi** | Foto/video dello stesso giorno negli anni passati |
| **Carica** | Selezione multipla da Photo Picker di sistema, upload in sequenza con progresso |
| **Impostazioni** | Durata di ogni foto nello slideshow |
| **Guida** | Istruzioni comandi vocali per la skill |

## Setup

1. Clona anche il repo `alexa-skill` e segui il suo README per avere un server funzionante
2. In `app/src/main/java/.../data/network/BotApi.kt`, imposta `BOT_URL` (l'URL HTTPS del tuo server) e `BOT_TOKEN` (deve coincidere con `API_TOKEN` del server)
3. Apri in Android Studio e builda (`./gradlew assembleDebug` per un APK di test rapido)

### Distribuzione (opzionale)

`.github/workflows/deploy.yml` builda un APK release firmato ad ogni push su
`master` (richiede i Secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS`, `KEY_PASSWORD` — genera un tuo keystore con `keytool` se non ne
hai già uno) e lo carica come artifact GitHub. C'è anche uno step opzionale
per mandarlo via bot Telegram invece di scaricarlo a mano dall'artifact —
vedi i commenti nel workflow per come attivarlo con un bot tuo.

Pensata per uso personale via sideload — non pubblicata su Play Store, ma
niente vieta di farlo se preferisci quella strada.

## Licenza

MIT — vedi [LICENSE](LICENSE).
