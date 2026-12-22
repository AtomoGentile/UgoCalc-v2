package com.ugocalc.app.domain.inference.m7

import com.ugocalc.app.domain.inference.m3.PhysicalData
import com.ugocalc.app.domain.inference.model.CalculationChain
import com.ugocalc.app.domain.inference.model.ConfidenceInterval
import com.ugocalc.app.domain.inference.model.EstimationStrategy
import com.ugocalc.app.domain.inference.model.WeightEstimate
import com.ugocalc.app.domain.model.ConfidenceScore
import com.ugocalc.app.domain.model.NormalizedFoodEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CookingBasisResolverTest {

    private fun pastaEstimate(cookedG: Double = 210.0, rawG: Double = 100.0) = WeightEstimate(
        nome = "pasta penne",
        strategia = EstimationStrategy.DISTESA_SUL_PIATTO,
        pesoG = cookedG,
        pesoCrudoG = rawG,
        intervallo = ConfidenceInterval(rawG * 0.8, rawG * 1.2),
        catenaCalcolo = CalculationChain("f", emptyMap(), emptyList(), "s"),
        confidenza = ConfidenceScore(85),
    )

    @Test
    fun `cooked DB entry uses cooked pesoG so NutritionCalculator never double-divides by cooking yield`() {
        val cookedEntry = NormalizedFoodEntry("Pasta di semola (cotta)", choPer100g = 30.0, grassiPer100g = 0.5, proteinePer100g = 4.7)
        val est = pastaEstimate(cookedG = 210.0, rawG = 100.0)

        assertEquals(true, CookingBasisResolver.isEntryCooked(cookedEntry))
        assertEquals(210.0, CookingBasisResolver.weightForEntry(est, cookedEntry), 1e-9)

        val report = NutritionCalculator.calculate(listOf(est), mapOf("pasta penne" to cookedEntry))
        assertEquals(63.0, report.choTotaleG, 1e-6)
        assertEquals(210.0, report.righe.single().pesoG, 1e-9)
    }

    @Test
    fun `raw DB entry uses pesoCrudoG`() {
        val rawEntry = NormalizedFoodEntry("Pasta di semola (cruda)", choPer100g = 79.1, grassiPer100g = 1.5, proteinePer100g = 10.9)
        val est = pastaEstimate(cookedG = 210.0, rawG = 100.0)

        assertEquals(false, CookingBasisResolver.isEntryCooked(rawEntry))
        assertEquals(100.0, CookingBasisResolver.weightForEntry(est, rawEntry), 1e-9)

        val report = NutritionCalculator.calculate(listOf(est), mapOf("pasta penne" to rawEntry))
        assertEquals(79.1, report.choTotaleG, 1e-6)
    }

    @Test
    fun `prepared dishes and unmarked entries infer cooking basis reliably`() {
        assertEquals(true, CookingBasisResolver.isEntryCooked(NormalizedFoodEntry("Risotto (porzione media)", 25.0, 4.5)))
        assertEquals(true, CookingBasisResolver.isEntryCooked(NormalizedFoodEntry("Pasta alla carbonara", 24.5, 10.5)))
        assertEquals(true, CookingBasisResolver.isEntryCooked(NormalizedFoodEntry("Ceci bolliti", 18.9, 2.4)))
        assertEquals(true, CookingBasisResolver.isEntryCooked(NormalizedFoodEntry("Petto di pollo (cotto)", 0.0, 1.5, 30.0)))
        assertEquals(true, CookingBasisResolver.isEntryCooked(NormalizedFoodEntry("Patate al forno", 21.0, 4.5)))
        assertEquals(true, CookingBasisResolver.isEntryCooked(NormalizedFoodEntry("Pasta", 28.0, 0.5)))
        assertEquals(false, CookingBasisResolver.isEntryCooked(NormalizedFoodEntry("Pasta", 74.0, 1.5)))
        assertEquals(false, CookingBasisResolver.isEntryCooked(NormalizedFoodEntry("Ceci secchi (crudi)", 46.9, 6.3)))
    }

    @Test
    fun `PhysicalData fixes patatine density, ravioli vs gnocchi unit weight, and cooked dish yields`() {
        val data = PhysicalData()
        val fries = data.density("patatine fritte")
        assertTrue(fries.isBulkDensity)
        assertEquals(0.42, fries.valore, 1e-9)
        assertFalse(data.density("patate bollite").isBulkDensity)

        assertEquals(18.0, data.unitWeight("ravioli").valore, 1e-9)
        assertEquals(10.0, data.unitWeight("gnocchi").valore, 1e-9)
        assertEquals(130.0, data.unitWeight("fetta di pizza").valore, 1e-9)

        assertEquals(1.0, data.cookingYield("risotto").valore, 1e-9)
        assertEquals(1.0, data.cookingYield("cotoletta").valore, 1e-9)
        assertEquals(1.0, data.cookingYield("arrosto").valore, 1e-9)
    }
}
