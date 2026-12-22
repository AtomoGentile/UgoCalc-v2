package com.ugocalc.app.domain.inference.m7

import com.ugocalc.app.domain.inference.model.WeightEstimate
import com.ugocalc.app.domain.model.NormalizedFoodEntry
import java.text.Normalizer
import java.util.Locale

/**
 * Determina se una voce di tabella nutrizionale è espressa su base **cotta / pronta al consumo**
 * oppure **cruda / secca**, per evitare doppie conversioni (es. dividere per 2.1×–2.7× una pasta
 * o un riso già abbinati alla voce "(cotta)"/"(cotto)" del database CREA).
 */
object CookingBasisResolver {

    private val COMBINING_DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    private val EXPLICIT_RAW_MARKERS = listOf(
        "(cruda)", "(crudo)", "(crude)", "(crudi)",
        "(secca)", "(secco)", "(secche)", "(secchi)",
        " cruda", " crudo", " crude", " crudi",
        " secca", " secco", " secche", " secchi",
    )

    private val DRY_FORM_MARKERS = listOf(
        "farina", "fiocchi di", "soffiato", "soffiata", "gallette",
    )

    private val COOKED_MARKERS = listOf(
        "(cotta)", "(cotto)", "(cotte)", "(cotti)",
        " cotta", " cotto", " cotte", " cotti",
        "bollit", "lessat", "lesso", "lessa", "lessi", "lesse",
        "al forno", "arrosto", "alla griglia", "grigliat", "al vapore",
        "fritt", "in padella", "stufat", "brasat", "saltat",
        "in scatola", "scolat", "affumicat",
        "risotto", "lasagn", "cannellon", "minestron", "ribollita", "zuppa", "vellutata",
        "pasta al ", "pasta all", "pasta alla ", "pasta con ", "pasta e ",
        "carbonara", "amatriciana", "cacio e pepe", "gricia", "pasticciat",
        "pizza", "calzone", "focaccia", "piadina", "sushi", "nigiri", "uramaki", "poke",
        "tramezzino", "toast", "panino", "bruschetta", "cotoletta", "parmigiana", "caponata",
        "pure di", "porridge",
    )

    private val GRAIN_KEYWORDS = listOf(
        "pasta", "spaghetti", "penne", "fusilli", "rigatoni", "farfalle", "tagliatelle",
        "riso", "farro", "orzo", "quinoa", "cous cous", "couscous", "miglio", "bulgur",
        "grano saraceno", "amaranto", "gnocchi", "polenta", "semola",
    )

    private val LEGUME_KEYWORDS = listOf(
        "ceci", "fagioli", "lenticchie", "piselli", "fave", "edamame",
    )

    /**
     * Restituisce:
     * - `true` se la voce è chiaramente cotta / pronta al consumo (va moltiplicata per `pesoG`);
     * - `false` se è chiaramente cruda / secca (va moltiplicata per `pesoCrudoG`);
     * - `null` se non è determinabile con sicurezza (fallback sicuro a `pesoCrudoG`).
     */
    fun isEntryCooked(entry: NormalizedFoodEntry): Boolean? {
        val norm = normalize(entry.nome)
        // Dai priorità ai marcatori espliciti (es. "(cruda)" / "(cotta)") rispetto alle parole ingrediente (es. "semola").
        if (EXPLICIT_RAW_MARKERS.any { norm.contains(it) }) return false
        if (COOKED_MARKERS.any { norm.contains(it) }) return true
        if (DRY_FORM_MARKERS.any { norm.contains(it) }) return false

        // Fallback sulla densità di CHO per cereali e legumi non etichettati in tabelle personalizzate.
        if (GRAIN_KEYWORDS.any { norm.contains(it) }) {
            return when {
                entry.choPer100g >= 55.0 -> false
                entry.choPer100g in 10.0..42.0 -> true
                else -> null
            }
        }
        if (LEGUME_KEYWORDS.any { norm.contains(it) }) {
            return when {
                entry.choPer100g >= 40.0 -> false
                entry.choPer100g in 6.0..28.0 -> true
                else -> null
            }
        }
        return null
    }

    /** Seleziona il peso coerente con la base nutrizionale (cotto vs crudo) della voce abbinata. */
    fun weightForEntry(estimate: WeightEstimate, entry: NormalizedFoodEntry?): Double {
        if (entry == null) return estimate.pesoCrudoG
        return if (isEntryCooked(entry) == true) estimate.pesoG else estimate.pesoCrudoG
    }

    private fun normalize(raw: String): String {
        val nfd = Normalizer.normalize(raw.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return COMBINING_DIACRITICS_REGEX.replace(nfd, "")
    }
}
