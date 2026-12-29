package com.ugocalc.app.domain.usecase

import com.ugocalc.app.data.local.data.StarterFoodDatabase
import com.ugocalc.app.data.local.data.StarterFoodDatabase.ItalianFoodCategory
import java.text.Normalizer
import java.util.Locale

/**
 * Tassonomia culinaria italiana e regole semantiche usate per:
 * 1. Espandere nomi specifici di formati, tagli, sinonimi o marche (es. "sedanini", "maccheroni",
 *    "croissant", "olio EVO", "salsa di pomodoro") nei termini canonici delle tabelle CREA/utente,
 *    così che il filtro candidati di Passaggio 3 e la ricerca manuale non escludano mai la voce
 *    corretta prima ancora di interpellare il modello.
 * 2. Dedurre se il peso stimato dalla visione è espresso a crudo/secco (`RAW`) o cotto/pronto
 *    (`COOKED_OR_READY`), evitando errori 2–3× di carboidrati.
 * 3. Bloccare abbinamenti palesemente incompatibili per pura assonanza ortografica tra categorie
 *    diverse (es. "Sedanini" ≠ "Sedano", "Maccheroni" ≠ "Mascarpone", "Penne" ≠ "Panna").
 */
object ItalianFoodTaxonomy {

    enum class WeightBasis(val wireValue: String) {
        RAW("crudo"),
        COOKED_OR_READY("cotto_o_pronto"),
    }

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")

    private val SEMOLA_PASTA_SHAPES = setOf(
        "pasta", "spaghetti", "spaghettoni", "spaghettini", "penne", "pennette", "pennoni",
        "rigatoni", "mezzi rigatoni", "mezze maniche", "tortiglioni", "sedanini", "sedani",
        "maccheroni", "maccheroncini", "fusilli", "fusilloni", "farfalle", "farfalline",
        "linguine", "bucatini", "vermicelli", "caserecce", "orecchiette", "trofie",
        "paccheri", "calamarata", "ditalini", "ditaloni", "conchiglie", "conchiglioni",
        "pipe", "pipette", "ziti", "eliche", "cavatappi", "cellentani", "strozzapreti",
        "pici", "tonnarelli", "malloreddus", "gnocchetti", "mafaldine", "reginette",
        "gramigna", "anelletti", "stelline", "risoni", "pastina", "bavette", "trenette",
        "lumache", "lumaconi", "radiatori", "campanelle", "gigli", "maltagliati",
        "garganelli", "scialatielli", "busiate", "cavati", "cavatelli", "pizzoccheri",
    )

    private val EGG_PASTA_SHAPES = setOf(
        "tagliatelle", "pappardelle", "fettuccine", "tagliolini", "tajarin", "lasagnette",
    )

    private val FILLED_PASTA_SHAPES = setOf(
        "tortellini", "tortelloni", "ravioli", "agnolotti", "cappelletti", "pansoti",
        "mezzelune", "fagottini", "cappellacci", "culurgiones",
    )

    private val ALL_DRY_GRAIN_WORDS = SEMOLA_PASTA_SHAPES + EGG_PASTA_SHAPES + setOf(
        "riso", "farro", "orzo", "quinoa", "couscous", "cous cous", "miglio", "bulgur",
        "grano saraceno", "amaranto", "semolino",
    )

    private val EXPLICIT_COOKED_QUALIFIERS = listOf(
        "cotta", "cotto", "cotte", "cotti",
        "bollit", "lessat", "lesso", "lessa", "lessi", "lesse",
        "in scatola", "scolat", "al forno", "pasticciat",
        "risotto", "lasagn", "cannellon", "gnocchi", "gnocco",
        "tortellini", "tortelloni", "ravioli", "agnolotti", "cappelletti",
        "minestron", "ribollita", "zuppa", "vellutata", "polenta", "porridge",
        "noodles", "ramen", "insalata di riso", "insalata di farro",
        "pasta e fagioli", "pasta e ceci", "pasta e lenticchie", "pasta e patate",
        "pasta sfoglia", "pasta brisee",
    )

    private val EXPLICIT_RAW_QUALIFIERS = listOf(
        "cruda", "crudo", "crude", "crudi",
        "secca", "secco", "secche", "secchi",
        "a crudo",
    )

    private data class SauceAlias(
        val triggerTokens: List<String>,
        val pastaDishAlias: String,
        val sauceAlias: String,
    )

