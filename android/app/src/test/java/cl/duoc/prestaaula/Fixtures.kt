package cl.duoc.prestaaula

import cl.duoc.prestaaula.data.Avisos
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.EstadoReserva
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.model.PrestamoDetalle
import cl.duoc.prestaaula.data.model.Reserva
import cl.duoc.prestaaula.data.model.ReservaDetalle
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.data.model.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import java.time.LocalDate

fun crearUsuario(id: Long = 2L, nombre: String = "María Fuentes", rol: Rol = Rol.DOCENTE) =
    Usuario(id = id, nombre = nombre, correo = "mfuentes@marcelapaz.cl", pin = "", rol = rol)

fun crearEquipo(id: Long = 1L, codigo: String = "NB-01", tipo: String = "Notebook", estado: EstadoEquipo = EstadoEquipo.DISPONIBLE) =
    Equipo(id = id, codigoInterno = codigo, tipo = tipo, marca = "Lenovo", modelo = "ThinkPad E14", estado = estado)

fun crearReserva(
    id: Long = 5L, equipoId: Long = 1L, docenteId: Long = 2L, fecha: LocalDate = MANANA,
    inicio: Int = 3, fin: Int = 4, estado: EstadoReserva = EstadoReserva.PENDIENTE
) = Reserva(
    id = id, equipoId = equipoId, docenteId = docenteId, curso = "8° Básico B", fecha = fecha.toString(),
    bloqueInicio = inicio, bloqueFin = fin, estado = estado
)

fun crearReservaDetalle(reserva: Reserva, codigo: String = "NB-01", docente: String = "María Fuentes") =
    ReservaDetalle(reserva, codigoEquipo = codigo, tipoEquipo = "Notebook", marcaEquipo = "Lenovo", nombreDocente = docente)

fun crearPrestamo(id: Long = 20L, devolucion: Long? = null) = Prestamo(
    id = id, equipoId = 1L, docenteId = 2L, reservaId = 5L, curso = "7° Básico A",
    retiro = 1_000L, devolucion = devolucion, entregadoPorId = 1L
)

fun crearPrestamoDetalle(prestamo: Prestamo = crearPrestamo(), fecha: LocalDate? = HOY, bloqueFin: Int? = 2) =
    PrestamoDetalle(
        prestamo, codigoEquipo = "HD-02", tipoEquipo = "Cable HDMI", marcaEquipo = "Genérico",
        nombreDocente = "María Fuentes", fechaReserva = fecha?.toString(), bloqueFinReserva = bloqueFin
    )

// Guarda los mensajes que los ViewModels muestran en el Snackbar
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.escucharAvisos(): MutableList<String> {
    val avisos = mutableListOf<String>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { Avisos.flujo.toList(avisos) }
    return avisos
}
