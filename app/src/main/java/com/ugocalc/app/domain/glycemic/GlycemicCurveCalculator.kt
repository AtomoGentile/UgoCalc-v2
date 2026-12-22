package com.ugocalc.app.domain.glycemic

import com.ugocalc.app.domain.model.CalculatedFoodLine
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Motore deterministico pure-Kotlin per il calcolo del Carico Glicemico (GL), delle Fat-Protein
 * Units (FPU) e della curva glicemica post-prandiale stimata.
 *
 * Modello fisiologico (informativo/educativo, non dispositivo medico):
 * - **Profili non insulinotrattati (`STANDARD`, `SENSIBILITA_MODERATA`)**:
 *   risposta con feedback insulinico endogeno saturabile (Michaelis-Menten), assorbimento CHO
 *   gamma-like rallentato da grassi e proteine (`deltaDelay`, `blunt`) e coda secondaria FPU
 *   (0..240 min).
 * - **Profilo Diabete (`IMPATTO_PIENO`, terapia insulinica)**:
 *   modello esplicito a due processi (0..360 min):
 *   1. Assorbimento cumulativo reale del 100% dei CHO (Erlang-2, velocità modulata da IG, grassi e
 *      proteine; `CSF = ISF / ICR`) + onda ritardata grassi/proteine (Erlang-3, metodo Warsaw
 *      calibrato clinicamente: ~6g CHO-eq per FPU oltre 0,5 FPU).
 *   2. Farmacodinamica dell'insulina esogena secondo il modello esponenziale Loop/OpenAPS
 *      (`ULTRA_RAPIDA`, `RAPIDA`, `REGOLARE`), con supporto a calcolo automatico da ICR/ISF,
 *      bolo manuale (anche 0 U) e bolo diviso/esteso per pasti ad alte FPU.
 */
object GlycemicCurveCalculator {

    private const val NON_DIABETIC_DURATION_MIN = 240
    private const val DIABETIC_DURATION_MIN = 360
    private const val CURVE_STEP_MIN = 10
    private const val TIMELINE_STEP_MIN = 15
    private const val TIMELINE_PRE_MEAL_MIN = 15
    private const val TIMELINE_MEAL_EFFECT_CUTOFF_NON_DIABETIC_MIN = 480.0
    private const val T_FP_NON_DIABETIC_MIN = 175.0
    private const val RETURN_TO_BASELINE_TOLERANCE_MG_DL = 10.0
    private const val HYPO_THRESHOLD_MG_DL = 70.0
    private const val MIN_SIMULATED_GLUCOSE_MG_DL = 40.0
    private const val EXTENDED_WAVE_SPREAD_MIN = 120.0
    private const val EXTENDED_WAVE_STEPS = 5

    internal const val FPU_THRESHOLD = 0.5
    internal const val FPU_CHO_EQUIV_G_PER_FPU = 6.0
    internal const val SPLIT_FPU_THRESHOLD = 1.5

    private data class WaveParams(
        val usesInsulinModel: Boolean,
        val tPeak: Double,
        val choAmp: Double,
        val tFp: Double,
        val fpAmp: Double,
        val bolus: InsulinBolusBreakdown? = null,
    ) {
        fun choDeltaAt(tMin: Double): Double {
            if (tMin <= 0.0 || choAmp <= 0.0 || tPeak <= 0.0) return 0.0
            return if (usesInsulinModel) {
                // Modello diabetico: assorbimento cumulativo Erlang-2 (100% dei CHO entra in circolo).
                val x = tMin / tPeak
                choAmp * (1.0 - (1.0 + x) * exp(-x))
            } else {
                val r = tMin / tPeak
                choAmp * r * r * exp(2.0 * (1.0 - r))
            }
        }

        fun fpDeltaAt(tMin: Double): Double {
            if (tMin <= 0.0 || fpAmp <= 0.0 || tFp <= 0.0) return 0.0
            return if (usesInsulinModel) {
                // Modello diabetico: gluconeogenesi/insulino-resistenza ritardata Erlang-3 (2–6h).
                val x = tMin / tFp
                fpAmp * (1.0 - (1.0 + x + 0.5 * x * x) * exp(-x))
            } else {
                val r = tMin / tFp
                fpAmp * r * r * r * exp(3.0 * (1.0 - r))
            }
        }

        fun insulinDeltaAt(tMin: Double): Double {
            val activeBolus = bolus ?: return 0.0
            if (tMin <= 0.0 || activeBolus.totalUnits <= 0.0) return 0.0
            val upfrontDrop = if (activeBolus.upfrontUnits > 0.0) {
                activeBolus.upfrontUnits * activeBolus.isfUsed *
                    insulinCumulativeActionFraction(tMin, activeBolus.insulinType)
            } else {
                0.0
            }
            val extendedDrop = if (activeBolus.extendedUnits > 0.0 && tMin > activeBolus.extendedDelayMinutes) {
                activeBolus.extendedUnits * activeBolus.isfUsed *
                    extendedWaveActionFraction(
                        tMin = tMin,
                        startMin = activeBolus.extendedDelayMinutes.toDouble(),
                        insulinType = activeBolus.insulinType,
                    )
            } else {
                0.0
            }
            return -(upfrontDrop + extendedDrop)
        }

        private fun extendedWaveActionFraction(
            tMin: Double,
            startMin: Double,
            insulinType: InsulinType,
        ): Double {
            if (tMin <= startMin) return 0.0
            var total = 0.0
            for (i in 0 until EXTENDED_WAVE_STEPS) {
                val delay = startMin + (EXTENDED_WAVE_SPREAD_MIN * i) / (EXTENDED_WAVE_STEPS - 1)
                if (tMin > delay) {
                    total += insulinCumulativeActionFraction(tMin - delay, insulinType)
                }
            }
            return total / EXTENDED_WAVE_STEPS
        }

        fun netDeltaAt(tMin: Double): Double =
            choDeltaAt(tMin) + fpDeltaAt(tMin) + insulinDeltaAt(tMin)
    }

