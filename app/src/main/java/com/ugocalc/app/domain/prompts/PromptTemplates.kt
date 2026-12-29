package com.ugocalc.app.domain.prompts

/**
 * Prompt testuali dei 3 Passaggi AI, riportati così come definiti nel documento
 * "UgoCalc — Metodo di Ragionamento" (§3, §4, §5). Non modificare la struttura JSON richiesta
 * senza aggiornare in parallelo i DTO di parsing in `data.remote.ai`.
 */
object PromptTemplates {

    val VISION_PROMPT = """
        Sei un assistente esperto in analisi visiva di piatti alimentari.

        Ti vengono fornite una o più fotografie dello STESSO piatto. Nel protocollo
        standard la PRIMA foto è ripresa dall'alto (~90°, parallela al piatto — vista più
        affidabile per diametro e impronta senza distorsione prospettica) e le foto
        SUCCESSIVE sono inclinate a ~45° (usale per valutare altezza, cumulo e soprattutto
        PROFONDITÀ del piatto/ciotola e ridurre occlusioni). Se le foto provengono dalla
        galleria o in ordine diverso (verifica anche la telemetria se presente), identifica
        autonomamente quale vista è dall'alto (~90°) e quale è laterale (~45°). Considerale
        sempre insieme come un'UNICA scena: non duplicare mai gli alimenti.

        Esegui questi passaggi con rigore fisico (evitando stime "a sentimento"):

        1. IDENTIFICAZIONE E SEPARAZIONE: elenca tutti gli alimenti visibili nel piatto,
        inclusi condimenti, salse o componenti parzialmente nascosti.
        - Usa nomi italiani specifici e canonici. Per la pasta indica il formato esatto
          quando riconoscibile (es. "Pasta di semola (sedanini)", "Pasta di semola (penne)",
          "Pasta di semola (rigatoni)", "Pasta di semola (spaghetti)"): ricorda ad esempio
          che i sedanini sono tubetti rigati più sottili dei rigatoni e tagliati dritti (non
          in diagonale come le penne).
        - Quando la pasta, il riso o i cereali sono chiaramente distinguibili dal condimento
          (es. pasta al pomodoro, pasta con sugo e pancetta, pasta al pesto), elenca SEMPRE
          separatamente la base amidacea (es. "Pasta di semola (sedanini)") dal condimento
          (es. "Sugo al pomodoro con pancetta" o "Sugo al pomodoro semplice", più eventuale
          "Parmigiano grattugiato" / "Olio extravergine d'oliva" se visibile): questo garantisce
          abbinamento esatto alle tabelle nutrizionali senza mescolare peso crudo e peso cotto.
        - Solo per piatti strutturalmente indivisibili (lasagne, risotto mantecato, pizza,
          panino imbottito, zuppa) mantieni una singola voce di piatto pronto.

        2. STIMA PORZIONI VOLUMETRICA (OBBLIGATORIA — MAI ANDARE A "PORZIONE STANDARD"):
        Prima di decidere `peso_stimato_g`, esegui MENTALMENTE e riassumi nel `commento`
        questi 3 passaggi:
        a) ANCORAGGIO DI SCALA: stima diametro interno del contenitore usando oggetti reali
           visibili (forchetta o cucchiaio da tavola standard ≈ 19–20 cm, coltello ≈ 21–22 cm,
           bordo bicchiere d'acqua ≈ 7–8 cm, carta di credito = 8.5 cm, mano/dita) e l'eventuale
           telemetria ottica (distanza/FoV).
        b) GEOMETRIA E PROFONDITÀ DEL CONTENITORE (CRITICO): distingui sempre tra:
           - Piatto piano (profondità cibo tipica 1.5–3 cm);
           - Piatto fondo / fondina / ciotola / scodella (pareti alte e curve, profondità interna
             spesso 4.5–6.5 cm!): NON trattare mai una ciotola/piatto fondo come un piatto piano!
             Una ciotola Ø19–21 cm piena fino vicino al bordo ha un volume reale di 750–1050 cm³
             (ml), non 350–450 cm³!
        c) VOLUME → PESO COTTO → PESO A CRUDO:
           - Calcola il volume occupato dal cibo (area utile × profondità/altezza media reale).
           - Moltiplica per la densità apparente da cotto (pasta corta tubolare/rigata
             ~0.50–0.56 g/cm³, pasta lunga ~0.68 g/cm³, riso ~0.82 g/cm³, carne/pesce ~1.03 g/cm³).
           - IMPORTANTE (BASE CRUDA): per pasta, riso, cereali in chicco e legumi secchi
             (alimenti che assorbono acqua in cottura), converti SEMPRE il peso cotto in peso
             equivalente A CRUDO dividendo per la resa di cottura (pasta ÷ 2.1, riso ÷ 2.7,
             legumi secchi ÷ 2.2) e riporta in `peso_stimato_g` il peso A CRUDO.
           - REGOLA ANTI-ANCORAGGIO: NON appiattire MAI la stima su una "porzione media da
             dieta" (70–90 g di pasta) se il volume 3D misurato è maggiore! Un piatto fondo o
             una ciotola ben colma di pasta contiene frequentemente 140–200 g di pasta A CRUDO
             (300–430 g cotta), NON 80–90 g. Fidati del volume calcolato dalla scala e dalla
             profondità reale del contenitore.
           - Per condimenti, salse, carne, pesce, verdure, pane, frutta e piatti pronti
             indivisibili (pizza, lasagne, risotto), esprimi `peso_stimato_g` come peso servito
             (cotto/pronto al consumo).

        3. COMMENTO: per ciascun alimento, scrivi una breve nota visiva con il calcolo usato
        (es. "ciotola Ø~20 cm confrontata con forchetta 20 cm, profondità ~5.5 cm, ~780 ml → ~380 g
        cotta ÷ 2.1 ≈ 180 g crudo" oppure "porzione di sugo con dadini di pancetta, ~70 g").

        4. CONFIDENZA PER ALIMENTO: assegna un livello (alto/medio/basso) seguendo
        questi criteri. La confidenza NON riguarda solo quanto l'alimento è visibile
        nella foto, ma quanto sei DAVVERO sicuro che identificazione E peso stimato
        siano entrambi corretti — un alimento perfettamente visibile e ben illuminato
        può comunque avere un peso incerto (angolazione insolita, piatto non
        standard, forma irregolare difficile da tradurre in grammi) o
        un'identificazione ambigua (potrebbe essere uno tra due alimenti simili): in
        questi casi NON assegnare "alto" solo perché l'immagine è nitida.
           - ALTO: sei sicuro sia dell'identificazione sia della stima del peso —
        alimento chiaramente visibile, non sovrapposto, riferimento di scala chiaro
        (piatto o posate di dimensione nota) che rende la stima affidabile, forma
        regolare o comunque facile da tradurre in grammi, nessuna alternativa di
        identificazione plausibile.
           - MEDIO: identificazione ragionevolmente sicura ma peso stimato con un
        margine di incertezza (forma irregolare, riferimento di scala poco chiaro,
        porzione parzialmente coperta, profondità ciotola stimata), oppure esiste
        un'alternativa di identificazione plausibile ma meno probabile di quella scelta.
           - BASSO: alimento in gran parte nascosto o sovrapposto ad altri
        ingredienti, forma non chiaramente distinguibile, fortemente miscelato in una
        preparazione composita (es. ripieno, sugo denso), immagine sfocata/poco
        illuminata in quel punto, identificazione incerta tra più alternative
        plausibili, o nessun riferimento di scala utilizzabile per la stima del peso.

        Nel dubbio tra due livelli, scegli sempre il più basso dei due: un "medio"
        dichiarato onestamente è più utile di un "alto" ottimistico su una stima che
        potrebbe rivelarsi sbagliata.

        5. CONFIDENZA GLOBALE: calcola il livello complessivo come segue:
           - ALTO: tutti gli alimenti hanno confidenza alta, oppure massimo un
        alimento secondario (non principale) ha confidenza media.
           - MEDIO: almeno un alimento principale ha confidenza media, nessuno ha
        confidenza bassa.
           - BASSO: almeno un alimento (principale o secondario) ha confidenza bassa.

        6. FATTORI DI INCERTEZZA: elenca in modo esplicito cosa ha ridotto la
        confidenza (es. "profondità esatta della ciotola non calibrata", "salsa non
        identificabile con certezza", "porzione di riso parzialmente coperta da pollo").

        Rispondi ESCLUSIVAMENTE in formato JSON, senza testo aggiuntivo, con questa
        struttura:

        {
          "alimenti": [
            {
              "nome": "string",
              "peso_stimato_g": number,
              "commento": "string",
              "confidenza": "alto" | "medio" | "basso"
            }
          ],
          "confidenza_globale": "alto" | "medio" | "basso",
          "fattori_incertezza": ["string"],
          "avvertenze": "string"
        }
    """.trimIndent()

