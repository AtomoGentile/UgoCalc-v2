package com.ugocalc.app.domain.model

/**
 * Versioni dei moduli interni del motore V2 (piano V2 §15).
 */
@androidx.compose.runtime.Immutable
data class ModuleVersions(
    @androidx.annotation.Keep val inferenceEngine: String? = null,
    @androidx.annotation.Keep val perceptionPrompt: String? = null,
    @androidx.annotation.Keep val physicalData: String? = null,
    @androidx.annotation.Keep val biasCalculator: String? = null,
    @androidx.annotation.Keep val ambiguityResolver: String? = null,
    @androidx.annotation.Keep val matchStep: String? = null,
)

/**
 * Una voce del changelog in-app.
 */
@androidx.compose.runtime.Immutable
data class ChangelogEntry(
    val version: String,
    val highlights: List<String>,
    val moduleVersions: ModuleVersions? = null,
    val categories: List<String> = emptyList(),
)

/**
 * Storico degli aggiornamenti pubblicati (changelog in-app): più recente per prima.
 * Numerazione ripartita dal ciclo `1.0.0-beta.*`.
 */
object Changelog {
    val ENTRIES = listOf(
        ChangelogEntry(
            version = "1.0.0-beta.11",
            categories = listOf("Stima Porzioni", "Abbinamento Database"),
            highlights = listOf(
                "Stime volumetriche molto più realistiche per ciotole, piatti fondi e porzioni abbondanti: rimosso l'ancoraggio a porzioni standard (70–120 g), introdotto calcolo scala/profondità in V1 e V2, aggiunti tutti i formati di pasta italiani (inclusi i sedanini) e corretto il fallback da 200 cm³ sui piatti composti distesi.",
                "Abbinamento al database alimentare (corrispondenze) completamente rivisto: riconoscimento semantico dei formati di pasta, salse, oli e sinonimi italiani anche su tabelle da 600+ voci, selezione equa dei candidati per pasto multi-alimento, coerenza peso crudo/cotto e blocco dei falsi abbinamenti per assonanza (es. Sedanini ≠ Sedano).",
                "Ricerca manuale nel database e ri-abbinamento dopo modifica ora riconoscono direttamente anche formati e sinonimi comuni come sedanini, maccheroni, croissant e olio EVO.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.6.0",
                perceptionPrompt = "1.4.0",
                physicalData = "1.4.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.1",
                matchStep = "1.3.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.10",
            categories = listOf("Fix Effort"),
            highlights = listOf(
                "Corretta l'incoerenza dell'Effort: lo slider in Home, il selettore modelli e le impostazioni mostrano ora l'effort realmente usato dalla percezione foto, e muovere lo slider sostituisce l'override impostato in \"Modello & effort per passaggio\".",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.5.1",
                perceptionPrompt = "1.3.0",
                physicalData = "1.3.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.1",
                matchStep = "1.2.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.9",
            categories = listOf("Animazioni & Fluidità", "Menù Risultato", "Scelta Modelli"),
            highlights = listOf(
                "Fluidità 60–120fps senza ricomposizioni per frame su bottom bar, switch, controlli segmentati, slider Effort e cambio tema Casa ↔ Ristorante / Chiaro ↔ Scuro, con transizioni tra sezioni più snelle e scattanti.",
                "Home e schermate principali più chiare: barra rapida dedicata con logo modello, indicatori Effort e Nota AI sotto Scansiona piatto, totale CHO giornaliero nelle intestazioni di Cronologia e Dettaglio pasto ridisegnato con hero card moderna.",
                "Menù di risultato ripensato: nome piatto inline compatto, barra inferiore con + Alimento e Fatto, modifica porzione al tocco diretto sui grammi con chip rapidi e selezione modello a pillola nei risultati visione.",
                "Scelta modelli e \"Modello & effort per passaggio\" completamente ridisegnate: foglio modale con ricerca e filtri brand al posto del menu a tendina, badge Consigliato/Veloce/Preciso, pillole effort reali per modello e ripristino in 1 tocco.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.5.1",
                perceptionPrompt = "1.3.0",
                physicalData = "1.3.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.1",
                matchStep = "1.2.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.8",
            categories = listOf("Costi & Velocità AI", "Modello per passaggio"),
            highlights = listOf(
                "Nuove impostazioni \"Modello & effort per passaggio\": scegli modello ed effort in modo indipendente per percezione foto, arbitrato, matching tabelle, normalizzazione e ricerca online.",
                "Matching tabelle e normalizzazione non ereditano più l'effort alto del selettore globale: di default sono limitati a Low (meno token di ragionamento, meno costi e risposte più rapide). Puoi comunque alzarli dalle nuove impostazioni.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.5.1",
                perceptionPrompt = "1.3.0",
                physicalData = "1.3.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.1",
                matchStep = "1.2.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.7",
            categories = listOf("Animazioni iOS/OriginOS", "Switch & Dialoghi", "Fix Modelli"),
            highlights = listOf(
                "Transizioni di navigazione completamente ridisegnate in stile iOS / ColorOS / OriginOS: push e pop edge-to-edge solidi con parallasse di profondità (scale 0.92 + dim morbido), fogli modali pieni dal basso per Fotocamera/Barcode/Account e glide direzionale simmetrico tra tutti i tab.",
                "Nuovo UgoSwitch liquido stile iOS/Aquamorphic (cursore con molla GPU, stretch orizzontale durante la corsa e feedback aptico) e nuovo UgoModalDialog elastico al posto di tutti gli switch e i dialoghi standard Android dell'app.",
                "Risolto il selettore \"Modelli per Analizza\": ora si apre in un foglio a tutta larghezza con contatore animato, nomi completi mai tagliati, badge nella riga secondaria e cerchietti di selezione sempre ben visibili.",
                "Risposta tattile più viva su tutta l'interfaccia: pillola bottom bar e controlli segmentati più elastici, cascata fluidReveal visibile all'ingresso di ogni schermata e barre macro della Home con riempimento sfalsato.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.5.1",
                perceptionPrompt = "1.3.0",
                physicalData = "1.3.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.1",
                matchStep = "1.2.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.6",
            categories = listOf("Animazioni Fluide", "Zero Lag", "UI & Grafici"),
            highlights = listOf(
                "Nuovo motore fisico unificato UgoMotion ispirato a iOS, ColorOS e OriginOS: molle smorzate e curve morbide interamente in GPU (graphicsLayer/Canvas) senza relayout per frame.",
                "Navigazione fluida su tutta l'app: scorrimento direzionale tra i tab, parallasse e profondità sui dettagli, bottom bar con pillola elastica e cambio tema Casa ↔ Ristorante / Chiaro ↔ Scuro animato.",
                "Nuovi controlli segmentati liquidi, pressione tattile elastica su card/pulsanti/chip, accordion con rotazione fluida, dialoghi animati e riordino elastico su liste, ricette, preferiti e tabelle.",
                "Grafici e curve glicemiche animati a 60–120fps direttamente in Canvas (barre a onda, linea e curva glicemica, grafico a torta, anello macro e contatori fluidi) più anteprima zoom foto senza riavvio della fotocamera.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.5.1",
                perceptionPrompt = "1.3.0",
                physicalData = "1.3.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.1",
                matchStep = "1.2.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.5",
            categories = listOf("Affidabilità AI", "Anti-Salasso", "Background & Costi"),
            highlights = listOf(
                "Stop ad addebiti multipli a vuoto: mai più retry automatici su read timeout, connessioni interrotte a metà risposta o HTTP 504, e nessuno spreco da doppi fallback V2 → V1 o Shadow su errori di rete.",
                "Timeout esteso a 6 minuti con keepalive HTTP/2 per i modelli reasoning più lenti (Gemini 4 Neon, Helium, Opus, GPT-5 Pro) e nuovo Foreground Service per mantenere attivi rete e DNS anche in background o a schermo spento.",
                "Nuovo pulsante Annulla analisi con cronometro trascorso durante il caricamento (chiude subito le richieste HTTP in corso).",
                "Analisi più rapide ed economiche di default (foto max 1024px, Effort predefinito su Low) e dashboard costi basata sui token reali restituiti dalle API, inclusi i token di thinking.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.5.1",
                perceptionPrompt = "1.3.0",
                physicalData = "1.3.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.1",
                matchStep = "1.2.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.4",
            categories = listOf("Redesign UI", "Home Bento", "Chiaro & Scuro"),
            highlights = listOf(
                "Nuovo design pulito ispirato a Cal AI, Lifesum e Apple Health: canvas alabastro/slate profondo, card bianco puro elevate senza doppi bordi, smeraldo vivido e cifre tabulari ferme.",
                "Home senza doppia barra inferiore: header Oggi + data, hero card CHO con anello e 3 barre macro, CTA Scansiona piatto con cambio modello inline, card Manuale/Barcode e Ultimi pasti raggruppati.",
                "Schermata Risultato snellita senza grafico/pillole duplicate e nuovo stepper compatto a pillola (− / g / +) su ogni alimento.",
                "Cronologia con controlli grafico unificati su una riga segmentata (7g | 30g | Tutto · Barre | Linea), pasti raggruppati per giorno e bottom bar più snella.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.5.0",
                perceptionPrompt = "1.3.0",
                physicalData = "1.3.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.1",
                matchStep = "1.2.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.3",
            categories = listOf("UI Pulita", "Misurazioni", "Curva & Search"),
            highlights = listOf(
                "Interfaccia più leggera e funzionale: top bar essenziale in Home, dock compatto a 1 tocco (Foto AI, Manuale, Barcode) con nota espandibile, etichette nella bottom bar e riepiloghi macro su una riga.",
                "Misurazioni più precise: nuovo riconoscimento automatico base cotta/cruda per evitare doppie conversioni di resa su pasta, riso, carne e pesce; aggiornate densità e porzioni comuni (patatine, pizza, ravioli, gnocchi).",
                "Curva glicemica più stabile: bolo esteso distribuito con onda graduale a 120 min, tempi PK/PD ricalibrati, fascia traslucida di variabilità (±14%/±22%) e controlli secondari collassabili.",
                "Ground search riparato e multi-provider: selezione automatica dei modelli compatibili (Gemini, Vertex AI, Anthropic, OpenAI), fallback a OpenFoodFacts, citazioni web arricchite e parsing resiliente ai riferimenti [1].",
                "Controllo automatico della chiave di firma APK esteso anche a main oltre ai tag di release.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.5.0",
                perceptionPrompt = "1.3.0",
                physicalData = "1.3.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.1",
                matchStep = "1.2.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.2",
            categories = listOf("Curva Glicemica", "Insulina & FPU", "Tutti i Profili"),
            highlights = listOf(
                "Curva glicemica visibile di default per tutti i profili (Standard, Sensibilità moderata e Diabete) in Risultato, Cronologia e Timeline giornaliera.",
                "Nuovo modello diabetico 0–6h con farmacodinamica insulinica (Ultra-rapida, Rapida, Regolare), calcolo automatico del bolo da rapporto CHO/insulina (ICR) e ISF, o inserimento manuale delle unità (anche 0 U).",
                "Gestione completa di grassi e proteine (FPU): svuotamento gastrico rallentato, onda tardiva a 2–6 ore, bolo diviso/esteso (+2h) e segnalazione automatica del rischio ipoglicemia (< 70 mg/dL).",
                "Modello ricalibrato anche per profili non diabetici con risposta insulinica endogena saturabile per picchi post-prandiali realistici.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.4.0",
                perceptionPrompt = "1.3.0",
                physicalData = "1.2.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.0",
                matchStep = "1.1.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.1",
            categories = listOf("Ciclo Beta 1.0", "Firma Unificata", "Pulizia & Ottimizzazione"),
            highlights = listOf(
                "Nuovo ciclo di versioni 1.0 Beta: numerazione ripartita da 1.0.0-beta.1 con pieno supporto SemVer alle pre-release (beta/rc) nell'updater in-app.",
                "Firma digitale unificata: tutte le build e le release GitHub sono ora firmate con lo stesso certificato persistente, consentendo aggiornamenti diretti in-app senza conflitti di pacchetto.",
                "Pulizia profonda del codice e dell'APK: rimossi moduli legacy inutilizzati, permessi superflui (SYSTEM_ALERT_WINDOW) e dipendenze ridondanti per un pacchetto più snello e veloce.",
                "Esperienza completa UgoCalc: analisi Vision AI multi-provider con effort reali, CameraX Studio con telemetria ottica, database italiano CREA 600+ alimenti, profilo glicemico personalizzabile e backup/sync opzionale su Cloudflare.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.4.0",
                perceptionPrompt = "1.3.0",
                physicalData = "1.2.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.0",
                matchStep = "1.1.0",
            ),
        ),
    )
}
