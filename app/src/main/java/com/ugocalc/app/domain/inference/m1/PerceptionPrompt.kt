package com.ugocalc.app.domain.inference.m1

import com.ugocalc.app.data.local.db.entity.ScaleCalibrationEntity
import com.ugocalc.app.domain.inference.m0.CameraMetadata
import com.ugocalc.app.domain.inference.m0.PhotoQuality
import com.ugocalc.app.domain.inference.model.SceneGraph
import com.ugocalc.app.domain.inference.model.SessionMode
import com.ugocalc.app.util.OpticalGeometryCalculator

/**
 * Prompt di M1 – Percezione unificata (piano V2 §4, §5, §7, §8). Unica chiamata multimodale che
 * produce, nello stesso passaggio, ancoraggio di scala + inventario alimenti + misure grezze — MAI
 * grammi (§2): la conversione in peso è compito esclusivo di M3.
 *
 * L'ordine delle ancore di scala suggerito dipende dalla [SessionMode] (§8): le stoviglie calibrate
 * hanno senso solo in modalità Casa; fuori casa si parte dai riferimenti corporei/universali.
 *
 * Se l'utente ha calibrazioni persistenti (§13 punto 4), queste vengono iniettate nel prompt per
 * permettere a M1 di riconoscerle e restituire la dimensione reale corretta.
 *
 * Non modificare la struttura JSON richiesta senza aggiornare in parallelo [SceneGraph] e senza
 * incrementare [SceneGraph.SCHEMA_VERSION] nello stesso commit (§7 "Versionamento dello schema").
 */
object PerceptionPrompt {

