package com.spotifeye.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotifeye.app.data.repository.UpdateCheckResult
import com.spotifeye.app.data.repository.UpdateRepository
import com.spotifeye.app.update.ApkInstaller
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class UpToDate(val currentVersion: String) : UpdateUiState()
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseUrl: String,
        val apkDownloadUrl: String?,
        val apkFileName: String?,
        val releaseNotes: String?
    ) : UpdateUiState()
    data class Downloading(val progress: Float) : UpdateUiState()
    data class ReadyToInstall(val file: File) : UpdateUiState()
    data class Error(val message: String) : UpdateUiState()
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val updateRepository: UpdateRepository,
    private val apkInstaller: ApkInstaller
) : ViewModel() {

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun onCheckClick() {
        if (_state.value is UpdateUiState.Checking || _state.value is UpdateUiState.Downloading) return
        _state.value = UpdateUiState.Checking
        viewModelScope.launch {
            _state.value = when (val result = updateRepository.checkForUpdate()) {
                is UpdateCheckResult.UpToDate -> UpdateUiState.UpToDate(result.currentVersion)
                is UpdateCheckResult.UpdateAvailable -> UpdateUiState.UpdateAvailable(
                    currentVersion = result.currentVersion,
                    latestVersion = result.latestVersion,
                    releaseUrl = result.releaseUrl,
                    apkDownloadUrl = result.apkDownloadUrl,
                    apkFileName = result.apkFileName,
                    releaseNotes = result.releaseNotes
                )
                is UpdateCheckResult.Error -> UpdateUiState.Error(result.message)
            }
        }
    }

    fun onDownloadClick(url: String, fileName: String) {
        if (_state.value is UpdateUiState.Downloading) return
        _state.value = UpdateUiState.Downloading(0f)
        viewModelScope.launch {
            try {
                val file = apkInstaller.downloadApk(url, fileName) { progress ->
                    _state.value = UpdateUiState.Downloading(progress)
                }
                _state.value = UpdateUiState.ReadyToInstall(file)
            } catch (e: Exception) {
                _state.value = UpdateUiState.Error(e.message ?: "Download failed")
            }
        }
    }

    fun onInstallClick(file: File) {
        try {
            apkInstaller.installApk(file)
        } catch (e: Exception) {
            _state.value = UpdateUiState.Error(e.message ?: "Install failed")
        }
    }

    fun dismiss() {
        _state.value = UpdateUiState.Idle
    }
}