    private val PASTA_SAUCE_ALIASES = listOf(
        SauceAlias(listOf("pomodoro"), "pasta al pomodoro e basilico", "sugo al pomodoro semplice"),
        SauceAlias(listOf("amatriciana"), "pasta all'amatriciana", "sugo all'amatriciana"),
        SauceAlias(listOf("carbonara"), "pasta alla carbonara", "pasta alla carbonara"),
        SauceAlias(listOf("cacio", "pepe"), "pasta cacio e pepe", "pasta cacio e pepe"),
        SauceAlias(listOf("gricia"), "pasta alla gricia", "pasta alla gricia"),
        SauceAlias(listOf("ragu"), "pasta al ragu alla bolognese", "ragu alla bolognese"),
        SauceAlias(listOf("bolognese"), "pasta al ragu alla bolognese", "ragu alla bolognese"),
        SauceAlias(listOf("pesto"), "pasta al pesto alla genovese", "pesto alla genovese"),
        SauceAlias(listOf("arrabbiata"), "pasta all'arrabbiata", "sugo all'arrabbiata"),
        SauceAlias(listOf("puttanesca"), "pasta alla puttanesca", "sugo alla puttanesca"),
        SauceAlias(listOf("norma"), "pasta alla norma", "pasta alla norma"),
        SauceAlias(listOf("vongole"), "pasta alle vongole", "vongole veraci (cotte)"),
        SauceAlias(listOf("scoglio"), "pasta allo scoglio", "pasta allo scoglio"),
        SauceAlias(listOf("tonno"), "pasta al tonno", "tonno sott'olio sgocciolato"),
        SauceAlias(listOf("salmone"), "pasta al salmone e panna", "salmone fresco (cotto)"),
        SauceAlias(listOf("boscaiola"), "pasta alla boscaiola", "sugo ai funghi porcini"),
        SauceAlias(listOf("burro", "salvia"), "pasta burro e salvia", "burro"),
        SauceAlias(listOf("aglio", "olio"), "pasta aglio olio e peperoncino", "olio extravergine d'oliva"),
        SauceAlias(listOf("pancetta"), "pasta all'amatriciana", "pancetta"),
        SauceAlias(listOf("guanciale"), "pasta all'amatriciana", "guanciale stagionato"),
    )

    private data class PhraseAliasRule(
        val triggers: List<String>,
        val aliases: List<String>,
    )