    /**
     * Frazione cumulativa di azione insulinica completata al minuto [tMin] dopo l'iniezione (0.0..1.0),
     * secondo il modello esponenziale Loop/OpenAPS (derivata con picco a `peakMinutes` e fine a `durationMinutes`).
     */
    fun insulinCumulativeActionFraction(tMin: Double, insulinType: InsulinType): Double {
        if (tMin <= 0.0) return 0.0
        val tp = insulinType.peakMinutes
        val td = insulinType.durationMinutes
        if (tMin >= td) return 1.0
        val tau = tp * (1.0 - tp / td) / (1.0 - 2.0 * tp / td)
        val a = 2.0 * tau / td
        val s = 1.0 / (1.0 - a + (1.0 + a) * exp(-td / tau))
        val x = tMin / tau
        val fraction = s * (1.0 - a) * (1.0 - (1.0 + x - (tMin * tMin) / (tau * td * (1.0 - a))) * exp(-x))
        return fraction.coerceIn(0.0, 1.0)
    }

    /** Calcola le Fat-Protein Units (FPU): 1 FPU = 100 kcal derivanti da grassi e proteine. */
    fun computeFpu(grassiG: Double, proteineG: Double): Double =
        ((grassiG.coerceAtLeast(0.0) * 9.0) + (proteineG.coerceAtLeast(0.0) * 4.0)) / 100.0

    /** Equivalente in grammi di carboidrati lenti attribuibile alle FPU nel profilo diabetico. */
    fun computeFpuChoEquivalentG(fpuCount: Double): Double =
        if (fpuCount >= FPU_THRESHOLD) (fpuCount - FPU_THRESHOLD) * FPU_CHO_EQUIV_G_PER_FPU else 0.0

    /** Calcola il Carico Glicemico totale del pasto sommando `IG_i * CHO_i / 100` sulle righe incluse. */
    fun computeTotalGlycemicLoad(lines: List<CalculatedFoodLine>): Double {
        return lines.asSequence()
            .filter { !it.isExcluded }
            .sumOf { line ->
                val resolved = GlycemicIndexResolver.resolve(line.tableEntry!!)
                resolved.gi * line.choContributionG / 100.0
            }
    }

    /** Classifica il Carico Glicemico nelle fasce cliniche standard (BASSO <= 10, MEDIO < 20, ALTO >= 20). */
    fun classifyGlycemicLoad(gl: Double): GlycemicLoadLevel = when {
        gl <= 10.0 -> GlycemicLoadLevel.BASSO
        gl < 20.0 -> GlycemicLoadLevel.MEDIO
        else -> GlycemicLoadLevel.ALTO
    }

