package com.ugocalc.app.domain.glycemic

import com.ugocalc.app.domain.model.CalculatedFoodLine
import kotlinx.serialization.Serializable

/**
 * Classificazione clinica del Carico Glicemico (CG / GL) del pasto (Atkinson et al., 2021):
 * - BASSO: GL <= 10
 * - MEDIO: 10 < GL < 20
 * - ALTO: GL >= 20
 */
@Serializable
enum class GlycemicLoadLevel {
    BASSO,
    MEDIO,
    ALTO,
}

/**
 * Preset di profilo glicemico selezionabile dall'utente nelle Impostazioni.
 * Ogni preset definisce glicemia basale a digiuno, sensibilità ai carboidrati (mg/dL per 10g CHO)
 * e soglia target post-prandiale massima.
 */
@Serializable
enum class GlycemicProfilePreset(
    val label: String,
    val defaultBaselineMgDl: Int,
    val defaultCarbSensitivity: Int,
    val defaultTargetMaxMgDl: Int,
) {
    STANDARD("Standard", 90, 18, 140),
    SENSIBILITA_MODERATA("Sensibilità moderata", 105, 25, 160),
    IMPATTO_PIENO("Diabete (con insulina)", 110, 40, 180),
}

/**
 * Profilo farmacodinamico dell'insulina rapida usata ai pasti (modello esponenziale Loop/OpenAPS):
 * - [peakMinutes]: tempo del picco di massima azione ipoglicemizzante
 * - [durationMinutes]: durata totale d'azione (DIA)
 */
@Serializable
enum class InsulinType(
    val label: String,
    val shortLabel: String,
    val examples: String,
    val peakMinutes: Double,
    val durationMinutes: Double,
) {
    ULTRA_RAPIDA("Ultra-rapida", "Ultra-rapida", "Fiasp, Lyumjev", 45.0, 240.0),
    RAPIDA("Rapida (analoghi)", "Rapida", "NovoRapid, Humalog, Apidra", 65.0, 270.0),
    REGOLARE("Regolare (umana)", "Regolare", "Actrapid, Humulin R", 110.0, 360.0),
}

/** Parametri fisiologici personalizzabili utilizzati dal simulatore di curva post-prandiale. */
@Serializable
data class GlycemicProfile(
    val preset: GlycemicProfilePreset = GlycemicProfilePreset.STANDARD,
    val baselineGlucoseMgDl: Double = 90.0,
    val carbSensitivityMgDlPer10g: Double = 18.0,
    val targetPostPrandialMaxMgDl: Double = 140.0,
    /** Rapporto CHO/insulina (ICR): grammi di CHO coperti da 1 U di insulina (es. 10 g/U). */
    val icrGramsPerUnit: Double = 10.0,
    /** Fattore di sensibilità insulinica (ISF / correzione): mg/dL abbassati da 1 U di insulina (es. 40 mg/dL/U). */
    val isfMgDlPerUnit: Double = 40.0,
    /** Glicemia target pre-pasto di riferimento per l'eventuale bolo di correzione (mg/dL). */
    val targetPreMealMgDl: Double = 110.0,
    /** Tipo di insulina prandiale (determina picco e durata d'azione nel modello PK/PD). */
    val insulinType: InsulinType = InsulinType.RAPIDA,
    /** Include automaticamente la quota grassi/proteine (FPU) nel calcolo automatico del bolo da ICR. */
    val includeFpuInBolus: Boolean = true,
) {
    /** Vero per il profilo Diabete con modello esplicito CHO + FPU − Insulina. */
    val usesInsulinModel: Boolean
        get() = preset == GlycemicProfilePreset.IMPATTO_PIENO

    /** Impatto glicemico senza insulina ogni 10g CHO: per il profilo diabete deriva da `10 * ISF / ICR`. */
    val effectiveCarbSensitivityPer10g: Double
        get() = if (usesInsulinModel) {
            10.0 * isfMgDlPerUnit.coerceAtLeast(1.0) / icrGramsPerUnit.coerceAtLeast(1.0)
        } else {
            carbSensitivityMgDlPer10g
        }
}

/**
 * Configurazione del bolo insulinico per un singolo pasto (attiva nel profilo Diabete).
 * - Se [manualUnits] è valorizzato (`>= 0.0`), sostituisce il calcolo automatico da ICR (es. `0.0` = senza bolo).
 * - Se [manualUnits] è `null`, l'app calcola il bolo dal rapporto CHO/insulina (ICR), includendo
 *   opzionalmente quota grassi/proteine (FPU) e correzione della glicemia pre-pasto (ISF).
 */
