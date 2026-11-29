package com.ugocalc.app.data.remote.github

import com.ugocalc.app.domain.model.AppVersion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/** Release pubblicata su GitHub (stabile o beta/pre-release) con metadati dell'asset APK. */
data class GitHubRelease(
    val tagName: String,
    val htmlUrl: String,
    val body: String,
    val isPreRelease: Boolean = false,
    val apkDownloadUrl: String?,
    val apkFileName: String? = null,
    val apkSizeBytes: Long? = null,
)

/**
 * Legge le release pubblicate sul repository GitHub tramite l'API pubblica REST (`/releases`),
 * includendo anche le release **beta / pre-release** (che `/releases/latest` di GitHub ignorerebbe).
 */
@Singleton
class GitHubReleaseClient @Inject constructor(
    @Named("no_auth") private val okHttpClient: OkHttpClient,
    private val json: Json,
) {
    suspend fun fetchLatestRelease(
        owner: String = DEFAULT_OWNER,
        repo: String = DEFAULT_REPO,
    ): GitHubRelease? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$owner/$repo/releases?per_page=15")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "UgoCalc-Android")
            .build()

        val client = okHttpClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    when (response.code) {
                        403, 429 -> throw IOException("Limite richieste GitHub raggiunto (HTTP ${response.code}). Riprova tra qualche minuto.")
                        404 -> return@use null
                        else -> throw IOException("Errore GitHub durante il controllo aggiornamenti (HTTP ${response.code}).")
                    }
                }
                val parsed = json.parseToJsonElement(response.body?.string().orEmpty())
                val releaseObjects: List<JsonObject> = when (parsed) {
                    is JsonArray -> parsed.mapNotNull { it as? JsonObject }
                    is JsonObject -> listOf(parsed)
                    else -> emptyList()
                }
                releaseObjects
                    .mapNotNull(::parseReleaseObject)
                    .maxWithOrNull { a, b ->
                        val va = AppVersion.parseOrNull(a.tagName)
                        val vb = AppVersion.parseOrNull(b.tagName)
                        when {
                            va != null && vb != null -> va.compareTo(vb)
                            va != null -> 1
                            vb != null -> -1
                            else -> 0
                        }
                    }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun parseReleaseObject(root: JsonObject): GitHubRelease? {
        if (root["draft"]?.jsonPrimitive?.booleanOrNull == true) return null
        val tagName = root["tag_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val htmlUrl = root["html_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val body = root["body"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val isPreRelease = root["prerelease"]?.jsonPrimitive?.booleanOrNull == true
        val apkAsset = root["assets"]?.let { it as? JsonArray }.orEmpty()
            .mapNotNull { elem: JsonElement -> elem as? JsonObject }
            .firstOrNull {
                it["name"]?.jsonPrimitive?.contentOrNull?.endsWith(".apk", ignoreCase = true) == true
            }
        val apkUrl = apkAsset?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
        val apkFileName = apkAsset?.get("name")?.jsonPrimitive?.contentOrNull
        val apkSizeBytes = apkAsset?.get("size")?.jsonPrimitive?.longOrNull
        return GitHubRelease(
            tagName = tagName,
            htmlUrl = htmlUrl,
            body = body,
            isPreRelease = isPreRelease,
            apkDownloadUrl = apkUrl,
            apkFileName = apkFileName,
            apkSizeBytes = apkSizeBytes,
        )
    }

    companion object {
        const val DEFAULT_OWNER = "AtomoGentile"
        const val DEFAULT_REPO = "UgoCalc-v2"
    }
}