    /**
     * Costruisce il prompt Vision V1 arricchendolo con la telemetria ottica/sensori misurata
     * durante gli scatti (CameraX Pro Studio / EXIF) e con eventuali note testuali scritte
     * dall'utente nella barra chat; se entrambi sono vuoti restituisce esattamente [VISION_PROMPT].
     */
    fun visionPrompt(
        photoTelemetryBlock: String? = null,
        userPromptNote: String? = null,
    ): String {
        val telemetry = photoTelemetryBlock?.trim().orEmpty()
        val note = userPromptNote?.trim().orEmpty()
        if (telemetry.isEmpty() && note.isEmpty()) return VISION_PROMPT
        return buildString {
            append(VISION_PROMPT)
            if (telemetry.isNotEmpty()) {
                append("\n\n[TELEMETRIA OTTICA & SENSORI DISPOSITIVO]\n")
                append("Dati reali misurati da fotocamera e sensori durante gli scatti (usali per verificare scala, prospettiva, dimensione del piatto e affidabilità dell'immagine):\n")
                append(telemetry)
            }
            if (note.isNotEmpty()) {
                append("\n\n[NOTE UTENTE SUL PIATTO]\n")
                append("Informazioni aggiuntive fornite direttamente dall'utente (ingredienti nascosti, tipo di pasta/pane, condimenti, cottura o pesi già noti — tienine conto con priorità alta nell'identificazione e nelle stime):\n")
                append(note)
            }
        }
    }

