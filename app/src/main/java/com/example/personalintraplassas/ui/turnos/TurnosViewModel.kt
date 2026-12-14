package com.example.personalintraplassas.ui.turnos

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.personalintraplassas.data.remote.TurnoDiaDto
import com.example.personalintraplassas.data.remote.TurnosApiService
import com.example.personalintraplassas.data.remote.TurnosSemanaResponse
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import java.io.IOException
import kotlinx.coroutines.launch
import retrofit2.HttpException

sealed class TurnosUiState {
    data object Loading : TurnosUiState()
    data class Content(val schedule: TurnosSemanaResponse) : TurnosUiState()
    data class Error(val message: String) : TurnosUiState()
}

class TurnosViewModel(
    private val apiService: TurnosApiService,
) : ViewModel() {

    private val _uiState = MutableLiveData<TurnosUiState>(TurnosUiState.Loading)
    val uiState: LiveData<TurnosUiState> = _uiState

    private var loadedIdentifier: String? = null

    fun loadWeek(identifier: String, forceRefresh: Boolean = false) {
        if (identifier.isBlank()) {
            _uiState.value = TurnosUiState.Error("No se encontró el identificador de tu usuario.")
            return
        }
        if (!forceRefresh && loadedIdentifier == identifier && _uiState.value !is TurnosUiState.Error) {
            return
        }

        loadedIdentifier = identifier
        _uiState.value = TurnosUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                val response = apiService.getTurnosSemana(identifier)
                if (response.isSuccessful) {
                    val schedule = response.body()
                    if (schedule == null) {
                        TurnosUiState.Error("El servidor no devolvió la programación semanal.")
                    } else {
                        TurnosUiState.Content(schedule)
                    }
                } else {
                    TurnosUiState.Error(
                        parseServerError(response.errorBody()?.string())
                            ?: "No se pudo cargar la programación (código ${response.code()}).",
                    )
                }
            } catch (_: IOException) {
                TurnosUiState.Error("No hay conexión con el servidor. Verifica tu red.")
            } catch (error: HttpException) {
                TurnosUiState.Error("Error del servidor: ${error.code()}. Intenta nuevamente.")
            } catch (_: JsonParseException) {
                TurnosUiState.Error("El servidor devolvió una respuesta de turnos inválida.")
            }
        }
    }

    private fun parseServerError(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return try {
            val parsed = JsonParser.parseString(body)
            if (!parsed.isJsonObject) return null
            val json = parsed.asJsonObject
            json.get("detail")?.takeIf { it.isJsonPrimitive }?.asString
                ?: json.get("message")?.takeIf { it.isJsonPrimitive }?.asString
        } catch (_: JsonParseException) {
            null
        } catch (_: IllegalStateException) {
            null
        }
    }
}

class TurnosViewModelFactory(
    private val apiService: TurnosApiService,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TurnosViewModel::class.java)) {
            return TurnosViewModel(apiService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

fun TurnosSemanaResponse.nextScheduledTurn(): TurnoDiaDto? {
    val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    val currentTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date())
    return dias.firstOrNull { day ->
        val date = day.fecha ?: return@firstOrNull false
        val turn = day.turno ?: return@firstOrNull false
        val isToday = day.esHoy || date == today
        when {
            isToday -> turn.horaInicio.isNullOrBlank() || turn.horaInicio.take(5) > currentTime
            date > today -> true
            else -> false
        }
    }
}
