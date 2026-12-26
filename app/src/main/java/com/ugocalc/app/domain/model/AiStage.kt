package com.ugocalc.app.domain.model

/**
 * Passaggi della pipeline AI per i quali l'utente può scegliere modello ed effort in modo indipendente.
 * [supportsModelOverride] è false dove il modello è già scelto altrove (percezione: scelta per analisi;
 * normalizzazione: schermata dedicata).
 */
enum class AiStage(
    val label: String,
    val description: String,
    val supportsModelOverride: Boolean,
    /** Tetto di effort applicato quando l'utente non ha impostato un override (task meccanici). */
    val defaultEffortCap: AiEffort? = null,
) {
    PERCEPTION("Percezione foto (M1 / V1)", "Riconosce alimenti e quantità dalle foto", false),
    ARBITRATION("Arbitrato (M5)", "Rianalisi mirata degli alimenti dubbi", true),
    MATCHING("Matching tabelle (M6)", "Abbina gli alimenti alle voci delle tue tabelle", true, AiEffort.LOW),
    NORMALIZATION("Normalizzazione tabelle", "Estrae le voci dai file delle tabelle", false, AiEffort.LOW),
    ONLINE_RESEARCH("Ricerca online", "Cerca valori per alimenti assenti dalle tabelle", true),
}