    fun build(
        sessionMode: SessionMode,
        angleDescriptions: List<String?> = emptyList(),
        cameraMetadatas: List<CameraMetadata?> = emptyList(),
        calibrations: List<ScaleCalibrationEntity> = emptyList(),
        pastoImageCount: Int = 0,
        photoQualities: List<PhotoQuality?> = emptyList(),
        userPromptNote: String? = null,
    ): String = """
        Sei un assistente esperto in analisi visiva di piatti alimentari, incaricato di una
        PERCEZIONE UNIFICATA della scena: ancoraggio di scala, inventario degli alimenti e misure
        grezze nello stesso passaggio. NON stimare mai un peso in grammi: quello è compito esclusivo
        di un motore di calcolo deterministico a valle, che userà le misure che tu fornisci. Un
        modello come te non è affidabile nell'aritmetica né nella coerenza numerica tra più stime:
        il tuo compito è percepire e descrivere, non calcolare.

        Ti vengono fornite ${if (pastoImageCount > 0) "$pastoImageCount foto" else "una o più foto"} dello STESSO pasto, scattate seguendo questo
        protocollo rapido (2 scatti base ottimali: 1 dall'alto a 90° + 1 laterale a 45°; eventuali
        ulteriori scatti laterali fino a 3 sono opzionali solo per piatti con forti occlusioni):
        nel protocollo standard la PRIMA foto è ripresa dall'alto, con il telefono pressoché
        parallelo al piatto (inclinazione ~90°) — usala come riferimento principale per diametro e
        forma del piatto e per "frazione_piatto", perché da questa angolazione la superficie non è
        distorta da prospettiva. La SECONDA foto (e le eventuali viste laterali opzionali
        successive, ciascuna ruotata di ~90° intorno al piatto) è scattata a ~45° di inclinazione:
        usala soprattutto per "altezza_cm", "profilo_cumulo", "riempimento", profondità del
        piatto/ciotola e la forma dei BLOCCHI misurabili, perché da un'angolazione più bassa il
        profilo laterale e la profondità del contenitore sono visibili, cosa che la foto dall'alto
        non mostra. Se le foto provengono dalla galleria o non seguono questo ordine (verifica anche
        la telemetria sotto se presente), riconosci autonomamente quale vista è dall'alto (~90°) e
        quale è laterale (~45°). Se sono presenti viste laterali opzionali aggiuntive, usale anche
        per ridurre eventuali occlusioni prima di dichiarare un alimento non misurabile. Considerale
        insieme come un'unica scena da analizzare: non trattarle come pasti distinti né duplicare gli
        alimenti già contati.
        ${angleReadingsBlock(angleDescriptions, cameraMetadatas, photoQualities)}
        ${calibrationsBlock(calibrations, pastoImageCount)}
        ${userNoteBlock(userPromptNote)}

        IMMAGINI DI RIFERIMENTO: Oltre alle foto del pasto, ti sono state fornite delle immagini di
        riferimento per le calibrazioni dell'utente elencate sopra (se presenti). Usale per fare
        matching visivo: se un oggetto nella scena del pasto ha lo stesso aspetto (forma, colore,
        pattern) di una di queste immagini di calibrazione, puoi essere certo che si tratti della
        stessa stoviglia o dello stesso riferimento corporeo, e devi applicare la dimensione reale
        associata con confidenza "alto".

        Il pasto è stato dichiarato dall'utente come "${modeLabel(sessionMode)}" (${modeDescription(sessionMode)}).
        Questo determina l'ordine in cui cercare un'ancora di scala affidabile:
        ${anchorOrder(sessionMode)}
        Prova le ancore in quest'ordine e fermati alla prima che riesci a riconoscere con
        confidenza ragionevole. Se non trovi alcuna ancora affidabile, dichiara comunque una
        "stima_generica" con confidenza bassa: MAI dichiarare una confidenza più alta di quella che
        meriti solo per evitare di ammettere incertezza.

        Esegui questi tre compiti:

        0. RAGIONAMENTO GLOBALE: spiega brevemente (in 2-3 frasi) cosa vedi nelle foto, che tipo di
        contenitore è (piatto piano vs piatto fondo/fondina/ciotola profonda), come hai integrato le
        diverse viste e se ci sono state difficoltà particolari (es. scarsa luce, sovrapposizioni).

        1. ANCORAGGIO DI SCALA: per ciascuna ancora individuata, restituisci il tipo, una breve
        descrizione, la dimensione reale in centimetri SOLO se nota con ragionevole certezza
        (altrimenti ometti il campo) e una confidenza onesta. Riferimenti universali utili quando
        visibili: forchetta o cucchiaio da tavola standard ≈ 19.5–20 cm, coltello ≈ 21–22 cm,
        bordo bicchiere d'acqua ≈ 7.5 cm, carta di credito = 8.5 cm. IMPORTANTE: se nella scena è
        presente un alimento disteso su un piatto/ciotola (da stimare per superficie coperta), la
        "dimensione_reale_cm" dell'ancora scelta deve essere il DIAMETRO DEL PIATTO in centimetri,
        non la dimensione dell'oggetto usato per dedurlo — anche quando parti da un riferimento
        corporeo o universale (es. una forchetta da 20 cm, un dito, una moneta), il numero che
        riporti è quello dedotto per il piatto stesso: è l'unico modo per cui chi userà questa misura
        possa calcolarne l'area reale.
        ATTENZIONE AL BORDO DEL PIATTO: molti piatti hanno un bordo o una tesa larga esterna dove
        non poggia cibo. Quando deduci il diametro da un'ancora visiva non calibrata, riporta il
        diametro utile interno dove poggia effettivamente il cibo (escludendo la tesa larga); se
        invece usi una stoviglia calibrata il cui diametro noto è quello esterno, mantieni quel
        valore ma valuta "frazione_piatto" in modo conservativo rispetto all'area utile interna.

        2. INVENTARIO ALIMENTI: elenca ogni alimento visibile, con nome canonico specifico e
        standardizzato (es. "pasta sedanini", "pasta penne", "pasta rigatoni" non solo "pasta";
        "petto di pollo" non "carne"). Ricorda ad esempio che i sedanini sono tubetti rigati più
        sottili dei rigatoni e tagliati dritti (non obliqui come le penne). Quando la pasta o il
        riso sono chiaramente distinguibili dal condimento (es. pasta con sugo al pomodoro e
        pancetta), elenca separatamente la pasta (es. "pasta sedanini") dal condimento (es. "sugo
        al pomodoro con pancetta"), così da evitare stime miste. In "ragionamento", spiega perché
        hai identificato l'alimento in questo modo e cosa hai notato sulla sua preparazione o stato
        (es. "pasta con sugo di pomodoro denso", "mela sbucciata").
        IMPORTANTE: Se l'alimento è composto da più ingredienti mescolati (non solo sovrapposti,
        ma integrati, es. "insalata di riso", "macedonia"), usa questo criterio: se gli
        ingredienti hanno profili di carboidrati diversi, vanno elencati come voci separate anche
        se sono fisicamente mescolati (es. elenca "riso", "piselli", "prosciutto" separatamente).
        IMPORTANTE: Se l'alimento è composto da pezzi distinti (contabile), specifica sempre
        esplicitamente nel ragionamento quanti pezzi hai individuato (es. "vedo 4 polpette medie").
        Se non sei sicuro al 100% dell'identificazione, elenca in "alternative_identificazione" le
        alternative plausibili (es. ["riso basmati"] per un alimento identificato come "riso in
        bianco"): NON scegliere semplicemente l'alternativa più probabile e basta, servono a valle
        per decidere se l'ambiguità cambia sensibilmente i carboidrati. Segnala il grado di
        occlusione (nessuna, parziale, elevata) e una confidenza onesta sull'identificazione.

        3. MISURE GREZZE (MAI GRAMMI): per ciascun alimento, in base a come si presenta, fornisci
        SOLO le misure osservabili pertinenti, lasciando gli altri campi assenti.
        PROPORZIONE VISIVA OBBLIGATORIA PER TUTTE LE DIMENSIONI IN CM: NON indovinare mai
        "altezza_cm", "lunghezza_cm", "larghezza_cm" o "diametro_cm" in valore assoluto a occhio.
        Calcola ogni dimensione in centimetri per proporzione visiva diretta rispetto all'ancora di
        scala scelta (piatto, posata standard, riferimento corporeo o oggetto calibrato): confronta
        prima il rapporto visivo nella foto (es. "il trancio è lungo 0.45 volte il diametro del
        piatto da 26 cm → lunghezza_cm = 11.7"; "la ciotola è profonda quanto un quarto della
        forchetta da 20 cm → altezza_cm = 5.0").
           - CONTABILE (pezzi distinti: frutta intera, polpette, biscotti, fette): "conteggio"
             (numero di pezzi contati). Sii molto preciso: se vedi dei pezzi, contali tutti.
           - DISTESO sul piatto o in piatto fondo/ciotola (pasta, riso, insalate, contorni):
             "frazione_piatto" (0..1, frazione di superficie del piatto coperta), "altezza_cm"
             (spessore/profondità TOTALE del cibo dal fondo del piatto/ciotola fino alla sommità),
             "riempimento" (0..1, quanto è compatto/pieno il cumulo, distinto dalla superficie
             coperta), e "profilo_cumulo" ("piatto" | "cupola" | "cono").
             ATTENZIONE CRITICA AI PIATTI FONDI / CIOTOLE / FONDINE:
             1) "altezza_cm" deve misurare l'INTERO spessore dal FONDO del contenitore fino in
                cima al cibo (non solo la parte che sporge sopra il bordo!). In un piatto fondo o
                una ciotola riempita quasi fino al bordo, la profondità reale è spesso 4.5–6.5 cm,
                NON 2–3 cm come su un piatto piano!
             2) Scegli "profilo_cumulo" con cura: usa "piatto" sia per strati uniformi (lasagne,
                carpaccio) sia quando il cibo riempie in modo uniforme una ciotola/piatto fondo fino
                alle pareti laterali (perché le pareti sostengono il volume a piena sezione); usa
                "cupola" SOLO per un cumulo libero arrotondato al centro di un piatto aperto (riduce
                il volume al 65%); usa "cono" solo per cumuli stretti e appuntiti a piramide (45%).
             IMPORTANTE: valuta "frazione_piatto" rispetto al fondo utile interno del piatto dove
             poggia il cibo (escludendo eventuale bordo/tesa larga esterna priva di cibo). Se il
             diametro dichiarato nell'ancora è quello esterno del piatto, riduci "frazione_piatto"
             in proporzione all'area del fondo utile effettivamente occupata, includendo invece le
             parti di cibo coperte da altri ingredienti (es. pasta sotto il sugo). Il "riempimento"
             rappresenta quanto il cumulo è compatto/denso.
           - IN UN CONTENITORE (latte, minestre, yogurt, succhi): "contenitore" (tipo riconosciuto:
             bicchiere, tazza, ciotola, scodella...), "frazione_riempimento" (0..1) e, se nota o
             chiaramente deducibile (es. calibrazione utente, lattina 330 ml, vasetto 125 ml),
             "capacita_contenitore_ml".
           - BLOCCO misurabile (carne, pesce, torte, formaggio, pane a fetta): "conteggio"
             (opzionale, se sono più pezzi identici), "forma" (parallelepipedo, cilindro, cuneo...)
             e le dimensioni di un singolo pezzo tra "lunghezza_cm", "larghezza_cm", "diametro_cm"
             e "altezza_cm", tutte derivate in proporzione visiva rispetto all'ancora di scala.
             ATTENZIONE: Se scegli la forma 'cilindro', il 'diametro_cm' deve essere quello del
             cibo, NON quello del piatto. Non confondere mai la dimensione del contenitore con
             quella del contenuto.
           - Se per un alimento non riesci a fornire nessuna misura utile, lascia "misure_grezze"
             vuoto piuttosto che inventare un numero. Non stimare MAI direttamente un peso in grammi.

        4. LIMITI DI BUON SENSO (GUARDRAIL ANTI-ASSURDITÀ): Per ciascun alimento, fornisci un range
        di peso AMPIO e permissivo (min/max in grammi) che serva SOLO a intercettare errori
        geometrici macroscopici (es. 3×–10× fuori scala, come un condimento da 150 g). Questi valori
        NON servono a restringere o normalizzare la porzione verso la media statistica:
        - REGOLA ANTI-ANCORAGGIO: NON forzare MAI "porzioni standard da dieta" (es. 70–110 g di
          pasta)! Se osservi una ciotola profonda o un piatto fondo ben colmo di pasta/riso, una
          porzione reale può facilmente arrivare a 150–220 g crudo, quindi imposta un limite
          superiore generoso (es. 240–280 g) coerente col volume del contenitore.
        - IMPORTANTE: esprimi i limiti sempre in grammi A CRUDO (come si pesa l'ingrediente prima
          della cottura). Per alimenti che non si cuociono (frutta, pane, formaggi) grammi crudi e
          cotti coincidono.

        Segnala infine, se presenti, le SOVRAPPOSIZIONI tra alimenti (es. "sugo sopra la pasta"):
        utili a valutare le porzioni occluse.

        Rispondi ESCLUSIVAMENTE in formato JSON, senza testo aggiuntivo, con ESATTAMENTE questa
        struttura (rispetta i nomi dei campi, incluso "schema_version"):

        {
          "schema_version": $CURRENT_SCHEMA_VERSION,
          "ragionamento": "string (spiegazione globale dell'analisi)",
          "ancore": [
            {
              "tipo": "stoviglia_calibrata" | "riferimento_corporeo" | "oggetto_universale" | "stima_generica",
              "descrizione": "string",
              "dimensione_reale_cm": number (opzionale, ometti se non nota con certezza),
              "confidenza": "alto" | "medio" | "basso"
            }
          ],
          "alimenti": [
            {
              "nome": "string",
              "ragionamento": "string (perché questo alimento e note visive)",
              "alternative_identificazione": ["string"],
              "occlusione": "nessuna" | "parziale" | "elevata",
              "misure_grezze": {
                "conteggio": number (opzionale),
                "frazione_piatto": number (opzionale),
                "altezza_cm": number (opzionale),
                "riempimento": number (opzionale),
                "profilo_cumulo": "piatto" | "cupola" | "cono" (opzionale, per cibi distesi),
                "contenitore": "string" (opzionale),
                "frazione_riempimento": number (opzionale),
                "capacita_contenitore_ml": number (opzionale),
                "forma": "string" (opzionale),
                "lunghezza_cm": number (opzionale),
                "larghezza_cm": number (opzionale),
                "diametro_cm": number (opzionale),
                "nota": "string (opzionale, breve nota libera di percezione)"
              },
              "limiti_buon_senso": {
                "peso_min_plausibile_g": number,
                "peso_max_plausibile_g": number
              },
              "confidenza": "alto" | "medio" | "basso"
            }
          ],
          "sovrapposizioni": [ { "sopra": "string", "sotto": "string" } ]
        }
    """.trimIndent()

