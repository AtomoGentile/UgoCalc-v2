package com.ugocalc.app.domain.inference.m3

import com.ugocalc.app.domain.inference.m2.StrategyRouter

/**
 * Tabelle fisiche locali usate da M3 (piano V2 §2, §5): densità (g/cm³), pesi unitari di
 * riferimento (g/pezzo) e capacità dei contenitori (ml).
 */
open class PhysicalData(
    customDensities: List<PhysicalValue> = emptyList(),
    customUnitWeights: List<PhysicalValue> = emptyList(),
) {

    /** Diametro di riferimento di un piatto piano, usato quando manca un'ancora di piatto (§9). */
    companion object {
        const val DEFAULT_PLATE_DIAMETER_CM: Double = 27.0
        val INSTANCE = PhysicalData()
    }

    /** Densità (g/cm³) per gli alimenti a stima geometrica. Fonte primaria: CREA/INRAN. */
    private val densities: List<Entry> = listOf(
        // Cereali e derivati — densità BULK (apparente): misurata su cumulo cotto, spazi d'aria già inclusi.
        // NON moltiplicare per "riempimento" in M3, altrimenti si conta la porosità due volte.
        entry(0.68, "pasta lunga cotta (CREA)", isBulk = true,
            "spaghetti", "spaghettoni", "spaghettini", "linguine", "tagliatelle", "pappardelle",
            "fettuccine", "tagliolini", "bucatini", "vermicelli", "pici", "tonnarelli", "mafaldine", "reginette"),
        entry(0.46, "pasta corta bucata cotta (CREA)", isBulk = true,
            "penne", "pennoni", "rigatoni", "mezzi rigatoni", "maccheroni", "mezze maniche",
            "tortiglioni", "paccheri", "calamarata", "pipe", "ziti"),
        entry(0.52, "pasta corta cotta (CREA)", isBulk = true,
            "pasta", "sedanini", "sedani", "pennette", "maccheroncini", "fusilli", "fusilloni",
            "farfalle", "caserecce", "orecchiette", "trofie", "ditalini", "ditaloni", "conchiglie",
            "conchiglioni", "pipette", "eliche", "cavatappi", "cellentani", "strozzapreti",
            "malloreddus", "gnocchetti", "gramigna", "anelletti", "stelline", "risoni", "pastina"),
        entry(0.82, "riso cotto (CREA)", isBulk = true, "riso", "risotto"),
        entry(0.88, "cereale cotto (CREA)", isBulk = true, "orzo", "farro", "couscous", "cous cous", "quinoa", "polenta"),
        entry(0.38, "cereali secchi (CREA)", isBulk = true, "cereali", "muesli", "corn flakes", "fiocchi"),
        entry(0.45, "pane (CREA)", "pane", "panino", "rosetta", "michetta", "baguette"),
        entry(0.48, "pizza/focaccia (CREA)", "pizza", "focaccia"),
        entry(0.48, "torta (CREA)", "torta", "crostata", "tiramisu"),

        // Vegetali
        entry(0.42, "patatine fritte (CREA)", isBulk = true, "patatine", "patate fritte", "chips", "fries"),
        entry(0.92, "patate (CREA)", "patate", "patata", "pure"),
        entry(0.85, "legumi (CREA)", "fagioli", "fagiolini", "ceci", "lenticchie", "piselli"),
        entry(0.22, "verdura a foglia (CREA)", "insalata", "spinaci", "verdura", "verdure"),
        entry(0.55, "verdura cotta (CREA)", "zucchine", "melanzane", "peperoni", "carote", "broccoli",
            "cavolfiore", "finocchi"),

        // Proteine e grassi
        entry(1.04, "carne cotta (CREA)", "carne", "bistecca", "fettina", "scaloppina", "cotoletta",
            "pollo", "petto", "tacchino", "maiale", "manzo", "vitello", "agnello", "arrosto",
            "prosciutto", "salame", "mortadella", "bresaola", "speck", "pancetta"),
        entry(1.02, "pesce (CREA)", "pesce", "filetto", "salmone", "tonno", "merluzzo", "orata",
            "branzino", "spigola", "gambero", "gamberi"),
        entry(1.06, "formaggio (CREA)", "formaggio", "mozzarella", "parmigiano", "grana", "pecorino",
            "stracchino", "ricotta"),
        entry(0.92, "olio (CREA)", "olio"),

        // Liquidi
        entry(1.00, "brodo/minestra", "minestra", "minestrone", "zuppa", "brodo"),
        entry(1.05, "crema/passato", "vellutata", "passato", "crema", "gazpacho"),
        entry(1.03, "latte/yogurt (CREA)", "latte", "yogurt"),
        entry(1.04, "succo (CREA)", "succo", "spremuta", "frullato", "smoothie", "centrifuga"),
        entry(1.00, "acqua/infusi", "acqua", "te", "tisana", "camomilla", "caffe"),
        entry(0.99, "bevanda alcolica", "vino", "birra", "spritz"),
    )

    /** Peso unitario di riferimento (g/pezzo) per gli alimenti contabili. */
    private val unitWeights: List<Entry> = listOf(
        entry(150.0, "mela media", "mela", "mele"),
        entry(160.0, "pera media", "pera", "pere"),
        entry(120.0, "banana media", "banana", "banane"),
        entry(200.0, "arancia media", "arancia", "arance"),
        entry(80.0, "mandarino", "mandarino", "mandarini", "clementina"),
        entry(90.0, "kiwi", "kiwi"),
        entry(150.0, "pesca media", "pesca", "pesche"),
        entry(45.0, "albicocca", "albicocca", "albicocche"),
        entry(50.0, "prugna/susina", "prugna", "prugne", "susina", "fico", "fichi"),
        entry(55.0, "uovo medio", "uovo", "uova"),
        entry(150.0, "patata media", "patata", "patate"),
        entry(30.0, "fetta di pane", "fetta di pane", "fette di pane"),
        entry(60.0, "panino", "panino", "panini", "rosetta", "michetta"),
        entry(130.0, "fetta di pizza", "fetta di pizza", "trancio di pizza", "fette di pizza"),
        entry(55.0, "cornetto/brioche", "cornetto", "cornetti", "croissant", "brioche"),
        entry(100.0, "piadina", "piadina", "piadine"),
        entry(110.0, "hamburger", "hamburger", "burger"),
        entry(35.0, "polpetta", "polpetta", "polpette"),
        entry(8.0, "biscotto", "biscotto", "biscotti", "fetta biscottata"),
        entry(5.0, "cracker", "cracker"),
        entry(6.0, "grissino", "grissino", "grissini", "tarallo", "taralli"),
        entry(4.0, "oliva", "oliva", "olive"),
        entry(6.0, "noce", "noce", "noci"),
        entry(1.2, "mandorla", "mandorla", "mandorle"),
        entry(1.0, "nocciola", "nocciola", "nocciole"),
        entry(15.0, "pomodorino", "pomodorino", "pomodorini"),
        entry(3.0, "crostino", "crostino", "crostini"),
        entry(18.0, "raviolo/tortellino", "raviolo", "ravioli", "tortellino", "tortellini"),
        entry(10.0, "gnocco", "gnocco", "gnocchi"),
        entry(40.0, "wurstel", "wurstel"),
        entry(90.0, "salsiccia", "salsiccia", "salsicce"),
    )

    /** Capacità di riferimento (ml) dei contenitori riconoscibili. */
    private val capacities: List<Entry> = listOf(
        entry(60.0, "tazzina", "tazzina"),
        entry(150.0, "calice", "calice"),
        entry(200.0, "bicchiere", "bicchiere"),
        entry(250.0, "tazza", "tazza"),
        entry(300.0, "mug", "mug"),
        entry(350.0, "ciotola", "ciotola"),
        entry(500.0, "scodella", "scodella", "boccale"),
    )

    /**
     * Resa di cottura: peso_cotto / peso_crudo. Fonte: CREA/INRAN, tabelle di conversione.
     * Per alimenti che non cambiano peso con la cottura (frutta fresca, pane, formaggi, latticini,
     * uova, condimenti) o piatti già pronti (risotto, arrosto, cotoletta), resa = 1.0 (default).
     */
    private val cookingYields: List<Entry> = listOf(
        // Cereali (cottura per assorbimento acqua: resa > 1)
        entry(2.2, "pasta lunga secca → cotta (CREA)",
            "spaghetti", "spaghettoni", "spaghettini", "linguine", "tagliatelle", "pappardelle",
            "fettuccine", "tagliolini", "bucatini", "vermicelli", "pici", "tonnarelli", "mafaldine", "reginette"),
        entry(2.1, "pasta corta secca → cotta (CREA)",
            "penne", "pennette", "pennoni", "rigatoni", "mezzi rigatoni", "maccheroni", "maccheroncini",
            "sedanini", "sedani", "tortiglioni", "mezze maniche", "fusilli", "fusilloni", "farfalle",
            "caserecce", "orecchiette", "trofie", "paccheri", "calamarata", "ditalini", "ditaloni",
            "conchiglie", "conchiglioni", "pipe", "pipette", "ziti", "eliche", "cavatappi", "cellentani",
            "strozzapreti", "malloreddus", "gnocchetti", "gramigna", "anelletti", "stelline", "risoni",
            "pastina", "pasta"),
        entry(2.7, "riso secco → cotto (CREA)", "riso"),
        entry(2.5, "orzo/farro/quinoa secchi → cotti (CREA)", "orzo", "farro", "quinoa", "couscous", "cous cous", "grano saraceno"),
        entry(2.2, "legumi secchi → cotti (CREA)", "fagioli", "ceci", "lenticchie", "piselli secchi"),
        // Proteine (perdita acqua in cottura: resa < 1)
        entry(0.75, "carne cruda → cotta (CREA)", "carne", "bistecca", "fettina", "scaloppina",
            "pollo", "petto", "tacchino", "maiale", "manzo", "vitello", "agnello"),
        entry(0.78, "pesce crudo → cotto (CREA)", "pesce", "filetto", "salmone", "tonno", "merluzzo", "orata",
            "branzino", "spigola"),
        entry(0.85, "verdura cruda → cotta (CREA)", "zucchine", "melanzane", "peperoni", "carote", "broccoli",
            "spinaci", "cavolfiore", "finocchi"),
    )

    private val dynamicDensities: List<Entry> = customDensities.map { custom ->
        val staticHit = firstTableMatch(StrategyRouter.normalize(custom.fonte), densities)
        val effectiveIsBulk = custom.isBulkDensity || (staticHit?.isBulk == true)
        Entry(custom.valore, custom.fonte, effectiveIsBulk, listOf(custom.fonte))
    }

    private val dynamicUnitWeights: List<Entry> = customUnitWeights.map { custom ->
        Entry(custom.valore, custom.fonte, isBulk = false, listOf(custom.fonte))
    }

    private val defaultDensity = PhysicalValue(0.90, "densità generica", isDefault = true)
    private val defaultUnitWeight = PhysicalValue(50.0, "peso unitario generico", isDefault = true)
    private val defaultCapacity = PhysicalValue(250.0, "capacità generica", isDefault = true)
    // resa = 1.0: frutta fresca, pane, formaggi, uova, condimenti, ecc. non cambiano peso rilevante
    private val defaultYield = PhysicalValue(1.0, "resa unitaria (nessuna cottura)", isDefault = true)

    fun density(nome: String): PhysicalValue = resolve(nome, densities, defaultDensity)
    fun unitWeight(nome: String): PhysicalValue = resolve(nome, unitWeights, defaultUnitWeight)
    fun capacity(contenitore: String): PhysicalValue = resolve(contenitore, capacities, defaultCapacity)
    fun cookingYield(nome: String): PhysicalValue = resolve(nome, cookingYields, defaultYield)

    private fun resolve(nome: String, table: List<Entry>, default: PhysicalValue): PhysicalValue {
        val normalizzato = StrategyRouter.normalize(nome)

        // Priorità 1: Valori dinamici appresi dall'utente per questo specifico alimento
        val dynamicTable = when {
            table === densities -> dynamicDensities
            table === unitWeights -> dynamicUnitWeights
            else -> emptyList()
        }
        if (dynamicTable.isNotEmpty()) {
            val exactHit = dynamicTable.firstOrNull { e ->
                e.keywords.any { StrategyRouter.normalize(it) == normalizzato }
            }
            val dynamicHit = exactHit ?: firstTableMatch(normalizzato, dynamicTable)
            if (dynamicHit != null) {
                return PhysicalValue(
                    dynamicHit.value,
                    dynamicHit.label,
                    isDefault = false,
                    isBulkDensity = dynamicHit.isBulk,
                )
            }
        }

        // Priorità 2: Tabelle statiche (CREA/INRAN)
        val hit = firstTableMatch(normalizzato, table)
        return hit?.let { PhysicalValue(it.value, it.label, isDefault = false, isBulkDensity = it.isBulk) } ?: default
    }

    private fun firstTableMatch(nomeNormalizzato: String, table: List<Entry>): Entry? =
        table.firstOrNull { e -> e.keywords.any { matchesWholeWord(nomeNormalizzato, it) } }

    private fun matchesWholeWord(nomeNormalizzato: String, keyword: String): Boolean {
        val kw = StrategyRouter.normalize(keyword)
        if (kw.isEmpty()) return false
        return Regex("\\b" + Regex.escape(kw) + "\\b").containsMatchIn(nomeNormalizzato)
    }

    private fun entry(value: Double, label: String, vararg keywords: String) =
        Entry(value = value, label = label, isBulk = false, keywords = keywords.toList())

    private fun entry(value: Double, label: String, isBulk: Boolean, vararg keywords: String) =
        Entry(value = value, label = label, isBulk = isBulk, keywords = keywords.toList())

    private data class Entry(val value: Double, val label: String, val isBulk: Boolean, val keywords: List<String>)
}

/** Un valore fisico risolto da una tabella, con la sua provenienza per la catena di calcolo. */
data class PhysicalValue(
    val valore: Double,
    val fonte: String,
    val isDefault: Boolean,
    /**
     * True quando la densità CREA è "apparente bulk" — misurata su un cumulo di cibo (pasta cotta,
     * riso cotto, cereali) includendo già gli spazi d'aria tra i pezzi. In quel caso il fattore
     * "riempimento" di M1 non va applicato: sarebbe un doppio-sconto sulla stessa porosità.
     */
    val isBulkDensity: Boolean = false,
)