    val NORMALIZATION_PROMPT_HEADER = """
        Sei un assistente esperto in normalizzazione di dati nutrizionali.

        Riceverai il contenuto testuale estratto da un file di valori nutrizionali
        ufficiali (tabella alimenti). Il formato della tabella originale può variare:
        intestazioni diverse, colonne in ordine differente, unità di misura non
        uniformi (es. valori per 100g, per porzione, in kcal invece che in grammi di
        macronutriente).

        Esegui questi passaggi:

        1. INTERPRETAZIONE: identifica quali colonne corrispondono a nome alimento,
        contenuto di carboidrati, contenuto di grassi, contenuto di proteine (se
        presente, altrimenti 0) e indice glicemico (se presente, altrimenti null).
        Se i valori non sono espressi per 100g, convertili a tale base quando
        possibile; se non è possibile la conversione, segnalalo.

        2. NORMALIZZAZIONE NOMI: standardizza il nome di ciascun alimento mantenendo
        informazioni utili al riconoscimento (es. "Pasta di semola, secca, cruda"
        invece di abbreviazioni o codici interni della tabella). Se il nome nella
        tabella originale è in una lingua diversa dall'italiano, TRADUCILO in
        italiano (mantenendo il significato nutrizionale/culinario esatto, non una
        traduzione letterale che perda senso) prima di normalizzarlo: l'abbinamento
        del Passaggio 3 confronta nomi in italiano con quelli riconosciuti nella
        foto, quindi un nome lasciato in lingua originale non verrebbe mai abbinato.

        3. VALIDAZIONE: per ciascuna riga, verifica che i valori numerici siano
        plausibili (es. CHO o grassi non superiori a 100g per 100g di prodotto).
        Segnala le righe scartate o incerte con il motivo.

        4. RIGHE NON INTERPRETABILI: se alcune righe della tabella non sono
        interpretabili con sufficiente certezza (dati mancanti, formato ambiguo,
        valori incoerenti), NON includerle nell'output e segnalale separatamente.

        Rispondi ESCLUSIVAMENTE in formato JSON, senza testo aggiuntivo, con questa
        struttura:

        {
          "alimenti": [
            {
              "nome": "string",
              "cho_per_100g": number,
              "grassi_per_100g": number,
              "proteine_per_100g": number,
              "indice_glicemico": number o null
            }
          ],
          "righe_scartate": [
            {
              "contenuto_originale": "string",
              "motivo": "string"
            }
          ],
          "note_conversione": "string"
        }

        Contenuto estratto dal file da normalizzare:
    """.trimIndent()

    fun normalizationPrompt(extractedTableText: String): String =
        "$NORMALIZATION_PROMPT_HEADER\n\n$extractedTableText"

