# Changelog

Tutte le modifiche rilevanti di **UgoCalc** a partire dal nuovo ciclo **1.0 Beta** sono documentate in questo file.

## [1.0.0-beta.11] - 2026-12-29

### Fixed & Improved
- **Stima porzioni più accurata (ciotole, piatti fondi e formati pasta)**:
  - Nuovo protocollo volumetrico in V1 (`VISION_PROMPT`) con ancoraggio scala da posate/bicchieri/telemetria, calcolo della profondità reale di ciotole e piatti fondi, regola anti-ancoraggio (basta appiattire porzioni abbondanti su 70–90 g), gestione foto da galleria in qualsiasi ordine e separazione pulita pasta/condimento.
  - Motore V2 potenziato: rimosso l'ancoraggio hardcoded `70–120 g crudo` da `PerceptionPrompt`, aggiunti tutti i formati di pasta italiani (`sedanini`, `tortiglioni`, `bucatini`, `paccheri`, `orecchiette`, ecc.) a densità/rese/strategie, risolto il bug di `PhysicsEngine.composite()` che ripiegava su un blocco da 200 cm³ per piatti composti distesi, e preservate le misure confermate dall'arbitrato M5 (con `profilo_cumulo` e `capacita_contenitore_ml`).
- **Abbinamento al database alimentare (corrispondenze) molto più affidabile**:
  - Nuova tassonomia culinaria italiana (`ItalianFoodTaxonomy`) per espandere formati di pasta (`sedanini`, `maccheroni`, `penne`, `rigatoni`, ecc.), salse, oli (`olio EVO`), forno (`croissant`, `pane casereccio`), formaggi, carni/pesce e bevande verso le voci canoniche CREA.
  - Selezione candidati semantica + categoria con quota equa in round-robin per pasto multi-alimento (fino a 140 candidati), invio esplicito di `base_peso` (`crudo` vs `cotto_o_pronto`), allineamento automatico `(cotta)` → `(cruda)` per pesi a crudo e guardia anti-allucinazione tra categorie incompatibili (es. `Sedanini` ≠ `Sedano`).
  - Supporto alias italiani esteso anche alla ricerca manuale del database e al ri-abbinamento automatico dopo modifica.

## [1.0.0-beta.10] - 2026-12-26

### Fixed
- **Coerenza Effort**: lo slider in Home e le impostazioni mostrano l'effort effettivo della percezione; muovere lo slider sostituisce l'override per passaggio.

## [1.0.0-beta.9] - 2026-12-26

### Added & Changed
- **Animazioni e fluidità GPU a zero ricomposizioni**: lettura degli stati animati spostata dentro `graphicsLayer`/`Canvas` per `UgoSwitch`, `UgoSegmentedControl`, `UgoBottomNavigationBar`, `TactilePillEffortSlider`, `EffortDotsIndicator`, `springPressScale` e `LoadingOverlay`; `LocalUgoSemanticColors` passato a `compositionLocalOf` per eliminare i rallentamenti nei cambi *Casa ↔ Ristorante* e *Chiaro ↔ Scuro*; transizioni tab/dettaglio più rapide e `SplashScreen` allineato alla palette attuale.
- **Sezioni e schermate unificate**: nuova barra rapida **Modello + Effort + Nota AI** subito sotto *Scansiona piatto* in Home, riepilogo CHO giornaliero sulle intestazioni di Cronologia, restyling completo di *Dettaglio pasto* con hero card moderna (`MacroProgressRing` + `MacroProgressBarRow`), icone/tinte semantiche in Impostazioni e allineamento spaziatura in *Alimenti*.
- **Menù di risultato migliorato**: titolo piatto inline compatto in `FinalResultScreen`, barra inferiore a doppia azione (`+ Alimento` + `Fatto`), modifica diretta toccando i grammi con chip di porzione rapida anche nel dialogo di modifica, `ModalBottomSheet` arrotondati e pillola selezione modello al posto del `RadioButton` in `VisionResultsScreen`.
- **Scelta modelli e passaggi AI ridisegnata**: restyling completo di *Modello & effort per passaggio* (banner riepilogativo con *Ripristina*, foglio modale dedicato con ricerca e filtri brand, pillole effort adattate al modello) e potenziamento di `ModelEffortBottomSheet` e picker completi con badge tier, conteggi brand e barra di ricerca editoriale.

## [1.0.0-beta.8] - 2026-12-25