    /** Calcola il dettaglio del bolo insulinico (automatico da ICR/ISF o manuale) per il profilo Diabete. */
    fun computeInsulinBolus(
        totalChoG: Double,
        fpuCount: Double,
        profile: GlycemicProfile,
        bolusInput: InsulinBolusInput = InsulinBolusInput(),
    ): InsulinBolusBreakdown {
        val safeCho = totalChoG.coerceAtLeast(0.0)
        val icr = profile.icrGramsPerUnit.coerceIn(2.0, 50.0)
        val isf = profile.isfMgDlPerUnit.coerceIn(10.0, 200.0)
        val fpuChoEquivG = computeFpuChoEquivalentG(fpuCount)

        val choUnits = safeCho / icr
        val includeFpu = bolusInput.includeFpuBolus ?: profile.includeFpuInBolus
        val fpuUnits = if (includeFpu) fpuChoEquivG / icr else 0.0

        val hasMealImpact = safeCho >= 0.5 || fpuCount >= FPU_THRESHOLD
        val rawDeltaFromTarget = profile.baselineGlucoseMgDl - profile.targetPreMealMgDl
        val correctionUnits = if (!bolusInput.includeCorrection) {
            0.0
        } else if (!hasMealImpact && rawDeltaFromTarget <= 5.0) {
            0.0
        } else {
            rawDeltaFromTarget / isf
        }

        val autoTotal = (choUnits + fpuUnits + correctionUnits).coerceAtLeast(0.0)
        val extendedDelayMin = when (profile.insulinType) {
            InsulinType.ULTRA_RAPIDA -> 105
            InsulinType.RAPIDA -> 90
            InsulinType.REGOLARE -> 75
        }

        val manualUnits = bolusInput.manualUnits
        val totalUnits: Double
        val upfrontUnits: Double
        val extendedUnits: Double
        val isManual: Boolean

        if (manualUnits != null) {
            isManual = true
            totalUnits = manualUnits.coerceIn(0.0, 100.0)
            if (bolusInput.splitFpuBolus && fpuCount >= SPLIT_FPU_THRESHOLD && totalUnits > 0.0 && fpuChoEquivG > 0.0) {
                val fpuShare = (fpuChoEquivG / (safeCho + fpuChoEquivG).coerceAtLeast(1.0)).coerceIn(0.15, 0.40)
                extendedUnits = (totalUnits * fpuShare).coerceAtLeast(0.0)
                upfrontUnits = (totalUnits - extendedUnits).coerceAtLeast(0.0)
            } else {
                upfrontUnits = totalUnits
                extendedUnits = 0.0
            }
        } else {
            isManual = false
            totalUnits = autoTotal
            if (bolusInput.splitFpuBolus && includeFpu && fpuUnits >= 0.5 && fpuCount >= SPLIT_FPU_THRESHOLD) {
                extendedUnits = min(fpuUnits, totalUnits)
                upfrontUnits = (totalUnits - extendedUnits).coerceAtLeast(0.0)
            } else {
                upfrontUnits = totalUnits
                extendedUnits = 0.0
            }
        }

        return InsulinBolusBreakdown(
            totalUnits = totalUnits,
            choUnits = choUnits,
            fpuUnits = fpuUnits,
            correctionUnits = correctionUnits,
            upfrontUnits = upfrontUnits,
            extendedUnits = extendedUnits,
            extendedDelayMinutes = if (extendedUnits > 0.0) extendedDelayMin else 0,
            isManualOverride = isManual,
            icrUsed = icr,
            isfUsed = isf,
            insulinType = profile.insulinType,
            fpuChoEquivalentG = fpuChoEquivG,
        )
    }

    /** Simula la risposta post-prandiale completa a partire dalle singole righe calcolate del pasto. */
    fun simulateMeal(
        lines: List<CalculatedFoodLine>,
        profile: GlycemicProfile = GlycemicProfile(),
        bolusInput: InsulinBolusInput = InsulinBolusInput(),
    ): GlycemicSimulationResult {
        val included = lines.filter { !it.isExcluded }
        val breakdowns = included.map { line ->
            val entry = line.tableEntry!!
            val resolved = GlycemicIndexResolver.resolve(entry)
            val choG = line.choContributionG.coerceAtLeast(0.0)
            val gl = resolved.gi * choG / 100.0
            FoodGlycemicBreakdown(
                foodName = entry.nome,
                weightG = line.recognizedFood.pesoStimatoG.coerceAtLeast(0.0),
                choG = choG,
                gi = resolved.gi,
                isGiEstimated = resolved.isEstimated,
                glycemicLoad = gl,
            )
        }

        val totalChoG = included.sumOf { it.choContributionG.coerceAtLeast(0.0) }
        val totalGrassiG = included.sumOf { it.grassiContributionG.coerceAtLeast(0.0) }
        val totalProteineG = included.sumOf { it.proteineContributionG.coerceAtLeast(0.0) }
        val totalGl = breakdowns.sumOf { it.glycemicLoad }
        val effectiveMealGi = if (totalChoG > 0.0) {
            (breakdowns.sumOf { it.gi * it.choG } / totalChoG).coerceIn(0.0, 100.0)
        } else {
            0.0
        }
        val hasEstimatedGi = breakdowns.any { it.isGiEstimated && it.choG > 0.0 }

        return runSimulation(
            totalChoG = totalChoG,
            totalGrassiG = totalGrassiG,
            totalProteineG = totalProteineG,
            effectiveGl = totalGl,
            effectiveMealGi = effectiveMealGi,
            profile = profile,
            bolusInput = bolusInput,
            hasEstimatedGiFoods = hasEstimatedGi,
            perFoodLoads = breakdowns,
        )
    }

