package cl.duoc.prestaaula.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.Horario
import cl.duoc.prestaaula.data.db.AppDatabase
import cl.duoc.prestaaula.data.model.Condicion
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.EstadoReserva
import cl.duoc.prestaaula.data.model.HorarioDocente
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.model.Reserva
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.data.model.Usuario
import kotlinx.coroutines.CompletableDeferred
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

// Error de validacion, su mensaje se le muestra tal cual al usuario
class ReglaNegocio(mensaje: String) : Exception(mensaje)

// El repositorio es la unica puerta de entrada a los datos y aqui estan las reglas del caso:
// 1. No se puede reservar un equipo que ya esta reservado en el mismo bloque.
// 2. Cada prestamo y devolucion cambia al instante el estado del equipo en el inventario.
// 3. Cada devolucion queda registrada con el estado del equipo y el docente responsable.
// Las operaciones que modifican varias tablas van dentro de withTransaction,
// asi si algo falla a la mitad no queda nada guardado a medias.
class PrestaRepository(private val db: AppDatabase) {

    private val usuarioDao = db.usuarioDao()
    private val equipoDao = db.equipoDao()
    private val reservaDao = db.reservaDao()
    private val prestamoDao = db.prestamoDao()

    // Sirve para que el login espere a que terminen de cargarse los datos demo
    private val listo = CompletableDeferred<Unit>()

    suspend fun inicializar() {
        try {
            // Solo la primera vez que se abre la app la base esta vacia y se llena con datos de prueba
            if (usuarioDao.contar() == 0) poblarDatosDemo()
            reservaDao.marcarNoRetiradas(Fechas.hoy().toString())
        } finally {
            listo.complete(Unit)
        }
    }

    // Usuarios

    suspend fun login(correo: String, pin: String): Usuario? {
        listo.await()
        return usuarioDao.login(correo.trim(), pin.trim())
    }

    fun observarDocentes() = usuarioDao.observarDocentes()

    // Busca en el horario del docente que curso tiene ese dia y bloque, para sugerirlo al reservar
    suspend fun cursoSegunHorario(docenteId: Long, fecha: LocalDate, bloque: Int): String? =
        usuarioDao.horarioDelDia(docenteId, fecha.dayOfWeek.value).firstOrNull { it.bloque == bloque }?.curso

    // Inventario

    fun observarEquipos() = equipoDao.observarTodos()
    fun observarEquipo(id: Long) = equipoDao.observar(id)
    suspend fun obtenerEquipo(id: Long) = equipoDao.porId(id)

    // Crea o edita un equipo validando los campos obligatorios
    suspend fun guardarEquipo(equipo: Equipo): Result<Long> = runCatching {
        val e = equipo.copy(
            codigoInterno = equipo.codigoInterno.trim().uppercase(),
            tipo = equipo.tipo.trim(),
            marca = equipo.marca.trim(),
            modelo = equipo.modelo.trim(),
            notas = equipo.notas.trim()
        )
        if (e.codigoInterno.isEmpty()) throw ReglaNegocio("Ingresa el número de identificación interno")
        if (e.tipo.isEmpty()) throw ReglaNegocio("Indica el tipo de equipo")
        if (e.marca.isEmpty()) throw ReglaNegocio("Indica la marca")
        db.withTransaction {
            // El estado Prestado solo lo pone el sistema al registrar un prestamo, no se edita a mano
            val activo = if (e.id != 0L) prestamoDao.activoDeEquipo(e.id) else null
            if (activo != null && e.estado != EstadoEquipo.PRESTADO)
                throw ReglaNegocio("El equipo tiene un préstamo activo. Registra primero la devolución.")
            if (activo == null && e.estado == EstadoEquipo.PRESTADO)
                throw ReglaNegocio("El estado «Prestado» se asigna automáticamente al registrar un préstamo.")
            if (e.id == 0L) equipoDao.insertar(e) else { equipoDao.actualizar(e); e.id }
        }
    }.recoverCatching { error ->
        // El codigo interno es unico en la tabla, si se repite Room lanza esta excepcion
        if (error is SQLiteConstraintException)
            throw ReglaNegocio("Ya existe un equipo con el código ${equipo.codigoInterno.trim().uppercase()}")
        else throw error
    }