### Added & Changed
- **Modello & effort per passaggio**: nuova schermata in Impostazioni per scegliere modello ed effort di percezione, arbitrato (M5), matching (M6), normalizzazione e ricerca online.
- **Meno costi e più velocità**: matching e normalizzazione tabelle sono limitati di default a effort Low invece di ereditare l'effort globale (override disponibile).

## [1.0.0-beta.5] - 2026-12-23

### Fixed & Improved
- **Protezione anti-salasso e timeout AI per modelli reasoning (Gemini 4 Neon, Gemini Helium, Opus, GPT-5 Pro)**:
  - Client HTTP dedicato all'inferenza AI (`@Named("ai_inference")`) con `readTimeout` portato da 90s a **6 minuti (360s)**, `writeTimeout` 120s, keepalive HTTP/2 (`pingInterval(20s)`) e `retryOnConnectionFailure(false)`.
  - **Mai più retry automatici sui timeout o connessioni interrotte a metà risposta** (incluso HTTP 504): i retry automatici restano attivi solo su errori pre-richiesta a costo 0€ (`ConnectException`, connect timeout, max 1 retry su DNS), HTTP 429/500/502/503 e max 1 retry su JSON malformato.
  - **Stop ai doppi fallback V2 → V1 e Shadow V2**: su errori di rete/timeout/HTTP la V2 non rilancia più silenziosamente V1 sugli stessi modelli e la Shadow V2 parte solo sui modelli riusciti.
- **Connessione stabile in background (`AnalysisForegroundService`)**:
  - Nuovo Foreground Service (`dataSync`) attivo per la sola durata dell'analisi fotografica e del calcolo CHO, così Android/Samsung non sospendono più rete e DNS (`Unable to resolve host`) quando si cambia app o si spegne lo schermo.
- **Controllo e velocità durante l'analisi**:
  - Nuovo pulsante **Annulla analisi / Annulla calcolo** con cronometro trascorso in `LoadingOverlay` e chiusura immediata dei socket OkHttp in volo (`Call.awaitExecute`).
  - Ridimensionamento foto AI ottimizzato a max `1024px` / `1,2 MB` ed Effort di default su `LOW` per risposte più rapide ed economiche.
- **Tracciamento costi reale dai token API**:
  - Lettura diretta di `usageMetadata` Gemini/Vertex (incluso `thoughtsTokenCount`), `usage` OpenAI (senza doppio conteggio di `reasoning_tokens`) e Anthropic, con listino aggiornato anche per Gemini 3/4/Helium, Claude 4.x e GPT-5/o3.

## [1.0.0-beta.4] - 2026-12-23

### Added & Changed
- **Redesign UI moderno (ispirato a Cal AI, Lifesum, MacroFactor e Apple Health)**:
  - Nuova palette ad alto contrasto: canvas alabastro (`#F4F6F8`) / slate profondo (`#0B0F14`) con card bianco puro elevate (`#FFFFFF` / `#141A22`), smeraldo più vivido (`#059669`), variante *Ristorante* porcellana/burgundy (`#BE123C`) e cifre tabulari (`tnum`).
  - Eliminati i doppi riquadri bordati in `EditorialCanvasShell` e `EditorialDetailScaffold`; `UgoCard` riprogettata con angoli ampi (`22.dp`), hairline `0.5.dp` e ombra soffusa.
  - Home bento senza doppia barra flottante inferiore: header `Oggi` + data, hero card unificata (numero CHO + anello + 3 barre `MacroProgressBarRow`), CTA smeraldo **Scansiona piatto** con cambio modello inline, card affiancate **Manuale** / **Barcode**, toggle **Nota AI** espandibile al tocco e **Ultimi pasti** raggruppati in una card elevata.
  - Risultato finale più pulito senza grafico/pillole duplicate e nuovo stepper a pillola **`−  g  +`** per correggere le porzioni.
  - Cronologia con controlli grafico unificati in un'unica barra segmentata (`7g | 30g | Tutto` + `Barre | Linea`), pasti raggruppati per giorno e bottom pill più snella (`60.dp`).

## [1.0.0-beta.3] - 2026-12-22

### Added & Changed
- **Interfaccia più pulita e funzionale**:
  - Home ridisegnata con top bar essenziale (wordmark + pillola singola `Casa`/`Ristorante` + ricerca), dock inferiore compatto a 1 tocco (**Foto AI**, **Manuale**, **Barcode**) e nota AI espandibile solo al bisogno.
  - Barra di navigazione inferiore con etichette testuali leggibili e riepiloghi macro compatti (`CompactMacroSummaryRow`) in Home, Cronologia e Risultato Finale con azione inline *Cambia*.
