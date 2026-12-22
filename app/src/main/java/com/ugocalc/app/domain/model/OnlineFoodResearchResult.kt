package com.ugocalc.app.domain.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.util.Locale

/**
 * Serializer tollerante per [OnlineResearchReliability]: i modelli con web search/grounding
 * talvolta restituiscono `"SICURA"`, `"Buona"`, `"errore dati"` o valori inattesi anziché il
 * letterale esatto minuscolo.
 */
object OnlineResearchReliabilitySerializer : KSerializer<OnlineResearchReliability> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("OnlineResearchReliability", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: OnlineResearchReliability) {
        val wire = when (value) {
            OnlineResearchReliability.SICURA -> "sicura"
            OnlineResearchReliability.BUONA -> "buona"
            OnlineResearchReliability.ERRORE_DATI -> "errore_dati"
        }
        encoder.encodeString(wire)
    }

    override fun deserialize(decoder: Decoder): OnlineResearchReliability {
        val normalized = decoder.decodeString()
            .trim()
            .lowercase(Locale.ROOT)
            .replace('-', '_')
            .replace(' ', '_')
        return when {
            normalized == "sicura" || normalized.startsWith("alta") || normalized == "ufficiale" ->
                OnlineResearchReliability.SICURA
            normalized == "buona" || normalized.startsWith("media") || normalized == "affidabile" ->
                OnlineResearchReliability.BUONA
            else -> OnlineResearchReliability.ERRORE_DATI
        }
    }
}

/**
 * Livello di affidabilità del dato trovato dalla ricerca online (§Pezzo D, criterio esteso):
 * - SICURA: confermato da almeno una fonte ufficiale/istituzionale aggiornata.
 * - BUONA: nessuna fonte ufficiale, ma confermato da una fonte non ufficiale autorevole.
 * - ERRORE_DATI: nessuna fonte utilizzabile trovata, oppure fonti di affidabilità comparabile
 *   (al massimo un livello di differenza: sicura↔buona o buona↔errore) in contrasto tra loro.
 *   Un contrasto tra una fonte di livello basso e un consenso di fonti di livello più alto NON
 *   conta come conflitto: vince il consenso del livello più alto.
 */
@Serializable(with = OnlineResearchReliabilitySerializer::class)
enum class OnlineResearchReliability {
    @SerialName("sicura") SICURA,
    @SerialName("buona") BUONA,
    @SerialName("errore_dati") ERRORE_DATI,
}

/**
 * Output della ricerca online per un alimento assente dalle tabelle dell'utente: un ulteriore
 * passaggio AI, separato da Visione/Normalizzazione/Matching, che interroga il web (fonti
 * ufficiali prima, generiche poi) invece delle tabelle caricate dall'utente.
 */
@Serializable
data class OnlineFoodResearchResult(
    val affidabilita: OnlineResearchReliability,
    val alimento: String,
    @SerialName("cho_per_100g") val choPer100g: Double? = null,
    @SerialName("grassi_per_100g") val grassiPer100g: Double? = null,
    @SerialName("fonte_nome") val fonteNome: String = "",
    @SerialName("fonte_url") val fonteUrl: String = "",
    @SerialName("motivo_errore") val motivoErrore: String = "",
    @SerialName("proteine_per_100g") val proteinePer100g: Double? = null,
    @SerialName("indice_glicemico") val indiceGlicemico: Int? = null,
) {
    /** Solo con affidabilità sicura o buona il dato va proposto per l'aggiunta al database. */
    val haDatiUtilizzabili: Boolean get() = affidabilita != OnlineResearchReliability.ERRORE_DATI && choPer100g != null && grassiPer100g != null
}