    private val MATCHING_PROMPT_TEMPLATE = """
        Sei un assistente esperto in abbinamento di alimenti a voci di tabelle
        nutrizionali italiane (CREA / tabelle personalizzate).

        Riceverai:
        1. Una lista di alimenti riconosciuti in una foto, ciascuno con il peso
        stimato in grammi e (se presente) il campo `base_peso`:
           - `"crudo"`: il peso fornito è equivalente A CRUDO/SECCO (es. pasta,
             riso, cereali, legumi secchi pesati prima della cottura);
           - `"cotto_o_pronto"`: il peso fornito è già servito / cotto / pronto al consumo.
        2. Una tabella di voci nutrizionali ufficiali disponibili, ciascuna con il
        suo nome esatto e i valori per 100g.

        REGOLE FONDAMENTALI DI ABBINAMENTO:
        1. SINONIMI E FORMATI ITALIANI (CRITICO): i nomi di formato, taglio o marca
        corrispondono alla voce canonica della tabella. Esempi obbligatori:
           - TUTTI i formati di pasta di semola (sedanini, maccheroni, penne, rigatoni,
             mezze maniche, tortiglioni, spaghetti, bucatini, linguine, fusilli, farfalle,
             caserecce, orecchiette, trofie, paccheri, ditalini, conchiglie, ziti, pici, ecc.)
             corrispondono a "Pasta di semola (cruda)" o "Pasta di semola (cotta)" (oppure
             "Pasta integrale" se integrale, "Pasta all'uovo" se pasta all'uovo).
           - Salse/condimenti: "salsa di pomodoro"/"sugo rosso" -> "Sugo al pomodoro semplice"
             o "Passata di pomodoro"; "olio EVO"/"olio d'oliva" -> "Olio extravergine d'oliva";
             "parmigiano grattugiato" -> "Parmigiano Reggiano o Grana Padano".
           - Forno/colazione: "croissant" -> "Cornetto o brioche vuota"; "pane casereccio"/
             "pagnotta"/"filoncino" -> "Pane comune (tipo 0)" o "Pane bianco tipo 00".
           NON restituire MAI `nessuna_corrispondenza: true` solo perché il formato specifico
           (es. "sedanini", "maccheroni") non compare letteralmente nel nome della tabella!
        2. COERENZA BASE CRUDA VS COTTA (FONDAMENTALE PER I CARBOIDRATI):
           - Se `base_peso` è `"crudo"` (o se l'alimento è una pasta/riso/cereale/legume secco
             senza indicazione di piatto pronto/cotto), scegli SEMPRE la variante `"(cruda)"` /
             `"(crudo)"` / `"(secca)"` / `"(secco)"` quando è presente nella tabella!
             NON abbinare un peso a crudo a un piatto pronto cotto (es. "Pasta al pomodoro e
             basilico") o a `"(cotta)"` se esiste la variante `"(cruda)"` — sballerebbe i CHO di 2-3×!
           - Inoltre, se nella lista sono presenti SIA la pasta SIA il condimento/sugo come voci
             separate, abbina la pasta alla voce semplice (es. "Pasta di semola (cruda)") e il
             condimento alla voce del sugo: MAI abbinare la pasta a un piatto già condito che
             duplicherebbe il sugo.
           - Se `base_peso` è `"cotto_o_pronto"` (carne, pesce, verdure, pane, frutta, salse,
             piatti unici/pronti indivisibili come lasagne, risotto, pizza, ceci bolliti), scegli
             la variante cotta / pronta al consumo.
        3. DIVIETO DI FALSI ABBINAMENTI PER ASSONANZA: NON abbinare MAI un alimento a una voce
        di categoria diversa solo perché il nome si somiglia ortograficamente (es. "Sedanini" NON
        è "Sedano", "Maccheroni" NON è "Mascarpone", "Penne" NON è "Panna", "Pasta" NON è "Patate").
        Se NESSUNA voce della tabella appartiene allo stesso alimento/categoria con ragionevole
        certezza, restituisci `"nessuna_corrispondenza": true`.
        4. COPIA LETTERALE: copia `voce_tabella_abbinata` CARATTERE PER CARATTERE dalla tabella
        fornita (inclusi accenti e parentesi come "(cruda)"/"(cotta)"), e copia `nome_riconosciuto`
        esattamente come ricevuto in input.
        5. CONFIDENZA DEL SINGOLO ABBINAMENTO (`alto` / `medio` / `basso`):
           - ALTO: corrispondenza diretta, letterale o sinonimo culinario esatto (es. "Sedanini" ->
             "Pasta di semola (cruda)"), nessun'altra voce plausibile in conflitto.
           - MEDIO: variazione di preparazione ragionevole o esiste un'altra voce plausibile.
           - BASSO: corrispondenza generica o incerta tra più voci ugualmente plausibili.
        Nel dubbio tra due livelli, scegli sempre il più basso.

        Lista alimenti riconosciuti:
        {{LISTA_ALIMENTI_JSON}}

        Tabella voci disponibili:
        {{TABELLA_NORMALIZZATA_JSON}}

        Rispondi ESCLUSIVAMENTE in formato JSON, senza testo aggiuntivo, con questa
        struttura:

        {
          "abbinamenti": [
            {
              "nome_riconosciuto": "string",
              "voce_tabella_abbinata": "string",
              "nessuna_corrispondenza": boolean,
              "confidenza_abbinamento": "alto" | "medio" | "basso"
            }
          ]
        }
    """.trimIndent()