    /**
     * Simula la risposta post-prandiale a partire dai soli totali aggregati del pasto
     * (utile per voci storiche legacy senza dettaglio o con `glycemicLoad == 0` da migrazione).
     */
    fun simulateFromTotals(
        choG: Double,
        grassiG: Double,
        proteineG: Double,
        glycemicLoad: Double? = null,
        effectiveGi: Double = 55.0,
        profile: GlycemicProfile = GlycemicProfile(),
        bolusInput: InsulinBolusInput = InsulinBolusInput(),
    ): GlycemicSimulationResult {
        val safeCho = choG.coerceAtLeast(0.0)
        val safeGrassi = grassiG.coerceAtLeast(0.0)
        val safeProteine = proteineG.coerceAtLeast(0.0)

        val resolvedGl: Double
        val resolvedGi: Double
        val hasEstimated: Boolean

        if (safeCho <= 0.0) {
            resolvedGl = 0.0
            resolvedGi = 0.0
            hasEstimated = false
        } else if (glycemicLoad != null && glycemicLoad > 0.0) {
            resolvedGl = glycemicLoad
            resolvedGi = ((glycemicLoad * 100.0) / safeCho).coerceIn(15.0, 100.0)
            hasEstimated = false
        } else {
            resolvedGi = effectiveGi.coerceIn(0.0, 100.0)
            resolvedGl = resolvedGi * safeCho / 100.0
            hasEstimated = true
        }

        return runSimulation(
            totalChoG = safeCho,
            totalGrassiG = safeGrassi,
            totalProteineG = safeProteine,
            effectiveGl = resolvedGl,
            effectiveMealGi = resolvedGi,
            profile = profile,
            bolusInput = bolusInput,
            hasEstimatedGiFoods = hasEstimated,
            perFoodLoads = emptyList(),
        )
    }

    /**
     * Sovrappone le curve post-prandiali di più pasti lungo la giornata (step 15 min,
     * da 15 minuti prima del primo pasto a 4h/6h dopo l'ultimo pasto).
     * Supporta tutti i profili, incluso Diabete (usando il bolo automatico da ICR/FPU del profilo).
     * Restituisce `null` se la lista [meals] è vuota.
     */
    fun simulateDayTimeline(
        meals: List<MealTimelineInput>,
        profile: GlycemicProfile = GlycemicProfile(),
    ): DailyGlycemicTimeline? {
        if (meals.isEmpty()) return null

        val sortedMeals = meals.sortedBy { it.analyzedAtEpochMillis }

        data class ScheduledMealWave(
            val analyzedAtEpochMillis: Long,
            val title: String,
            val totalGl: Double,
            val wave: WaveParams,
        )

        val timelineProfile = if (profile.usesInsulinModel) {
            profile.copy(baselineGlucoseMgDl = profile.targetPreMealMgDl)
        } else {
            profile
        }

        val scheduledWaves = sortedMeals.map { meal ->
            val mealBolusInput = meal.bolusInput ?: InsulinBolusInput(
                manualUnits = null,
                includeCorrection = false,
                includeFpuBolus = profile.includeFpuInBolus,
                splitFpuBolus = true,
            )
            val sim = if (meal.lines.isNotEmpty()) {
                simulateMeal(meal.lines, timelineProfile, mealBolusInput)
            } else {
                simulateFromTotals(
                    choG = meal.choG,
                    grassiG = meal.grassiG,
                    proteineG = meal.proteineG,
                    glycemicLoad = meal.glycemicLoad.takeIf { it > 0.0 },
                    profile = timelineProfile,
                    bolusInput = mealBolusInput,
                )
            }
            val safeCho = if (meal.lines.isNotEmpty()) {
                meal.lines.filter { !it.isExcluded }.sumOf { it.choContributionG.coerceAtLeast(0.0) }
            } else {
                meal.choG.coerceAtLeast(0.0)
            }
            val safeGrassi = if (meal.lines.isNotEmpty()) {
                meal.lines.filter { !it.isExcluded }.sumOf { it.grassiContributionG.coerceAtLeast(0.0) }
            } else {
                meal.grassiG.coerceAtLeast(0.0)
            }
            val safeProteine = if (meal.lines.isNotEmpty()) {
                meal.lines.filter { !it.isExcluded }.sumOf { it.proteineContributionG.coerceAtLeast(0.0) }
            } else {
                meal.proteineG.coerceAtLeast(0.0)
            }
            val wave = computeWaveParams(
                totalChoG = safeCho,
                grassiG = safeGrassi,
                proteineG = safeProteine,
                effectiveMealGi = sim.effectiveMealGi,
                fpuCount = sim.fpuCount,
                profile = timelineProfile,
                bolusInput = mealBolusInput,
            )
            ScheduledMealWave(
                analyzedAtEpochMillis = meal.analyzedAtEpochMillis,
                title = meal.title,
                totalGl = sim.totalGlycemicLoad,
                wave = wave,
            )
        }

        val postMealMin = if (profile.usesInsulinModel) DIABETIC_DURATION_MIN else NON_DIABETIC_DURATION_MIN
        val startMillis = sortedMeals.first().analyzedAtEpochMillis - TIMELINE_PRE_MEAL_MIN * 60_000L
        val endMillis = sortedMeals.last().analyzedAtEpochMillis + postMealMin * 60_000L
        val stepMillis = TIMELINE_STEP_MIN * 60_000L

        fun glucoseAtEpoch(epochMillis: Long): Double {
            var deltaSum = 0.0
            for (scheduled in scheduledWaves) {
                val dtMin = (epochMillis - scheduled.analyzedAtEpochMillis) / 60_000.0
                if (dtMin > 0.0) {
                    val withinWindow = scheduled.wave.usesInsulinModel ||
                        dtMin <= TIMELINE_MEAL_EFFECT_CUTOFF_NON_DIABETIC_MIN
                    if (withinWindow) {
                        deltaSum += scheduled.wave.netDeltaAt(dtMin)
                    }
                }
            }
            return (profile.baselineGlucoseMgDl + deltaSum).coerceAtLeast(MIN_SIMULATED_GLUCOSE_MG_DL)
        }

        val timelinePoints = mutableListOf<DailyTimelinePoint>()
        var currentMillis = startMillis
        while (currentMillis <= endMillis) {
            timelinePoints += DailyTimelinePoint(
                epochMillis = currentMillis,
                glucoseMgDl = glucoseAtEpoch(currentMillis),
            )
            currentMillis += stepMillis
        }

        if (timelinePoints.last().epochMillis < endMillis) {
            timelinePoints += DailyTimelinePoint(
                epochMillis = endMillis,
                glucoseMgDl = glucoseAtEpoch(endMillis),
            )
        }

        val peakMgDl = timelinePoints.maxOf { it.glucoseMgDl }
        val minMgDl = timelinePoints.minOf { it.glucoseMgDl }
        val totalDailyGl = scheduledWaves.sumOf { it.totalGl }
        val mealMarkers = scheduledWaves.map { it.analyzedAtEpochMillis to it.title }

        return DailyGlycemicTimeline(
            points = timelinePoints,
            mealMarkers = mealMarkers,
            peakMgDl = peakMgDl,
            totalDailyGl = totalDailyGl,
            targetMaxMgDl = profile.targetPostPrandialMaxMgDl,
            minMgDl = minMgDl,
            hasHypoRisk = minMgDl < HYPO_THRESHOLD_MG_DL,
        )
    }

