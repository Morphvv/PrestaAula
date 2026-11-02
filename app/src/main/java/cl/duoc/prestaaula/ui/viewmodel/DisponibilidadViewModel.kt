package cl.duoc.prestaaula.ui.viewmodel

import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.Horario
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.ReservaDetalle
import cl.duoc.prestaaula.data.repository.PrestaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.LocalDate

// Una fila de la lista: el equipo y si esta libre en el horario elegido
data class FilaDisponibilidad(
    val equipo: Equipo,
    val disponible: Boolean,
    val detalle: String,
    val esMia: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class DisponibilidadViewModel(
    private val repo: PrestaRepository,
    private val sesion: Sesion
) : BaseViewModel() {

    val usuario = sesion.usuario

    // Filtros que elige el usuario en pantalla
    private val _fecha = MutableStateFlow(Fechas.hoy())
    val fecha: StateFlow<LocalDate> = _fecha.asStateFlow()

    private val _bloques = MutableStateFlow(bloqueInicial())
    val bloques: StateFlow<IntRange> = _bloques.asStateFlow()

    private val _tipo = MutableStateFlow<String?>(null)
    val tipo: StateFlow<String?> = _tipo.asStateFlow()

    private val equipos = repo.observarEquipos()

    val tipos: StateFlow<List<String>> = equipos
        .map { lista -> lista.filter { it.estado != EstadoEquipo.DE_BAJA }.map { it.tipo }.distinct().sorted() }
        .estado(emptyList())

    // Cada vez que cambia la fecha, los bloques, el tipo o las reservas, la lista se recalcula sola
    val filas: StateFlow<List<FilaDisponibilidad>> = combine(
        equipos,
        _fecha.flatMapLatest { repo.observarReservasActivas(it) },
        _fecha,
        _bloques,
        _tipo
    ) { lista, reservas, fecha, rango, tipo -> calcular(lista, reservas, fecha, rango, tipo) }
        .estado(emptyList())

    fun cambiarFecha(nueva: LocalDate) {
        _fecha.value = nueva
        if (nueva == Fechas.hoy()) _bloques.value = bloqueInicial()
    }

    // El primer toque elige un bloque y el segundo toque en otro bloque arma el rango
    fun tocarBloque(n: Int) {
        val r = _bloques.value
        _bloques.value = if (r.first == r.last && n != r.first) minOf(n, r.first)..maxOf(n, r.first) else n..n
    }

    fun cambiarTipo(t: String?) { _tipo.value = t }

    suspend fun cursoSugerido(): String {
        val u = sesion.actual ?: return ""
        return repo.cursoSegunHorario(u.id, _fecha.value, _bloques.value.first) ?: ""
    }

    fun reservar(equipo: Equipo, curso: String, alTerminar: () -> Unit) {
        val u = sesion.actual ?: return
        val rango = _bloques.value
        ejecutar(
            "Reserva confirmada: ${equipo.codigoInterno} · ${Horario.rango(rango.first, rango.last)}",
            { repo.reservar(equipo.id, u.id, curso, _fecha.value, rango.first, rango.last) }
        ) { alTerminar() }
    }

    private fun bloqueInicial(): IntRange {
        val b = Horario.bloqueActual() ?: 1
        return b..b
    }

    // Decide para cada equipo si esta libre, reservado por otro, reservado por mi o fuera de servicio
    private fun calcular(
        lista: List<Equipo>, reservas: List<ReservaDetalle>, fecha: LocalDate, rango: IntRange, tipo: String?
    ): List<FilaDisponibilidad> {
        val miId = sesion.actual?.id
        return lista
            .filter { it.estado != EstadoEquipo.DE_BAJA && (tipo == null || it.tipo == tipo) }
            .map { e ->
                val choque = reservas.firstOrNull { r ->
                    r.reserva.equipoId == e.id && r.reserva.bloqueInicio <= rango.last && r.reserva.bloqueFin >= rango.first
                }
                when {
                    e.estado == EstadoEquipo.MANTENCION || e.estado == EstadoEquipo.EXTRAVIADO ->
                        FilaDisponibilidad(e, false, e.estado.etiqueta)
                    choque != null && choque.reserva.docenteId == miId ->
                        FilaDisponibilidad(e, false, "Ya lo reservaste · ${Horario.rango(choque.reserva.bloqueInicio, choque.reserva.bloqueFin)}", esMia = true)
                    choque != null ->
                        FilaDisponibilidad(e, false, "Reservado por ${choque.nombreDocente} · ${Horario.rango(choque.reserva.bloqueInicio, choque.reserva.bloqueFin)}")
                    e.estado == EstadoEquipo.PRESTADO && fecha == Fechas.hoy() ->
                        FilaDisponibilidad(e, true, "Libre en ese horario (ahora está prestado)")
                    else -> FilaDisponibilidad(e, true, "Disponible")
                }
            }
            // Los disponibles van primero
            .sortedWith(
                compareByDescending<FilaDisponibilidad> { it.disponible }
                    .thenBy { it.equipo.tipo }
                    .thenBy { it.equipo.codigoInterno }
            )
    }
}
