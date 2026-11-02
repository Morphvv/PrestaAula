package cl.duoc.prestaaula.ui.viewmodel

import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.repository.PrestaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.LocalTime

enum class Periodo(val etiqueta: String, val dias: Long?) {
    SEMANA("7 días", 7), MES("30 días", 30), SEMESTRE("6 meses", 180), TODO("Todo", null)
}

// Reportes para UTP y Administracion
@OptIn(ExperimentalCoroutinesApi::class)
class ReportesViewModel(repo: PrestaRepository) : BaseViewModel() {
    val periodo = MutableStateFlow(Periodo.MES)

    // Fecha desde la que se cuentan los datos segun el periodo elegido (0 significa todo)
    private val desde = periodo.map { p ->
        p.dias?.let { Fechas.millis(Fechas.hoy().minusDays(it), LocalTime.MIDNIGHT) } ?: 0L
    }

    // Al cambiar el periodo, flatMapLatest cancela la consulta anterior y lanza la nueva
    val totalPrestamos = desde.flatMapLatest { repo.contarPrestamos(it) }.estado(0)
    val usoPorTipo = desde.flatMapLatest { repo.usoPorTipo(it) }.estado(emptyList())
    val usoPorDocente = desde.flatMapLatest { repo.usoPorDocente(it) }.estado(emptyList())
    val equiposIncidencias = desde.flatMapLatest { repo.equiposConIncidencias(it) }.estado(emptyList())
    val ultimasIncidencias = desde.flatMapLatest { repo.ultimasIncidencias(it) }.estado(emptyList())
    val resumenInventario = repo.observarEquipos().map { l -> l.groupingBy { it.estado }.eachCount() }.estado(emptyMap())
    val activos = repo.observarPrestamosActivos().estado(emptyList())
}