    private fun computeWaveParams(
        totalChoG: Double,
        grassiG: Double,
        proteineG: Double,
        effectiveMealGi: Double,
        fpuCount: Double,
        profile: GlycemicProfile,
        bolusInput: InsulinBolusInput,
    ): WaveParams {
        if (profile.usesInsulinModel) {
            val bolus = computeInsulinBolus(
                totalChoG = totalChoG,
                fpuCount = fpuCount,
                profile = profile,
                bolusInput = bolusInput,
            )
            val csf = bolus.isfUsed / bolus.icrUsed
            // Nei diabetici 100% dei CHO assorbiti entra in circolo: IG e grassi/proteine modulano la velocità (tau)
            // in modo fisiologico senza ritardare artificialmente la curva fino al crollo pre-picco.
            val tauBase = (42.0 - 0.25 * effectiveMealGi).coerceIn(18.0, 38.0)
            val tauDelay = (0.30 * grassiG + 0.08 * proteineG).coerceIn(0.0, 26.0)
            val tauCho = tauBase + tauDelay
            val choAmp = totalChoG * csf

            val fpAmp = bolus.fpuChoEquivalentG * csf
            val tauFp = (62.0 + 0.32 * grassiG).coerceIn(62.0, 80.0)

            return WaveParams(
                usesInsulinModel = true,
                tPeak = tauCho,
                choAmp = choAmp.coerceAtLeast(0.0),
                tFp = tauFp,
                fpAmp = fpAmp.coerceAtLeast(0.0),
                bolus = bolus,
            )
        }

        // Profili con insulina endogena (STANDARD e SENSIBILITA_MODERATA):
        // risposta saturabile del pancreas all'aumentare dei CHO (Michaelis-Menten).
        val isStandard = profile.preset == GlycemicProfilePreset.STANDARD
        val kSat = if (isStandard) 75.0 else 110.0
        val effectiveDose = (totalChoG / 10.0) / (1.0 + totalChoG / kSat)

        val tBase = (78.0 - 0.50 * effectiveMealGi).coerceIn(32.0, 75.0) *
            if (isStandard) 1.0 else 1.15
        val deltaDelay = (0.85 * grassiG + 0.30 * proteineG).coerceIn(0.0, 55.0)
        val tPeak = tBase + deltaDelay
        val blunt = 1.0 / (1.0 + deltaDelay / 100.0)
        val giShapeFactor = if (effectiveMealGi > 0.0) {
            0.55 + 0.65 * (effectiveMealGi / 100.0)
        } else {
            1.0
        }
        val choAmp = effectiveDose * profile.carbSensitivityMgDlPer10g * giShapeFactor * blunt

        val fpScale = if (isStandard) 0.14 else 0.24
        val fpCap = if (isStandard) 22.0 else 45.0
        val fpAmp = if (fpuCount >= FPU_THRESHOLD) {
            ((fpuCount - 0.3).coerceAtLeast(0.0) * profile.carbSensitivityMgDlPer10g * fpScale)
                .coerceAtMost(fpCap)
        } else {
            0.0
        }

        return WaveParams(
            usesInsulinModel = false,
            tPeak = tPeak,
            choAmp = choAmp.coerceAtLeast(0.0),
            tFp = T_FP_NON_DIABETIC_MIN,
            fpAmp = fpAmp,
            bolus = null,
        )
    }

