package com.ugocalc.app.data.repository

import com.ugocalc.app.BuildConfig
import com.ugocalc.app.data.remote.github.GitHubReleaseClient
import com.ugocalc.app.domain.model.AppVersion
import kotlinx.coroutines.CancellationException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class AppUpdateStatus(
    val latestVersion: String,
    val changelog: String,
    val apkUrl: String,
    val mandatory: Boolean = false,
    val releasePageUrl: String = apkUrl,
    val apkSizeBytes: Long? = null,
) {
    /** True se [apkUrl] punta direttamente a un pacchetto `.apk` scaricabile in-app. */
    val hasDirectApkDownload: Boolean
        get() = apkUrl.isNotBlank() && apkUrl.substringBefore("?").endsWith(".apk", ignoreCase = true)
}

sealed interface AppUpdateCheckResult {
    data class UpdateAvailable(val status: AppUpdateStatus) : AppUpdateCheckResult
    data object UpToDate : AppUpdateCheckResult
    data class Error(val message: String) : AppUpdateCheckResult
}

/**
 * Controllo aggiornamenti unificato (sia all'avvio sia manuale da Impostazioni > Software e aggiornamenti):
 * confronta [BuildConfig.VERSION_NAME] con la release più recente su GitHub Releases (incluse le beta)
 * usando regole SemVer 2.0 complete ([AppVersion]).
 */
@Singleton
class AppUpdateRepository @Inject constructor(
    private val gitHubReleaseClient: GitHubReleaseClient,
) {
    suspend fun checkForUpdate(): AppUpdateCheckResult {
        val current = BuildConfig.VERSION_NAME

        val release = try {
            gitHubReleaseClient.fetchLatestRelease()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            return AppUpdateCheckResult.Error(
                e.message ?: "Controllo aggiornamenti non riuscito: verifica la connessione Internet.",
            )
        } catch (_: Exception) {
            return AppUpdateCheckResult.Error("Controllo aggiornamenti non riuscito.")
        } ?: return AppUpdateCheckResult.Error("Nessuna release pubblicata trovata su GitHub.")

        val latestVersion = release.tagName.trim().removePrefix("v").removePrefix("V").trim()
        if (latestVersion.isBlank()) {
            return AppUpdateCheckResult.Error("Tag di versione non valido su GitHub.")
        }

        return if (isNewerVersion(latestVersion, current)) {
            AppUpdateCheckResult.UpdateAvailable(
                AppUpdateStatus(
                    latestVersion = latestVersion,
                    changelog = release.body,
                    apkUrl = release.apkDownloadUrl ?: release.htmlUrl,
                    mandatory = false,
                    releasePageUrl = release.htmlUrl,
                    apkSizeBytes = release.apkSizeBytes,
                ),
            )
        } else {
            AppUpdateCheckResult.UpToDate
        }
    }

    internal fun isNewerVersion(candidate: String, current: String): Boolean =
        AppVersion.isNewer(candidate = candidate, current = current)

    internal fun isOlderVersion(current: String, other: String): Boolean =
        AppVersion.isNewer(candidate = other, current = current)
}