    suspend fun cambiarEstadoEquipo(id: Long, estado: EstadoEquipo): Result<Unit> = runCatching {
        if (estado == EstadoEquipo.PRESTADO)
            throw ReglaNegocio("El estado «Prestado» se asigna automáticamente al registrar un préstamo.")
        db.withTransaction {
            if (prestamoDao.activoDeEquipo(id) != null)
                throw ReglaNegocio("El equipo tiene un préstamo activo. Registra primero la devolución.")
            equipoDao.cambiarEstado(id, estado)
        }
    }

    // Reservas

    fun observarReservasActivas(fecha: LocalDate) = reservaDao.observarActivasPorFecha(fecha.toString())

    fun observarReservasDocente(docenteId: Long) =
        reservaDao.observarDeDocente(docenteId, Fechas.hoy().minusDays(14).toString())

    fun observarEntregasPendientes(fecha: LocalDate) = reservaDao.observarPendientesDelDia(fecha.toString())

    // Regla principal del caso: reservar sin choques de horario
    suspend fun reservar(
        equipoId: Long, docenteId: Long, curso: String, fecha: LocalDate, inicio: Int, fin: Int
    ): Result<Long> = runCatching {
        val hoy = Fechas.hoy()
        if (curso.isBlank()) throw ReglaNegocio("Indica el curso")
        if (inicio > fin) throw ReglaNegocio("Rango de bloques inválido")
        if (fecha.isBefore(hoy)) throw ReglaNegocio("No puedes reservar en una fecha pasada")
        if (fecha.dayOfWeek == DayOfWeek.SATURDAY || fecha.dayOfWeek == DayOfWeek.SUNDAY)
            throw ReglaNegocio("Solo se puede reservar de lunes a viernes")
        if (fecha == hoy && !LocalTime.now().isBefore(Horario.bloque(fin).fin))
            throw ReglaNegocio("Ese bloque ya terminó hoy")

        // La revision del choque y el insert van en la misma transaccion,
        // asi dos docentes no pueden quedarse con el mismo equipo y bloque
        db.withTransaction {
            val equipo = equipoDao.porId(equipoId) ?: throw ReglaNegocio("Equipo no encontrado")
            if (equipo.estado in setOf(EstadoEquipo.MANTENCION, EstadoEquipo.EXTRAVIADO, EstadoEquipo.DE_BAJA))
                throw ReglaNegocio("${equipo.codigoInterno} no está disponible (${equipo.estado.etiqueta.lowercase()})")
            if (reservaDao.contarChoques(equipoId, fecha.toString(), inicio, fin) > 0)
                throw ReglaNegocio("${equipo.codigoInterno} ya está reservado en ese horario. Elige otro equipo o bloque.")
            reservaDao.insertar(
                Reserva(
                    equipoId = equipoId, docenteId = docenteId, curso = curso.trim(),
                    fecha = fecha.toString(), bloqueInicio = inicio, bloqueFin = fin
                )
            )
        }
    }

    suspend fun cancelarReserva(reservaId: Long, docenteId: Long): Result<Unit> = runCatching {
        db.withTransaction {
            val r = reservaDao.porId(reservaId) ?: throw ReglaNegocio("Reserva no encontrada")
            if (r.docenteId != docenteId) throw ReglaNegocio("Solo puedes cancelar tus propias reservas")
            if (r.estado != EstadoReserva.PENDIENTE) throw ReglaNegocio("Solo se pueden cancelar reservas pendientes")
            reservaDao.cambiarEstado(r.id, EstadoReserva.CANCELADA)
        }
    }

    // Prestamos

    fun observarPrestamosActivos() = prestamoDao.observarActivos()
    fun observarPrestamosDocente(docenteId: Long) = prestamoDao.observarDeDocente(docenteId)
    fun observarHistorialEquipo(equipoId: Long) = prestamoDao.observarHistorialEquipo(equipoId)

    // El encargado CRA entrega un equipo que el docente habia reservado
    suspend fun entregarReserva(
        reservaId: Long, condicion: Condicion, observaciones: String, encargadoId: Long
    ): Result<Unit> = runCatching {
        validarObservaciones(condicion, observaciones)
        db.withTransaction {
            val r = reservaDao.porId(reservaId) ?: throw ReglaNegocio("Reserva no encontrada")
            if (r.estado != EstadoReserva.PENDIENTE) throw ReglaNegocio("Esta reserva ya fue procesada")
            val e = equipoDao.porId(r.equipoId) ?: throw ReglaNegocio("Equipo no encontrado")
            registrarSalida(e, r.docenteId, r.curso, r.id, condicion, observaciones, encargadoId)
            reservaDao.cambiarEstado(r.id, EstadoReserva.RETIRADA)
        }
    }