- **Misurazioni più accurate**:
  - Nuovo `CookingBasisResolver` per distinguere automaticamente voci di tabella cotte vs crude/secche (priorità ai marcatori espliciti `(cotta)`/`(cruda)`), evitando doppie conversioni di resa su pasta/riso e carne/pesce cotti.
  - Aggiornati densità, pesi unitari e `cookingYields` in `PhysicalData` (patatine, pizza, ravioli/tortellini, gnocchi, porzioni comuni); propagato `proteinePer100g` nel matching e bloccate sovrascritture su voci ad alta confidenza.
- **Curva glicemica più affidabile**:
  - Cutoff non diabetico esteso a 480 min, bolo esteso distribuito con onda graduale a 5 step su 120 min e costanti PK/PD ricalibrate per eliminare cali artificiali.
  - Banda traslucida di variabilità (`±14%` IG noto, `±22%` stimato) e controlli secondari collassati di default.
- **Ground search multi-provider funzionante**:
  - Ranking intelligente dei modelli compatibili (`GEMINI` → `VERTEX_AI` → `ANTHROPIC` → `OPENAI_API`), supporto ricerca web su Vertex AI (`googleSearch`) e OpenAI Responses API (`web_search`), fallback `google_search_retrieval` per Gemini 1.5 e arricchimento automatico delle fonti reali (`groundingMetadata` / `url_citation`).
  - Parser JSON resiliente alle citazioni inline (es. `[1]`), deserializzazione tollerante di `OnlineResearchReliability` e fallback automatico a OpenFoodFacts.
- **Verifica firma APK rafforzata**: CI verifica obbligatoriamente la presenza del keystore persistente e lo SHA-256 del certificato anche su `main` oltre che sui tag `v*`.

## [1.0.0-beta.2] - 2026-12-08

### Added & Changed
- **Curva glicemica visibile per tutti e ricalibrata**: abilitata di default su Risultato, Dettaglio Cronologia e Timeline giornaliera per tutti i profili (incluso Diabete).
- **Modello insulinico avanzato per Diabete (0–6h)**:
  - Farmacodinamica esponenziale Loop/OpenAPS per insulina **Ultra-rapida** (Fiasp/Lyumjev), **Rapida** (NovoRapid/Humalog/Apidra) e **Regolare**.
  - Calcolo automatico del bolo da **rapporto CHO/insulina (ICR)** e **fattore di sensibilità (ISF)** con supporto a correzione pre-pasto, copertura **grassi/proteine (FPU)** e **bolo diviso/esteso (+2h)** per pasti ricchi come la pizza.
  - Controllo inline sul singolo pasto per modificare o inserire manualmente le unità di insulina (anche `0 U` senza bolo) e rilevazione del **rischio ipoglicemia (< 70 mg/dL)**.
- **Calibrazione fisiologica per profili non diabetici (`Standard` e `Sensibilità moderata`)**: risposta pancreatica endogena saturabile e coda FPU calibrata per picchi realistici su tutti i pasti.

## [1.0.0-beta.1] - 2026-11-29

### Added & Changed
- **Nuovo ciclo di rilascio `1.0.0-beta.1` (`versionCode = 1`)**: numerazione ripartita da zero sul canale beta verso la `1.0.0`, con parser SemVer 2.0 completo (`AppVersion`) per aggiornamenti in-app tra versioni `beta`, `rc` e stabili su GitHub Releases.
- **Firma APK unificata e persistente**: configurato certificato di firma unico tra CI (GitHub Actions Secrets) e build locali (`keystore.properties`), pubblicando direttamente APK Release firmati e ottimizzati con R8 così ogni aggiornamento futuro si installa sopra il precedente senza conflitti di firma.
- **Pulizia profonda del repository e dell'APK**:
  - Rimossi oltre 3.000 file residui (`lambda/node_modules`, vecchio stack AWS CloudFormation/Lambda, cartelle orfane e log obsoleti).
  - Rimossi file, schermate, service, risorse XML e dipendenze non utilizzate (incluso il permesso speciale `SYSTEM_ALERT_WINDOW`), unificando il controllo aggiornamenti in `AppUpdateRepository`.
