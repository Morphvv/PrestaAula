package cl.duoc.prestaaula.ui.viewmodel

import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.PrestamoDetalle
import cl.duoc.prestaaula.data.model.ReservaDetalle
import cl.duoc.prestaaula.data.repository.PrestaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

// ViewModel de las pestañas Mis reservas y Mis prestamos del docente
@OptIn(ExperimentalCoroutinesApi::class)
class DocenteViewModel(private val repo: PrestaRepository, private val sesion: Sesion) : BaseViewModel() {

    // Si cambia el usuario conectado, las listas se vuelven a consultar con su id
    val reservas: StateFlow<List<ReservaDetalle>> = sesion.usuario
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observarReservasDocente(u.id) }
        .estado(emptyList())

    val prestamos: StateFlow<List<PrestamoDetalle>> = sesion.usuario
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observarPrestamosDocente(u.id) }
        .estado(emptyList())

    fun cancelar(reservaId: Long) {
        val u = sesion.actual ?: return
        ejecutar("Reserva cancelada", { repo.cancelarReserva(reservaId, u.id) })
    }

    fun confirmarRetiro(prestamoId: Long) {
        val u = sesion.actual ?: return
        ejecutar("Retiro confirmado. Quedas como responsable del equipo.", { repo.confirmarRetiro(prestamoId, u.id) })
    }

    fun avisarDevolucion(prestamoId: Long) {
        val u = sesion.actual ?: return
        ejecutar("Aviso enviado. El CRA revisará el equipo.", { repo.avisarDevolucion(prestamoId, u.id) })
    }
}
