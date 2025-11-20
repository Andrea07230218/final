package com.example.thelastone.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.thelastone.data.model.Alternative
import com.example.thelastone.data.model.Place
import com.example.thelastone.data.model.StartInfo
import com.example.thelastone.data.repo.StartRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface StartUiState {
    data object Idle : StartUiState
    data object Loading : StartUiState
    data class Preview(val info: StartInfo) : StartUiState
    data class Alternatives(val alts: List<Alternative>) : StartUiState
    data class Error(val message: String) : StartUiState
}

@HiltViewModel
class StartFlowViewModel @Inject constructor(
    private val repo: StartRepository
) : ViewModel() {

    private val _ui = MutableStateFlow<StartUiState>(StartUiState.Idle)
    val ui: StateFlow<StartUiState> = _ui.asStateFlow()

    private var currentPlace: Place? = null
    private var currentWeather: String = "sunny"
    private var currentLimit: Int = 10

    fun start(place: Place) {
        currentPlace = place
        currentLimit = 10
        _ui.value = StartUiState.Loading

        viewModelScope.launch {
            runCatching { repo.getStartInfo(place) }
                .onSuccess { info ->
                    // ✅ 修正：從 WeatherInfo 物件讀取 summary 字串
                    currentWeather = info.weather.summary
                    _ui.value = StartUiState.Preview(info)
                }
                .onFailure {
                    it.printStackTrace()
                    _ui.value = StartUiState.Error(it.message ?: "取得資訊失敗")
                }
        }
    }

    fun showAlternatives() {
        currentLimit = 10
        fetchAlternatives()
    }

    fun loadMore() {
        currentLimit += 10
        fetchAlternatives()
    }

    private fun fetchAlternatives() {
        val p = currentPlace ?: return
        _ui.value = StartUiState.Loading

        viewModelScope.launch {
            runCatching { repo.getAlternatives(p, currentWeather, currentLimit) }
                .onSuccess { alts ->
                    _ui.value = StartUiState.Alternatives(alts)
                }
                .onFailure {
                    it.printStackTrace()
                    _ui.value = StartUiState.Error(it.message ?: "取得替代選項失敗")
                }
        }
    }

    fun reset() {
        _ui.value = StartUiState.Idle
    }
}