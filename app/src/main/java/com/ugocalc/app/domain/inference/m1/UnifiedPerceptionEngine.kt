package com.ugocalc.app.domain.inference.m1

import android.util.Log
import com.ugocalc.app.data.local.db.entity.ScaleCalibrationEntity
import com.ugocalc.app.data.remote.ai.AiCallExecutor
import com.ugocalc.app.data.remote.ai.client.AiCallException
import com.ugocalc.app.data.repository.CostManagementRepository
import com.ugocalc.app.domain.inference.m0.CameraMetadata
import com.ugocalc.app.domain.inference.model.SceneGraph
import com.ugocalc.app.domain.inference.model.SessionMode
import com.ugocalc.app.domain.model.AiModel
import com.ugocalc.app.domain.model.AiStage
import com.ugocalc.app.domain.model.ModelPricingCatalog
import javax.inject.Inject
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString

/**
 * M1 – Percezione unificata (piano V2 §4, §5). Unica chiamata multimodale per l'intera sessione:
 * riceve tutte le foto già filtrate da M0 e produce lo [SceneGraph] che M2 userà per instradare le
 * strategie. Riusa [AiCallExecutor] (condiviso con la V1): stesso retry sugli errori transitori
 * noti, stessa normalizzazione degli errori, stessa decodifica JSON rigida.
 *
 * Budget: un solo modello per analisi (§3, due chiamate totali nel caso normale: M1 + M6).
 */
class UnifiedPerceptionEngine @Inject constructor(
    private val executor: AiCallExecutor,
    private val costManagementRepository: CostManagementRepository,
) {

    /**
     * Esegue la percezione unificata. Il retry sul JSON malformato/servizio non disponibile è già
     * gestito da [AiCallExecutor] (un tentativo di recupero, §5 M1); se anche quello fallisce,
     * l'analisi non prosegue con M2–M8: il chiamante deve ripiegare sulla stima diretta in stile V1
     * ([PerceptionOutcome.FallbackAV1]), dichiarata esplicitamente come tale e mai spacciata per un
     * risultato della pipeline V2.
     */
    suspend fun perceive(
        model: AiModel,
        images: List<ByteArray>,
        imageMimeType: String,
        sessionMode: SessionMode,
        angleDescriptions: List<String?> = emptyList(),
        cameraMetadatas: List<CameraMetadata?> = emptyList(),
        calibrations: List<ScaleCalibrationEntity> = emptyList(),
        sessionId: String? = null,
        userPromptNote: String? = null,
    ): PerceptionOutcome {
        val pastoParts = executor.encodeImages(images, imageMimeType)
        
        // Raccolta immagini di calibrazione (§13 punto 4): caricate dai percorsi locali.
        // Se un'immagine non è leggibile, la calibrazione viene comunque inviata nel prompt
        // come testo, ma senza il supporto visivo.
        val calibrazioneParts = calibrations.mapNotNull { cal ->
            cal.imagePath?.let { path ->
                try {
                    java.io.File(path).readBytes()
                } catch (_: Exception) {
                    null
                }
            }
        }.let { executor.encodeImages(it, imageMimeType) }

        val allImageParts = pastoParts + calibrazioneParts
        val prompt = PerceptionPrompt.build(
            sessionMode = sessionMode,
            angleDescriptions = angleDescriptions,
            cameraMetadatas = cameraMetadatas,
            calibrations = calibrations,
            pastoImageCount = images.size,
            userPromptNote = userPromptNote,
        )
        return try {
            val (sceneGraph, usage) = executor.completeJsonWithUsage<SceneGraph>(model, prompt, allImageParts, AiStage.PERCEPTION)

            // Registra il costo reale (se disponibile) o stimato di questa chiamata (M1)
            coroutineScope {
                launch {
                    try {
                        val costUsd = if (usage != null) {
                            ModelPricingCatalog.calculateCost(model, usage)
                        } else {
                            val responseJson = executor.json.encodeToString(sceneGraph)
                            ModelPricingCatalog.estimateCost(model, prompt, responseJson, images.size + calibrations.size)
                        }
                        val baseDesc = "M1 Percezione unificata - ${images.size} foto"
                        val description = if (usage != null) "$baseDesc · ${usage.formatCompact()}" else baseDesc
                        costManagementRepository.recordCost(
                            stage = "perception",
                            modelId = model.id,
                            costUsd = costUsd,
                            description = description,
                            sessionId = sessionId
                        )
                    } catch (e: Exception) {
                        Log.e("M1-Cost", "Errore durante la registrazione del costo", e)
                    }
                }
            }

            // Log M1: identità e conteggio pezzi (§ richiesta utente)
            sceneGraph.alimenti.forEach { food ->
                val pezziInfo = food.misureGrezze.conteggio?.let { " (pezzi: $it)" } ?: ""
                Log.d("M1", "Rilevato: ${food.nome}$pezziInfo")
            }

            PerceptionOutcome.Riuscita(sceneGraph)
        } catch (e: AiCallException) {
            // Solo un JSON malformato / incompatibile con lo schema V2 giustifica un fallback a V1:
            // su timeout, rete/DNS o errori HTTP (401/403/404/429/5xx) richiamare V1 raddoppierebbe
            // i costi API senza risolvere il problema.
            PerceptionOutcome.FallbackAV1(
                motivo = e.message ?: "errore sconosciuto nella chiamata al modello",
                retryableWithV1 = e is com.ugocalc.app.data.remote.ai.client.MalformedJsonException,
            )
        }
    }
}

/**
 * Esito di M1. [FallbackAV1] non è un errore silenzioso: il motivo va mostrato come tale
 * all'utente e l'analisi risultante va dichiarata "stima diretta" (stile V1), mai presentata come
 * una stima V2 completa (§5 M1 "Fallimento gestito").
 *
 * [retryableWithV1] è `false` per errori di rete/timeout/autenticazione/quota: in quei casi
 * rilanciare automaticamente V1 sullo stesso modello brucerebbe un'altra chiamata a pagamento.
 */
sealed interface PerceptionOutcome {
    data class Riuscita(val sceneGraph: SceneGraph) : PerceptionOutcome
    data class FallbackAV1(
        val motivo: String,
        val retryableWithV1: Boolean = true,
    ) : PerceptionOutcome
}
