# Changelog

Tutte le modifiche rilevanti di **UgoCalc** a partire dal nuovo ciclo **1.0 Beta** sono documentate in questo file.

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
