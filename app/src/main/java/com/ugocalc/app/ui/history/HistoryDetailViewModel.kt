package com.ugocalc.app.ui.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ugocalc.app.data.local.db.entity.AnalysisHistoryEntity
import com.ugocalc.app.data.local.db.entity.V2AnalysisRecordEntity
import com.ugocalc.app.data.repository.HistoryRepository
import com.ugocalc.app.data.repository.SettingsRepository
import com.ugocalc.app.data.repository.V2TelemetryRepository
import com.ugocalc.app.domain.glycemic.GlycemicCurveCalculator
import com.ugocalc.app.domain.glycemic.GlycemicSimulationResult
import com.ugocalc.app.domain.model.CalculatedFoodLine
import com.ugocalc.app.domain.model.Confidence
import com.ugocalc.app.domain.model.FoodMatch
import com.ugocalc.app.domain.model.NormalizedFoodEntry
import com.ugocalc.app.domain.usecase.MatchFoodsAcrossTablesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class HistoryDetailUiState(
    val foodTitle: String = "",
    val analyzedAtEpochMillis: Long? = null,
    val sessionMode: String = "",
    val totalChoG: Double = 0.0,
    val totalProteineG: Double = 0.0,
    val totalGrassiG: Double = 0.0,
    val glycemicLoad: Double = 0.0,
    val modelNames: List<String> = emptyList(),
    val lines: List<CalculatedFoodLine> = emptyList(),
    val excludedCount: Int = 0,
    val v2Record: V2AnalysisRecordEntity? = null,
    val glycemicSimulation: GlycemicSimulationResult? = null,
    val targetPostPrandialMaxMgDl: Double = 140.0,
    val isRematching: Boolean = false,
    val rematchFeedback: String? = null,
)

