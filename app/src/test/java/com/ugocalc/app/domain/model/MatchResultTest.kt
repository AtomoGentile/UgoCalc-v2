package com.ugocalc.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchResultTest {

    private fun recognized(nome: String, grammi: Double) =
        RecognizedFood(nome = nome, pesoStimatoG = grammi, commento = "", confidenza = Confidence.ALTO)

    private fun match(nome: String, nessunaCorrispondenza: Boolean = false) =
        FoodMatch(
            nomeRiconosciuto = nome,
            voceTabellaAbbinata = nome,
            nessunaCorrispondenza = nessunaCorrispondenza,
            confidenzaAbbinamento = Confidence.ALTO,
        )

    private fun tableEntry(cho: Double, grassi: Double, proteine: Double = 0.0) =
        NormalizedFoodEntry(nome = "voce", choPer100g = cho, grassiPer100g = grassi, proteinePer100g = proteine)

    @Test
    fun `a matched line contributes proportionally to its weight`() {
        val line = CalculatedFoodLine(
            recognizedFood = recognized("pasta", 200.0),
            match = match("pasta"),
            tableEntry = tableEntry(cho = 25.0, grassi = 1.0),
        )
        assertFalse(line.isExcluded)
        assertEquals(50.0, line.choContributionG, 0.001)
        assertEquals(2.0, line.grassiContributionG, 0.001)
    }

    @Test
    fun `a line with no match is excluded and contributes nothing`() {
        val line = CalculatedFoodLine(
            recognizedFood = recognized("mistero", 100.0),
            match = null,
            tableEntry = null,
        )
        assertTrue(line.isExcluded)
        assertEquals(0.0, line.choContributionG, 0.001)
        assertEquals(0.0, line.grassiContributionG, 0.001)
    }

    @Test
    fun `nessuna_corrispondenza excludes the line even if a table entry is present`() {
        val line = CalculatedFoodLine(
            recognizedFood = recognized("boh", 100.0),
            match = match("boh", nessunaCorrispondenza = true),
            tableEntry = tableEntry(cho = 10.0, grassi = 10.0),
        )
        assertTrue(line.isExcluded)
        assertEquals(0.0, line.choContributionG, 0.001)
    }

    @Test
    fun `totals sum only non-excluded lines`() {
        val matched = CalculatedFoodLine(recognized("pasta", 100.0), match("pasta"), tableEntry(cho = 20.0, grassi = 2.0))
        val excluded = CalculatedFoodLine(recognized("boh", 100.0), null, null)
        val totals = AnalysisTotals(listOf(matched, excluded))

        assertEquals(20.0, totals.totalChoG, 0.001)
        assertEquals(2.0, totals.totalGrassiG, 0.001)
        assertEquals(1, totals.excludedCount)
    }

    @Test
    fun `totals compute protein, kcal, FPU and three-way macro percentages summing to 100`() {
        val pasta = CalculatedFoodLine(recognized("pasta", 100.0), match("pasta"), tableEntry(cho = 70.0, grassi = 2.0, proteine = 12.0))
        val chicken = CalculatedFoodLine(recognized("pollo", 100.0), match("pollo"), tableEntry(cho = 0.0, grassi = 8.0, proteine = 28.0))
        val totals = AnalysisTotals(listOf(pasta, chicken))

        assertEquals(70.0, totals.totalChoG, 0.001)
        assertEquals(10.0, totals.totalGrassiG, 0.001)
        assertEquals(40.0, totals.totalProteineG, 0.001)
        assertEquals(70.0 * 4.0 + 10.0 * 9.0 + 40.0 * 4.0, totals.estimatedKcal, 0.001)
        assertEquals((10.0 * 9.0 + 40.0 * 4.0) / 100.0, totals.fpuCount, 0.001)
        assertEquals(100.0, totals.choPercentOfMacros + totals.grassiPercentOfMacros + totals.proteinePercentOfMacros, 0.001)

        val emptyTotals = AnalysisTotals(emptyList())
        assertEquals(0.0, emptyTotals.choPercentOfMacros, 0.001)
        assertEquals(0.0, emptyTotals.grassiPercentOfMacros, 0.001)
        assertEquals(0.0, emptyTotals.proteinePercentOfMacros, 0.001)
    }

    @Test
    fun `isRawWeightBasis accurately identifies raw-weight entries vs cooked dishes and fresh foods`() {
        val rawPasta = CalculatedFoodLine(
            recognizedFood = recognized("Rigatoni", 160.0),
            match = match("Pasta di semola (cruda)"),
            tableEntry = NormalizedFoodEntry("Pasta di semola (cruda)", 79.1, 1.5, 10.9, 49),
        )
        val cookedPasta = CalculatedFoodLine(
            recognizedFood = recognized("Penne cotte", 250.0),
            match = match("Pasta di semola (cotta)"),
            tableEntry = NormalizedFoodEntry("Pasta di semola (cotta)", 30.0, 0.5, 4.7, 49),
        )
        val carbonara = CalculatedFoodLine(
            recognizedFood = recognized("Spaghetti alla carbonara", 320.0),
            match = match("Pasta alla carbonara"),
            tableEntry = NormalizedFoodEntry("Pasta alla carbonara", 24.5, 10.5, 9.5, 48),
        )
        val rawRice = CalculatedFoodLine(
            recognizedFood = recognized("Riso basmati", 100.0),
            match = match("Riso Basmati (crudo)"),
            tableEntry = NormalizedFoodEntry("Riso Basmati (crudo)", 78.0, 0.6, 8.0, 52),
        )
        val apple = CalculatedFoodLine(
            recognizedFood = recognized("Mela", 180.0),
            match = match("Mela"),
            tableEntry = NormalizedFoodEntry("Mela", 13.7, 0.1, 0.3, 36),
        )
        val unmatchedDryPasta = CalculatedFoodLine(
            recognizedFood = recognized("Rigatoni", 150.0),
            match = null,
            tableEntry = null,
        )
        val unmatchedCookedPasta = CalculatedFoodLine(
            recognizedFood = recognized("Rigatoni cotti", 300.0),
            match = null,
            tableEntry = null,
        )

        assertTrue(rawPasta.isRawWeightBasis)
        assertFalse(cookedPasta.isRawWeightBasis)
        assertFalse(carbonara.isRawWeightBasis)
        assertTrue(rawRice.isRawWeightBasis)
        assertFalse(apple.isRawWeightBasis)
        assertTrue(unmatchedDryPasta.isRawWeightBasis)
        assertFalse(unmatchedCookedPasta.isRawWeightBasis)
    }
}