    // Prestamo sin reserva previa: se crea la reserva del dia y el equipo se entrega de inmediato
    suspend fun prestamoDirecto(
        equipoId: Long, docenteId: Long, curso: String, hastaBloque: Int,
        condicion: Condicion, observaciones: String, encargadoId: Long
    ): Result<Unit> = runCatching {
        if (curso.isBlank()) throw ReglaNegocio("Indica el curso")
        validarObservaciones(condicion, observaciones)
        val hoy = Fechas.hoy().toString()
        val inicio = Horario.bloqueActual() ?: Horario.ultimo
        val fin = maxOf(hastaBloque, inicio)
        db.withTransaction {
            val e = equipoDao.porId(equipoId) ?: throw ReglaNegocio("Equipo no encontrado")
            // Tambien se revisa el choque, para no pasar a llevar la reserva de otro docente
            if (reservaDao.contarChoques(equipoId, hoy, inicio, fin) > 0)
                throw ReglaNegocio("${e.codigoInterno} tiene una reserva en ese horario. Si es de este docente, entrégalo desde «Entregas de hoy».")
            val reservaId = reservaDao.insertar(
                Reserva(
                    equipoId = equipoId, docenteId = docenteId, curso = curso.trim(), fecha = hoy,
                    bloqueInicio = inicio, bloqueFin = fin, estado = EstadoReserva.RETIRADA
                )
            )
            registrarSalida(e, docenteId, curso.trim(), reservaId, condicion, observaciones, encargadoId)
        }
    }

    // El encargado CRA recibe el equipo y registra en que estado volvio
    suspend fun recibirDevolucion(
        prestamoId: Long, condicion: Condicion, observaciones: String, encargadoId: Long
    ): Result<Unit> = runCatching {
        validarObservaciones(condicion, observaciones)
        db.withTransaction {
            val p = prestamoDao.porId(prestamoId) ?: throw ReglaNegocio("Préstamo no encontrado")
            if (p.devolucion != null) throw ReglaNegocio("Esta devolución ya fue registrada")
            prestamoDao.actualizar(
                p.copy(
                    devolucion = System.currentTimeMillis(),
                    condicionDevolucion = condicion,
                    observacionesDevolucion = observaciones.trim(),
                    recibidoPorId = encargadoId
                )
            )
            // Segun como vuelve el equipo se actualiza el inventario automaticamente
            val nuevoEstado = when (condicion) {
                Condicion.BUENO, Condicion.CON_OBSERVACIONES -> EstadoEquipo.DISPONIBLE
                Condicion.DANADO, Condicion.INCOMPLETO -> EstadoEquipo.MANTENCION
                Condicion.EXTRAVIADO -> EstadoEquipo.EXTRAVIADO
            }
            equipoDao.cambiarEstado(p.equipoId, nuevoEstado)
            p.reservaId?.let { reservaDao.cambiarEstado(it, EstadoReserva.FINALIZADA) }
            Unit
        }
    }

    // El docente confirma que recibio el equipo y queda como responsable
    suspend fun confirmarRetiro(prestamoId: Long, docenteId: Long): Result<Unit> = runCatching {
        val p = prestamoPropio(prestamoId, docenteId)
        prestamoDao.actualizar(p.copy(retiroConfirmado = true))
    }

    // El docente avisa que dejo el equipo en el CRA, pero el prestamo se cierra recien cuando el encargado lo revisa
    suspend fun avisarDevolucion(prestamoId: Long, docenteId: Long): Result<Unit> = runCatching {
        val p = prestamoPropio(prestamoId, docenteId)
        if (p.devolucion != null) throw ReglaNegocio("Este préstamo ya fue cerrado")
        prestamoDao.actualizar(p.copy(devolucionAvisada = System.currentTimeMillis(), retiroConfirmado = true))
    }

    private suspend fun prestamoPropio(prestamoId: Long, docenteId: Long): Prestamo {
        val p = prestamoDao.porId(prestamoId) ?: throw ReglaNegocio("Préstamo no encontrado")
        if (p.docenteId != docenteId) throw ReglaNegocio("Este préstamo no está a tu nombre")
        return p
    }