    private val GENERAL_ALIAS_RULES: List<PhraseAliasRule> = listOf(
        // Salse e condimenti
        PhraseAliasRule(
            triggers = listOf("salsa di pomodoro", "sugo di pomodoro", "sugo rosso", "pomarola", "sugo semplice", "sugo pomodoro"),
            aliases = listOf("sugo al pomodoro semplice", "passata di pomodoro"),
        ),
        PhraseAliasRule(
            triggers = listOf("sugo con pancetta", "sugo pancetta", "sugo guanciale", "sugo amatriciana", "amatriciana"),
            aliases = listOf("sugo all'amatriciana", "sugo al pomodoro semplice"),
        ),
        PhraseAliasRule(
            triggers = listOf("sugo di carne", "sugo ragu", "sugo alla bolognese", "ragu"),
            aliases = listOf("ragu alla bolognese"),
        ),
        PhraseAliasRule(
            triggers = listOf("olio evo", "olio d oliva", "olio di oliva", "olio extravergine", "olio d'oliva"),
            aliases = listOf("olio extravergine d'oliva"),
        ),
        PhraseAliasRule(
            triggers = listOf("parmigiano", "grana", "formaggio grattugiato"),
            aliases = listOf("parmigiano reggiano o grana padano"),
        ),
        PhraseAliasRule(
            triggers = listOf("pecorino"),
            aliases = listOf("pecorino romano dop", "pecorino toscano o sardo"),
        ),

        // Pane, forno, colazione
        PhraseAliasRule(
            triggers = listOf("croissant", "brioche", "cornetto"),
            aliases = listOf("cornetto o brioche vuota", "cornetto alla crema o cioccolato"),
        ),
        PhraseAliasRule(
            triggers = listOf("pane casereccio", "pagnotta", "filoncino", "sfilatino", "pane bianco", "fetta di pane", "fette di pane", "panino"),
            aliases = listOf("pane comune (tipo 0)", "pane bianco tipo 00", "pane pugliese (di semola)"),
        ),
        PhraseAliasRule(
            triggers = listOf("pancarre", "pan bauletto", "pane in cassetta", "pane a fette"),
            aliases = listOf("pane in cassetta (pancarre)", "pan bauletto integrale"),
        ),
        PhraseAliasRule(
            triggers = listOf("wasa", "fette croccanti"),
            aliases = listOf("fette croccanti di segale (tipo wasa)"),
        ),
        PhraseAliasRule(
            triggers = listOf("nutella", "crema di nocciole", "crema nocciole"),
            aliases = listOf("crema spalmabile alle nocciole e cacao"),
        ),
        PhraseAliasRule(
            triggers = listOf("philadelphia", "formaggio spalmabile"),
            aliases = listOf("formaggio fresco spalmabile"),
        ),

        // Carni, pesce, salumi
        PhraseAliasRule(
            triggers = listOf("bistecca", "costata", "fiorentina", "entrecote", "tagliata"),
            aliases = listOf("bistecca di manzo (costata, cotta)", "tagliata di manzo (cotta)", "controfiletto di manzo (cotto)"),
        ),
        PhraseAliasRule(
            triggers = listOf("pollo alla griglia", "pollo alla piastra", "pollo ai ferri", "petto di pollo"),
            aliases = listOf("petto di pollo (cotto)", "petto di pollo (crudo)"),
        ),
        PhraseAliasRule(
            triggers = listOf("fesa di tacchino", "petto di tacchino", "tacchino"),
            aliases = listOf("petto di tacchino (cotto)", "fesa di tacchino alla piastra", "fesa di tacchino arrosto (affettato)"),
        ),
        PhraseAliasRule(
            triggers = listOf("svizzera", "burger", "hamburger"),
            aliases = listOf("hamburger di manzo", "panino con hamburger (fast food)"),
        ),
        PhraseAliasRule(
            triggers = listOf("gamberetti", "gamberoni", "mazzancolle", "gamberi"),
            aliases = listOf("gamberi o mazzancolle (cotti)"),
        ),
        PhraseAliasRule(
            triggers = listOf("spigola", "branzino"),
            aliases = listOf("branzino o spigola (cotto)"),
        ),
        PhraseAliasRule(
            triggers = listOf("nasello", "merluzzo"),
            aliases = listOf("merluzzo o nasello (cotto)"),
        ),
        PhraseAliasRule(
            triggers = listOf("acciughe", "alici"),
            aliases = listOf("alici o acciughe fresche", "acciughe sott'olio sgocciolate"),
        ),
        PhraseAliasRule(
            triggers = listOf("totani", "calamari"),
            aliases = listOf("calamari o totani (cotti)"),
        ),

        // Formaggi e latticini
        PhraseAliasRule(
            triggers = listOf("fior di latte", "bocconcini", "mozzarella"),
            aliases = listOf("mozzarella vaccina (fior di latte)", "mozzarella di bufala"),
        ),
        PhraseAliasRule(
            triggers = listOf("crescenza", "stracchino"),
            aliases = listOf("stracchino o crescenza"),
        ),

        // Verdure, patate, frutta
        PhraseAliasRule(
            triggers = listOf("insalata mista", "insalata verde", "misticanza", "lattuga"),
            aliases = listOf("lattuga o insalata verde"),
        ),
        PhraseAliasRule(
            triggers = listOf("patate lesse", "patate al vapore", "patate bollite"),
            aliases = listOf("patate bollite", "patate lesse con buccia"),
        ),
        PhraseAliasRule(
            triggers = listOf("patatine fritte", "french fries", "patatine"),
            aliases = listOf("patate fritte", "patatine in busta"),
        ),
        PhraseAliasRule(
            triggers = listOf("datterini", "ciliegini", "pomodorini"),
            aliases = listOf("pomodorini ciliegino o datterino"),
        ),
        PhraseAliasRule(
            triggers = listOf("batata", "batate", "patata americana", "patate dolci"),
            aliases = listOf("patate dolci (batate, cotte)"),
        ),
        PhraseAliasRule(
            triggers = listOf("cocomero", "anguria"),
            aliases = listOf("anguria (cocomero)"),
        ),
        PhraseAliasRule(
            triggers = listOf("uvetta", "uva passa"),
            aliases = listOf("uva passa (uvetta sultanina)"),
        ),
        PhraseAliasRule(
            triggers = listOf("nettarina", "pesca noce"),
            aliases = listOf("pesca noce (nettarina)"),
        ),

        // Bevande
        PhraseAliasRule(
            triggers = listOf("coca cola", "pepsi", "cola"),
            aliases = listOf("bibita gassata tipo cola", "bibita zero zuccheri (tipo cola zero)"),
        ),
        PhraseAliasRule(
            triggers = listOf("espresso", "caffe"),
            aliases = listOf("caffe espresso amaro", "caffe espresso zuccherato"),
        ),
        PhraseAliasRule(
            triggers = listOf("latte di soia"),
            aliases = listOf("bevanda vegetale di soia (senza zucchero)"),
        ),
        PhraseAliasRule(
            triggers = listOf("latte di avena", "latte d avena"),
            aliases = listOf("bevanda vegetale di avena"),
        ),
        PhraseAliasRule(
            triggers = listOf("latte di mandorla", "latte di mandorle"),
            aliases = listOf("bevanda vegetale di mandorla (senza zucchero)"),
        ),
        PhraseAliasRule(
            triggers = listOf("latte di riso"),
            aliases = listOf("bevanda vegetale di riso"),
        ),
    )

