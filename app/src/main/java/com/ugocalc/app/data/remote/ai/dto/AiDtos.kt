package com.ugocalc.app.data.remote.ai.dto

import com.ugocalc.app.domain.model.Confidence
import com.ugocalc.app.domain.model.ConfidenceScore
import com.ugocalc.app.domain.model.DiscardedRow
import com.ugocalc.app.domain.model.FoodMatch
import com.ugocalc.app.domain.model.MatchingResult
import com.ugocalc.app.domain.model.NormalizationResult
import com.ugocalc.app.domain.model.NormalizedFoodEntry
import com.ugocalc.app.domain.model.OnlineFoodResearchResult
import com.ugocalc.app.domain.model.OnlineResearchReliability
import com.ugocalc.app.domain.model.RecognizedFood
import com.ugocalc.app.domain.model.VisionAnalysisResult
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VisionAnalysisDto(
    val alimenti: List<RecognizedFood>,
    @SerialName("confidenza_globale") val confidenzaGlobale: Confidence,
    @SerialName("confidenza_globale_peso") val confidenzaGlobalePeso: Int? = null,
    @SerialName("fattori_incertezza") val fattoriIncertezza: List<String> = emptyList(),
    val avvertenze: String = ""
)

fun VisionAnalysisDto.toDomain() = VisionAnalysisResult(
    alimenti = alimenti,
    ragionamento = "",
    confidenzaGlobale = confidenzaGlobale,
    confidenzaGlobalePeso = confidenzaGlobalePeso?.let { ConfidenceScore(it) },
    fattoriIncertezza = fattoriIncertezza,
    avvertenze = avvertenze
)

@Serializable
data class NormalizedFoodEntryDto(
    val nome: String,
    @SerialName("cho_per_100g") val choPer100g: Double,
    @SerialName("grassi_per_100g") val grassiPer100g: Double,
    @SerialName("proteine_per_100g") val proteinePer100g: Double? = null,
    @SerialName("indice_glicemico") val indiceGlicemico: Int? = null,
)

@Serializable
data class NormalizationDto(
    val alimenti: List<NormalizedFoodEntryDto>,
    @SerialName("righe_scartate") val righeScartate: List<DiscardedRow> = emptyList(),
    @SerialName("note_conversione") val noteConversione: String = ""
)

fun NormalizationDto.toDomain() = NormalizationResult(
    alimenti = alimenti.map {
        NormalizedFoodEntry(
            nome = it.nome,
            choPer100g = it.choPer100g,
            grassiPer100g = it.grassiPer100g,
            proteinePer100g = it.proteinePer100g ?: 0.0,
            indiceGlicemico = it.indiceGlicemico?.coerceIn(0, 100),
        )
    },
    righeScartate = righeScartate,
    noteConversione = noteConversione
)

@Serializable
data class MatchingDto(
    val abbinamenti: List<FoodMatch>
)

fun MatchingDto.toDomain() = MatchingResult(
    abbinamenti = abbinamenti
)

@Serializable
data class OnlineFoodResearchDto(
    val affidabilita: OnlineResearchReliability = OnlineResearchReliability.ERRORE_DATI,
    val alimento: String = "",
    @SerialName("cho_per_100g") val choPer100g: Double? = null,
    @SerialName("grassi_per_100g") val grassiPer100g: Double? = null,
    @SerialName("fonte_nome") val fonteNome: String = "",
    @SerialName("fonte_url") val fonteUrl: String = "",
    @SerialName("motivo_errore") val motivoErrore: String = "",
    @SerialName("proteine_per_100g") val proteinePer100g: Double? = null,
    @SerialName("indice_glicemico") val indiceGlicemico: Int? = null,
)

fun OnlineFoodResearchDto.toDomain() = OnlineFoodResearchResult(
    affidabilita = affidabilita,
    alimento = alimento,
    choPer100g = choPer100g,
    grassiPer100g = grassiPer100g,
    fonteNome = fonteNome,
    fonteUrl = fonteUrl,
    motivoErrore = motivoErrore,
    proteinePer100g = proteinePer100g,
    indiceGlicemico = indiceGlicemico?.coerceIn(0, 100),
)

@Serializable
data class MatchingInputFoodDto(
    val nome: String,
    val pesoStimatoG: Double?,
    @SerialName("base_peso") val basePeso: String? = null,
)

@Serializable
data class MatchingInputTableEntryDto(
    val nome: String,
    val choPer100g: Double,
    val grassiPer100g: Double,
    val proteinePer100g: Double = 0.0,
)
