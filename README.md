# UgoCalc

**UgoCalc** è un'app Android local-first per la stima visiva di alimenti e macronutrienti tramite intelligenza artificiale, progettata per il conteggio accurato di **Carboidrati (CHO), Proteine, Grassi**, **Indice/Carico Glicemico** e simulazione dell'assorbimento glicemico.

## Caratteristiche Principali

- **Vision AI Multi-Provider & Effort Reali**: supporto nativo a Google Gemini (AI Studio & Vertex AI), OpenAI, Anthropic Claude e Amazon Bedrock, con livelli di ragionamento reali per modello (`Minimal`, `Low`, `Medium`, `High`, `XHigh`, `Max`) e note testuali contestuali nel prompt.
- **Motore Fisico-Geometrico V2 (M0–M8)**: pipeline deterministica con calibrazione scala su stoviglie reali, telemetria ottica live CameraX/Camera2 (distanza, FoV, inclinazione giroscopica a 60 fps) e apprendimento automatico del bias individuale (`docs/InferenceEngineV2_Design.md`).
- **Database Nutrizionale Italiano CREA (600+ voci)**: catalogo locale precaricato in 14 categorie con ricerca istantanea senza accenti, scanner codici a barre OpenFoodFacts, importazione tabelle personalizzate (PDF/DOCX/XLSX/immagini con OCR) e ricettario.
- **Profilo & Simulatore Glicemico**: calcolo di Indice e Carico Glicemico (`IG`/`GL`), Fat-Protein Units (`FPU`) e simulatore post-prandiale per tutti i profili (incluso modello diabete con calcolo bolo da ICR/ISF o dose manuale, farmacodinamica insulinica e bolo diviso per grassi/proteine).
- **Local-First + Sync Cloud Opzionale Zero-Cost**: funziona al 100% offline sul dispositivo (Room + DataStore cifrato per le chiavi API), con sincronizzazione e condivisione account opzionale su **Cloudflare Workers + D1** (`infra/cloudflare-free/`).
- **Aggiornamenti In-App Firmati**: controllo release su GitHub Releases (incluse pre-release `beta`/`rc`), download in-app con verifica integrità e firma digitale unificata.

## Requisiti Tecnici

- **Android**: 8.0+ (`minSdk = 26`, `targetSdk = 35` con allineamento pagine native a 16 KB per Android 15+)
- **JDK**: Java 17+
- **Stack**: Kotlin 2.0.21 · Jetpack Compose (Material 3) · Hilt · Room · CameraX · OkHttp · Kotlinx Serialization

## Build & Firma Unificata

Tutte le versioni (Debug, Release, locale e GitHub Actions) usano **la stessa chiave di firma**, così ogni aggiornamento si installa sopra il precedente senza conflitti di pacchetto.

### Sviluppo locale
1. Posiziona il keystore in `keystore/ugocalc-release.jks` e crea `keystore.properties` nella root del progetto (entrambi ignorati da Git):
   ```properties
   storeFile=keystore/ugocalc-release.jks
   storePassword=...
   keyAlias=ugocalc
   keyPassword=...
   ```
2. Esegui test, lint e build:
   ```bash
   ./gradlew testDebugUnitTest lintDebug assembleRelease
   ```
   *(Se `keystore.properties` è assente, Gradle compila comunque usando la chiave di debug locale).*

### Rilascio su GitHub Releases (Canale Beta & Stabile)
La pipeline [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml) legge il certificato persistente dai GitHub Secrets (`SIGNING_KEYSTORE_BASE64`, `SIGNING_KEY_ALIAS`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_PASSWORD`), verifica la firma con `apksigner` e pubblica automaticamente l'APK quando viene pushato un tag `v*`:
- Tag con suffisso pre-release (es. `v1.0.0-beta.1`, `v1.0.0-rc.1`) → pubblicati automaticamente come **Pre-release** su GitHub e rilevati dall'updater in-app secondo SemVer 2.0.
- Tag stabili (es. `v1.0.0`) → pubblicati come **Latest Release**.

## Struttura del Progetto

```text
UgoCalc-v2/
├── app/                          # Applicazione Android (Kotlin + Jetpack Compose)
│   ├── schemas/                  # Schemi Room esportati per verifica migrazioni
│   └── src/
│       ├── main/                 # Codice sorgente UI, Domain (V1 + V2 M0–M8) e Data
│       └── test/                 # Unit test ( pipeline V2, curva glicemica, SemVer updater, DB )
├── docs/
│   └── InferenceEngineV2_Design.md
└── infra/
    └── cloudflare-free/          # Backend serverless opzionale 0 € (Cloudflare Workers + D1)
```