    /** Versione dello schema dichiarata nel prompt: deve restare sincronizzata con [SceneGraph.SCHEMA_VERSION]. */
    val CURRENT_SCHEMA_VERSION: Int get() = SceneGraph.SCHEMA_VERSION

    /**
     * Angolazione e telemetria ottica REALMENTE misurate dai sensori e da Camera2 per ciascuna
     * foto (§13 punto 7, CameraX Pro Studio 4.1.0): include distanza stimata, FoV fisico W×H cm,
     * zoom, stato AF/OIS, inclinazione/roll, focale 35mm eq., sensore fisico, ISO/otturatore,
     * movimento giroscopico e metriche di nitidezza/luminosità.
     */
    private fun angleReadingsBlock(
        angleDescriptions: List<String?>,
        cameraMetadatas: List<CameraMetadata?>,
        photoQualities: List<PhotoQuality?> = emptyList(),
    ): String {
        val count = maxOf(angleDescriptions.size, cameraMetadatas.size, photoQualities.size)
        if (count == 0) return ""
        val righe = (0 until count).mapNotNull { index ->
            val quality = photoQualities.getOrNull(index)
            val angle = angleDescriptions.getOrNull(index) ?: quality?.angleDescription
            val meta = cameraMetadatas.getOrNull(index) ?: quality?.cameraMetadata
            OpticalGeometryCalculator.formatTelemetryPromptLine(
                index = index,
                angleDescription = angle,
                metadata = meta,
                motionRadPerSec = quality?.motionRadPerSec,
                sharpness = quality?.sharpness,
                brightness = quality?.brightness,
            )
        }
        if (righe.isEmpty()) return ""
        return "\nTelemetria ottica, angolazione e sensori misurati per ciascuna foto " +
            "(usa distanza e FoV fisico come verifica ottica di scala/prospettiva insieme alle ancore visive):\n" +
            righe.joinToString("\n")
    }