    // Registra la salida del equipo y lo deja como Prestado, solo si estaba disponible
    private suspend fun registrarSalida(
        e: Equipo, docenteId: Long, curso: String, reservaId: Long?,
        condicion: Condicion, observaciones: String, encargadoId: Long
    ) {
        when (e.estado) {
            EstadoEquipo.DISPONIBLE -> Unit
            EstadoEquipo.PRESTADO -> throw ReglaNegocio("${e.codigoInterno} aún no ha sido devuelto del préstamo anterior")
            else -> throw ReglaNegocio("${e.codigoInterno} no se puede prestar: ${e.estado.etiqueta.lowercase()}")
        }
        prestamoDao.insertar(
            Prestamo(
                equipoId = e.id, docenteId = docenteId, reservaId = reservaId, curso = curso,
                retiro = System.currentTimeMillis(), condicionEntrega = condicion,
                observacionesEntrega = observaciones.trim(), entregadoPorId = encargadoId
            )
        )
        equipoDao.cambiarEstado(e.id, EstadoEquipo.PRESTADO)
    }

    // Si el equipo no esta en buen estado hay que describir que tiene
    private fun validarObservaciones(condicion: Condicion, observaciones: String) {
        if (condicion != Condicion.BUENO && observaciones.isBlank())
            throw ReglaNegocio("Describe el estado del equipo en las observaciones")
    }

    // Reportes

    fun contarPrestamos(desde: Long) = prestamoDao.contarDesde(desde)
    fun usoPorTipo(desde: Long) = prestamoDao.usoPorTipo(desde)
    fun usoPorDocente(desde: Long) = prestamoDao.usoPorDocente(desde)
    fun equiposConIncidencias(desde: Long) = prestamoDao.equiposConIncidencias(desde)
    fun ultimasIncidencias(desde: Long) = prestamoDao.observarIncidencias(desde)