    /**
     * Restituisce una lista di alias canonici italiani (in ordine di priorità semantica) per
     * [foodName]. Vuota se non servono espansioni oltre al nome letterale.
     */
    fun expandSemanticAliases(foodName: String): List<String> {
        val norm = normalize(foodName)
        if (norm.isEmpty()) return emptyList()
        val aliases = LinkedHashSet<String>()

        // 1. Pasta ripiena (tortellini, ravioli, agnolotti…)
        if (containsAnyWholePhrase(norm, FILLED_PASTA_SHAPES)) {
            aliases += "pasta fresca ripiena (tortellini/ravioli, cotta)"
            if (norm.contains("brodo")) aliases += "tortellini in brodo"
            if (norm.contains("burro") || norm.contains("salvia")) aliases += "ravioli burro e salvia"
        }

        // 2. Formati di pasta secca/all'uovo/speciale (sedanini, maccheroni, penne, rigatoni, ecc.)
        val isEggShape = containsAnyWholePhrase(norm, EGG_PASTA_SHAPES)
        val isSemolaShape = containsAnyWholePhrase(norm, SEMOLA_PASTA_SHAPES)
        val isSfogliaOrBrisee = norm.contains("pasta sfoglia") || norm.contains("pasta brisee")
        if ((isSemolaShape || isEggShape) && !isSfogliaOrBrisee) {
            val preferCooked = EXPLICIT_COOKED_QUALIFIERS.any { norm.contains(it) } &&
                EXPLICIT_RAW_QUALIFIERS.none { norm.contains(it) }

            fun addPair(rawName: String, cookedName: String) {
                if (preferCooked) {
                    aliases += cookedName
                    aliases += rawName
                } else {
                    aliases += rawName
                    aliases += cookedName
                }
            }

            when {
                norm.contains("senza glutine") || norm.contains("gluten free") ->
                    addPair("pasta senza glutine di mais e riso (cruda)", "pasta senza glutine di mais e riso (cotta)")
                norm.contains("lenticchi") ->
                    addPair("pasta di lenticchie rosse (cruda)", "pasta di lenticchie rosse (cotta)")
                norm.contains("ceci") && !norm.contains("pasta e ceci") ->
                    addPair("pasta di ceci (cruda)", "pasta di ceci (cotta)")
                norm.contains("farro") ->
                    addPair("pasta di farro (cruda)", "pasta di farro (cotta)")
                norm.contains("grano saraceno") ->
                    aliases += "pasta di grano saraceno (cotta)"
                norm.contains("proteic") ->
                    aliases += "pasta proteica (cotta)"
                norm.contains("integral") ->
                    addPair("pasta integrale (cruda)", "pasta integrale (cotta)")
                norm.contains("uovo") || isEggShape -> {
                    addPair("pasta all'uovo (cruda)", "pasta all'uovo (cotta)")
                    addPair("pasta di semola (cruda)", "pasta di semola (cotta)")
                }
                else ->
                    addPair("pasta di semola (cruda)", "pasta di semola (cotta)")
            }

            // Se il nome della pasta include anche un condimento (es. "sedanini al pomodoro",
            // "maccheroni all'amatriciana"), aggiungi anche il piatto pronto corrispondente tra i
            // candidati così il modello può sceglierlo se appropriato.
            for (sauce in PASTA_SAUCE_ALIASES) {
                if (sauce.triggerTokens.all { containsWholeWord(norm, it) }) {
                    aliases += sauce.pastaDishAlias
                }
            }
        }

        // 3. Riso (varietà e sinonimi)
        if (containsWholeWord(norm, "riso") && !norm.contains("insalata di riso") && !norm.contains("gallette") && !norm.contains("farina") && !norm.contains("latte") && !norm.contains("bevanda") && !norm.contains("noodles") && !norm.contains("soffiato")) {
            when {
                norm.contains("basmati") -> {
                    aliases += "riso basmati (crudo)"
                    aliases += "riso basmati (cotto)"
                }
                norm.contains("venere") || norm.contains("nero") -> {
                    aliases += "riso venere nero (crudo)"
                    aliases += "riso venere nero (cotto)"
                }
                norm.contains("rosso") -> {
                    aliases += "riso rosso integrale (crudo)"
                    aliases += "riso rosso integrale (cotto)"
                }
                norm.contains("parboiled") -> {
                    aliases += "riso parboiled (crudo)"
                    aliases += "riso parboiled (cotto)"
                }
                norm.contains("carnaroli") || norm.contains("arborio") -> {
                    aliases += "riso carnaroli o arborio (crudo)"
                    aliases += "riso carnaroli o arborio (cotto)"
                }
                norm.contains("integral") -> {
                    aliases += "riso integrale (crudo)"
                    aliases += "riso integrale (cotto)"
                }
                else -> {
                    aliases += "riso brillato (crudo)"
                    aliases += "riso brillato (cotto)"
                }
            }
        }

        // 4. Regole generali (salse, oli, forno, carni, pesce, formaggi, verdure, frutta, bevande)
        for (rule in GENERAL_ALIAS_RULES) {
            if (rule.triggers.any { containsWholePhrase(norm, it) }) {
                aliases += rule.aliases
            }
        }

        return aliases.toList()
    }

