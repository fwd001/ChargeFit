package com.chargefit.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chargefit.domain.model.ChargerConfig
import com.chargefit.domain.model.VoltageType
import com.chargefit.domain.repository.IConfigRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val config: ChargerConfig = ChargerConfig(),
    val isLoading: Boolean = true
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val configRepository: IConfigRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadConfig()
    }

    private fun loadConfig() {
        viewModelScope.launch {
            configRepository.getChargerConfig().collect { config ->
                _uiState.update { it.copy(config = config, isLoading = false) }
            }
        }
    }

    fun updateVoltageType(voltageType: VoltageType) {
        viewModelScope.launch {
            val newConfig = _uiState.value.config.copy(voltageType = voltageType)
            configRepository.updateChargerConfig(newConfig)
        }
    }

    fun updateMaxCurrent(current: Int) {
        viewModelScope.launch {
            val newConfig = _uiState.value.config.copy(maxCurrent = current)
            configRepository.updateChargerConfig(newConfig)
        }
    }

    fun updateCurrentStep(step: Int) {
        viewModelScope.launch {
            val newConfig = _uiState.value.config.copy(currentStep = step)
            configRepository.updateChargerConfig(newConfig)
        }
    }
}
