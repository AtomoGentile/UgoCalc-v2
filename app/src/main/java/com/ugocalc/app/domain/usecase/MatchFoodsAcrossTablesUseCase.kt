package com.ugocalc.app.domain.usecase

import com.ugocalc.app.data.local.data.StarterFoodDatabase
import com.ugocalc.app.data.local.db.entity.NormalizationStatus
import com.ugocalc.app.data.remote.ai.AiOrchestrator
import com.ugocalc.app.data.remote.ai.client.AiCallException
import com.ugocalc.app.data.remote.ai.dto.MatchingInputFoodDto
import com.ugocalc.app.data.remote.ai.dto.MatchingInputTableEntryDto
import com.ugocalc.app.data.repository.TableRepository
import com.ugocalc.app.data.repository.mapEntryToDomain
import com.ugocalc.app.domain.inference.m7.CookingBasisResolver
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Passaggio 3 (§5) con matching ibrido in 4 fasi:
 * 1. **Match locale istantaneo**: risolve subito senza chiamate AI le corrispondenze esatte
 *    normalizzate o con forte sovrapposizione lessicale (>= 0.88), rispettando la priorità
 *    tra le tabelle, la coerenza crudo/cotto e bloccando collisioni tra categorie incompatibili.
 * 2. **Match AI con candidati semantici e quota equa per alimento**: per gli alimenti residui
 *    espande i sinonimi culinari italiani (es. "sedanini"/"maccheroni" -> "Pasta di semola") e la
 *    categoria CREA, selezionando i migliori candidati in round-robin tra gli alimenti in sospeso
 *    così le tabelle grandi (600+ voci) includono sempre le voci pertinenti senza mai saturare il
 *    contesto né affamare gli altri alimenti del piatto.
 * 3. **Riconciliazione tollerante + guardia semantica**: riallinea `nomeRiconosciuto` e
 *    `voceTabellaAbbinata` ignorando accenti/maiuscole/punteggiatura, scarta eventuali allucinazioni
 *    tra categorie incompatibili (es. "Sedanini" -> "Sedano") e allinea le varianti `(cotta)`/`(cruda)`
 *    quando il peso è espresso a crudo ed esiste la variante cruda nella stessa tabella.
 * 4. **Fallback locale resiliente**: se una chiamata AI fallisce ([AiCallException]), recupera il
 *    miglior match semantico/fuzzy locale fra tutte le tabelle (>= 0.65: `MEDIO` se >= 0.78, altrimenti `BASSO`).
 */