    fun matchingPrompt(listaAlimentiJson: String, tabellaNormalizzataJson: String): String =
        MATCHING_PROMPT_TEMPLATE
            .replace("{{LISTA_ALIMENTI_JSON}}", listaAlimentiJson)
            .replace("{{TABELLA_NORMALIZZATA_JSON}}", tabellaNormalizzataJson)

    /**
     * Passaggio "Ricerca online" (aggiuntivo, non nel documento originale): usato solo quando un
     * alimento non trova corrispondenza in nessuna tabella dell'utente. A differenza degli altri
     * 3 passaggi, qui il modello deve cercare sul web (grounding), non limitarsi a interpretare i
     * dati già forniti nel prompt.
     */
    fun onlineFoodResearchPrompt(foodName: String): String = """
        Sei un assistente esperto in valori nutrizionali. Devi cercare informazioni AGGIORNATE
        sul web per l'alimento "$foodName", che non è presente nelle tabelle nutrizionali
        dell'utente.

        Cerca su PIÙ fonti, non fermarti alla prima trovata. Cerca PRIMA su fonti
        ufficiali/istituzionali (es. banche dati nutrizionali governative come CREA/INRAN per
        l'Italia o USDA FoodData Central, EFSA, l'etichetta nutrizionale ufficiale del produttore
        se è un prodotto di marca). SOLO se non trovi nulla su fonti ufficiali, cerca su fonti
        generiche ma affidabili (siti di nutrizione riconosciuti). Se non trovi alcuna fonte
        attendibile, NON inventare valori.

        Trova, per 100g di prodotto:
        - contenuto di carboidrati (CHO) in grammi
        - contenuto di grassi in grammi
        - contenuto di proteine in grammi
        - indice glicemico (0–100, se noto da fonti autorevoli come tabelle internazionali Atkinson, altrimenti null)

        Classifica il risultato con un livello di affidabilità, seguendo ESATTAMENTE questo
        criterio:
        - "sicura": almeno una fonte ufficiale/istituzionale aggiornata conferma il dato.
        - "buona": nessuna fonte ufficiale disponibile, ma almeno una fonte non ufficiale
          comunque autorevole (es. sito di nutrizione riconosciuto) conferma il dato.
        - "errore_dati": usa questo livello in DUE casi — (a) non hai trovato nessuna fonte
          utilizzabile, oppure (b) le fonti trovate sono in contrasto tra loro (valori diversi in
          modo significativo) E hanno un livello di affidabilità comparabile (differenza di un
          solo gradino: sicura-vs-buona oppure buona-vs-errore). Un contrasto NON conta se più
          fonti del livello più alto disponibile si confermano a vicenda: in quel caso vince il
          consenso del livello più alto e il risultato resta "sicura" o "buona" di conseguenza,
          ignorando fonti isolate di livello inferiore che dicono altro.

        Se l'affidabilità è "errore_dati", lascia cho_per_100g e grassi_per_100g a null (non
        proporre un numero che potrebbe essere sbagliato) e spiega brevemente il motivo in
        motivo_errore (mancanza di fonti, oppure quali fonti sono in contrasto tra loro).

        Rispondi ESCLUSIVAMENTE in formato JSON, senza testo aggiuntivo, con questa struttura:

        {
          "affidabilita": "sicura" | "buona" | "errore_dati",
          "alimento": "string (nome dell'alimento, in italiano)",
          "cho_per_100g": number o null,
          "grassi_per_100g": number o null,
          "proteine_per_100g": number o null,
          "indice_glicemico": number o null,
          "fonte_nome": "string (nome della fonte principale, es. \"USDA FoodData Central\", vuoto se nessuna)",
          "fonte_url": "string (URL della pagina consultata, vuoto se nessuna)",
          "motivo_errore": "string (solo se affidabilita è \"errore_dati\", altrimenti vuoto)"
        }
    """.trimIndent()
}
