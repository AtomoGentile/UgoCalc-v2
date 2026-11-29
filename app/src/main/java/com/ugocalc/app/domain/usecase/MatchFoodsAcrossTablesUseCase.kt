package com.ugocalc.app.domain.usecase

import com.ugocalc.app.data.local.data.StarterFoodDatabase
import com.ugocalc.app.data.remote.ai.AiOrchestrator
import com.ugocalc.app.data.remote.ai.client.AiCallException
import com.ugocalc.app.data.remote.ai.dto.MatchingInputFoodDto
import com.ugocalc.app.data.remote.ai.dto.MatchingInputTableEntryDto
import com.ugocalc.app.data.repository.TableRepository
import com.ugocalc.app.domain.model.AiModel
import com.ugocalc.app.domain.model.CalculatedFoodLine
import com.ugocalc.app.domain.model.Confidence
import com.ugocalc.app.domain.model.FoodMatch
import com.ugocalc.app.domain.model.MatchingResult
import com.ugocalc.app.domain.model.NormalizedFoodEntry
import com.ugocalc.app.domain.model.RecognizedFood
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

/**
 * Passaggio 3 (§5) con matching ibrido in 4 fasi:
 * 1. **Match locale istantaneo**: risolve subito senza chiamate AI le corrispondenze esatte
 *    normalizzate, alias culinari italiani (formati di pasta, tagli di carne/pesce, condimenti)
 *    o con forte sovrapposizione lessicale (>= 0.88), rispettando la priorità tra le tabelle.
 * 2. **Match AI filtrato con selezione round-robin**: per gli alimenti residui invia al modello
 *    fino a 60 candidati per tabella distribuiti equamente round-robin fra tutti gli alimenti
 *    pendenti (o l'intera tabella se ha <= 80 righe) così nessun alimento viene oscurato.
 * 3. **Riconciliazione tollerante**: riallinea `nomeRiconosciuto` e `voceTabellaAbbinata`
 *    ignorando accenti/maiuscole/punteggiatura e con fallback fuzzy (>= 0.80).
 * 4. **Fallback locale resiliente**: se una chiamata AI fallisce ([AiCallException]), recupera il
 *    miglior match fuzzy locale fra tutte le tabelle (>= 0.65: `MEDIO` se >= 0.78, altrimenti `BASSO`).
 *
 * Se il DB non contiene alcuna tabella pronta, applica automaticamente il fallback in-memory sulla
 * Tabella Base Italiana (CREA) ([StarterFoodDatabase.ENTRIES]).
 */