    /**
     * Deduce la base peso attesa per un alimento riconosciuto dalla visione (V1/V2):
     * - `RAW` per pasta, riso e cereali secchi non qualificati esplicitamente come cotti/piatti pronti;
     * - `COOKED_OR_READY` per carni, pesci, verdure, salse, pane, frutta e piatti pronti.
     */
    fun inferWeightBasis(foodName: String): WeightBasis {
        val norm = normalize(foodName)
        if (norm.isEmpty()) return WeightBasis.COOKED_OR_READY

        if (EXPLICIT_RAW_QUALIFIERS.any { containsWholePhrase(norm, it) }) {
            return WeightBasis.RAW
        }
        if (EXPLICIT_COOKED_QUALIFIERS.any { norm.contains(it) }) {
            return WeightBasis.COOKED_OR_READY
        }

        // Evita che condimenti/salse o bevande con parole come "riso" vengano marcati crudi.
        if (norm.contains("latte") || norm.contains("bevanda") || norm.contains("gallette") ||
            norm.contains("sugo") || norm.contains("salsa") || norm.contains("passata") ||
            norm.contains("olio") || norm.contains("soffiato")
        ) {
            return WeightBasis.COOKED_OR_READY
        }

        if (containsAnyWholePhrase(norm, ALL_DRY_GRAIN_WORDS)) {
            return WeightBasis.RAW
        }

        return WeightBasis.COOKED_OR_READY
    }

    /**
     * Categorie CREA compatibili con [foodName] (inclusi gli alias semantici), usate per dare priorità
     * ai candidati nella stessa famiglia alimentare durante la selezione per tabelle grandi.
     */
    fun relevantCategories(foodName: String): Set<ItalianFoodCategory> {
        val categories = LinkedHashSet<ItalianFoodCategory>()
        StarterFoodDatabase.categoryForFoodName(foodName)?.let { categories += it }
        for (alias in expandSemanticAliases(foodName)) {
            StarterFoodDatabase.categoryForFoodName(alias)?.let { categories += it }
        }
        if (ItalianFoodCategory.PASTA_CEREALI in categories) {
            categories += ItalianFoodCategory.PRIMI_PIATTI
        } else if (ItalianFoodCategory.PRIMI_PIATTI in categories) {
            categories += ItalianFoodCategory.PASTA_CEREALI
        }
        return categories
    }

