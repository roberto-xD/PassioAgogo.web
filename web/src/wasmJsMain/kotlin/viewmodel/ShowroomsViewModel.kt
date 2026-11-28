package viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import models.ShowroomItem
import network.ApiStatus
import network.ShowroomsRepository

data class ShowroomsUiState(
    val isLoading: Boolean = true,
    val showrooms: List<ShowroomItem> = emptyList(),
    /** Interruptor `showrooms_visible` de la base de datos. */
    val bannerEnabled: Boolean = false,
    val errorMessage: String? = null,
) {
    /**
     * Si la portada enseña el acceso.
     *
     * Sin fichas no se anuncia nada aunque el interruptor esté encendido: un banner que
     * lleva a una pantalla vacía es peor que no tener banner. Mismo criterio que el
     * widget de eventos.
     */
    val mostrarBanner: Boolean
        get() = bannerEnabled && showrooms.isNotEmpty()
}

/** Los showrooms, cargados una vez al arrancar: cambian de mes en mes, no de minuto. */
class ShowroomsViewModel(
    private val repository: ShowroomsRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _uiState = MutableStateFlow(ShowroomsUiState())
    val uiState: StateFlow<ShowroomsUiState> = _uiState.asStateFlow()

    fun load() {
        scope.launch {
            repository.get().collect { result ->
                when (result.status) {
                    ApiStatus.LOADING -> _uiState.update {
                        it.copy(isLoading = true, errorMessage = null)
                    }
                    // Un fallo de red no pinta un banner roto en la portada: se calla.
                    // La pantalla sí lo cuenta, porque ahí la persona vino a ver esto.
                    ApiStatus.ERROR -> _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                    ApiStatus.SUCCESS -> {
                        val bundle = result.data
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = null,
                                showrooms = bundle?.showrooms.orEmpty(),
                                bannerEnabled = bundle?.bannerVisible == true,
                            )
                        }
                    }
                }
            }
        }
    }
}