    private fun modeLabel(mode: SessionMode): String = when (mode) {
        SessionMode.CASA -> "casa"
        SessionMode.RISTORANTE -> "ristorante"
    }

    private fun modeDescription(mode: SessionMode): String = when (mode) {
        SessionMode.CASA -> "le stoviglie potrebbero essere quelle abituali dell'utente"
        SessionMode.RISTORANTE -> "le stoviglie non sono note né standard"
    }

    /**
     * Calibrazioni persistenti dell'utente (§13 punto 4): se M1 riconosce uno di questi oggetti,
     * deve usare il nome esatto in "descrizione" e la dimensione reale fornita qui.
     */
    private fun calibrationsBlock(calibrations: List<ScaleCalibrationEntity>, pastoImageCount: Int): String {
        if (calibrations.isEmpty()) return ""
        val righe = calibrations.mapIndexed { index, cal ->
            val imageRef = if (cal.imagePath != null) " (vedi Immagine di riferimento ${pastoImageCount + index + 1})" else ""
            val shapeDesc = if (cal.plateShapeType == "conico") {
                val bottom = cal.plateBottomDiameterCm?.let { ", fondo $it cm" } ?: ""
                ", forma conica$bottom"
            } else ""
            "- '${cal.name}' (${cal.type})$imageRef: dimensione reale ${cal.valueCm} cm" +
                (cal.capacityMl?.let { ml -> ", capacità $ml ml" } ?: "") +
                shapeDesc
        }
        return "\nL'utente ha già calibrato i seguenti oggetti di riferimento. Se ne riconosci uno, usa il suo nome esatto nel campo 'descrizione' e riporta il valore di centimetri indicato:\n" +
            righe.joinToString("\n")
    }