    private fun runSimulation(
        totalChoG: Double,
        totalGrassiG: Double,
        totalProteineG: Double,
        effectiveGl: Double,
        effectiveMealGi: Double,
        profile: GlycemicProfile,
        bolusInput: InsulinBolusInput,
        hasEstimatedGiFoods: Boolean,
        perFoodLoads: List<FoodGlycemicBreakdown>,
    ): GlycemicSimulationResult {
        val baseline = profile.baselineGlucoseMgDl
        val fpuCount = computeFpu(totalGrassiG, totalProteineG)
        val durationMin = if (profile.usesInsulinModel) DIABETIC_DURATION_MIN else NON_DIABETIC_DURATION_MIN

        val wave = computeWaveParams(
            totalChoG = totalChoG,
            grassiG = totalGrassiG,
            proteineG = totalProteineG,
            effectiveMealGi = effectiveMealGi,
            fpuCount = fpuCount,
            profile = profile,
            bolusInput = bolusInput,
        )

        val points = (0..durationMin step CURVE_STEP_MIN).map { t ->
            val tDouble = t.toDouble()
            val choDelta = wave.choDeltaAt(tDouble)
            val fpDelta = wave.fpDeltaAt(tDouble)
            val insDelta = wave.insulinDeltaAt(tDouble)
            val glucose = (baseline + choDelta + fpDelta + insDelta).coerceAtLeast(MIN_SIMULATED_GLUCOSE_MG_DL)
            GlycemicPoint(
                minutesFromMeal = t,
                glucoseMgDl = glucose,
                choDeltaMgDl = choDelta,
                fatProteinDeltaMgDl = fpDelta,
                insulinDeltaMgDl = insDelta,
            )
        }

        // Valutazione fine (risoluzione 1 min) per picco, nadir (rischio ipo) e rientro.
        var peakMgDl = baseline
        var peakTimeMinutes = 0
        var nadirMgDl = baseline
        var nadirTimeMinutes = 0
        val minuteGlucose = DoubleArray(durationMin + 1)
        for (t in 0..durationMin) {
            val g = (baseline + wave.netDeltaAt(t.toDouble())).coerceAtLeast(MIN_SIMULATED_GLUCOSE_MG_DL)
            minuteGlucose[t] = g
            if (g > peakMgDl) {
                peakMgDl = g
                peakTimeMinutes = t
            }
            if (g < nadirMgDl) {
                nadirMgDl = g
                nadirTimeMinutes = t
            }
        }
        val deltaPeakMgDl = (peakMgDl - baseline).coerceAtLeast(0.0)
        val hasHypoRisk = nadirMgDl < HYPO_THRESHOLD_MG_DL && (nadirTimeMinutes > 0 || baseline < HYPO_THRESHOLD_MG_DL)

        val bolus = wave.bolus
        val endGlucose = minuteGlucose[durationMin]
        val returnToBaselineMinutes: Int? = when {
            deltaPeakMgDl < 1.0 && abs(baseline - nadirMgDl) < 1.0 -> 0
            wave.usesInsulinModel && (bolus == null || bolus.totalUnits <= 0.001) -> null
            wave.usesInsulinModel -> {
                val settleTarget = if (bolus != null && !bolus.isManualOverride && abs(bolus.correctionUnits) > 0.1) {
                    profile.targetPreMealMgDl
                } else {
                    baseline
                }
                // Evita falsi "rientri" se la glicemia risale nel finale (es. effetto pizza non coperto).
                val staysSettledAtEnd = endGlucose <= settleTarget + RETURN_TO_BASELINE_TOLERANCE_MG_DL + 8.0
                if (!staysSettledAtEnd) {
                    null
                } else {
                    val searchStart = (peakTimeMinutes + 1).coerceAtMost(durationMin)
                    (searchStart..durationMin).firstOrNull { t ->
                        val g = minuteGlucose[t]
                        g <= settleTarget + RETURN_TO_BASELINE_TOLERANCE_MG_DL &&
                            (t..durationMin).all { future ->
                                minuteGlucose[future] <= settleTarget + RETURN_TO_BASELINE_TOLERANCE_MG_DL + 12.0
                            }
                    }
                }
            }
            else -> {
                ((peakTimeMinutes + 1)..durationMin).firstOrNull { t ->
                    minuteGlucose[t] <= baseline + RETURN_TO_BASELINE_TOLERANCE_MG_DL
                }
            }
        }

        val glucoseAt60 = points.first { it.minutesFromMeal == 60 }.glucoseMgDl
        val glucoseAt120 = points.first { it.minutesFromMeal == 120 }.glucoseMgDl
        val glucoseAt180 = points.first { it.minutesFromMeal == 180 }.glucoseMgDl
        val level = classifyGlycemicLoad(effectiveGl)

        val insight = buildInsightText(
            totalChoG = totalChoG,
            level = level,
            fpuCount = fpuCount,
            baselineMgDl = baseline,
            peakMgDl = peakMgDl,
            deltaPeakMgDl = deltaPeakMgDl,
            peakTimeMinutes = peakTimeMinutes,
            nadirMgDl = nadirMgDl,
            nadirTimeMinutes = nadirTimeMinutes,
            hasHypoRisk = hasHypoRisk,
            endGlucoseMgDl = endGlucose,
            targetMaxMgDl = profile.targetPostPrandialMaxMgDl,
            returnToBaselineMinutes = returnToBaselineMinutes,
            bolus = bolus,
        )

        return GlycemicSimulationResult(
            totalGlycemicLoad = effectiveGl,
            glycemicLoadLevel = level,
            effectiveMealGi = effectiveMealGi,
            fpuCount = fpuCount,
            baselineMgDl = baseline,
            peakMgDl = peakMgDl,
            deltaPeakMgDl = deltaPeakMgDl,
            peakTimeMinutes = peakTimeMinutes,
            nadirMgDl = nadirMgDl,
            nadirTimeMinutes = nadirTimeMinutes,
            hasHypoRisk = hasHypoRisk,
            glucoseAt60MinMgDl = glucoseAt60,
            glucoseAt120MinMgDl = glucoseAt120,
            glucoseAt180MinMgDl = glucoseAt180,
            returnToBaselineMinutes = returnToBaselineMinutes,
            durationMinutes = durationMin,
            points = points,
            hasEstimatedGiFoods = hasEstimatedGiFoods,
            perFoodLoads = perFoodLoads,
            insulinBolus = bolus,
            insightText = insight,
        )
    }

