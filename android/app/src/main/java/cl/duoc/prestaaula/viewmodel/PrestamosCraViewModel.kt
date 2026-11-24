package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.Condicion
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.PrestamoDetalle
import cl.duoc.prestaaula.data.model.ReservaDetalle
import cl.duoc.prestaaula.repository.PrestaRepository
import kotlinx.coroutines.flow.map
import java.io.File

// ViewModel de la pestaña Prestamos del encargado CRA (entregas, devoluciones y prestamo directo)
class PrestamosCraViewModel(private val repo: PrestaRepository, private val sesion: Sesion) : BaseViewModel() {

    val entregasHoy = repo.observarEntregasPendientes(Fechas.hoy()).estado(emptyList())
    val activos = repo.observarPrestamosActivos().estado(emptyList())
    val disponibles = repo.observarEquipos()
        .map { lista -> lista.filter { it.estado == EstadoEquipo.DISPONIBLE } }
        .estado(emptyList())
    val docentes = repo.observarDocentes().estado(emptyList())

    // El id del encargado se guarda en el prestamo para saber quien entrego y quien recibio
    fun entregar(reserva: ReservaDetalle, condicion: Condicion, obs: String, alTerminar: () -> Unit) {
        val u = sesion.actual ?: return
        ejecutar(
            "Entregado ${reserva.codigoEquipo} a ${reserva.nombreDocente}",
            { repo.entregarReserva(reserva.reserva.id, condicion, obs, u.id) }
        ) { alTerminar() }
    }

    fun recibir(prestamo: PrestamoDetalle, condicion: Condicion, obs: String, foto: File?, alTerminar: () -> Unit) {
        val u = sesion.actual ?: return
        val msg = if (condicion == Condicion.BUENO) "Devolución registrada: ${prestamo.codigoEquipo} disponible"
        else "Devolución registrada con incidencia (${condicion.etiqueta.lowercase()})"
        ejecutar(msg, { repo.recibirDevolucion(prestamo.prestamo.id, condicion, obs, u.id, foto) }) { alTerminar() }
    }

    fun prestamoDirecto(
        equipoId: Long, docenteId: Long, curso: String, hasta: Int,
        condicion: Condicion, obs: String, alTerminar: () -> Unit
    ) {
        val u = sesion.actual ?: return
        ejecutar("Préstamo registrado", { repo.prestamoDirecto(equipoId, docenteId, curso, hasta, condicion, obs, u.id) }) { alTerminar() }
    }
}