class MatchFoodsAcrossTablesUseCase internal constructor(
    private val loadDoneTablesWithEntries: suspend () -> List<List<NormalizedFoodEntry>>,
    private val runAiMatching: suspend (AiModel, String, String, String?) -> MatchingResult,
    private val json: Json,
) {
    @Inject
    constructor(
        tableRepository: TableRepository,
        aiOrchestrator: AiOrchestrator,
        json: Json,
    ) : this(
        loadDoneTablesWithEntries = {
            tableRepository.getAllTablesByPriority()
                .filter { it.normalizationStatus == NormalizationStatus.DONE }
                .map { table -> tableRepository.getEntriesForTable(table.id).map(::mapEntryToDomain) }
                .filter { it.isNotEmpty() }
        },
        runAiMatching = { model, listaJson, tabellaJson, sessionId ->
            aiOrchestrator.runMatching(model, listaJson, tabellaJson, sessionId)
        },
        json = json,
    )

    suspend operator fun invoke(
        recognizedFoods: List<RecognizedFood>,
        referenceModel: AiModel,
        sessionId: String? = null,
    ): List<CalculatedFoodLine> {
        if (recognizedFoods.isEmpty()) return emptyList()

        val tables = loadDoneTablesWithEntries().filter { it.isNotEmpty() }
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

        // ── Fase 1: Match locale istantaneo in ordine di priorità tabelle ──────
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

        // ── Fase 2 & 3: Match AI con filtro candidati semantico + riconciliazione ─
        var anyAiCallFailed = false
        for (tableEntries in tables) {
            if (pendingIndices.isEmpty()) break

            val pendingFoods = pendingIndices.map { recognizedFoods[it] }
            val candidates = selectCandidatesForTable(pendingFoods, tableEntries)

            val listaAlimentiJson = json.encodeToString(
                pendingFoods.map {
                    MatchingInputFoodDto(
                        nome = it.nome,
                        pesoStimatoG = it.pesoStimatoG,
                        basePeso = ItalianFoodTaxonomy.inferWeightBasis(it.nome).wireValue,
                    )
                }
            )
            val tabellaJson = json.encodeToString(
                candidates.map { MatchingInputTableEntryDto(it.nome, it.choPer100g, it.grassiPer100g, it.proteinePer100g) }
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
                val rawEntry = findBestTableEntry(aiMatch.voceTabellaAbbinata, candidates)
                    ?: findBestTableEntry(aiMatch.voceTabellaAbbinata, tableEntries)
                if (rawEntry == null || ItalianFoodTaxonomy.isIncompatibleCategoryPair(food.nome, rawEntry.nome)) {
                    nextPending += idx
                } else {
                    val alignedEntry = alignCookingBasisIfNeeded(food.nome, rawEntry, tableEntries)
                    resolved[idx] = aiMatch.copy(
                        nomeRiconosciuto = food.nome,
                        voceTabellaAbbinata = alignedEntry.nome,
                    ) to alignedEntry
                }
            }
            pendingIndices.clear()
            pendingIndices += nextPending
        }

        // ── Fase 4: Fallback semantico/fuzzy locale se almeno una chiamata AI è fallita ──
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

    private fun findInstantLocalMatch(
        foodName: String,
        tables: List<List<NormalizedFoodEntry>>,
    ): NormalizedFoodEntry? {
        val expectedBasis = ItalianFoodTaxonomy.inferWeightBasis(foodName)
        for (tableEntries in tables) {
            var bestEntry: NormalizedFoodEntry? = null
            var bestScore = 0.0
            var bestBasisMatches = false
            for (entry in tableEntries) {
                if (ItalianFoodTaxonomy.isIncompatibleCategoryPair(foodName, entry.nome)) continue
                val score = similarity(foodName, entry.nome)
                if (score < INSTANT_LOCAL_THRESHOLD) continue
                val basisMatches = matchesExpectedBasis(entry, expectedBasis)
                val isBetter = when {
                    bestEntry == null -> true
                    score > bestScore + BASIS_TIE_EPSILON -> true
                    abs(score - bestScore) <= BASIS_TIE_EPSILON && basisMatches && !bestBasisMatches -> true
                    else -> false
                }
                if (isBetter) {
                    bestScore = score
                    bestEntry = entry
                    bestBasisMatches = basisMatches
                    if (score >= 1.0 && basisMatches) break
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
            val score = similarity(matchedTableName, entry.nome)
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
        val expectedBasis = ItalianFoodTaxonomy.inferWeightBasis(foodName)
        var bestEntry: NormalizedFoodEntry? = null
        var bestScore = 0.0
        var bestBasisMatches = false
        for (tableEntries in tables) {
            for (entry in tableEntries) {
                val score = semanticSimilarity(foodName, entry.nome)
                if (score < FALLBACK_MIN_THRESHOLD) continue
                val basisMatches = matchesExpectedBasis(entry, expectedBasis)
                val isBetter = when {
                    bestEntry == null -> true
                    score > bestScore + BASIS_TIE_EPSILON -> true
                    abs(score - bestScore) <= BASIS_TIE_EPSILON && basisMatches && !bestBasisMatches -> true
                    else -> false
                }
                if (isBetter) {
                    bestScore = score
                    bestEntry = entry
                    bestBasisMatches = basisMatches
                }
            }
        }
        return bestEntry?.let { it to bestScore }
    }

    private fun alignCookingBasisIfNeeded(
        foodName: String,
        matchedEntry: NormalizedFoodEntry,
        tableEntries: List<NormalizedFoodEntry>,
    ): NormalizedFoodEntry {
        val expectedBasis = ItalianFoodTaxonomy.inferWeightBasis(foodName)
        if (expectedBasis != ItalianFoodTaxonomy.WeightBasis.RAW) return matchedEntry
        if (CookingBasisResolver.isEntryCooked(matchedEntry) != true) return matchedEntry
        return findRawSiblingEntry(matchedEntry, tableEntries) ?: matchedEntry
    }

    private fun findRawSiblingEntry(
        cookedEntry: NormalizedFoodEntry,
        tableEntries: List<NormalizedFoodEntry>,
    ): NormalizedFoodEntry? {
        val cookedBase = stripCookingStateTokens(cookedEntry.nome)
        if (cookedBase.isEmpty()) return null
        return tableEntries.firstOrNull { candidate ->
            candidate !== cookedEntry &&
                CookingBasisResolver.isEntryCooked(candidate) == false &&
                stripCookingStateTokens(candidate.nome) == cookedBase
        }
    }

    private fun matchesExpectedBasis(
        entry: NormalizedFoodEntry,
        expectedBasis: ItalianFoodTaxonomy.WeightBasis,
    ): Boolean = when (expectedBasis) {
        ItalianFoodTaxonomy.WeightBasis.RAW -> CookingBasisResolver.isEntryCooked(entry) == false
        ItalianFoodTaxonomy.WeightBasis.COOKED_OR_READY -> CookingBasisResolver.isEntryCooked(entry) != false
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
        const val PER_FOOD_AI_CANDIDATES = 25
        const val MAX_MULTI_FOOD_AI_CANDIDATES = 140
        const val RECONCILIATION_THRESHOLD = 0.80
        const val FALLBACK_MEDIUM_THRESHOLD = 0.78
        const val FALLBACK_MIN_THRESHOLD = 0.65
        private const val BASIS_TIE_EPSILON = 0.02
        private const val ALIAS_SCORE_FACTOR = 0.96
        private const val CATEGORY_BOOST = 0.15
        private const val BASIS_BONUS = 0.02

        private val COMBINING_DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
        private val ITALIAN_STOPWORDS = setOf(
            "di", "da", "del", "dell", "della", "delle", "dello", "degli", "dei",
            "al", "all", "alla", "alle", "allo", "agli", "ai",
            "con", "e", "ed", "o", "od", "in", "a", "per", "su", "sul", "sulla",
            "tipo", "il", "lo", "la", "i", "gli", "le", "un", "una", "uno",
        )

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

        private val COOKING_STATE_TOKENS = setOf(
            "cruda", "crudo", "crude", "crudi",
            "secca", "secco", "secche", "secchi",
            "cotta", "cotto", "cotte", "cotti",
            "bollita", "bollito", "bollite", "bolliti",
            "lessa", "lesso", "lesse", "lessi",
            "lessata", "lessato", "lessate", "lessati",
        )

        internal fun stripCookingStateTokens(value: String): String =
            normalizeRaw(value)
                .split(' ')
                .filter { it.isNotEmpty() && it !in COOKING_STATE_TOKENS }
                .joinToString(" ")

        /**
         * Similarità semantica in `[0.0, 1.0]` tra un alimento riconosciuto e una voce di tabella:
         * - restituisce `0.0` per coppie di categorie palesemente incompatibili (es. "Sedanini" vs "Sedano");
         * - combina la similarità lessicale diretta con quella degli alias culinari italiani
         *   (es. "Sedanini" / "Maccheroni" -> "Pasta di semola (cruda)").
         */
        internal fun semanticSimilarity(foodName: String, entryName: String): Double {
            if (ItalianFoodTaxonomy.isIncompatibleCategoryPair(foodName, entryName)) return 0.0
            val direct = similarity(foodName, entryName)
            val aliases = ItalianFoodTaxonomy.expandSemanticAliases(foodName)
            if (aliases.isEmpty()) return direct
            val bestAlias = aliases.mapIndexed { idx, alias ->
                val factor = (ALIAS_SCORE_FACTOR - idx * 0.005).coerceAtLeast(0.85)
                similarity(alias, entryName) * factor
            }.maxOrNull() ?: 0.0
            return max(direct, bestAlias).coerceIn(0.0, 1.0)
        }

        /**
         * Seleziona i candidati più rilevanti per tabella quando la tabella supera [FULL_TABLE_THRESHOLD]
         * (80) righe:
         * - calcola per ciascun alimento in sospeso uno score semantico (lessicale + alias culinari
         *   italiani + affinità di categoria CREA + preferenza base cruda/cotta), escludendo collisioni
         *   tra categorie incompatibili;
         * - fonde i ranking per alimento in round-robin così nessun alimento satura la quota a danno
         *   degli altri;
         * - mantiene il tetto a [MAX_AI_CANDIDATES] (60) per un singolo alimento e scala fino a
         *   [MAX_MULTI_FOOD_AI_CANDIDATES] (140) per pasti multi-alimento.
         */
        internal fun selectCandidatesForTable(
            pendingFoods: List<RecognizedFood>,
            tableEntries: List<NormalizedFoodEntry>,
        ): List<NormalizedFoodEntry> {
            if (tableEntries.size <= FULL_TABLE_THRESHOLD) return tableEntries
            if (pendingFoods.isEmpty()) return tableEntries.take(MAX_AI_CANDIDATES)

            val candidateLimit = max(
                MAX_AI_CANDIDATES,
                pendingFoods.size * PER_FOOD_AI_CANDIDATES,
            ).coerceAtMost(min(tableEntries.size, MAX_MULTI_FOOD_AI_CANDIDATES))

            val entryCategories = tableEntries.map { StarterFoodDatabase.categoryForFoodName(it.nome) }
            val entryCookedFlags = tableEntries.map { CookingBasisResolver.isEntryCooked(it) }

            val rankedPerFood: List<List<Int>> = pendingFoods.map { food ->
                val aliases = ItalianFoodTaxonomy.expandSemanticAliases(food.nome)
                val relevantCategories = ItalianFoodTaxonomy.relevantCategories(food.nome)
                val expectedBasis = ItalianFoodTaxonomy.inferWeightBasis(food.nome)

                tableEntries.indices
                    .map { idx ->
                        val entry = tableEntries[idx]
                        val score = candidateRelevanceScore(
                            foodName = food.nome,
                            aliases = aliases,
                            relevantCategories = relevantCategories,
                            expectedBasis = expectedBasis,
                            entry = entry,
                            entryCategory = entryCategories[idx],
                            entryCooked = entryCookedFlags[idx],
                        )
                        idx to score
                    }
                    .sortedWith(compareByDescending<Pair<Int, Double>> { it.second }.thenBy { it.first })
                    .map { it.first }
            }

            // Fusione equa in round-robin fra tutti gli alimenti in sospeso
            val selectedIndices = LinkedHashSet<Int>(candidateLimit)
            val cursors = IntArray(rankedPerFood.size)
            while (selectedIndices.size < candidateLimit) {
                var progressed = false
                for (foodIdx in rankedPerFood.indices) {
                    if (selectedIndices.size >= candidateLimit) break
                    val ranked = rankedPerFood[foodIdx]
                    while (cursors[foodIdx] < ranked.size) {
                        val candidateIdx = ranked[cursors[foodIdx]++]
                        if (selectedIndices.add(candidateIdx)) {
                            progressed = true
                            break
                        }
                    }
                }
                if (!progressed) break
            }

            return selectedIndices.map { tableEntries[it] }
        }

        private fun candidateRelevanceScore(
            foodName: String,
            aliases: List<String>,
            relevantCategories: Set<StarterFoodDatabase.ItalianFoodCategory>,
            expectedBasis: ItalianFoodTaxonomy.WeightBasis,
            entry: NormalizedFoodEntry,
            entryCategory: StarterFoodDatabase.ItalianFoodCategory?,
            entryCooked: Boolean?,
        ): Double {
            if (ItalianFoodTaxonomy.isIncompatibleCategoryPair(foodName, entry.nome)) return 0.0
            val direct = similarity(foodName, entry.nome)
            val aliasBest = if (aliases.isEmpty()) 0.0 else {
                aliases.mapIndexed { idx, alias ->
                    val factor = (ALIAS_SCORE_FACTOR - idx * 0.005).coerceAtLeast(0.85)
                    similarity(alias, entry.nome) * factor
                }.maxOrNull() ?: 0.0
            }
            var score = max(direct, aliasBest)
            if (entryCategory != null && entryCategory in relevantCategories) {
                score = max(score, min(0.75, score + CATEGORY_BOOST))
            }
            val basisAligned = when (expectedBasis) {
                ItalianFoodTaxonomy.WeightBasis.RAW -> entryCooked == false
                ItalianFoodTaxonomy.WeightBasis.COOKED_OR_READY -> entryCooked == true
            }
            if (basisAligned && score > 0.0) {
                score = min(1.0, score + BASIS_BONUS)
            }
            return score.coerceIn(0.0, 1.0)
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