    private fun userNoteBlock(userPromptNote: String?): String {
        val note = userPromptNote?.trim().orEmpty()
        if (note.isEmpty()) return ""
        return "\n[NOTE UTENTE SUL PIATTO]\n" +
            "L'utente ha fornito direttamente queste indicazioni aggiuntive sul piatto (ingredienti nascosti, tipo di pasta/pane, condimenti, cottura o dettagli non ovvi dalle sole foto — usale con alta priorità per l'identificazione e il ragionamento):\n" +
            note
    }

    private fun anchorOrder(mode: SessionMode): String = when (mode) {
        SessionMode.CASA -> """
            1. Stoviglia calibrata: SOLO se riconosci un piatto, bicchiere o ciotola che sembra uno
               standard di casa dell'utente (forma/dimensione tipiche, non un piatto insolito).
            2. Riferimento corporeo: dita, apertura della mano, se visibili nell'inquadratura.
            3. Oggetto universale: moneta, carta di credito, posata standard.
            4. Stima generica, se nessuna delle precedenti è disponibile.
        """.trimIndent()
        SessionMode.RISTORANTE -> """
            1. Riferimento corporeo: dita, apertura della mano, se visibili nell'inquadratura.
               NON usare mai "stoviglia_calibrata" in questa modalità: fuori casa le stoviglie non
               sono di dimensione nota.
            2. Oggetto universale: moneta, carta di credito, posata standard.
            3. Stima generica, se nessuna delle precedenti è disponibile.
        """.trimIndent()
    }
}
