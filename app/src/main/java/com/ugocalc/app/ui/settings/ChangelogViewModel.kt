package com.ugocalc.app.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ugocalc.app.data.remote.github.ApkDownloadState
import com.ugocalc.app.data.remote.github.ApkInstallLaunchResult
import com.ugocalc.app.data.remote.github.ApkUpdateDownloader
import com.ugocalc.app.data.repository.AppUpdateCheckResult
import com.ugocalc.app.data.repository.AppUpdateRepository
import com.ugocalc.app.data.repository.AppUpdateStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@androidx.compose.runtime.Immutable
data class ChangelogUiState(
    val checkingForUpdate: Boolean = false,
    val updateResult: AppUpdateCheckResult? = null,
)

/** Impostazioni > Software e aggiornamenti: controllo aggiornamenti + download e installazione APK in-app. */
@HiltViewModel
class ChangelogViewModel @Inject constructor(
    private val updateRepository: AppUpdateRepository,
    private val apkUpdateDownloader: ApkUpdateDownloader,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ChangelogUiState())
    val uiState: StateFlow<ChangelogUiState> = _uiState

    val apkDownloadState: StateFlow<ApkDownloadState> = apkUpdateDownloader.state

    fun checkForUpdate() {
        _uiState.value = _uiState.value.copy(checkingForUpdate = true, updateResult = null)
        viewModelScope.launch {
            val result = updateRepository.checkForUpdate()
            _uiState.value = _uiState.value.copy(checkingForUpdate = false, updateResult = result)
        }
    }

    fun startApkDownload(status: AppUpdateStatus) {
        if (!status.hasDirectApkDownload) return
        apkUpdateDownloader.startDownload(
            version = status.latestVersion,
            apkUrl = status.apkUrl,
            expectedSizeBytes = status.apkSizeBytes,
        )
    }

    fun cancelApkDownload() {
        apkUpdateDownloader.cancelDownload()
    }

    fun launchApkInstall(context: Context, apkFile: File): ApkInstallLaunchResult =
        apkUpdateDownloader.launchInstall(context, apkFile)
}
