package com.ugocalc.app.domain.model

/**
 * Rappresentazione SemVer 2.0 con supporto nativo ai canali pre-release (`alpha`, `beta`, `rc`, ecc.),
 * sia nella forma con punto (`1.0.0-beta.1`) sia compatta (`1.0.0-beta1`).
 *
 * Regole di ordinamento:
 * - Confronto numerico dei segmenti principali (`major.minor.patch`, eventuali segmenti mancanti valgono `0`).
 * - A parità di versione base, una release stabile è **sempre** più recente di una pre-release
 *   (`1.0.0 > 1.0.0-rc.1 > 1.0.0-beta.10 > 1.0.0-beta.2 > 1.0.0-beta.1 > 1.0.0-alpha.1`).
 * - Nei suffissi pre-release, i token numerici sono confrontati numericamente (`beta.10 > beta.2`),
 *   mentre i token testuali sono confrontati in modo case-insensitive.
 */
data class AppVersion(
    val coreParts: List<Int>,
    val preReleaseTokens: List<PreReleaseToken> = emptyList(),
) : Comparable<AppVersion> {

    val isPreRelease: Boolean
        get() = preReleaseTokens.isNotEmpty()

    sealed interface PreReleaseToken : Comparable<PreReleaseToken> {
        data class Numeric(val value: Int) : PreReleaseToken
        data class Text(val value: String) : PreReleaseToken

        override fun compareTo(other: PreReleaseToken): Int = when (this) {
            is Numeric -> when (other) {
                is Numeric -> this.value.compareTo(other.value)
                // Per SemVer 2.0 §11.4.3 gli identificatori solo numerici hanno precedenza inferiore a quelli testuali.
                is Text -> -1
            }
            is Text -> when (other) {
                is Numeric -> 1
                is Text -> this.value.compareTo(other.value)
            }
        }
    }

    override fun compareTo(other: AppVersion): Int {
        val coreLen = maxOf(coreParts.size, other.coreParts.size)
        for (i in 0 until coreLen) {
            val a = coreParts.getOrElse(i) { 0 }
            val b = other.coreParts.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }

        if (preReleaseTokens.isEmpty() && other.preReleaseTokens.isEmpty()) return 0
        if (preReleaseTokens.isEmpty()) return 1 // Stabile > Pre-release
        if (other.preReleaseTokens.isEmpty()) return -1 // Pre-release < Stabile

        val preLen = minOf(preReleaseTokens.size, other.preReleaseTokens.size)
        for (i in 0 until preLen) {
            val cmp = preReleaseTokens[i].compareTo(other.preReleaseTokens[i])
            if (cmp != 0) return cmp
        }
        return preReleaseTokens.size.compareTo(other.preReleaseTokens.size)
    }

    companion object {
        private val TOKEN_SPLIT_REGEX = Regex("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)")

        fun parseOrNull(raw: String): AppVersion? {
            val cleaned = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore("+") // ignora build metadata (+...)
                .trim()
            if (cleaned.isEmpty()) return null

            val coreRaw = cleaned.substringBefore("-")
            val preRaw = if ("-" in cleaned) cleaned.substringAfter("-") else ""

            val coreSegments = coreRaw.split(".")
            if (coreSegments.isEmpty() || coreSegments.any { it.isBlank() }) return null
            val coreInts = coreSegments.map { it.toIntOrNull() ?: return null }

            val preTokens = if (preRaw.isBlank()) {
                emptyList()
            } else {
                preRaw.split(".", "-")
                    .filter { it.isNotBlank() }
                    .flatMap { part -> part.split(TOKEN_SPLIT_REGEX) }
                    .filter { it.isNotBlank() }
                    .map { tok ->
                        val num = tok.toIntOrNull()
                        if (num != null) PreReleaseToken.Numeric(num) else PreReleaseToken.Text(tok.lowercase())
                    }
            }

            return AppVersion(coreParts = coreInts, preReleaseTokens = preTokens)
        }

        /** Restituisce `true` se [candidate] è strettamente più recente di [current]. */
        fun isNewer(candidate: String, current: String): Boolean {
            val candVer = parseOrNull(candidate) ?: return false
            val currVer = parseOrNull(current) ?: return false
            return candVer > currVer
        }
    }
}