class MatchFoodsAcrossTablesUseCase internal constructor(
    private val loadDoneTablesWithEntries: suspend () -> List<List<NormalizedFoodEntry>>,
    private val runAiMatching: suspend (AiModel, String, String, String?) -> MatchingResult,
    private val json: Json,
    private val inMemoryFallbackTable: List<NormalizedFoodEntry> = StarterFoodDatabase.ENTRIES,
) {
    @Inject
    constructor(
        tableRepository: TableRepository,
        aiOrchestrator: AiOrchestrator,
        json: Json,
    ) : this(
        loadDoneTablesWithEntries = {
            tableRepository.loadDoneTablesWithFallback()
        },
        runAiMatching = { model, listaJson, tabellaJson, sessionId ->
            aiOrchestrator.runMatching(model, listaJson, tabellaJson, sessionId)
        },
        json = json,
        inMemoryFallbackTable = StarterFoodDatabase.ENTRIES,
    )

    suspend operator fun invoke(
        recognizedFoods: List<RecognizedFood>,
        referenceModel: AiModel,
        sessionId: String? = null,
    ): List<CalculatedFoodLine> {
        if (recognizedFoods.isEmpty()) return emptyList()

        val tables = resolveEffectiveTables()
        if (tables.isEmpty()) {
            return recognizedFoods.map { food ->
                CalculatedFoodLine(
                    recognizedFood = food,
                    match = noMatchPlaceholder(food),
                    tableEntry = null,
                )
            }
        }

        val resolved = mutableMapOf<Int, Pair<FoodMatch, NormalizedFoodEntry>>()
        val pendingIndices = recognizedFoods.indices.toMutableList()

        // ── Fase 1: Match locale istantaneo (esatto + alias culinari italiani) ──
        val stillPendingAfterLocal = mutableListOf<Int>()
        for (idx in pendingIndices) {
            val food = recognizedFoods[idx]
            val localMatch = findInstantLocalMatch(food.nome, tables)
            if (localMatch != null) {
                resolved[idx] = FoodMatch(
                    nomeRiconosciuto = food.nome,
                    voceTabellaAbbinata = localMatch.nome,
                    nessunaCorrispondenza = false,
                    confidenzaAbbinamento = Confidence.ALTO,
                ) to localMatch
            } else {
                stillPendingAfterLocal += idx
            }
        }
        pendingIndices.clear()
        pendingIndices += stillPendingAfterLocal

        // ── Fase 2 & 3: Match AI con candidati round-robin + riconciliazione tollerante ─
        var anyAiCallFailed = false
        for (tableEntries in tables) {
            if (pendingIndices.isEmpty()) break

            val pendingFoods = pendingIndices.map { recognizedFoods[it] }
            val candidates = selectCandidatesForTable(pendingFoods, tableEntries)

            val listaAlimentiJson = json.encodeToString(
                pendingFoods.map { MatchingInputFoodDto(it.nome, it.pesoStimatoG) }
            )
            val tabellaJson = json.encodeToString(
                candidates.map { MatchingInputTableEntryDto(it.nome, it.choPer100g, it.grassiPer100g) }
            )

            val matchingResult = try {
                runAiMatching(referenceModel, listaAlimentiJson, tabellaJson, sessionId)
            } catch (e: AiCallException) {
                anyAiCallFailed = true
                continue
            }

            val nextPending = mutableListOf<Int>()
            for (idx in pendingIndices) {
                val food = recognizedFoods[idx]
                val aiMatch = findBestMatchingResult(food.nome, matchingResult.abbinamenti)
                if (aiMatch == null || aiMatch.nessunaCorrispondenza) {
                    nextPending += idx
                    continue
                }
                val entry = findBestTableEntry(aiMatch.voceTabellaAbbinata, tableEntries)
                if (entry == null) {
                    nextPending += idx
                } else {
                    resolved[idx] = aiMatch.copy(
                        nomeRiconosciuto = food.nome,
                        voceTabellaAbbinata = entry.nome,
                    ) to entry
                }
            }
            pendingIndices.clear()
            pendingIndices += nextPending
        }

        // ── Fase 4: Fallback fuzzy locale se almeno una chiamata AI è fallita ──
        if (anyAiCallFailed && pendingIndices.isNotEmpty()) {
            val remaining = mutableListOf<Int>()
            for (idx in pendingIndices) {
                val food = recognizedFoods[idx]
                val bestFallback = findBestFallbackMatch(food.nome, tables)
                if (bestFallback != null) {
                    val (entry, score) = bestFallback
                    val confidence = if (score >= FALLBACK_MEDIUM_THRESHOLD) Confidence.MEDIO else Confidence.BASSO
                    resolved[idx] = FoodMatch(
                        nomeRiconosciuto = food.nome,
                        voceTabellaAbbinata = entry.nome,
                        nessunaCorrispondenza = false,
                        confidenzaAbbinamento = confidence,
                    ) to entry
                } else {
                    remaining += idx
                }
            }
            pendingIndices.clear()
            pendingIndices += remaining
        }

        return recognizedFoods.mapIndexed { idx, food ->
            val resolution = resolved[idx]
            CalculatedFoodLine(
                recognizedFood = food,
                match = resolution?.first ?: noMatchPlaceholder(food),
                tableEntry = resolution?.second,
            )
        }
    }

    /**
     * Riabbinamento 1-tap puramente locale (zero chiamate AI, offline-ready): applica Fase 1
     * (esatto + alias culinari) e Fase 4 (fallback fuzzy) sulle tabelle normalizzate + fallback
     * in-memory CREA. Usato dal riabbinamento rapido in `HistoryDetailScreen`.
     */
    suspend fun matchLocallyOnly(recognizedFoods: List<RecognizedFood>): List<CalculatedFoodLine> {
        if (recognizedFoods.isEmpty()) return emptyList()
        val tables = resolveEffectiveTables()
        if (tables.isEmpty()) {
            return recognizedFoods.map { food ->
                CalculatedFoodLine(
                    recognizedFood = food,
                    match = noMatchPlaceholder(food),
                    tableEntry = null,
                )
            }
        }
        return recognizedFoods.map { food ->
            val instant = findInstantLocalMatch(food.nome, tables)
            if (instant != null) {
                CalculatedFoodLine(
                    recognizedFood = food,
                    match = FoodMatch(
                        nomeRiconosciuto = food.nome,
                        voceTabellaAbbinata = instant.nome,
                        nessunaCorrispondenza = false,
                        confidenzaAbbinamento = Confidence.ALTO,
                    ),
                    tableEntry = instant,
                )
            } else {
                val fallback = findBestFallbackMatch(food.nome, tables)
                if (fallback != null) {
                    val (entry, score) = fallback
                    val confidence = if (score >= FALLBACK_MEDIUM_THRESHOLD) Confidence.MEDIO else Confidence.BASSO
                    CalculatedFoodLine(
                        recognizedFood = food,
                        match = FoodMatch(
                            nomeRiconosciuto = food.nome,
                            voceTabellaAbbinata = entry.nome,
                            nessunaCorrispondenza = false,
                            confidenzaAbbinamento = confidence,
                        ),
                        tableEntry = entry,
                    )
                } else {
                    CalculatedFoodLine(
                        recognizedFood = food,
                        match = noMatchPlaceholder(food),
                        tableEntry = null,
                    )
                }
            }
        }
    }

    private suspend fun resolveEffectiveTables(): List<List<NormalizedFoodEntry>> {
        val loaded = runCatching { loadDoneTablesWithEntries() }
            .getOrDefault(emptyList())
            .filter { it.isNotEmpty() }
        if (loaded.isNotEmpty()) return loaded
        return if (inMemoryFallbackTable.isNotEmpty()) listOf(inMemoryFallbackTable) else emptyList()
    }

    private fun findInstantLocalMatch(
        foodName: String,
        tables: List<List<NormalizedFoodEntry>>,
    ): NormalizedFoodEntry? {
        for (tableEntries in tables) {
            var bestEntry: NormalizedFoodEntry? = null
            var bestScore = 0.0
            for (entry in tableEntries) {
                val score = effectiveSimilarity(foodName, entry.nome)
                if (score >= INSTANT_LOCAL_THRESHOLD && score > bestScore) {
                    bestScore = score
                    bestEntry = entry
                    if (score >= 1.0) break
                }
            }
            if (bestEntry != null) return bestEntry
        }
        return null
    }

    private fun findBestMatchingResult(
        foodName: String,
        matches: List<FoodMatch>,
    ): FoodMatch? {
        val rawTarget = normalizeRaw(foodName)
        matches.firstOrNull { normalizeRaw(it.nomeRiconosciuto) == rawTarget }?.let { return it }
        val stemTarget = normalizeStemmed(foodName)
        matches.firstOrNull { normalizeStemmed(it.nomeRiconosciuto) == stemTarget }?.let { return it }

        var best: FoodMatch? = null
        var bestScore = 0.0
        for (candidate in matches) {
            val score = similarity(foodName, candidate.nomeRiconosciuto)
            if (score >= RECONCILIATION_THRESHOLD && score > bestScore) {
                bestScore = score
                best = candidate
            }
        }
        return best
    }

    private fun findBestTableEntry(
        matchedTableName: String,
        tableEntries: List<NormalizedFoodEntry>,
    ): NormalizedFoodEntry? {
        if (matchedTableName.isBlank()) return null
        val rawTarget = normalizeRaw(matchedTableName)
        tableEntries.firstOrNull { normalizeRaw(it.nome) == rawTarget }?.let { return it }
        val stemTarget = normalizeStemmed(matchedTableName)
        tableEntries.firstOrNull { normalizeStemmed(it.nome) == stemTarget }?.let { return it }

        var best: NormalizedFoodEntry? = null
        var bestScore = 0.0
        for (entry in tableEntries) {
            val score = effectiveSimilarity(matchedTableName, entry.nome)
            if (score >= RECONCILIATION_THRESHOLD && score > bestScore) {
                bestScore = score
                best = entry
            }
        }
        return best
    }

    private fun findBestFallbackMatch(
        foodName: String,
        tables: List<List<NormalizedFoodEntry>>,
    ): Pair<NormalizedFoodEntry, Double>? {
        var bestEntry: NormalizedFoodEntry? = null
        var bestScore = 0.0
        for (tableEntries in tables) {
            for (entry in tableEntries) {
                val score = effectiveSimilarity(foodName, entry.nome)
                if (score >= FALLBACK_MIN_THRESHOLD && score > bestScore) {
                    bestScore = score
                    bestEntry = entry
                }
            }
        }
        return bestEntry?.let { it to bestScore }
    }

    private fun noMatchPlaceholder(food: RecognizedFood) = FoodMatch(
        nomeRiconosciuto = food.nome,
        voceTabellaAbbinata = "",
        nessunaCorrispondenza = true,
        confidenzaAbbinamento = Confidence.BASSO,
    )

    internal companion object {
        const val INSTANT_LOCAL_THRESHOLD = 0.88
        const val FULL_TABLE_THRESHOLD = 80
        const val MAX_AI_CANDIDATES = 60
        const val RECONCILIATION_THRESHOLD = 0.80
        const val FALLBACK_MEDIUM_THRESHOLD = 0.78
        const val FALLBACK_MIN_THRESHOLD = 0.65
        private const val ALIAS_SIMILARITY_WEIGHT = 0.96

        private val COMBINING_DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
        private val ITALIAN_STOPWORDS = setOf(
            "di", "da", "del", "dell", "della", "delle", "dello", "degli", "dei",
            "al", "all", "alla", "alle", "allo", "agli", "ai",
            "con", "e", "ed", "o", "od", "in", "a", "per", "su", "sul", "sulla",
            "tipo", "il", "lo", "la", "i", "gli", "le", "un", "una", "uno",
        )

        /** Formati italiani di pasta secca di semola (multi-parola prima per sostituzione corretta). */
        private val SEMOLA_PASTA_SHAPES: List<String> = listOf(
            "mezze maniche", "gnocchetti sardi", "spaghetti integrali", "penne integrali",
            "fusilli integrali", "rigatoni integrali",
            "spaghettoni", "spaghettini", "spaghetti", "pennette", "pennoni", "penne",
            "rigatoni", "mezzemaniche", "fusilli", "farfalline", "farfalle", "tortiglioni",
            "maccheroni", "bucatini", "linguine", "bavette", "vermicelli", "capellini",
            "paccheri", "calamarata", "caserecce", "trofie", "orecchiette", "conchiglioni",
            "conchiglie", "lumaconi", "lumache", "ditaloni", "ditalini", "sedanini", "sedani",
            "ziti", "candele", "mafaldine", "mafalde", "reginette", "malloreddus", "cavatelli",
            "strozzapreti", "pici", "tonnarelli", "scialatielli", "busiate", "gramigna",
            "garganelli", "tubettini", "tubetti", "stelline", "risoni", "fregola", "radiatori",
            "gemelli", "ruote", "pipette", "pipe", "chiocciole", "eliche", "elicoidali",
            "cellentani", "cavatappi", "bigoli", "trenette", "strascinati", "corzetti",
            "ditali", "anelletti", "bavettine", "gnocchetti",
        )

        /** Formati tipicamente di pasta all'uovo. */
        private val EGG_PASTA_SHAPES: List<String> = listOf(
            "spaghetti alla chitarra", "tagliatelle", "tagliolini", "fettuccine",
            "pappardelle", "tajarin", "maltagliati", "quadrucci", "passatelli",
            "strangozzi", "chitarrine",
        )

        /** Formati di pasta fresca ripiena. */
        private val FILLED_PASTA_SHAPES: List<String> = listOf(
            "tortellini", "tortelloni", "ravioloni", "ravioli", "agnolotti",
            "cappelletti", "cappellacci", "mezzelune", "pansoti", "casoncelli",
            "culurgiones", "anolini", "fagottini", "sacchettini",
        )

        /** Aggettivi descrittivi del formato pasta che non cambiano la voce nutrizionale. */
        private val PASTA_SHAPE_NOISE_TOKENS = setOf(
            "rigate", "rigati", "lisce", "lisci", "mezze", "mezzi", "piccole", "piccoli",
            "grandi", "lunghe", "lunghi", "corte", "corti", "trafilate", "bronzo",
            "artigianali", "artigianale", "al", "dente", "pasta", "grano", "duro",
        )

        private val COOKED_MODIFIER_TOKENS = setOf(
            "cotto", "cotta", "cotti", "cotte", "bollito", "bollita", "bolliti", "bollite",
            "lesso", "lessa", "lessi", "lesse",
        )

        private val RAW_MODIFIER_TOKENS = setOf(
            "crudo", "cruda", "crudi", "crude", "secco", "secca", "secchi", "secche",
        )

        /** Alias culinari italiani per tagli di carne, pesce, latticini, pane e condimenti. */
        private val CULINARY_CUT_ALIASES: List<Pair<String, List<String>>> = listOf(
            // Tagli di carne bovina / vitello
            "entrecote" to listOf("bistecca di manzo costata cotta"),
            "fiorentina" to listOf("bistecca di manzo costata cotta"),
            "costata" to listOf("bistecca di manzo costata cotta"),
            "t bone" to listOf("bistecca di manzo costata cotta"),
            "tomahawk" to listOf("bistecca di manzo costata cotta"),
            "bistecca di manzo" to listOf("bistecca di manzo costata cotta"),
            "tagliata" to listOf("tagliata di manzo cotta"),
            "scamone" to listOf("tagliata di manzo cotta", "controfiletto di manzo cotto"),
            "lombata" to listOf("controfiletto di manzo cotto", "bistecca di manzo costata cotta"),
            "girello" to listOf("roast beef all inglese", "fettina di vitello cotta"),
            "magatello" to listOf("roast beef all inglese", "fettina di vitello cotta"),
            "sottofesa" to listOf("fettina di vitello cotta", "tagliata di manzo cotta"),
            "straccetti di manzo" to listOf("tagliata di manzo cotta"),
            "chateaubriand" to listOf("filetto di manzo cotto"),
            "tournedos" to listOf("filetto di manzo cotto"),
            "filetto di bovino" to listOf("filetto di manzo cotto"),
            "filetto di manzo" to listOf("filetto di manzo cotto"),
            "paillard" to listOf("fettina di vitello cotta"),
            "nodino di vitello" to listOf("fettina di vitello cotta"),
            "fesa di vitello" to listOf("fettina di vitello cotta"),
            "fettina di vitello" to listOf("fettina di vitello cotta"),
            "scaloppina" to listOf("scaloppina di vitello al limone", "fettina di vitello cotta"),
            "scaloppine" to listOf("scaloppina di vitello al limone", "fettina di vitello cotta"),
            "tritato di manzo" to listOf("carne macinata di manzo magra cotta"),
            "macinato di manzo" to listOf("carne macinata di manzo magra cotta"),
            // Pollame
            "sovracoscia di pollo" to listOf("coscia di pollo con pelle cotta", "coscia di pollo senza pelle cotta"),
            "sovracosce di pollo" to listOf("coscia di pollo con pelle cotta", "coscia di pollo senza pelle cotta"),
            "fuso di pollo" to listOf("coscia di pollo con pelle cotta"),
            "fusi di pollo" to listOf("coscia di pollo con pelle cotta"),
            "coscetta di pollo" to listOf("coscia di pollo con pelle cotta"),
            "straccetti di pollo" to listOf("petto di pollo cotto"),
            "bocconcini di pollo" to listOf("petto di pollo cotto"),
            "filetto di pollo" to listOf("petto di pollo cotto"),
            "petto di pollo" to listOf("petto di pollo cotto"),
            "fesa di tacchino" to listOf("fesa di tacchino alla piastra", "petto di tacchino cotto"),
            "fettina di tacchino" to listOf("petto di tacchino cotto"),
            "filetto di tacchino" to listOf("petto di tacchino cotto"),
            "petto di tacchino" to listOf("petto di tacchino cotto"),
            // Suino / ovino
            "lombo di maiale" to listOf("lonza di maiale cotta"),
            "carre di maiale" to listOf("lonza di maiale cotta", "arista di maiale arrosto"),
            "fettine di maiale" to listOf("lonza di maiale cotta"),
            "fettina di maiale" to listOf("lonza di maiale cotta"),
            "bistecca di maiale" to listOf("braciola di maiale cotta"),
            "puntine di maiale" to listOf("costine di maiale cotte"),
            "rosticciana" to listOf("costine di maiale cotte"),
            "costicine" to listOf("costine di maiale cotte"),
            "salamella" to listOf("salsiccia di maiale cotta"),
            "luganega" to listOf("salsiccia di maiale cotta"),
            "salsiccetta" to listOf("salsiccia di maiale cotta"),
            "abbacchio" to listOf("costolette di agnello cotte"),
            "scottadito" to listOf("costolette di agnello cotte"),
            // Tagli di pesce e mare
            "trancio di salmone" to listOf("salmone fresco cotto"),
            "filetto di salmone" to listOf("salmone fresco cotto"),
            "salmone alla piastra" to listOf("salmone fresco cotto"),
            "salmone alla griglia" to listOf("salmone fresco cotto"),
            "salmone al forno" to listOf("salmone fresco cotto"),
            "trancio di tonno" to listOf("tonno fresco cotto"),
            "filetto di tonno" to listOf("tonno fresco cotto"),
            "tagliata di tonno" to listOf("tonno fresco cotto"),
            "trancio di pesce spada" to listOf("pesce spada cotto"),
            "filetto di pesce spada" to listOf("pesce spada cotto"),
            "filetto di merluzzo" to listOf("merluzzo o nasello cotto"),
            "cuore di merluzzo" to listOf("merluzzo o nasello cotto"),
            "filetto di nasello" to listOf("merluzzo o nasello cotto"),
            "filetto di orata" to listOf("orata cotta"),
            "filetto di branzino" to listOf("branzino o spigola cotto"),
            "filetto di spigola" to listOf("branzino o spigola cotto"),
            "gamberoni" to listOf("gamberi o mazzancolle cotti"),
            "gamberetti" to listOf("gamberi o mazzancolle cotti"),
            "code di gambero" to listOf("gamberi o mazzancolle cotti"),
            "anelli di calamaro" to listOf("calamari o totani cotti"),
            // Condimenti, latticini, pane, contorni, riso
            "olio evo" to listOf("olio extravergine d oliva"),
            "olio extravergine" to listOf("olio extravergine d oliva"),
            "olio d oliva" to listOf("olio extravergine d oliva"),
            "olio di oliva" to listOf("olio extravergine d oliva"),
            "parmigiano" to listOf("parmigiano reggiano o grana padano"),
            "grana" to listOf("parmigiano reggiano o grana padano"),
            "pecorino" to listOf("pecorino romano dop"),
            "fiordilatte" to listOf("mozzarella vaccina fior di latte"),
            "fior di latte" to listOf("mozzarella vaccina fior di latte"),
            "bocconcini di mozzarella" to listOf("mozzarella vaccina fior di latte"),
            "pachino" to listOf("pomodorini ciliegino o datterino"),
            "datterini" to listOf("pomodorini ciliegino o datterino"),
            "ciliegini" to listOf("pomodorini ciliegino o datterino"),
            "pane casereccio" to listOf("pane comune tipo 0"),
            "pane rustico" to listOf("pane comune tipo 0"),
            "filone" to listOf("pane comune tipo 0"),
            "pagnotta" to listOf("pane comune tipo 0"),
            "sfilatino" to listOf("pane comune tipo 0"),
            "patatine fritte" to listOf("patate fritte"),
            "french fries" to listOf("patate fritte"),
            "patate arrosto" to listOf("patate al forno"),
            "patate al rosmarino" to listOf("patate al forno"),
            "insalata mista" to listOf("lattuga o insalata verde"),
            "misticanza" to listOf("lattuga o insalata verde"),
            "lattughino" to listOf("lattuga o insalata verde"),
            "insalata iceberg" to listOf("lattuga o insalata verde"),
            "riso bianco" to listOf("riso brillato crudo", "riso brillato cotto"),
            "riso in bianco" to listOf("riso brillato crudo", "riso brillato cotto"),
            "bresaola" to listOf("bresaola della valtellina"),
            "mortadella" to listOf("mortadella di bologna"),
            "guanciale" to listOf("guanciale stagionato"),
            "sugo di pomodoro" to listOf("sugo di pomodoro semplice", "passata di pomodoro"),
            "sugo al pomodoro" to listOf("sugo di pomodoro semplice", "passata di pomodoro"),
            "salsa di pomodoro" to listOf("sugo di pomodoro semplice", "passata di pomodoro"),
        )

        private val COOKING_METHOD_SUFFIXES: List<String> = listOf(
            "alla griglia", "ai ferri", "alla piastra", "al vapore", "in padella",
            "al forno", "saltati in padella", "saltate in padella", "trifolati",
            "trifolate", "grigliati", "grigliate", "arrosto", "al limone", "al rosmarino",
        )

        /**
         * Genera alias culinari italiani canonici per formati di pasta (es. `rigatoni`, `penne
         * rigate`, `spaghetti alla carbonara`, `tagliatelle`, `agnolotti`) e tagli di carne/pesce
         * (es. `entrecôte`, `sovracoscia di pollo`, `trancio di salmone`, `olio EVO`).
         */
        internal fun expandCulinaryAliases(foodName: String): List<String> {
            val raw = normalizeRaw(foodName)
            if (raw.isEmpty()) return emptyList()
            val tokens = raw.split(' ').filter { it.isNotEmpty() }
            val aliases = linkedSetOf<String>()

            val hasCookedModifier = tokens.any { it in COOKED_MODIFIER_TOKENS }
            val hasRawModifier = tokens.any { it in RAW_MODIFIER_TOKENS }
            val stateWordFem = if (hasCookedModifier && !hasRawModifier) "cotta" else "cruda"
            val stateWordMasc = if (hasCookedModifier && !hasRawModifier) "cotto" else "crudo"

            // 1. Formati pasta ripiena (tortellini, ravioli, agnolotti, cappelletti...)
            val matchedFilled = FILLED_PASTA_SHAPES.firstOrNull { containsPhrase(raw, it) }
            if (matchedFilled != null) {
                aliases += "pasta fresca ripiena tortellini ravioli cotta"
                aliases += replacePhrase(raw, matchedFilled, "pasta fresca ripiena")
            }

            // 2. Formati pasta all'uovo (tagliatelle, fettuccine, pappardelle, tajarin...)
            val matchedEgg = EGG_PASTA_SHAPES.firstOrNull { containsPhrase(raw, it) }
            if (matchedEgg != null) {
                val replacedWithPasta = replacePhrase(raw, matchedEgg, "pasta")
                val residualContent = residualPastaTokens(replacedWithPasta)
                if (residualContent.isEmpty()) {
                    aliases += "pasta all uovo $stateWordFem"
                    aliases += "pasta di semola $stateWordFem"
                } else {
                    aliases += replacedWithPasta
                    aliases += "pasta all uovo $stateWordFem"
                }
            }

            // 3. Formati pasta secca di semola (spaghetti, penne, rigatoni, fusilli, mezze maniche...)
            val matchedSemola = SEMOLA_PASTA_SHAPES.firstOrNull { containsPhrase(raw, it) }
            if (matchedSemola != null) {
                val replacedWithPasta = replacePhrase(raw, matchedSemola, "pasta")
                val residualContent = residualPastaTokens(replacedWithPasta)
                when {
                    "integrale" in tokens || "integrali" in tokens -> {
                        aliases += "pasta integrale $stateWordFem"
                    }
                    "senza" in tokens && "glutine" in tokens -> {
                        aliases += "pasta senza glutine di mais e riso $stateWordFem"
                    }
                    "lenticchie" in tokens -> {
                        aliases += "pasta di lenticchie rosse $stateWordFem"
                    }
                    "ceci" in tokens -> {
                        aliases += "pasta di ceci $stateWordFem"
                    }
                    "farro" in tokens -> {
                        aliases += "pasta di farro $stateWordFem"
                    }
                    "uovo" in tokens -> {
                        aliases += "pasta all uovo $stateWordFem"
                    }
                    residualContent.isEmpty() -> {
                        aliases += "pasta di semola $stateWordFem"
                        aliases += "pasta di semola"
                    }
                    else -> {
                        // Es. "spaghetti alla carbonara" -> "pasta alla carbonara"
                        aliases += replacedWithPasta
                        // Se il formato aveva "rigate"/"lisce" accanto al condimento, puliscilo
                        val cleanedDish = replacedWithPasta
                            .split(' ')
                            .filter { it !in setOf("rigate", "rigati", "lisce", "lisci", "mezze", "mezzi") }
                            .joinToString(" ")
                        if (cleanedDish.isNotBlank() && cleanedDish != replacedWithPasta) {
                            aliases += cleanedDish
                        }
                    }
                }
            } else if ("pasta" in tokens && matchedEgg == null && matchedFilled == null) {
                val residualContent = residualPastaTokens(raw)
                if (residualContent.isEmpty()) {
                    when {
                        "integrale" in tokens || "integrali" in tokens -> aliases += "pasta integrale $stateWordFem"
                        "uovo" in tokens -> aliases += "pasta all uovo $stateWordFem"
                        else -> aliases += "pasta di semola $stateWordFem"
                    }
                }
            }

            // 4. Riso senza stato esplicito -> privilegia crudo (o cotto se esplicitamente cotto)
            if ("riso" in tokens && "insalata" !in tokens && "sushi" !in tokens && "soffiato" !in tokens && "gallette" !in tokens && "farina" !in tokens && "bevanda" !in tokens && "noodles" !in tokens) {
                when {
                    "basmati" in tokens -> aliases += "riso basmati $stateWordMasc"
                    "venere" in tokens || "nero" in tokens -> aliases += "riso venere nero $stateWordMasc"
                    "integrale" in tokens -> aliases += "riso integrale $stateWordMasc"
                    "parboiled" in tokens -> aliases += "riso parboiled $stateWordMasc"
                    "carnaroli" in tokens || "arborio" in tokens || "vialone" in tokens -> aliases += "riso carnaroli o arborio $stateWordMasc"
                    tokens.size <= 2 -> aliases += "riso brillato $stateWordMasc"
                }
            }

            // 5. Tagli di carne/pesce e sinonimi culinari italiani
            for ((phrase, targets) in CULINARY_CUT_ALIASES) {
                if (containsPhrase(raw, phrase)) {
                    for (target in targets) {
                        val adjusted = if (hasRawModifier && !hasCookedModifier) {
                            target.replace(" cotta", " cruda").replace(" cotto", " crudo")
                        } else if (hasCookedModifier && !hasRawModifier) {
                            target.replace(" cruda", " cotta").replace(" crudo", " cotto")
                        } else {
                            target
                        }
                        aliases += adjusted
                    }
                }
            }

            // 6. Rimozione del metodo di cottura generico (es. "petto di pollo alla griglia" -> "petto di pollo cotto")
            for (suffix in COOKING_METHOD_SUFFIXES) {
                if (containsPhrase(raw, suffix)) {
                    val stripped = replacePhrase(raw, suffix, "").trim()
                    if (stripped.isNotBlank() && stripped != raw) {
                        aliases += "$stripped cotto"
                        aliases += "$stripped cotta"
                        aliases += stripped
                    }
                }
            }

            aliases.remove(raw)
            return aliases.toList()
        }

        private fun residualPastaTokens(normalizedWithPasta: String): List<String> =
            normalizedWithPasta
                .split(' ')
                .filter {
                    it.isNotEmpty() &&
                        it !in ITALIAN_STOPWORDS &&
                        it !in PASTA_SHAPE_NOISE_TOKENS &&
                        it !in COOKED_MODIFIER_TOKENS &&
                        it !in RAW_MODIFIER_TOKENS &&
                        it !in setOf("semola", "integrale", "integrali", "uovo", "fresca", "fresco")
                }

        private fun containsPhrase(normalizedText: String, phrase: String): Boolean {
            if (normalizedText == phrase) return true
            return " $normalizedText ".contains(" $phrase ")
        }

        private fun replacePhrase(normalizedText: String, phrase: String, replacement: String): String =
            " $normalizedText "
                .replace(" $phrase ", if (replacement.isEmpty()) " " else " $replacement ")
                .trim()
                .replace(Regex("\\s+"), " ")

        /**
         * Similarità effettiva che combina la similarità lessicale diretta con gli alias culinari
         * italiani (leggermente scontati a partire da `0.96` con decadimento per priorità così una
         * corrispondenza letterale vince su un alias e l'alias primario vince sui fallback).
         */
        internal fun effectiveSimilarity(foodName: String, tableEntryName: String): Double {
            val direct = similarity(foodName, tableEntryName)
            if (direct >= 1.0) return 1.0
            val aliases = expandCulinaryAliases(foodName)
            if (aliases.isEmpty()) return direct
            var aliasBest = 0.0
            aliases.forEachIndexed { index, alias ->
                val weight = (ALIAS_SIMILARITY_WEIGHT - index * 0.005).coerceAtLeast(0.88)
                val score = similarity(alias, tableEntryName) * weight
                if (score > aliasBest) {
                    aliasBest = score
                }
            }
            return max(direct, aliasBest).coerceIn(0.0, 1.0)
        }

        /**
         * Normalizzazione base: NFD strip di accenti/diacritici, minuscolo, rimozione punteggiatura
         * e compressione spazi.
         */
        internal fun normalizeRaw(value: String): String {
            val nfd = Normalizer.normalize(value, Normalizer.Form.NFD)
            val stripped = COMBINING_DIACRITICS_REGEX.replace(nfd, "")
            return NON_ALNUM_REGEX.replace(stripped.lowercase(Locale.ROOT), " ").trim()
        }

        /**
         * Normalizzazione con gestione leggera del plurale/genere italiano per token.
         */
        internal fun normalizeStemmed(value: String): String {
            val raw = normalizeRaw(value)
            if (raw.isEmpty()) return ""
            return raw.split(' ').filter { it.isNotEmpty() }.joinToString(" ") { stemItalianToken(it) }
        }

        internal fun stemItalianToken(token: String): String {
            if (token.length < 4 || token.any { it.isDigit() }) return token
            if (token == "uova" || token == "uovo") return "uov"
            return when {
                token.length >= 6 && token.endsWith("cchio") -> token.dropLast(3)
                token.length >= 6 && token.endsWith("cchi") -> token.dropLast(2)
                token.length >= 6 && (token.endsWith("chia") || token.endsWith("chie")) -> token.dropLast(2)
                token.length >= 5 && token.endsWith("che") -> token.dropLast(3) + "ca"
                token.length >= 5 && token.endsWith("ghe") -> token.dropLast(3) + "ga"
                token.length >= 5 && token.endsWith("chi") -> token.dropLast(2)
                token.length >= 5 && token.endsWith("ghi") -> token.dropLast(2)
                token.length >= 5 && (token.endsWith("cia") || token.endsWith("cie")) -> token.dropLast(2)
                token.length >= 5 && (token.endsWith("gia") || token.endsWith("gie")) -> token.dropLast(2)
                token.endsWith("ca") || token.endsWith("ga") -> token // mantiene distinto es. "pesca" da "pesce"
                token.endsWith("ce") || token.endsWith("ci") -> token.dropLast(1)
                token.endsWith("ge") || token.endsWith("gi") -> token.dropLast(1)
                token.endsWith("a") || token.endsWith("e") || token.endsWith("i") || token.endsWith("o") -> token.dropLast(1)
                else -> token
            }
        }

        internal fun contentTokens(value: String): List<String> {
            val rawTokens = normalizeRaw(value).split(' ').filter { it.isNotEmpty() }
            if (rawTokens.isEmpty()) return emptyList()
            val filtered = rawTokens.filter { it !in ITALIAN_STOPWORDS }.map { stemItalianToken(it) }
            return if (filtered.isNotEmpty()) filtered else rawTokens.map { stemItalianToken(it) }
        }

        /**
         * Calcola una similarità lessicale in `[0.0, 1.0]` combinando:
         * - uguaglianza esatta normalizzata/stemmed (`1.0`);
         * - equivalenza esatta dei token di contenuto (`0.95`);
         * - Dice / F1 sui token di contenuto (con tolleranza per piccoli typo su parole >= 5 lettere);
         * - contenimento di sottosequenza di token pesato sul rapporto di lunghezza/token;
         * - similarità di Levenshtein su stringhe sufficientemente lunghe (>= 6 caratteri).
         */
        internal fun similarity(a: String, b: String): Double {
            val rawA = normalizeRaw(a)
            val rawB = normalizeRaw(b)
            if (rawA.isEmpty() || rawB.isEmpty()) return 0.0
            if (rawA == rawB) return 1.0

            val stemA = normalizeStemmed(a)
            val stemB = normalizeStemmed(b)
            if (stemA == stemB) return 1.0

            val tokensA = contentTokens(a).toSet()
            val tokensB = contentTokens(b).toSet()
            if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0
            if (tokensA == tokensB) return 0.95

            var matchedWeight = 0.0
            for (ta in tokensA) {
                if (ta in tokensB) {
                    matchedWeight += 1.0
                } else if (ta.length >= 5) {
                    val bestTokenSim = tokensB
                        .filter { it.length >= 5 }
                        .maxOfOrNull { levenshteinSimilarity(ta, it) }
                        ?: 0.0
                    if (bestTokenSim >= 0.85) {
                        matchedWeight += bestTokenSim
                    }
                }
            }
            val dice = (2.0 * matchedWeight) / (tokensA.size + tokensB.size)

            val containment = computeContainmentScore(stemA, stemB, tokensA, tokensB)

            val minLen = min(stemA.length, stemB.length)
            val levScore = if (minLen >= 6) {
                levenshteinSimilarity(stemA, stemB)
            } else {
                0.0
            }

            return max(dice, max(containment, levScore)).coerceIn(0.0, 1.0)
        }

        private fun computeContainmentScore(
            stemA: String,
            stemB: String,
            tokensA: Set<String>,
            tokensB: Set<String>,
        ): Double {
            val smallerTokens = if (tokensA.size <= tokensB.size) tokensA else tokensB
            val largerTokens = if (tokensA.size <= tokensB.size) tokensB else tokensA
            val allContained = smallerTokens.all { it in largerTokens }
            if (!allContained) return 0.0

            val lenRatio = min(stemA.length, stemB.length).toDouble() / max(stemA.length, stemB.length).toDouble()
            val tokenRatio = smallerTokens.size.toDouble() / largerTokens.size.toDouble()
            return if (smallerTokens.size >= 2 || lenRatio >= 0.78) {
                0.5 + 0.5 * ((lenRatio + tokenRatio) / 2.0)
            } else {
                0.4 + 0.4 * lenRatio
            }
        }

        /**
         * Seleziona al massimo [MAX_AI_CANDIDATES] (60) candidati per tabella se la tabella ha più
         * di [FULL_TABLE_THRESHOLD] (80) righe, distribuendo gli slot in **round-robin** fra tutti
         * gli alimenti ancora in sospeso (ordinati per [effectiveSimilarity] decrescente verso
         * ciascun alimento) così un alimento con decine di voci affini non oscura gli altri.
         */
        internal fun selectCandidatesForTable(
            pendingFoods: List<RecognizedFood>,
            tableEntries: List<NormalizedFoodEntry>,
        ): List<NormalizedFoodEntry> {
            if (tableEntries.size <= FULL_TABLE_THRESHOLD) return tableEntries
            if (pendingFoods.isEmpty()) return tableEntries.take(MAX_AI_CANDIDATES)

            val rankedPerFood: List<List<Int>> = pendingFoods.map { food ->
                tableEntries.indices
                    .map { idx -> idx to effectiveSimilarity(food.nome, tableEntries[idx].nome) }
                    .sortedWith(compareByDescending<Pair<Int, Double>> { it.second }.thenBy { it.first })
                    .map { it.first }
            }

            val selectedIndices = LinkedHashSet<Int>(MAX_AI_CANDIDATES)
            val cursors = IntArray(pendingFoods.size)
            while (selectedIndices.size < MAX_AI_CANDIDATES) {
                var addedInRound = false
                for (foodIdx in rankedPerFood.indices) {
                    if (selectedIndices.size >= MAX_AI_CANDIDATES) break
                    val ranked = rankedPerFood[foodIdx]
                    var cursor = cursors[foodIdx]
                    while (cursor < ranked.size && ranked[cursor] in selectedIndices) {
                        cursor++
                    }
                    if (cursor < ranked.size) {
                        selectedIndices.add(ranked[cursor])
                        cursors[foodIdx] = cursor + 1
                        addedInRound = true
                    } else {
                        cursors[foodIdx] = ranked.size
                    }
                }
                if (!addedInRound) break
            }

            return selectedIndices.map { tableEntries[it] }
        }

        internal fun levenshteinSimilarity(s1: String, s2: String): Double {
            val maxLen = max(s1.length, s2.length)
            if (maxLen == 0) return 1.0
            val dist = levenshteinDistance(s1, s2)
            return (1.0 - dist.toDouble() / maxLen.toDouble()).coerceIn(0.0, 1.0)
        }

        private fun levenshteinDistance(s1: String, s2: String): Int {
            val m = s1.length
            val n = s2.length
            var prev = IntArray(n + 1) { it }
            var curr = IntArray(n + 1)
            for (i in 1..m) {
                curr[0] = i
                val c1 = s1[i - 1]
                for (j in 1..n) {
                    val cost = if (c1 == s2[j - 1]) 0 else 1
                    curr[j] = min(
                        min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost,
                    )
                }
                val tmp = prev
                prev = curr
                curr = tmp
            }
            return prev[n]
        }
    }
}