    private fun buildInsightText(
        totalChoG: Double,
        level: GlycemicLoadLevel,
        fpuCount: Double,
        baselineMgDl: Double,
        peakMgDl: Double,
        deltaPeakMgDl: Double,
        peakTimeMinutes: Int,
        nadirMgDl: Double,
        nadirTimeMinutes: Int,
        hasHypoRisk: Boolean,
        endGlucoseMgDl: Double,
        targetMaxMgDl: Double,
        returnToBaselineMinutes: Int?,
        bolus: InsulinBolusBreakdown?,
    ): String {
        // Profilo Diabete con modello insulinico esplicito
        if (bolus != null) {
            val parts = mutableListOf<String>()
            if (hasHypoRisk) {
                parts += "Attenzione: rischio ipoglicemia stimato (~${nadirMgDl.roundToInt()} mg/dL a ${nadirTimeMinutes} min)."
                if (fpuCount >= SPLIT_FPU_THRESHOLD && bolus.extendedUnits <= 0.01 && bolus.totalUnits > 0.0) {
                    parts += "Con molte FPU un bolo unico anticipa l'assorbimento rallentato: valuta il bolo diviso."
                }
            }

            if (totalChoG < 0.5 && fpuCount < FPU_THRESHOLD) {
                if (bolus.totalUnits <= 0.05) {
                    return "Impatto del pasto trascurabile: curva stabile intorno a ${baselineMgDl.roundToInt()} mg/dL."
                }
                parts += "Solo bolo di correzione (${formatUnits(bolus.totalUnits)} U): discesa stimata verso ~${endGlucoseMgDl.roundToInt()} mg/dL."
                return parts.joinToString(" ")
            }

            if (bolus.totalUnits <= 0.05) {
                parts += "Senza bolo insulinico: assorbimento cumulativo fino a ~${peakMgDl.roundToInt()} mg/dL (+${deltaPeakMgDl.roundToInt()} mg/dL) senza rientro spontaneo."
                if (fpuCount >= SPLIT_FPU_THRESHOLD) {
                    parts += "Quota grassi/proteine elevata (${"%.1f".format(Locale.ITALIAN, fpuCount)} FPU): ulteriore salita tardiva tra 2 e 6 ore."
                }
                return parts.joinToString(" ")
            }

            val doseLabel = if (bolus.isManualOverride) {
                "Bolo manuale ${formatUnits(bolus.totalUnits)} U"
            } else {
                "Bolo stimato ${formatUnits(bolus.totalUnits)} U (ICR 1:${formatCompact(bolus.icrUsed)})"
            }
            if (!hasHypoRisk) {
                if (peakMgDl <= targetMaxMgDl && endGlucoseMgDl <= targetMaxMgDl) {
                    parts += "$doseLabel: curva ben controllata in target (picco ~${peakMgDl.roundToInt()} mg/dL a ${peakTimeMinutes} min, ~${endGlucoseMgDl.roundToInt()} mg/dL a 6h)."
                } else if (peakMgDl > targetMaxMgDl) {
                    parts += "$doseLabel: picco stimato ~${peakMgDl.roundToInt()} mg/dL a ${peakTimeMinutes} min (oltre il target ${targetMaxMgDl.roundToInt()} mg/dL)."
                } else {
                    parts += "$doseLabel: picco ~${peakMgDl.roundToInt()} mg/dL a ${peakTimeMinutes} min."
                }
            }

            if (fpuCount >= SPLIT_FPU_THRESHOLD) {
                if (bolus.extendedUnits >= 0.3) {
                    val delayText = if (bolus.extendedDelayMinutes % 60 == 0) {
                        "${bolus.extendedDelayMinutes / 60}h"
                    } else {
                        "%.1fh".format(Locale.ITALIAN, bolus.extendedDelayMinutes / 60.0)
                    }
                    parts += "Grassi/proteine (${"%.1f".format(Locale.ITALIAN, fpuCount)} FPU) coperti con quota ritardata di ${formatUnits(bolus.extendedUnits)} U a +$delayText."
                } else if (bolus.fpuUnits <= 0.05 && endGlucoseMgDl > baselineMgDl + 25.0) {
                    parts += "Grassi/proteine (${"%.1f".format(Locale.ITALIAN, fpuCount)} FPU) non coperti: probabile risalita tardiva tra 3 e 6 ore (fino a ~${endGlucoseMgDl.roundToInt()} mg/dL)."
                }
            } else if (endGlucoseMgDl > targetMaxMgDl && !hasHypoRisk) {
                parts += "A 6 ore la glicemia resta elevata (~${endGlucoseMgDl.roundToInt()} mg/dL): dose potenzialmente insufficiente."
            }

            return parts.joinToString(" ")
        }

        // Profili non insulinotrattati (Standard / Sensibilità moderata)
        if (totalChoG < 0.5 && fpuCount < FPU_THRESHOLD) {
            return "Impatto glicemico trascurabile: curva sostanzialmente stabile intorno al valore basale."
        }
        if (totalChoG < 0.5 && fpuCount >= FPU_THRESHOLD) {
            return "Pasto a bassissimi carboidrati con ${"%.1f".format(Locale.ITALIAN, fpuCount)} FPU: lieve risposta tardiva verso 2–3 ore (+${deltaPeakMgDl.roundToInt()} mg/dL)."
        }

        val parts = mutableListOf<String>()
        when (level) {
            GlycemicLoadLevel.BASSO -> parts += "Carico glicemico basso con picco contenuto (~${peakMgDl.roundToInt()} mg/dL a ${peakTimeMinutes} min)."
            GlycemicLoadLevel.MEDIO -> parts += "Carico glicemico moderato con picco stimato di ~${peakMgDl.roundToInt()} mg/dL a ${peakTimeMinutes} min."
            GlycemicLoadLevel.ALTO -> parts += "Carico glicemico elevato: picco stimato ~${peakMgDl.roundToInt()} mg/dL (+${deltaPeakMgDl.roundToInt()} mg/dL) intorno a ${peakTimeMinutes} min."
        }

        if (peakMgDl > targetMaxMgDl) {
            parts += "Supera il target post-prandiale (${targetMaxMgDl.roundToInt()} mg/dL)."
        }

        if (fpuCount >= SPLIT_FPU_THRESHOLD) {
            parts += "Quota grassi/proteine significativa (${"%.1f".format(Locale.ITALIAN, fpuCount)} FPU): svuotamento gastrico rallentato e coda glicemica prolungata tra 2 e 4 ore."
        } else if (returnToBaselineMinutes == null) {
            parts += "Rientro lento oltre le 4 ore."
        }

        return parts.joinToString(" ")
    }

    private fun formatUnits(u: Double): String = "%.1f".format(Locale.ITALIAN, u)

    private fun formatCompact(v: Double): String =
        if (abs(v - v.roundToInt()) < 0.05) v.roundToInt().toString()
        else "%.1f".format(Locale.ITALIAN, v)
}