    /**
     * Restituisce `true` quando [foodName] e [entryName] appartengono con certezza a categorie
     * alimentari mutualmente esclusive (es. pasta "Sedanini" vs verdura "Sedano", pasta "Maccheroni"
     * vs latticino "Mascarpone", pasta "Penne" vs condimento "Panna"). Usato per impedire falsi
     * abbinamenti per pura somiglianza ortografica.
     */
    fun isIncompatibleCategoryPair(foodName: String, entryName: String): Boolean {
        val foodCat = primaryCategory(foodName) ?: return false
        val entryCat = StarterFoodDatabase.categoryForFoodName(entryName) ?: return false
        if (foodCat == entryCat) return false

        return when (foodCat) {
            ItalianFoodCategory.PASTA_CEREALI -> entryCat in setOf(
                ItalianFoodCategory.VERDURE,
                ItalianFoodCategory.FRUTTA_SEMI,
                ItalianFoodCategory.CARNI,
                ItalianFoodCategory.SALUMI,
                ItalianFoodCategory.PESCE,
                ItalianFoodCategory.UOVA_LATTICINI,
                ItalianFoodCategory.BEVANDE,
                ItalianFoodCategory.CONDIMENTI,
                ItalianFoodCategory.PATATE_RUSTICI,
            )
            ItalianFoodCategory.VERDURE -> entryCat in setOf(
                ItalianFoodCategory.PASTA_CEREALI,
                ItalianFoodCategory.CARNI,
                ItalianFoodCategory.SALUMI,
                ItalianFoodCategory.PESCE,
                ItalianFoodCategory.UOVA_LATTICINI,
                ItalianFoodCategory.DOLCI,
                ItalianFoodCategory.BEVANDE,
            )
            ItalianFoodCategory.FRUTTA_SEMI -> entryCat in setOf(
                ItalianFoodCategory.PASTA_CEREALI,
                ItalianFoodCategory.CARNI,
                ItalianFoodCategory.SALUMI,
                ItalianFoodCategory.PESCE,
                ItalianFoodCategory.PANE_PIZZA,
            )
            ItalianFoodCategory.CARNI,
            ItalianFoodCategory.SALUMI,
            ItalianFoodCategory.PESCE -> entryCat in setOf(
                ItalianFoodCategory.PASTA_CEREALI,
                ItalianFoodCategory.FRUTTA_SEMI,
                ItalianFoodCategory.VERDURE,
                ItalianFoodCategory.DOLCI,
                ItalianFoodCategory.BEVANDE,
            )
            ItalianFoodCategory.UOVA_LATTICINI -> entryCat in setOf(
                ItalianFoodCategory.PASTA_CEREALI,
                ItalianFoodCategory.VERDURE,
                ItalianFoodCategory.CARNI,
                ItalianFoodCategory.SALUMI,
                ItalianFoodCategory.PESCE,
            )
            else -> false
        }
    }

    private fun primaryCategory(foodName: String): ItalianFoodCategory? {
        StarterFoodDatabase.categoryForFoodName(foodName)?.let { return it }
        return expandSemanticAliases(foodName)
            .firstNotNullOfOrNull { StarterFoodDatabase.categoryForFoodName(it) }
    }

    internal fun normalize(value: String): String {
        val nfd = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        val stripped = DIACRITICS_REGEX.replace(nfd, "")
        return NON_ALNUM_REGEX.replace(stripped, " ").trim()
    }

    private fun containsWholeWord(normalizedText: String, word: String): Boolean {
        val normWord = normalize(word)
        if (normWord.isEmpty()) return false
        return (" $normalizedText ").contains(" $normWord ")
    }

    private fun containsWholePhrase(normalizedText: String, phrase: String): Boolean {
        val normPhrase = normalize(phrase)
        if (normPhrase.isEmpty()) return false
        return (" $normalizedText ").contains(" $normPhrase ")
    }

    private fun containsAnyWholePhrase(normalizedText: String, phrases: Collection<String>): Boolean =
        phrases.any { containsWholePhrase(normalizedText, it) }
}
