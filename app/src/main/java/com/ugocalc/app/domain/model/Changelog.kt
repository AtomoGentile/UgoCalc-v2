package com.ugocalc.app.domain.model

/**
 * Versioni dei moduli interni del motore V2 (piano V2 §15).
 */
@androidx.compose.runtime.Immutable
data class ModuleVersions(
    @androidx.annotation.Keep val inferenceEngine: String? = null,
    @androidx.annotation.Keep val perceptionPrompt: String? = null,
    @androidx.annotation.Keep val physicalData: String? = null,
    @androidx.annotation.Keep val biasCalculator: String? = null,
    @androidx.annotation.Keep val ambiguityResolver: String? = null,
    @androidx.annotation.Keep val matchStep: String? = null,
)

/**
 * Una voce del changelog in-app.
 */
@androidx.compose.runtime.Immutable
data class ChangelogEntry(
    val version: String,
    val highlights: List<String>,
    val moduleVersions: ModuleVersions? = null,
    val categories: List<String> = emptyList(),
)

/**
 * Storico degli aggiornamenti pubblicati (changelog in-app): più recente per prima.
 * Numerazione ripartita dal ciclo `1.0.0-beta.*`.
 */
object Changelog {
    val ENTRIES = listOf(
        ChangelogEntry(
            version = "1.0.0-beta.2",
            categories = listOf("Curva Glicemica", "Insulina & FPU", "Tutti i Profili"),
            highlights = listOf(
                "Curva glicemica visibile di default per tutti i profili (Standard, Sensibilità moderata e Diabete) in Risultato, Cronologia e Timeline giornaliera.",
                "Nuovo modello diabetico 0–6h con farmacodinamica insulinica (Ultra-rapida, Rapida, Regolare), calcolo automatico del bolo da rapporto CHO/insulina (ICR) e ISF, o inserimento manuale delle unità (anche 0 U).",
                "Gestione completa di grassi e proteine (FPU): svuotamento gastrico rallentato, onda tardiva a 2–6 ore, bolo diviso/esteso (+2h) e segnalazione automatica del rischio ipoglicemia (< 70 mg/dL).",
                "Modello ricalibrato anche per profili non diabetici con risposta insulinica endogena saturabile per picchi post-prandiali realistici.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.4.0",
                perceptionPrompt = "1.3.0",
                physicalData = "1.2.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.0",
                matchStep = "1.1.0",
            ),
        ),
        ChangelogEntry(
            version = "1.0.0-beta.1",
            categories = listOf("Ciclo Beta 1.0", "Firma Unificata", "Pulizia & Ottimizzazione"),
            highlights = listOf(
                "Nuovo ciclo di versioni 1.0 Beta: numerazione ripartita da 1.0.0-beta.1 con pieno supporto SemVer alle pre-release (beta/rc) nell'updater in-app.",
                "Firma digitale unificata: tutte le build e le release GitHub sono ora firmate con lo stesso certificato persistente, consentendo aggiornamenti diretti in-app senza conflitti di pacchetto.",
                "Pulizia profonda del codice e dell'APK: rimossi moduli legacy inutilizzati, permessi superflui (SYSTEM_ALERT_WINDOW) e dipendenze ridondanti per un pacchetto più snello e veloce.",
                "Esperienza completa UgoCalc: analisi Vision AI multi-provider con effort reali, CameraX Studio con telemetria ottica, database italiano CREA 600+ alimenti, profilo glicemico personalizzabile e backup/sync opzionale su Cloudflare.",
            ),
            moduleVersions = ModuleVersions(
                inferenceEngine = "2.4.0",
                perceptionPrompt = "1.3.0",
                physicalData = "1.2.0",
                biasCalculator = "1.3.1",
                ambiguityResolver = "1.0.0",
                matchStep = "1.1.0",
            ),
        ),
    )
}