    // Datos de prueba para la demo: usuarios de cada rol, horarios, equipos e historial con incidencias
    private suspend fun poblarDatosDemo() = db.withTransaction {
        val cra = usuarioDao.insertar(Usuario(nombre = "Patricia Rojas", correo = "cra@marcelapaz.cl", pin = "1234", rol = Rol.ENCARGADO_CRA))
        val maria = usuarioDao.insertar(Usuario(nombre = "María Fuentes", correo = "mfuentes@marcelapaz.cl", pin = "1111", rol = Rol.DOCENTE))
        val carlos = usuarioDao.insertar(Usuario(nombre = "Carlos Silva", correo = "csilva@marcelapaz.cl", pin = "2222", rol = Rol.DOCENTE))
        val andrea = usuarioDao.insertar(Usuario(nombre = "Andrea Muñoz", correo = "amunoz@marcelapaz.cl", pin = "3333", rol = Rol.DOCENTE))
        usuarioDao.insertar(Usuario(nombre = "Jorge Contreras", correo = "utp@marcelapaz.cl", pin = "5555", rol = Rol.JEFE_UTP))
        usuarioDao.insertar(Usuario(nombre = "Lorena Vega", correo = "admin@marcelapaz.cl", pin = "6666", rol = Rol.ADMINISTRACION))

        // Mismo horario de lunes a viernes para cada docente
        fun horario(docente: Long, bloques: IntRange, curso: String, asignatura: String) =
            (1..5).flatMap { dia -> bloques.map { b -> HorarioDocente(docenteId = docente, diaSemana = dia, bloque = b, curso = curso, asignatura = asignatura) } }
        usuarioDao.insertarHorarios(
            horario(maria, 1..2, "7° Básico A", "Lenguaje") + horario(maria, 3..4, "8° Básico B", "Lenguaje") +
                horario(carlos, 1..2, "2° Medio A", "Historia") + horario(carlos, 5..6, "3° Medio B", "Historia") +
                horario(andrea, 3..4, "Kínder A", "Párvulo") + horario(andrea, 7..8, "1° Básico A", "Matemática")
        )

        // Genera equipos con codigo correlativo, por ejemplo NB-01, NB-02...
        fun lote(prefijo: String, cantidad: Int, tipo: String, marca: String, modelo: String) =
            (1..cantidad).map { n -> Equipo(codigoInterno = "%s-%02d".format(prefijo, n), tipo = tipo, marca = marca, modelo = modelo) }
        val ids = mutableMapOf<String, Long>()
        (lote("NB", 8, "Notebook", "Lenovo", "ThinkPad E14") +
            lote("TB", 6, "Tablet", "Samsung", "Galaxy Tab A9") +
            lote("PR", 4, "Proyector", "Epson", "PowerLite X49") +
            lote("HD", 6, "Cable HDMI", "Genérico", "3 metros") +
            lote("PA", 2, "Parlante", "JBL", "Flip 6")
            ).forEach { ids[it.codigoInterno] = equipoDao.insertar(it) }

        // Prestamos ya cerrados de dias anteriores, asi los reportes tienen datos desde el inicio
        val hoy = Fechas.hoy()
        suspend fun historico(codigo: String, docente: Long, curso: String, diasAtras: Long, condicion: Condicion, obs: String = "") {
            val retiro = Fechas.millis(hoy.minusDays(diasAtras), LocalTime.of(8, 5))
            prestamoDao.insertar(
                Prestamo(
                    equipoId = ids.getValue(codigo), docenteId = docente, reservaId = null, curso = curso,
                    retiro = retiro, devolucion = retiro + 95 * 60_000L, condicionDevolucion = condicion,
                    observacionesDevolucion = obs, entregadoPorId = cra, recibidoPorId = cra, retiroConfirmado = true
                )
            )
        }
        historico("NB-01", maria, "7° Básico A", 20, Condicion.BUENO)
        historico("NB-03", carlos, "2° Medio A", 18, Condicion.DANADO, "Bisagra izquierda suelta")
        historico("PR-01", carlos, "3° Medio B", 15, Condicion.BUENO)
        historico("PR-02", andrea, "1° Básico A", 14, Condicion.INCOMPLETO, "Falta control remoto")
        historico("TB-01", andrea, "Kínder A", 12, Condicion.BUENO)
        historico("TB-02", andrea, "Kínder A", 12, Condicion.CON_OBSERVACIONES, "Rayón leve en la carcasa")
        historico("HD-01", maria, "8° Básico B", 9, Condicion.DANADO, "Conector doblado")
        historico("PR-01", maria, "7° Básico A", 7, Condicion.BUENO)
        historico("NB-02", carlos, "3° Medio B", 6, Condicion.BUENO)
        historico("NB-03", maria, "8° Básico B", 4, Condicion.DANADO, "Pantalla trizada en esquina inferior")
        historico("PA-01", andrea, "1° Básico A", 3, Condicion.BUENO)
        historico("PR-03", carlos, "2° Medio A", 2, Condicion.BUENO)
        equipoDao.cambiarEstado(ids.getValue("NB-03"), EstadoEquipo.MANTENCION)

        // Reservas para hoy y mañana
        reservaDao.insertar(Reserva(equipoId = ids.getValue("PR-01"), docenteId = carlos, curso = "3° Medio B", fecha = hoy.toString(), bloqueInicio = 5, bloqueFin = 6))
        reservaDao.insertar(Reserva(equipoId = ids.getValue("TB-02"), docenteId = andrea, curso = "1° Básico A", fecha = hoy.toString(), bloqueInicio = 7, bloqueFin = 8))
        reservaDao.insertar(Reserva(equipoId = ids.getValue("NB-01"), docenteId = maria, curso = "8° Básico B", fecha = hoy.plusDays(1).toString(), bloqueInicio = 3, bloqueFin = 4))

        // Un prestamo que sigue en curso para mostrar en la pestaña del CRA
        val reservaHd = reservaDao.insertar(Reserva(equipoId = ids.getValue("HD-02"), docenteId = maria, curso = "7° Básico A", fecha = hoy.toString(), bloqueInicio = 1, bloqueFin = 2, estado = EstadoReserva.RETIRADA))
        prestamoDao.insertar(
            Prestamo(
                equipoId = ids.getValue("HD-02"), docenteId = maria, reservaId = reservaHd, curso = "7° Básico A",
                retiro = Fechas.millis(hoy, LocalTime.of(7, 55)), entregadoPorId = cra
            )
        )
        equipoDao.cambiarEstado(ids.getValue("HD-02"), EstadoEquipo.PRESTADO)
    }
}