@HiltViewModel
class HistoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val historyRepository: HistoryRepository,
    private val telemetryRepository: V2TelemetryRepository,
    private val settingsRepository: SettingsRepository,
    private val matchFoodsAcrossTables: MatchFoodsAcrossTablesUseCase,
    private val json: Json,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryDetailUiState())
    val uiState: StateFlow<HistoryDetailUiState> = _uiState.asStateFlow()

    private val loadedEntryFlow = MutableStateFlow<Triple<AnalysisHistoryEntity, List<CalculatedFoodLine>, V2AnalysisRecordEntity?>?>(null)
    private val baselineOverrideFlow = MutableStateFlow<Int?>(null)
    private val rematchStatusFlow = MutableStateFlow<Pair<Boolean, String?>>(false to null)
    private var _historyId: Long = 0

    init {
        val historyId = checkNotNull(savedStateHandle.get<String>("historyId")).toLong()
        _historyId = historyId
        viewModelScope.launch {
            val entry = historyRepository.getById(historyId) ?: return@launch
            val v2Record = entry.sessionId?.let { telemetryRepository.getBySessionId(it) }
            val lines = runCatching {
                json.decodeFromString<List<CalculatedFoodLine>>(entry.detailsJson)
            }.getOrDefault(emptyList())
            loadedEntryFlow.value = Triple(entry, lines, v2Record)
        }

        combine(
            loadedEntryFlow,
            settingsRepository.settings.map { it.toGlycemicProfile() to it.showGlycemicCurve }.distinctUntilChanged(),
            baselineOverrideFlow,
            rematchStatusFlow,
        ) { loaded, (profile, showCurve), overrideMgDl, (isRematching, rematchFeedback) ->
            val (entry, lines, v2Record) = loaded ?: return@combine null
            val effectiveProfile = if (overrideMgDl != null) {
                profile.copy(baselineGlucoseMgDl = overrideMgDl.toDouble())
            } else {
                profile
            }
            val sim = if (showCurve) {
                if (lines.any { !it.isExcluded }) {
                    GlycemicCurveCalculator.simulateMeal(lines, effectiveProfile)
                } else {
                    GlycemicCurveCalculator.simulateFromTotals(
                        choG = entry.totalChoG,
                        grassiG = entry.totalGrassiG,
                        proteineG = entry.totalProteineG,
                        glycemicLoad = entry.glycemicLoad.takeIf { it > 0.0 },
                        profile = effectiveProfile,
                    )
                }
            } else {
                null
            }
            HistoryDetailUiState(
                foodTitle = entry.foodTitle,
                analyzedAtEpochMillis = entry.analyzedAtEpochMillis,
                sessionMode = entry.sessionMode,
                totalChoG = entry.totalChoG,
                totalProteineG = entry.totalProteineG,
                totalGrassiG = entry.totalGrassiG,
                glycemicLoad = entry.glycemicLoad.takeIf { it > 0.0 } ?: sim?.totalGlycemicLoad ?: 0.0,
                modelNames = runCatching {
                    json.decodeFromString<List<String>>(entry.modelDisplayNamesJson)
                }.getOrDefault(emptyList()),
                lines = lines,
                excludedCount = lines.count { it.isExcluded },
                v2Record = v2Record,
                glycemicSimulation = sim,
                targetPostPrandialMaxMgDl = effectiveProfile.targetPostPrandialMaxMgDl,
                isRematching = isRematching,
                rematchFeedback = rematchFeedback,
            )
        }
            .onEach { state -> if (state != null) _uiState.value = state }
            .launchIn(viewModelScope)
    }

    fun adjustBaselineBy(delta: Int) {
        val currentBaseline = baselineOverrideFlow.value
            ?: _uiState.value.glycemicSimulation?.baselineMgDl?.toInt()
            ?: 90
        baselineOverrideFlow.value = (currentBaseline + delta).coerceIn(65, 180)
    }

    /**
     * Riabbinamento 1-tap di tutti gli alimenti esclusi in questo pasto storico usando
     * le tabelle locali + alias culinari italiani + fallback CREA in-memory.
     */
    fun rematchAllExcluded() {
        val loaded = loadedEntryFlow.value ?: return
        val (entry, lines, v2Record) = loaded
        val excludedIndices = lines.indices.filter { lines[it].isExcluded }
        if (excludedIndices.isEmpty() || rematchStatusFlow.value.first) return

        rematchStatusFlow.value = true to null
        viewModelScope.launch {
            val rematched = withContext(Dispatchers.IO) {
                val foodsToMatch = excludedIndices.map { lines[it].recognizedFood }
                matchFoodsAcrossTables.matchLocallyOnly(foodsToMatch)
            }
            val updatedLines = lines.toMutableList()
            var resolvedCount = 0
            excludedIndices.forEachIndexed { offset, lineIndex ->
                val candidate = rematched.getOrNull(offset)
                if (candidate != null && !candidate.isExcluded) {
                    updatedLines[lineIndex] = candidate
                    resolvedCount++
                }
            }
            if (resolvedCount > 0) {
                val updatedEntry = withContext(Dispatchers.IO) {
                    historyRepository.updateAnalysisLines(entry, updatedLines)
                }
                loadedEntryFlow.value = Triple(updatedEntry, updatedLines, v2Record)
                val msg = if (resolvedCount == 1) {
                    "1 alimento abbinato automaticamente"
                } else {
                    "$resolvedCount alimenti abbinati automaticamente"
                }
                rematchStatusFlow.value = false to msg
            } else {
                rematchStatusFlow.value = false to "Nessuna corrispondenza automatica: scegli dalla tabella qui sotto."
            }
        }
    }

    /** Riabbinamento 1-tap di una singola riga esclusa. */
    fun rematchSingleLine(lineIndex: Int) {
        val loaded = loadedEntryFlow.value ?: return
        val (entry, lines, v2Record) = loaded
        if (lineIndex !in lines.indices || rematchStatusFlow.value.first) return
        val target = lines[lineIndex]

        rematchStatusFlow.value = true to null
        viewModelScope.launch {
            val rematched = withContext(Dispatchers.IO) {
                matchFoodsAcrossTables.matchLocallyOnly(listOf(target.recognizedFood)).firstOrNull()
            }
            if (rematched != null && !rematched.isExcluded) {
                val updatedLines = lines.toMutableList().apply { this[lineIndex] = rematched }
                val updatedEntry = withContext(Dispatchers.IO) {
                    historyRepository.updateAnalysisLines(entry, updatedLines)
                }
                loadedEntryFlow.value = Triple(updatedEntry, updatedLines, v2Record)
                rematchStatusFlow.value = false to "Abbinato a ${rematched.tableEntry?.nome ?: target.recognizedFood.nome}"
            } else {
                rematchStatusFlow.value = false to "Nessun match automatico per \"${target.recognizedFood.nome}\": usa la ricerca."
            }
        }
    }

    /** Applica una voce scelta manualmente dal picker inline e aggiorna i totali in cronologia. */
    fun applyManualMatch(lineIndex: Int, tableEntry: NormalizedFoodEntry) {
        val loaded = loadedEntryFlow.value ?: return
        val (entry, lines, v2Record) = loaded
        if (lineIndex !in lines.indices) return
        val original = lines[lineIndex]
        val updatedLine = original.copy(
            match = FoodMatch(
                nomeRiconosciuto = original.recognizedFood.nome,
                voceTabellaAbbinata = tableEntry.nome,
                nessunaCorrispondenza = false,
                confidenzaAbbinamento = Confidence.ALTO,
            ),
            tableEntry = tableEntry,
        )
        val updatedLines = lines.toMutableList().apply { this[lineIndex] = updatedLine }
        viewModelScope.launch {
            val updatedEntry = withContext(Dispatchers.IO) {
                historyRepository.updateAnalysisLines(entry, updatedLines)
            }
            loadedEntryFlow.value = Triple(updatedEntry, updatedLines, v2Record)
            rematchStatusFlow.value = false to "Abbinato a ${tableEntry.nome}"
        }
    }

    fun dismissRematchFeedback() {
        rematchStatusFlow.value = rematchStatusFlow.value.first to null
    }

    fun deleteEntry(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val entry = historyRepository.getById(_historyId)
            historyRepository.deleteAnalysis(_historyId)
            entry?.sessionId?.let { telemetryRepository.deleteBySessionId(it) }
            onDeleted()
        }
    }
}
