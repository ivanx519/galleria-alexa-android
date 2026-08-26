# Galleria Alexa

Android companion app for the Alexa skill "Galleria Alexa" — see the
[galleria-alexa-echo-show](https://github.com/ivanx519/galleria-alexa-echo-show)
repo for the actual skill (digital photo/video frame on Echo Show). Manages
the library from your phone instead of only by voice/touch on the Echo Show
screen.

> The skill's repo has a note on why you invoke it by saying "open Limone"
> instead of "open Gallery" — a name chosen on purpose to avoid Alexa
> confusing the invocation with other skills.

Requires the same backend (`server.py`) described in the skill's repo — see
that README for how to install it.

## Screens

| Screen | What it does |
|---|---|
| **Home** | Photo/video count in the library, quick access to the other sections |
| **Photo/video gallery** | Grid browsing by date, pinch zoom to change columns, side scrubber to jump to a month, search, favorites, multi-select with deletion |
| **Favorites** | Same gallery filtered to favorites, with "select all" and bulk removal |
| **Duplicates** | Identical photos detected via perceptual hash |
| **On this day** | Photos/videos from the same day in past years |
| **Upload** | Multi-select from the system Photo Picker, sequential upload with progress |
| **Settings** | Duration of each photo in the slideshow |
| **Guide** | Voice command instructions for the skill |

## Setup

1. Also clone [galleria-alexa-echo-show](https://github.com/ivanx519/galleria-alexa-echo-show) and follow its README to get a working server
2. In `app/src/main/java/.../data/network/BotApi.kt`, set `BOT_URL` (your server's HTTPS URL) and `BOT_TOKEN` (must match the server's `API_TOKEN`)
3. Open in Android Studio and build (`./gradlew assembleDebug` for a quick test APK)

### Distribution (optional)

`.github/workflows/deploy.yml` builds a signed release APK on every push to
`master` (requires the Secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS`, `KEY_PASSWORD` — generate your own keystore with `keytool` if
you don't already have one) and uploads it as a GitHub artifact. There's
also an optional step to send it via a Telegram bot instead of downloading
it manually from the artifact — see the comments in the workflow for how to
enable it with your own bot.

Meant for personal use via sideloading — not published on the Play Store,
but nothing stops you from doing so if you prefer that route.

## License

MIT — see [LICENSE](LICENSE).
