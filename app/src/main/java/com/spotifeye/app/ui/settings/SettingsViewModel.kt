package com.spotifeye.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotifeye.app.BuildConfig
import com.spotifeye.app.data.repository.UpdateRepository
import com.spotifeye.app.data.repository.UpdateResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class UpdateCheckState {
    data object Idle : UpdateCheckState()
    data object Checking : UpdateCheckState()
    data class Result(val result: UpdateResult) : UpdateCheckState()
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val updateRepository: UpdateRepository
) : ViewModel() {

    val versionName: String = BuildConfig.VERSION_NAME

    private val _state = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val state: StateFlow<UpdateCheckState> = _state.asStateFlow()

    fun checkForUpdates() {
        if (_state.value is UpdateCheckState.Checking) return
        _state.value = UpdateCheckState.Checking
        viewModelScope.launch {
            val result = updateRepository.checkForUpdate()
            _state.value = UpdateCheckState.Result(result)
        }
    }

    fun dismissResult() {
        _state.value = UpdateCheckState.Idle
    }
}
