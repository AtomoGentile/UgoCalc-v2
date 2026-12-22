package com.ugocalc.app.data.remote.ai

import com.ugocalc.app.data.remote.ai.client.enrichResearchJsonWithGroundingSources
import com.ugocalc.app.data.remote.ai.client.extractGeminiGroundingSources
import com.ugocalc.app.data.remote.ai.client.extractOpenAiResponsesTextAndSources
import com.ugocalc.app.data.remote.ai.dto.OnlineFoodResearchDto
import com.ugocalc.app.domain.model.AiModel
import com.ugocalc.app.domain.model.AiModelCatalog
import com.ugocalc.app.domain.model.AiProviderType
import com.ugocalc.app.domain.model.OnlineResearchReliability
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroundSearchTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `extractGeminiGroundingSources reads web chunks and enriches missing fonte fields`() {
        val rawGeminiResponse = """
            {
              "candidates": [
                {
                  "content": { "parts": [{ "text": "{}" }] },
                  "groundingMetadata": {
                    "groundingChunks": [
                      { "web": { "uri": "https://www.alimentinutrizione.it/tabelle", "title": "CREA Tabelle" } },
                      { "web": { "uri": "https://fdc.nal.usda.gov/food-details", "title": "USDA FDC" } }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val sources = extractGeminiGroundingSources(json, rawGeminiResponse)
        assertEquals(2, sources.size)
        assertEquals("CREA Tabelle", sources.first().first)
        assertEquals("https://www.alimentinutrizione.it/tabelle", sources.first().second)

        val modelText = """
            Ecco i dati trovati [1]:
            {"affidabilita":"SICURA","alimento":"Quinoa","cho_per_100g":21.3,"grassi_per_100g":1.9,"fonte_nome":"","fonte_url":""}
        """.trimIndent()
        val enriched = enrichResearchJsonWithGroundingSources(json, modelText, sources)
        val dto = json.decodeFromString<OnlineFoodResearchDto>(enriched)
        assertEquals(OnlineResearchReliability.SICURA, dto.affidabilita)
        assertEquals("CREA Tabelle", dto.fonteNome)
        assertEquals("https://www.alimentinutrizione.it/tabelle", dto.fonteUrl)
    }

    @Test
    fun `extractOpenAiResponsesTextAndSources extracts output_text and url_citation annotations`() {
        val raw = """
            {
              "output": [
                { "type": "web_search_call", "status": "completed" },
                {
                  "type": "message",
                  "content": [
                    {
                      "type": "output_text",
                      "text": "{\"affidabilita\":\"Buona\",\"alimento\":\"Skyr\",\"cho_per_100g\":4.0,\"grassi_per_100g\":0.2}",
                      "annotations": [
                        {
                          "type": "url_citation",
                          "url": "https://world.openfoodfacts.org/product/123",
                          "title": "OpenFoodFacts"
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val (text, sources) = extractOpenAiResponsesTextAndSources(json, raw)
        assertEquals("OpenFoodFacts", sources.single().first)
        val enriched = enrichResearchJsonWithGroundingSources(json, text, sources)
        val dto = json.decodeFromString<OnlineFoodResearchDto>(enriched)
        assertEquals(OnlineResearchReliability.BUONA, dto.affidabilita)
        assertEquals("https://world.openfoodfacts.org/product/123", dto.fonteUrl)
    }

    @Test
    fun `OnlineFoodResearchDto accepts case-insensitive reliability and missing alimento`() {
        val dtoUpper = json.decodeFromString<OnlineFoodResearchDto>(
            """{"affidabilita":"errore dati","motivo_errore":"Fonti in contrasto"}"""
        )
        assertEquals(OnlineResearchReliability.ERRORE_DATI, dtoUpper.affidabilita)
        assertEquals("", dtoUpper.alimento)
    }

    @Test
    fun `onlineSearchCandidates skips unsupported Gemini models and ranks stable flash first`() {
        val catalog = listOf(
            AiModel("gemma-3-27b-it", AiProviderType.GEMINI, "Gemma 3"),
            AiModel("gemini-2.5-flash-image", AiProviderType.GEMINI, "Flash Image"),
            AiModel("gemini-2.5-flash-lite", AiProviderType.GEMINI, "Flash Lite"),
            AiModel("gemini-2.5-flash", AiProviderType.GEMINI, "Gemini 2.5 Flash"),
            AiModel("gemini-2.5-pro", AiProviderType.GEMINI, "Gemini 2.5 Pro"),
            AiModel("gpt-4o", AiProviderType.OPENAI_API, "GPT-4o"),
        )
        assertFalse(AiModelCatalog.supportsOnlineSearch(catalog[0]))
        assertFalse(AiModelCatalog.supportsOnlineSearch(catalog[1]))
        assertTrue(AiModelCatalog.supportsOnlineSearch(catalog[3]))

        val candidates = AiModelCatalog.onlineSearchCandidates(
            preferredModels = emptyList(),
            configuredProviders = setOf(AiProviderType.GEMINI, AiProviderType.OPENAI_API),
            allModels = catalog,
        )
        assertEquals("gemini-2.5-flash", candidates[0].id)
        assertEquals("gemini-2.5-pro", candidates[1].id)
        assertEquals("gpt-4o", candidates[2].id)
    }
}