@Serializable
data class InsulinBolusInput(
    val manualUnits: Double? = null,
    val includeCorrection: Boolean = true,
    /** Se `null`, eredita [GlycemicProfile.includeFpuInBolus]. */
    val includeFpuBolus: Boolean? = null,
    /** Per pasti ricchi di grassi/proteine, suddivide la quota FPU in un bolo ritardato/esteso (+2h). */
    val splitFpuBolus: Boolean = true,
)

/** Dettaglio del bolo insulinico stimato o inserito manualmente per il pasto. */
@Serializable
data class InsulinBolusBreakdown(
    val totalUnits: Double,
    val choUnits: Double,
    val fpuUnits: Double,
    val correctionUnits: Double,
    val upfrontUnits: Double,
    val extendedUnits: Double,
    val extendedDelayMinutes: Int,
    val isManualOverride: Boolean,
    val icrUsed: Double,
    val isfUsed: Double,
    val insulinType: InsulinType,
    val fpuChoEquivalentG: Double = 0.0,
)

/** Indice Glicemico risolto per un alimento, con indicazione se proviene da euristica o dato esplicito. */
@Serializable
data class ResolvedGi(
    val gi: Int,
    val isEstimated: Boolean,
)

/** Contributo glicemico del singolo alimento nel pasto. */
@Serializable
data class FoodGlycemicBreakdown(
    val foodName: String,
    val weightG: Double,
    val choG: Double,
    val gi: Int,
    val isGiEstimated: Boolean,
    val glycemicLoad: Double,
)

/** Singolo punto campionato sulla curva post-prandiale (0..240 min o 0..360 min per profilo diabete). */
@Serializable
data class GlycemicPoint(
    val minutesFromMeal: Int,
    val glucoseMgDl: Double,
    val choDeltaMgDl: Double,
    val fatProteinDeltaMgDl: Double,
    val insulinDeltaMgDl: Double = 0.0,
)

/** Output completo della simulazione post-prandiale per un singolo pasto. */
@Serializable
data class GlycemicSimulationResult(
    val totalGlycemicLoad: Double,
    val glycemicLoadLevel: GlycemicLoadLevel,
    val effectiveMealGi: Double,
    val fpuCount: Double,
    val baselineMgDl: Double,
    val peakMgDl: Double,
    val deltaPeakMgDl: Double,
    val peakTimeMinutes: Int,
    val nadirMgDl: Double = baselineMgDl,
    val nadirTimeMinutes: Int = 0,
    val hasHypoRisk: Boolean = false,
    val glucoseAt60MinMgDl: Double,
    val glucoseAt120MinMgDl: Double,
    val glucoseAt180MinMgDl: Double,
    val returnToBaselineMinutes: Int?,
    val durationMinutes: Int = 240,
    val points: List<GlycemicPoint>,
    val hasEstimatedGiFoods: Boolean,
    val perFoodLoads: List<FoodGlycemicBreakdown>,
    val insulinBolus: InsulinBolusBreakdown? = null,
    val insightText: String,
)

/** Ingresso di un pasto per la simulazione della timeline glicemica giornaliera multi-pasto. */
data class MealTimelineInput(
    val title: String,
    val analyzedAtEpochMillis: Long,
    val choG: Double,
    val grassiG: Double,
    val proteineG: Double,
    val glycemicLoad: Double,
    val lines: List<CalculatedFoodLine> = emptyList(),
    val bolusInput: InsulinBolusInput? = null,
)

/** Punto campionato lungo la giornata (asse temporale assoluto in epochMillis). */
@Serializable
data class DailyTimelinePoint(
    val epochMillis: Long,
    val glucoseMgDl: Double,
)

/** Timeline glicemica stimata sovrapponendo tutti i pasti di una giornata. */
data class DailyGlycemicTimeline(
    val points: List<DailyTimelinePoint>,
    val mealMarkers: List<Pair<Long, String>>,
    val peakMgDl: Double,
    val totalDailyGl: Double,
    val targetMaxMgDl: Double,
    val minMgDl: Double = 70.0,
    val hasHypoRisk: Boolean = false,
)
