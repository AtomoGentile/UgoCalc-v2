package com.ugocalc.app.domain.glycemic

import com.ugocalc.app.domain.model.CalculatedFoodLine
import com.ugocalc.app.domain.model.Confidence
import com.ugocalc.app.domain.model.FoodMatch
import com.ugocalc.app.domain.model.NormalizedFoodEntry
import com.ugocalc.app.domain.model.RecognizedFood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlycemicCurveCalculatorTest {

    private fun line(
        nome: String,
        weightG: Double,
        choPer100g: Double,
        grassiPer100g: Double,
        proteinePer100g: Double = 0.0,
        indiceGlicemico: Int? = null,
        excluded: Boolean = false,
    ): CalculatedFoodLine {
        val entry = NormalizedFoodEntry(
            nome = nome,
            choPer100g = choPer100g,
            grassiPer100g = grassiPer100g,
            proteinePer100g = proteinePer100g,
            indiceGlicemico = indiceGlicemico,
        )
        return CalculatedFoodLine(
            recognizedFood = RecognizedFood(nome = nome, pesoStimatoG = weightG, commento = "", confidenza = Confidence.ALTO),
            match = if (excluded) null else FoodMatch(nome, nome, false, Confidence.ALTO),
            tableEntry = if (excluded) null else entry,
        )
    }

    private fun diabeticProfile(
        baseline: Double = 110.0,
        icr: Double = 10.0,
        isf: Double = 40.0,
        targetPreMeal: Double = 110.0,
        insulinType: InsulinType = InsulinType.RAPIDA,
        includeFpu: Boolean = true,
    ) = GlycemicProfile(
        preset = GlycemicProfilePreset.IMPATTO_PIENO,
        baselineGlucoseMgDl = baseline,
        carbSensitivityMgDlPer10g = 40.0,
        targetPostPrandialMaxMgDl = 180.0,
        icrGramsPerUnit = icr,
        isfMgDlPerUnit = isf,
        targetPreMealMgDl = targetPreMeal,
        insulinType = insulinType,
        includeFpuInBolus = includeFpu,
    )

    @Test
    fun `classifyGlycemicLoad categorizes low, medium, and high thresholds accurately`() {
        assertEquals(GlycemicLoadLevel.BASSO, GlycemicCurveCalculator.classifyGlycemicLoad(0.0))
        assertEquals(GlycemicLoadLevel.BASSO, GlycemicCurveCalculator.classifyGlycemicLoad(10.0))
        assertEquals(GlycemicLoadLevel.MEDIO, GlycemicCurveCalculator.classifyGlycemicLoad(10.1))
        assertEquals(GlycemicLoadLevel.MEDIO, GlycemicCurveCalculator.classifyGlycemicLoad(19.9))
        assertEquals(GlycemicLoadLevel.ALTO, GlycemicCurveCalculator.classifyGlycemicLoad(20.0))
        assertEquals(GlycemicLoadLevel.ALTO, GlycemicCurveCalculator.classifyGlycemicLoad(42.5))
    }

    @Test
    fun `GlycemicIndexResolver respects explicit GI, zero-CHO rule, and specific Italian-English heuristics`() {
        val explicit = GlycemicIndexResolver.resolve(
            NormalizedFoodEntry("Pasta di semola", 75.0, 1.5, 11.0, indiceGlicemico = 49)
        )
        assertEquals(49, explicit.gi)
        assertFalse(explicit.isEstimated)

        val zeroCho = GlycemicIndexResolver.resolve(
            NormalizedFoodEntry("Petto di pollo", 0.0, 1.5, 30.0, indiceGlicemico = null)
        )
        assertEquals(0, zeroCho.gi)
        assertFalse(zeroCho.isEstimated)

        val brownRice = GlycemicIndexResolver.resolve(NormalizedFoodEntry("Riso integrale cotto", 25.5, 0.8))
        val whiteRice = GlycemicIndexResolver.resolve(NormalizedFoodEntry("Riso bianco cotto", 28.0, 0.2))
        assertTrue(brownRice.isEstimated)
        assertTrue(whiteRice.isEstimated)
        assertTrue("Brown rice GI (${brownRice.gi}) should be lower than white rice (${whiteRice.gi})", brownRice.gi < whiteRice.gi)

        val sweetPotato = GlycemicIndexResolver.resolve(NormalizedFoodEntry("Patate dolci al forno", 20.0, 0.1))
        val bakedPotato = GlycemicIndexResolver.resolve(NormalizedFoodEntry("Patate al forno", 21.0, 4.5))
        assertTrue("Sweet potato GI (${sweetPotato.gi}) should be lower than baked potato (${bakedPotato.gi})", sweetPotato.gi < bakedPotato.gi)

        val unknown = GlycemicIndexResolver.resolve(NormalizedFoodEntry("Alimento esotico ignoto", 30.0, 2.0))
        assertEquals(55, unknown.gi)
        assertTrue(unknown.isEstimated)
    }

    @Test
    fun `high-GI meal peaks earlier and higher than low-GI meal with equal CHO`() {
        val profile = GlycemicProfile()
        val highGiMeal = listOf(
            line("Gallette di riso", weightG = 75.0, choPer100g = 80.0, grassiPer100g = 1.0, proteinePer100g = 6.0, indiceGlicemico = 85)
        ) // 60g CHO, GI 85
        val lowGiMeal = listOf(
            line("Lenticchie bollite", weightG = 300.0, choPer100g = 20.0, grassiPer100g = 0.5, proteinePer100g = 6.0, indiceGlicemico = 30)
        ) // 60g CHO, GI 30

        val highResult = GlycemicCurveCalculator.simulateMeal(highGiMeal, profile)
        val lowResult = GlycemicCurveCalculator.simulateMeal(lowGiMeal, profile)

        assertEquals(25, highResult.points.size)
        assertEquals(0, highResult.points.first().minutesFromMeal)
        assertEquals(240, highResult.points.last().minutesFromMeal)
        assertEquals(GlycemicLoadLevel.ALTO, highResult.glycemicLoadLevel)
        assertEquals(GlycemicLoadLevel.MEDIO, lowResult.glycemicLoadLevel)
        assertTrue(
            "High-GI peak time (${highResult.peakTimeMinutes}m) should be earlier than low-GI (${lowResult.peakTimeMinutes}m)",
            highResult.peakTimeMinutes < lowResult.peakTimeMinutes,
        )
        assertTrue(
            "High-GI peak (${highResult.peakMgDl}) should be higher than low-GI (${lowResult.peakMgDl})",
            highResult.peakMgDl > lowResult.peakMgDl,
        )
        assertFalse(highResult.hasEstimatedGiFoods)
    }

    @Test
    fun `non-diabetic STANDARD profile keeps realistic physiological peaks for pasta and large pizza`() {
        val standard = GlycemicProfile() // baseline 90, sens 18, target 140
        val italianLunch = listOf(
            line("Pasta di semola", weightG = 80.0, choPer100g = 72.0, grassiPer100g = 1.5, proteinePer100g = 12.5, indiceGlicemico = 49),
            line("Olio EVO", weightG = 10.0, choPer100g = 0.0, grassiPer100g = 99.9, proteinePer100g = 0.0, indiceGlicemico = 0),
            line("Petto di pollo", weightG = 100.0, choPer100g = 0.0, grassiPer100g = 1.2, proteinePer100g = 23.0, indiceGlicemico = 0),
        )
        val lunchRes = GlycemicCurveCalculator.simulateMeal(italianLunch, standard)
        assertTrue("Healthy pasta lunch peak (${lunchRes.peakMgDl}) should stay in realistic 115..148 mg/dL", lunchRes.peakMgDl in 115.0..148.0)

        val largePizza = listOf(
            line("Pizza margherita", weightG = 350.0, choPer100g = 30.0, grassiPer100g = 8.0, proteinePer100g = 10.0, indiceGlicemico = 65)
        ) // 105g CHO, 28g fat, 35g prot
        val pizzaRes = GlycemicCurveCalculator.simulateMeal(largePizza, standard)
        assertTrue(
            "Healthy person eating a pizza (${pizzaRes.peakMgDl}) should not spike to diabetic levels (> 165 mg/dL)",
            pizzaRes.peakMgDl in 125.0..165.0,
        )
        assertNull(pizzaRes.insulinBolus)
    }

    @Test
    fun `fat and protein delay gastric peak and produce FPU late wave (pizza effect) in moderate sensitivity`() {
        val profile = GlycemicProfile(
            preset = GlycemicProfilePreset.SENSIBILITA_MODERATA,
            baselineGlucoseMgDl = 105.0,
            carbSensitivityMgDlPer10g = 25.0,
            targetPostPrandialMaxMgDl = 160.0,
        )
        val leanCarbs = listOf(
            line("Pane bianco", weightG = 100.0, choPer100g = 60.0, grassiPer100g = 0.5, proteinePer100g = 6.0, indiceGlicemico = 70)
        )
        val pizzaEffectMeal = listOf(
            line("Pizza margherita", weightG = 200.0, choPer100g = 30.0, grassiPer100g = 16.0, proteinePer100g = 15.0, indiceGlicemico = 70)
        ) // same 60g CHO & GI 70, but 32g fat + 30g protein -> FPU = 4.08

        val leanResult = GlycemicCurveCalculator.simulateMeal(leanCarbs, profile)
        val pizzaResult = GlycemicCurveCalculator.simulateMeal(pizzaEffectMeal, profile)

        assertTrue("Expected FPU >= 3.5 for pizza meal, got ${pizzaResult.fpuCount}", pizzaResult.fpuCount >= 3.5)
        assertTrue(
            "Pizza meal should peak later (${pizzaResult.peakTimeMinutes}m) than lean carbs (${leanResult.peakTimeMinutes}m)",
            pizzaResult.peakTimeMinutes > leanResult.peakTimeMinutes,
        )
        val pizzaPoint180 = pizzaResult.points.first { it.minutesFromMeal == 180 }
        val leanPoint180 = leanResult.points.first { it.minutesFromMeal == 180 }
        assertTrue("Expected delayed FPU delta at 180m > 10 mg/dL", pizzaPoint180.fatProteinDeltaMgDl > 10.0)
        assertTrue(
            "Pizza glucose at 180m (${pizzaResult.glucoseAt180MinMgDl}) should exceed lean meal (${leanResult.glucoseAt180MinMgDl})",
            pizzaResult.glucoseAt180MinMgDl > leanResult.glucoseAt180MinMgDl,
        )
        assertEquals(0.0, leanPoint180.fatProteinDeltaMgDl, 0.001)
    }

    @Test
    fun `zero-carb meals produce zero GL and flat curve when FPU is negligible`() {
        val profile = GlycemicProfile(baselineGlucoseMgDl = 92.0)
        val water = listOf(line("Acqua", weightG = 250.0, choPer100g = 0.0, grassiPer100g = 0.0, proteinePer100g = 0.0, indiceGlicemico = 0))
        val waterResult = GlycemicCurveCalculator.simulateMeal(water, profile)

        assertEquals(0.0, waterResult.totalGlycemicLoad, 1e-6)
        assertEquals(GlycemicLoadLevel.BASSO, waterResult.glycemicLoadLevel)
        assertEquals(92.0, waterResult.peakMgDl, 1e-6)
        assertEquals(0.0, waterResult.deltaPeakMgDl, 1e-6)
        assertEquals(0, waterResult.peakTimeMinutes)
        assertTrue(waterResult.points.all { it.glucoseMgDl == 92.0 })

        val proteinFatMeal = listOf(
            line("Salmone", weightG = 200.0, choPer100g = 0.0, grassiPer100g = 12.0, proteinePer100g = 22.0, indiceGlicemico = 0)
        )
        val pfResult = GlycemicCurveCalculator.simulateMeal(proteinFatMeal, profile)
        assertEquals(0.0, pfResult.totalGlycemicLoad, 1e-6)
        assertTrue(pfResult.fpuCount > 3.5)
        assertTrue("Expected mild late FPU rise for high-protein/fat zero-carb meal", pfResult.deltaPeakMgDl > 5.0)
        assertTrue("Peak for zero-carb FPU meal should occur late (~175 min)", pfResult.peakTimeMinutes >= 150)
    }

    @Test
    fun `exponential insulin pharmacodynamics curve is monotonic, bounded 0 to 1, and ordered by speed`() {
        for (type in InsulinType.entries) {
            assertEquals(0.0, GlycemicCurveCalculator.insulinCumulativeActionFraction(0.0, type), 1e-6)
            assertEquals(1.0, GlycemicCurveCalculator.insulinCumulativeActionFraction(type.durationMinutes, type), 1e-6)
            assertEquals(1.0, GlycemicCurveCalculator.insulinCumulativeActionFraction(type.durationMinutes + 60.0, type), 1e-6)
            var prev = 0.0
            for (t in 10..360 step 10) {
                val cur = GlycemicCurveCalculator.insulinCumulativeActionFraction(t.toDouble(), type)
                assertTrue("$type must be non-decreasing at $t min ($cur >= $prev)", cur >= prev - 1e-9)
                prev = cur
            }
        }
        val ultra60 = GlycemicCurveCalculator.insulinCumulativeActionFraction(60.0, InsulinType.ULTRA_RAPIDA)
        val rapid60 = GlycemicCurveCalculator.insulinCumulativeActionFraction(60.0, InsulinType.RAPIDA)
        val reg60 = GlycemicCurveCalculator.insulinCumulativeActionFraction(60.0, InsulinType.REGOLARE)
        assertTrue("Ultra-rapid ($ultra60) > Rapid ($rapid60) > Regular ($reg60) at 60 min", ultra60 > rapid60 && rapid60 > reg60)
    }

    @Test
    fun `diabetic with auto ICR bolus on lean high-GI meal peaks transiently and returns to baseline`() {
        val profile = diabeticProfile(baseline = 110.0, icr = 10.0, isf = 40.0, insulinType = InsulinType.RAPIDA)
        val whiteRice = listOf(
            line("Riso bianco", weightG = 200.0, choPer100g = 30.0, grassiPer100g = 0.5, proteinePer100g = 2.5, indiceGlicemico = 75)
        ) // 60g CHO, negligible FPU -> 6.0 U bolus

        val rapidRes = GlycemicCurveCalculator.simulateMeal(whiteRice, profile)
        assertNotNull(rapidRes.insulinBolus)
        assertEquals(6.0, rapidRes.insulinBolus!!.totalUnits, 0.05)
        assertEquals(360, rapidRes.durationMinutes)
        assertEquals(37, rapidRes.points.size)
        assertTrue("Expected transient post-prandial spike > 155 mg/dL, got ${rapidRes.peakMgDl}", rapidRes.peakMgDl > 155.0)
        assertTrue("Expected peak within 40..100 min, got ${rapidRes.peakTimeMinutes}", rapidRes.peakTimeMinutes in 40..100)
        assertEquals("Should return close to baseline 110 mg/dL by 6h", 110.0, rapidRes.points.last().glucoseMgDl, 5.0)
        assertNotNull("With matched ICR bolus, glucose should return to baseline", rapidRes.returnToBaselineMinutes)
        assertFalse(rapidRes.hasHypoRisk)

        // Ultra-rapid insulin (Fiasp/Lyumjev) should reduce the early peak vs standard rapid insulin
        val ultraRes = GlycemicCurveCalculator.simulateMeal(
            whiteRice,
            profile.copy(insulinType = InsulinType.ULTRA_RAPIDA),
        )
        assertTrue(
            "Ultra-rapid peak (${ultraRes.peakMgDl}) should be lower than rapid peak (${rapidRes.peakMgDl})",
            ultraRes.peakMgDl < rapidRes.peakMgDl - 10.0,
        )
    }

    @Test
    fun `diabetic pizza meal distinguishes CHO-only late rise, split FPU control, and upfront hypo risk`() {
        val profile = diabeticProfile(baseline = 110.0, icr = 10.0, isf = 40.0)
        val pizza = listOf(
            line("Pizza margherita", weightG = 200.0, choPer100g = 30.0, grassiPer100g = 16.0, proteinePer100g = 15.0, indiceGlicemico = 65)
        ) // 60g CHO, 32g fat, 30g prot -> 4.08 FPU (~21.5g FPU CHO-eq -> +2.15 U)

        // 1. CHO-only bolus (6.0 U, no FPU coverage): climbs higher by 6h than at 2h!
        val choOnly = GlycemicCurveCalculator.simulateMeal(
            pizza,
            profile,
            InsulinBolusInput(includeFpuBolus = false, splitFpuBolus = false),
        )
        assertEquals(6.0, choOnly.insulinBolus!!.totalUnits, 0.05)
        assertTrue("CHO-only pizza should climb late (6h ${choOnly.points.last().glucoseMgDl} > 2h ${choOnly.glucoseAt120MinMgDl} + 15)",
            choOnly.points.last().glucoseMgDl > choOnly.glucoseAt120MinMgDl + 15.0)
        assertNull("Late pizza rebound should not report return to baseline", choOnly.returnToBaselineMinutes)

        // 2. Auto CHO + FPU split bolus (6.0 U upfront + ~2.15 U extended wave): stays well controlled without hypo!
        val splitFpu = GlycemicCurveCalculator.simulateMeal(
            pizza,
            profile,
            InsulinBolusInput(includeFpuBolus = true, splitFpuBolus = true),
        )
        assertTrue("Total bolus with FPU should exceed 7.5 U, got ${splitFpu.insulinBolus!!.totalUnits}", splitFpu.insulinBolus!!.totalUnits > 7.5)
        assertTrue("Extended FPU portion should be > 1.5 U", splitFpu.insulinBolus!!.extendedUnits > 1.5)
        assertFalse("Split bolus should avoid hypoglycemia (nadir=${splitFpu.nadirMgDl})", splitFpu.hasHypoRisk)
        assertTrue("Split bolus 6h glucose (${splitFpu.points.last().glucoseMgDl}) should stay well below CHO-only (${choOnly.points.last().glucoseMgDl})",
            splitFpu.points.last().glucoseMgDl < choOnly.points.last().glucoseMgDl - 50.0)

        // 3. Same total dose ALL upfront at t=0 (splitFpuBolus = false): dips significantly deeper than split bolus!
        val allUpfront = GlycemicCurveCalculator.simulateMeal(
            pizza,
            profile,
            InsulinBolusInput(includeFpuBolus = true, splitFpuBolus = false),
        )
        assertTrue(
            "Giving full CHO+FPU dose upfront on fatty pizza should dip significantly lower than split (${allUpfront.nadirMgDl} vs ${splitFpu.nadirMgDl})",
            allUpfront.nadirMgDl < splitFpu.nadirMgDl - 20.0,
        )
    }

    @Test
    fun `diabetic zero-bolus rises cumulatively with 100 percent CHO plus FPU without spontaneous return`() {
        val profile = diabeticProfile(baseline = 110.0, icr = 10.0, isf = 40.0)
        val meal = listOf(
            line("Pasta di semola", weightG = 80.0, choPer100g = 72.0, grassiPer100g = 1.5, proteinePer100g = 12.5, indiceGlicemico = 49)
        ) // 57.6g CHO -> unopposed CHO = 57.6 * 4 = +230.4 mg/dL
        val result = GlycemicCurveCalculator.simulateMeal(
            meal,
            profile,
            InsulinBolusInput(manualUnits = 0.0),
        )

        assertEquals(0.0, result.insulinBolus!!.totalUnits, 1e-6)
        assertTrue(result.insulinBolus!!.isManualOverride)
        assertNull("Without insulin bolus, diabetic curve should not spontaneously return to baseline", result.returnToBaselineMinutes)
        assertTrue("Glucose at 180m (${result.glucoseAt180MinMgDl}) should remain >= glucose at 60m (${result.glucoseAt60MinMgDl})",
            result.glucoseAt180MinMgDl >= result.glucoseAt60MinMgDl)
        assertTrue(
            "Final glucose at 360m (${result.points.last().glucoseMgDl}) should reflect full ~+230 mg/dL CHO rise",
            result.points.last().glucoseMgDl > profile.baselineGlucoseMgDl + 215.0,
        )
        assertTrue(result.insightText.contains("Senza bolo", ignoreCase = true))
    }

    @Test
    fun `diabetic high pre-meal glucose adds correction bolus and descends smoothly toward target`() {
        val profile = diabeticProfile(baseline = 230.0, icr = 10.0, isf = 40.0, targetPreMeal = 110.0)
        val pasta = listOf(
            line("Pasta", weightG = 80.0, choPer100g = 75.0, grassiPer100g = 1.0, proteinePer100g = 10.0, indiceGlicemico = 50)
        ) // 60g CHO -> 6.0 U meal + (230 - 110)/40 = 3.0 U correction -> 9.0 U total

        val result = GlycemicCurveCalculator.simulateMeal(pasta, profile, InsulinBolusInput(includeCorrection = true, includeFpuBolus = false))
        assertEquals(3.0, result.insulinBolus!!.correctionUnits, 0.05)
        assertEquals(9.0, result.insulinBolus!!.totalUnits, 0.05)
        assertEquals(
            "With correction bolus, glucose should settle near target 110 mg/dL by 6h",
            110.0,
            result.points.last().glucoseMgDl,
            10.0,
        )
    }

    @Test
    fun `diabetic over-bolus floors safely at 40 mg per dL and flags hypo risk`() {
        val profile = diabeticProfile(baseline = 100.0, icr = 10.0, isf = 40.0)
        val snack = listOf(
            line("Mela", weightG = 150.0, choPer100g = 14.0, grassiPer100g = 0.2, proteinePer100g = 0.3, indiceGlicemico = 36)
        ) // 21g CHO -> needs ~2.1 U, give 10 U manually!

        val result = GlycemicCurveCalculator.simulateMeal(snack, profile, InsulinBolusInput(manualUnits = 10.0))
        assertTrue(result.hasHypoRisk)
        assertTrue("Glucose must never drop below physiological display floor 40 mg/dL", result.points.all { it.glucoseMgDl >= 40.0 })
        assertTrue(result.insightText.contains("ipoglicemia", ignoreCase = true))
    }

    @Test
    fun `simulateFromTotals supports both explicit GL and legacy zero-GL history records`() {
        val profile = GlycemicProfile()
        val explicit = GlycemicCurveCalculator.simulateFromTotals(
            choG = 50.0,
            grassiG = 10.0,
            proteineG = 15.0,
            glycemicLoad = 35.0,
            profile = profile,
        )
        assertEquals(35.0, explicit.totalGlycemicLoad, 1e-6)
        assertEquals(70.0, explicit.effectiveMealGi, 1e-6)
        assertFalse(explicit.hasEstimatedGiFoods)

        // Legacy migrated entry has glycemicLoad == 0.0 despite choG > 0 -> falls back to effectiveGi = 55
        val legacy = GlycemicCurveCalculator.simulateFromTotals(
            choG = 50.0,
            grassiG = 10.0,
            proteineG = 0.0,
            glycemicLoad = 0.0,
            profile = profile,
        )
        assertEquals(27.5, legacy.totalGlycemicLoad, 1e-6)
        assertEquals(55.0, legacy.effectiveMealGi, 1e-6)
        assertTrue(legacy.hasEstimatedGiFoods)
        assertTrue(legacy.peakMgDl > profile.baselineGlucoseMgDl)
    }

    @Test
    fun `simulateDayTimeline works for both non-diabetic and diabetic profiles without runaway accumulation`() {
        val profile = GlycemicProfile(baselineGlucoseMgDl = 90.0, targetPostPrandialMaxMgDl = 140.0)
        assertNull(GlycemicCurveCalculator.simulateDayTimeline(emptyList(), profile))

        val baseTime = 1_700_000_000_000L
        val lunch = MealTimelineInput(
            title = "Pranzo",
            analyzedAtEpochMillis = baseTime + 4 * 3_600_000L,
            choG = 70.0,
            grassiG = 15.0,
            proteineG = 25.0,
            glycemicLoad = 38.0,
        )
        val breakfast = MealTimelineInput(
            title = "Colazione",
            analyzedAtEpochMillis = baseTime,
            choG = 40.0,
            grassiG = 6.0,
            proteineG = 10.0,
            glycemicLoad = 22.0,
        )

        // Pass out of chronological order to verify sorting
        val timeline = GlycemicCurveCalculator.simulateDayTimeline(listOf(lunch, breakfast), profile)
        assertNotNull(timeline)
        timeline!!

        assertEquals(2, timeline.mealMarkers.size)
        assertEquals("Colazione", timeline.mealMarkers[0].second)
        assertEquals("Pranzo", timeline.mealMarkers[1].second)
        assertEquals(baseTime - 15 * 60_000L, timeline.points.first().epochMillis)
        assertEquals(baseTime + 4 * 3_600_000L + 240 * 60_000L, timeline.points.last().epochMillis)
        assertEquals(90.0, timeline.points.first().glucoseMgDl, 1e-6)
        assertEquals(60.0, timeline.totalDailyGl, 1e-6)
        assertEquals(140.0, timeline.targetMaxMgDl, 1e-6)
        assertTrue("Expected realistic daytime peak (120..160 mg/dL), got ${timeline.peakMgDl}", timeline.peakMgDl in 120.0..160.0)

        // Diabetic multi-meal day timeline with auto ICR+FPU boluses stays bounded and realistic!
        val diabeticTimeline = GlycemicCurveCalculator.simulateDayTimeline(
            listOf(lunch, breakfast),
            diabeticProfile(baseline = 110.0, icr = 10.0, isf = 40.0),
        )
        assertNotNull(diabeticTimeline)
        diabeticTimeline!!
        assertEquals(2, diabeticTimeline.mealMarkers.size)
        assertTrue(
            "Diabetic daily timeline with auto insulin should stay realistic (< 230 mg/dL), got ${diabeticTimeline.peakMgDl}",
            diabeticTimeline.peakMgDl in 120.0..230.0,
        )
        assertEquals(
            "Diabetic daily timeline should settle near baseline at end of day",
            110.0,
            diabeticTimeline.points.last().glucoseMgDl,
            20.0,
        )
    }
}
