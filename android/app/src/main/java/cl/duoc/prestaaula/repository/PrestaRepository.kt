package cl.duoc.prestaaula.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.Horario
import cl.duoc.prestaaula.data.local.AppDatabase
import cl.duoc.prestaaula.data.remote.ApiService
import cl.duoc.prestaaula.data.remote.DevolucionRequest
import cl.duoc.prestaaula.data.remote.EntregaRequest
import cl.duoc.prestaaula.data.remote.ErrorApi
import cl.duoc.prestaaula.data.remote.LoginRequest
import cl.duoc.prestaaula.data.remote.PrestamoDirectoRequest
import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.EquiposApi
import cl.duoc.prestaaula.data.remote.ProductoDto
import cl.duoc.prestaaula.data.remote.ReservaRequest
import cl.duoc.prestaaula.data.remote.StockRequest
import cl.duoc.prestaaula.data.model.Condicion
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.EstadoReserva
import cl.duoc.prestaaula.data.model.HorarioDocente
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.model.Reserva
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.data.model.TIPOS_BASE
import cl.duoc.prestaaula.data.model.TipoEquipo
import cl.duoc.prestaaula.data.model.Usuario
import com.google.gson.Gson
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.File
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class ReglaNegocio(mensaje: String) : Exception(mensaje)

class PrestaRepository(
    private val db: AppDatabase,
    private val api: ApiService? = null,
    private val carpetaFotos: File? = null,
    private val equiposApi: EquiposApi? = null
) {

    private val usuarioDao = db.usuarioDao()
    private val equipoDao = db.equipoDao()
    private val reservaDao = db.reservaDao()
    private val prestamoDao = db.prestamoDao()
    private val tipoDao = db.tipoEquipoDao()

    private val listo = CompletableDeferred<Unit>()
    private val candado = Mutex()

    suspend fun inicializar() {
        try {
            if (api != null) {
                runCatching { sincronizar() }
            } else {
                if (usuarioDao.contar() == 0) poblarDatosDemo()
                reservaDao.marcarNoRetiradas(Fechas.hoy().toString())
            }
        } finally {
            listo.complete(Unit)
        }
    }

    suspend fun sincronizar(): Unit = candado.withLock {
        val api = api ?: return@withLock
        val datos = coroutineScope {
            val u = async { llamar { api.listarUsuarios() }.orEmpty() }
            val h = async { llamar { api.listarHorarios() }.orEmpty() }
            val t = async { llamar { api.listarTipos() }.orEmpty() }
            val e = async { llamar { api.listarEquipos() }.orEmpty() }
            val r = async { llamar { api.listarReservas() }.orEmpty() }
            val p = async { llamar { api.listarPrestamos() }.orEmpty() }
            Datos(u.await(), h.await(), t.await(), e.await(), r.await(), p.await())
        }
        val (usuarios, horarios, tipos, equipos, reservas, prestamos) = datos
        db.withTransaction {
            prestamoDao.borrarTodos()
            reservaDao.borrarTodas()
            usuarioDao.borrarHorarios()
            equipoDao.borrarTodos()
            tipoDao.borrarTodos()
            usuarioDao.borrarTodos()
            usuarioDao.insertarTodos(usuarios.map { it.copy(pin = "") })
            usuarioDao.insertarHorarios(horarios)
            tipoDao.insertarTodos(tipos)
            equipoDao.insertarTodos(equipos)
            reservaDao.insertarTodas(reservas)
            prestamoDao.insertarTodos(prestamos)
        }
    }

    private data class Datos(
        val usuarios: List<Usuario>,
        val horarios: List<HorarioDocente>,
        val tipos: List<TipoEquipo>,
        val equipos: List<Equipo>,
        val reservas: List<Reserva>,
        val prestamos: List<Prestamo>
    )

    private suspend fun <T> llamar(llamada: suspend () -> Response<T>): T? {
        val respuesta = try {
            llamada()
        } catch (e: IOException) {
            throw ReglaNegocio("No se pudo conectar con el servidor")
        }
        if (!respuesta.isSuccessful) throw ReglaNegocio(mensajeError(respuesta))
        return respuesta.body()
    }

    private suspend fun <T> enviar(llamada: suspend (ApiService) -> Response<T>): T? {
        val api = checkNotNull(api)
        val resultado = llamar { llamada(api) }
        runCatching { sincronizar() }
        return resultado
    }

    private fun mensajeError(respuesta: Response<*>): String {
        val cuerpo = respuesta.errorBody()?.string()
        val error = runCatching { Gson().fromJson(cuerpo, ErrorApi::class.java) }.getOrNull()
        return error?.mensaje ?: "El servidor respondió con error ${respuesta.code()}"
    }

    suspend fun login(correo: String, pin: String): Usuario? {
        listo.await()
        if (api != null) {
            val respuesta = try {
                api.login(LoginRequest(correo.trim(), pin.trim()))
            } catch (e: IOException) {
                throw ReglaNegocio("No se pudo conectar con el servidor")
            }
            if (respuesta.code() == 401) return null
            if (!respuesta.isSuccessful) throw ReglaNegocio(mensajeError(respuesta))
            runCatching { sincronizar() }
            return respuesta.body()?.copy(pin = "")
        }
        return usuarioDao.login(correo.trim(), pin.trim())
    }

    fun observarDocentes() = usuarioDao.observarDocentes()

    fun observarPersonas() = usuarioDao.observarPersonas()

    suspend fun cursoSegunHorario(docenteId: Long, fecha: LocalDate, bloque: Int): String? =
        usuarioDao.horarioDelDia(docenteId, fecha.dayOfWeek.value).firstOrNull { it.bloque == bloque }?.curso

    suspend fun crearDocente(nombre: String, correo: String, pin: String, rol: Rol = Rol.DOCENTE): Result<Unit> = runCatching {
        val docente = Usuario(nombre = nombre.trim(), correo = correo.trim().lowercase(), pin = pin.trim(), rol = rol)
        if (docente.nombre.isEmpty()) throw ReglaNegocio("Indica el nombre de la persona")
        if (!Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+").matches(docente.correo)) throw ReglaNegocio("Ingresa un correo válido")
        if (!Regex("\\d{4,10}").matches(docente.pin)) throw ReglaNegocio("El PIN debe tener entre 4 y 10 dígitos")
        if (api != null) {
            enviar { it.crearDocente(docente) }
            return@runCatching
        }
        db.withTransaction {
            if (usuarioDao.existeCorreo(docente.correo))
                throw ReglaNegocio("Ya existe un usuario con el correo ${docente.correo}")
            usuarioDao.insertar(docente)
        }
    }

    suspend fun actualizarDocente(id: Long, nombre: String, correo: String, pin: String, rol: Rol): Result<Unit> = runCatching {
        val n = nombre.trim()
        val c = correo.trim().lowercase()
        val p = pin.trim()
        if (n.isEmpty()) throw ReglaNegocio("Indica el nombre de la persona")
        if (!Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+").matches(c)) throw ReglaNegocio("Ingresa un correo válido")
        if (p.isNotEmpty() && !Regex("\\d{4,10}").matches(p)) throw ReglaNegocio("El PIN debe tener entre 4 y 10 dígitos")
        if (api != null) {
            enviar { it.actualizarDocente(id, Usuario(id = id, nombre = n, correo = c, pin = p, rol = rol)) }
            return@runCatching
        }
        db.withTransaction {
            val u = usuarioDao.porId(id) ?: throw ReglaNegocio("Persona no encontrada")
            if (usuarioDao.existeCorreoDeOtro(c, id))
                throw ReglaNegocio("Ya existe un usuario con el correo $c")
            usuarioDao.actualizar(u.copy(nombre = n, correo = c, pin = p.ifEmpty { u.pin }, rol = rol))
        }
    }

    suspend fun eliminarDocente(id: Long): Result<Unit> = runCatching {
        if (api != null) {
            enviar { it.eliminarDocente(id) }
            return@runCatching
        }
        db.withTransaction {
            val u = usuarioDao.porId(id) ?: throw ReglaNegocio("Persona no encontrada")
            if (u.rol != Rol.DOCENTE) {
                usuarioDao.desactivar(id)
                return@withTransaction
            }
            if (prestamoDao.contarActivosDeDocente(id) > 0) throw ReglaNegocio("El docente tiene un préstamo sin devolver")
            usuarioDao.borrarHorariosDe(id)
            if (reservaDao.contarDeDocente(id) > 0 || prestamoDao.contarDeDocente(id) > 0) {
                reservaDao.cancelarPendientesDeDocente(id)
                usuarioDao.desactivar(id)
            } else {
                usuarioDao.eliminar(id)
            }
        }
    }

    fun observarEquipos() = equipoDao.observarTodos()
    fun observarEquipo(id: Long) = equipoDao.observar(id)
    suspend fun obtenerEquipo(id: Long) = equipoDao.porId(id)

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
        if (api != null) {
            val guardado = enviar { if (e.id == 0L) it.crearEquipo(e) else it.actualizarEquipo(e.id, e) }
            return@runCatching guardado?.id ?: e.id
        }
        db.withTransaction {
            val activo = if (e.id != 0L) prestamoDao.activoDeEquipo(e.id) else null
            if (activo != null && e.estado != EstadoEquipo.PRESTADO)
                throw ReglaNegocio("El equipo tiene un préstamo activo. Registra primero la devolución.")
            if (activo == null && e.estado == EstadoEquipo.PRESTADO)
                throw ReglaNegocio("El estado «Prestado» se asigna automáticamente al registrar un préstamo.")
            if (e.id == 0L) equipoDao.insertar(e) else { equipoDao.actualizar(e); e.id }
        }
    }.recoverCatching { error ->
        if (error is SQLiteConstraintException)
            throw ReglaNegocio("Ya existe un equipo con el código ${equipo.codigoInterno.trim().uppercase()}")
        else throw error
    }

    suspend fun cambiarEstadoEquipo(id: Long, estado: EstadoEquipo): Result<Unit> = runCatching {
        if (estado == EstadoEquipo.PRESTADO)
            throw ReglaNegocio("El estado «Prestado» se asigna automáticamente al registrar un préstamo.")
        if (api != null) {
            enviar { it.cambiarEstadoEquipo(id, estado) }
            return@runCatching
        }
        db.withTransaction {
            if (prestamoDao.activoDeEquipo(id) != null)
                throw ReglaNegocio("El equipo tiene un préstamo activo. Registra primero la devolución.")
            equipoDao.cambiarEstado(id, estado)
        }
    }

    suspend fun eliminarEquipo(id: Long): Result<Unit> = runCatching {
        if (api != null) {
            enviar { it.eliminarEquipo(id) }
            return@runCatching
        }
        db.withTransaction {
            if (reservaDao.contarDeEquipo(id) > 0 || prestamoDao.contarDeEquipo(id) > 0)
                throw ReglaNegocio("El equipo tiene reservas o préstamos registrados. Dalo de baja en vez de eliminarlo.")
            equipoDao.eliminar(id)
        }
    }

    fun observarTiposConStock() = tipoDao.observarConStock()

    suspend fun crearTipo(nombre: String, prefijo: String): Result<Unit> = runCatching {
        val tipo = TipoEquipo(nombre = nombre.trim(), prefijo = prefijo.trim().uppercase())
        if (tipo.nombre.isEmpty()) throw ReglaNegocio("Indica el nombre del tipo de equipo")
        if (!Regex("[A-Z]{2,4}").matches(tipo.prefijo)) throw ReglaNegocio("El prefijo debe tener de 2 a 4 letras")
        if (api != null) {
            enviar { it.crearTipo(tipo) }
            return@runCatching
        }
        db.withTransaction {
            if (tipoDao.existeNombre(tipo.nombre)) throw ReglaNegocio("Ya existe el tipo de equipo ${tipo.nombre}")
            if (tipoDao.existePrefijo(tipo.prefijo)) throw ReglaNegocio("El prefijo ${tipo.prefijo} ya está en uso")
            tipoDao.insertar(tipo)
        }
    }

    suspend fun actualizarTipo(id: Long, nombre: String, prefijo: String): Result<Unit> = runCatching {
        val tipo = TipoEquipo(id = id, nombre = nombre.trim(), prefijo = prefijo.trim().uppercase())
        if (tipo.nombre.isEmpty()) throw ReglaNegocio("Indica el nombre del tipo de equipo")
        if (!Regex("[A-Z]{2,4}").matches(tipo.prefijo)) throw ReglaNegocio("El prefijo debe tener de 2 a 4 letras")
        if (api != null) {
            enviar { it.actualizarTipo(id, tipo) }
            return@runCatching
        }
        db.withTransaction {
            val anterior = tipoDao.porId(id) ?: throw ReglaNegocio("Tipo de equipo no encontrado")
            if (tipoDao.existeNombreDeOtro(tipo.nombre, id)) throw ReglaNegocio("Ya existe el tipo de equipo ${tipo.nombre}")
            if (tipoDao.existePrefijoDeOtro(tipo.prefijo, id)) throw ReglaNegocio("El prefijo ${tipo.prefijo} ya está en uso")
            tipoDao.actualizar(tipo)
            if (anterior.nombre != tipo.nombre) equipoDao.renombrarTipo(anterior.nombre, tipo.nombre)
        }
    }

    suspend fun eliminarTipo(id: Long): Result<Unit> = runCatching {
        if (api != null) {
            enviar { it.eliminarTipo(id) }
            return@runCatching
        }
        db.withTransaction {
            val tipo = tipoDao.porId(id) ?: throw ReglaNegocio("Tipo de equipo no encontrado")
            val equipos = equipoDao.deTipo(tipo.nombre)
            if (equipos.any { it.estado == EstadoEquipo.PRESTADO })
                throw ReglaNegocio("Hay equipos de ${tipo.nombre} prestados. Registra primero la devolución.")
            equipos.forEach { e ->
                if (reservaDao.contarDeEquipo(e.id) > 0 || prestamoDao.contarDeEquipo(e.id) > 0)
                    equipoDao.cambiarEstado(e.id, EstadoEquipo.DE_BAJA)
                else
                    equipoDao.eliminar(e.id)
            }
            tipoDao.eliminar(id)
        }
    }

    suspend fun agregarStock(tipo: String, cantidad: Int, marca: String, modelo: String): Result<Unit> = runCatching {
        validarCantidad(cantidad)
        if (marca.isBlank()) throw ReglaNegocio("Indica la marca")
        if (api != null) {
            enviar { it.agregarStock(StockRequest(tipo, cantidad, marca.trim(), modelo.trim())) }
            return@runCatching
        }
        db.withTransaction {
            val t = tipoDao.porNombre(tipo) ?: throw ReglaNegocio("Tipo de equipo no encontrado")
            val prefijo = "${t.prefijo}-"
            val ultimo = equipoDao.codigosConPrefijo(prefijo)
                .mapNotNull { it.removePrefix(prefijo).toIntOrNull() }
                .maxOrNull() ?: 0
            (1..cantidad).forEach { n ->
                equipoDao.insertar(
                    Equipo(
                        codigoInterno = "%s%02d".format(prefijo, ultimo + n),
                        tipo = t.nombre, marca = marca.trim(), modelo = modelo.trim()
                    )
                )
            }
        }
    }

    suspend fun quitarStock(tipo: String, cantidad: Int): Result<Unit> = runCatching {
        validarCantidad(cantidad)
        if (api != null) {
            enviar { it.quitarStock(tipo, cantidad) }
            return@runCatching
        }
        db.withTransaction {
            val t = tipoDao.porNombre(tipo) ?: throw ReglaNegocio("Tipo de equipo no encontrado")
            val disponibles = equipoDao.disponiblesDeTipo(t.nombre)
            if (disponibles.size < cantidad)
                throw ReglaNegocio("Solo hay ${disponibles.size} unidades disponibles de ${t.nombre}")
            disponibles.take(cantidad).forEach { e ->
                if (reservaDao.contarDeEquipo(e.id) > 0 || prestamoDao.contarDeEquipo(e.id) > 0)
                    equipoDao.cambiarEstado(e.id, EstadoEquipo.DE_BAJA)
                else
                    equipoDao.eliminar(e.id)
            }
        }
    }

    suspend fun equiposExternos(busqueda: String? = null, disponible: Boolean? = null): Result<List<EquipoDto>> =
        consultarExterna { it.listarEquipos(busqueda?.trim()?.takeIf(String::isNotEmpty), disponible).equipos }

    suspend fun equipoExterno(id: Int): Result<EquipoDto> = consultarExterna { it.obtenerEquipo(id) }

    suspend fun productosExternos(busqueda: String? = null, categoria: String? = null): Result<List<ProductoDto>> =
        consultarExterna { it.listarProductos(busqueda?.trim()?.takeIf(String::isNotEmpty), categoria).productos }

    suspend fun importarProducto(producto: ProductoDto, tipo: String, cantidad: Int, marca: String): Result<Unit> =
        agregarStock(tipo, cantidad, marca, producto.nombre)

    private suspend fun <T> consultarExterna(llamada: suspend (EquiposApi) -> T): Result<T> {
        val servicio = equiposApi ?: return Result.failure(ReglaNegocio("La API externa no está disponible"))
        return try {
            Result.success(llamada(servicio))
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            Result.failure(ReglaNegocio(mensajeHttp(e.code())))
        } catch (e: IOException) {
            Result.failure(ReglaNegocio("Sin conexión con la API externa. Revisa el internet."))
        } catch (e: JsonParseException) {
            Result.failure(ReglaNegocio("La API externa respondió con un formato inesperado"))
        }
    }

    private fun mensajeHttp(codigo: Int) = when (codigo) {
        400 -> "Consulta no válida (error 400)"
        404 -> "No existe un equipo con ese ID (error 404)"
        405 -> "La API externa es de solo lectura (error 405)"
        else -> "La API externa respondió con error $codigo"
    }

    private fun validarCantidad(cantidad: Int) {
        if (cantidad !in 1..50) throw ReglaNegocio("La cantidad debe estar entre 1 y 50")
    }

    fun observarReservasActivas(fecha: LocalDate) = reservaDao.observarActivasPorFecha(fecha.toString())

    fun observarReservasDocente(docenteId: Long) =
        reservaDao.observarDeDocente(docenteId, Fechas.hoy().minusDays(14).toString())

    fun observarEntregasPendientes(fecha: LocalDate) = reservaDao.observarPendientesDelDia(fecha.toString())

    suspend fun reservar(
        equipoId: Long, docenteId: Long, curso: String, fecha: LocalDate, inicio: Int, fin: Int
    ): Result<Long> = runCatching {
        val hoy = Fechas.hoy()
        if (curso.isBlank()) throw ReglaNegocio("Indica el curso")
        if (inicio > fin) throw ReglaNegocio("Rango de bloques inválido")
        if (fecha.isBefore(hoy)) throw ReglaNegocio("No puedes reservar en una fecha pasada")
        if (fecha.dayOfWeek == DayOfWeek.SATURDAY || fecha.dayOfWeek == DayOfWeek.SUNDAY)
            throw ReglaNegocio("Solo se puede reservar de lunes a viernes")
        if (fecha == hoy && !Fechas.ahora().isBefore(Horario.bloque(fin).fin))
            throw ReglaNegocio("Ese bloque ya terminó hoy")
        if (api != null) {
            val reserva = enviar {
                it.crearReserva(ReservaRequest(equipoId, docenteId, curso.trim(), fecha.toString(), inicio, fin))
            }
            return@runCatching reserva?.id ?: 0L
        }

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
        if (api != null) {
            enviar { it.cancelarReserva(reservaId, docenteId) }
            return@runCatching
        }
        db.withTransaction {
            val r = reservaDao.porId(reservaId) ?: throw ReglaNegocio("Reserva no encontrada")
            if (r.docenteId != docenteId) throw ReglaNegocio("Solo puedes cancelar tus propias reservas")
            if (r.estado != EstadoReserva.PENDIENTE) throw ReglaNegocio("Solo se pueden cancelar reservas pendientes")
            reservaDao.cambiarEstado(r.id, EstadoReserva.CANCELADA)
        }
    }

    fun observarPrestamosActivos() = prestamoDao.observarActivos()
    fun observarPrestamosDocente(docenteId: Long) = prestamoDao.observarDeDocente(docenteId)
    fun observarHistorialEquipo(equipoId: Long) = prestamoDao.observarHistorialEquipo(equipoId)

    suspend fun entregarReserva(
        reservaId: Long, condicion: Condicion, observaciones: String, encargadoId: Long
    ): Result<Unit> = runCatching {
        validarObservaciones(condicion, observaciones)
        if (api != null) {
            enviar { it.entregarReserva(EntregaRequest(reservaId, condicion, observaciones.trim(), encargadoId)) }
            return@runCatching
        }
        db.withTransaction {
            val r = reservaDao.porId(reservaId) ?: throw ReglaNegocio("Reserva no encontrada")
            if (r.estado != EstadoReserva.PENDIENTE) throw ReglaNegocio("Esta reserva ya fue procesada")
            val e = equipoDao.porId(r.equipoId) ?: throw ReglaNegocio("Equipo no encontrado")
            registrarSalida(e, r.docenteId, r.curso, r.id, condicion, observaciones, encargadoId)
            reservaDao.cambiarEstado(r.id, EstadoReserva.RETIRADA)
        }
    }

    suspend fun prestamoDirecto(
        equipoId: Long, docenteId: Long, curso: String, hastaBloque: Int,
        condicion: Condicion, observaciones: String, encargadoId: Long
    ): Result<Unit> = runCatching {
        if (curso.isBlank()) throw ReglaNegocio("Indica el curso")
        validarObservaciones(condicion, observaciones)
        if (api != null) {
            enviar {
                it.prestamoDirecto(
                    PrestamoDirectoRequest(equipoId, docenteId, curso.trim(), hastaBloque, condicion, observaciones.trim(), encargadoId)
                )
            }
            return@runCatching
        }
        val hoy = Fechas.hoy().toString()
        val inicio = Horario.bloqueActual() ?: Horario.ultimo
        val fin = maxOf(hastaBloque, inicio)
        db.withTransaction {
            val e = equipoDao.porId(equipoId) ?: throw ReglaNegocio("Equipo no encontrado")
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

    suspend fun recibirDevolucion(
        prestamoId: Long, condicion: Condicion, observaciones: String, encargadoId: Long, foto: File? = null
    ): Result<Unit> = runCatching {
        validarObservaciones(condicion, observaciones)
        val servidor = api
        if (servidor != null) {
            llamar { servidor.recibirDevolucion(prestamoId, DevolucionRequest(condicion, observaciones.trim(), encargadoId)) }
            val errorFoto = foto?.let { archivo ->
                runCatching { llamar { servidor.subirFotoDevolucion(prestamoId, parteFoto(archivo)) } }.exceptionOrNull()
            }
            runCatching { sincronizar() }
            if (errorFoto != null) throw ReglaNegocio("La devolución quedó registrada, pero no se pudo subir la foto")
            return@runCatching
        }
        db.withTransaction {
            val p = prestamoDao.porId(prestamoId) ?: throw ReglaNegocio("Préstamo no encontrado")
            if (p.devolucion != null) throw ReglaNegocio("Esta devolución ya fue registrada")
            prestamoDao.actualizar(
                p.copy(
                    devolucion = Fechas.ahoraMillis(),
                    condicionDevolucion = condicion,
                    observacionesDevolucion = observaciones.trim(),
                    recibidoPorId = encargadoId,
                    fotoDevolucion = foto?.let { guardarFotoLocal(p.id, it) }
                )
            )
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

    suspend fun confirmarRetiro(prestamoId: Long, docenteId: Long): Result<Unit> = runCatching {
        if (api != null) {
            enviar { it.confirmarRetiro(prestamoId, docenteId) }
            return@runCatching
        }
        val p = prestamoPropio(prestamoId, docenteId)
        prestamoDao.actualizar(p.copy(retiroConfirmado = true))
    }

    suspend fun avisarDevolucion(prestamoId: Long, docenteId: Long): Result<Unit> = runCatching {
        if (api != null) {
            enviar { it.avisarDevolucion(prestamoId, docenteId) }
            return@runCatching
        }
        val p = prestamoPropio(prestamoId, docenteId)
        if (p.devolucion != null) throw ReglaNegocio("Este préstamo ya fue cerrado")
        prestamoDao.actualizar(p.copy(devolucionAvisada = Fechas.ahoraMillis(), retiroConfirmado = true))
    }

    private suspend fun prestamoPropio(prestamoId: Long, docenteId: Long): Prestamo {
        val p = prestamoDao.porId(prestamoId) ?: throw ReglaNegocio("Préstamo no encontrado")
        if (p.docenteId != docenteId) throw ReglaNegocio("Este préstamo no está a tu nombre")
        return p
    }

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
                retiro = Fechas.ahoraMillis(), condicionEntrega = condicion,
                observacionesEntrega = observaciones.trim(), entregadoPorId = encargadoId
            )
        )
        equipoDao.cambiarEstado(e.id, EstadoEquipo.PRESTADO)
    }

    private fun parteFoto(archivo: File): MultipartBody.Part =
        MultipartBody.Part.createFormData("foto", archivo.name, archivo.asRequestBody("image/jpeg".toMediaType()))

    private fun guardarFotoLocal(prestamoId: Long, foto: File): String? {
        val carpeta = carpetaFotos ?: return null
        carpeta.mkdirs()
        val destino = File(carpeta, "prestamo_$prestamoId.jpg")
        foto.copyTo(destino, overwrite = true)
        return destino.absolutePath
    }

    private fun validarObservaciones(condicion: Condicion, observaciones: String) {
        if (condicion != Condicion.BUENO && observaciones.isBlank())
            throw ReglaNegocio("Describe el estado del equipo en las observaciones")
    }

    fun contarPrestamos(desde: Long) = prestamoDao.contarDesde(desde)
    fun usoPorTipo(desde: Long) = prestamoDao.usoPorTipo(desde)
    fun usoPorDocente(desde: Long) = prestamoDao.usoPorDocente(desde)
    fun equiposConIncidencias(desde: Long) = prestamoDao.equiposConIncidencias(desde)
    fun ultimasIncidencias(desde: Long) = prestamoDao.observarIncidencias(desde)

    private suspend fun poblarDatosDemo() = db.withTransaction {
        tipoDao.insertarTodos(TIPOS_BASE)
        val cra = usuarioDao.insertar(Usuario(nombre = "Patricia Rojas", correo = "cra@marcelapaz.cl", pin = "1234", rol = Rol.ENCARGADO_CRA))
        val maria = usuarioDao.insertar(Usuario(nombre = "María Fuentes", correo = "mfuentes@marcelapaz.cl", pin = "1111", rol = Rol.DOCENTE))
        val carlos = usuarioDao.insertar(Usuario(nombre = "Carlos Silva", correo = "csilva@marcelapaz.cl", pin = "2222", rol = Rol.DOCENTE))
        val andrea = usuarioDao.insertar(Usuario(nombre = "Andrea Muñoz", correo = "amunoz@marcelapaz.cl", pin = "3333", rol = Rol.DOCENTE))
        usuarioDao.insertar(Usuario(nombre = "Jorge Contreras", correo = "utp@marcelapaz.cl", pin = "5555", rol = Rol.JEFE_UTP))
        usuarioDao.insertar(Usuario(nombre = "Lorena Vega", correo = "admin@marcelapaz.cl", pin = "6666", rol = Rol.ADMINISTRACION))

        fun horario(docente: Long, bloques: IntRange, curso: String, asignatura: String) =
            (1..5).flatMap { dia -> bloques.map { b -> HorarioDocente(docenteId = docente, diaSemana = dia, bloque = b, curso = curso, asignatura = asignatura) } }
        usuarioDao.insertarHorarios(
            horario(maria, 1..2, "7° Básico A", "Lenguaje") + horario(maria, 3..4, "8° Básico B", "Lenguaje") +
                horario(carlos, 1..2, "2° Medio A", "Historia") + horario(carlos, 5..6, "3° Medio B", "Historia") +
                horario(andrea, 3..4, "Kínder A", "Párvulo") + horario(andrea, 7..8, "1° Básico A", "Matemática")
        )

        fun lote(prefijo: String, cantidad: Int, tipo: String, marca: String, modelo: String) =
            (1..cantidad).map { n -> Equipo(codigoInterno = "%s-%02d".format(prefijo, n), tipo = tipo, marca = marca, modelo = modelo) }
        val ids = mutableMapOf<String, Long>()
        (lote("NB", 8, "Notebook", "Lenovo", "ThinkPad E14") +
            lote("TB", 6, "Tablet", "Samsung", "Galaxy Tab A9") +
            lote("PR", 4, "Proyector", "Epson", "PowerLite X49") +
            lote("HD", 6, "Cable HDMI", "Genérico", "3 metros") +
            lote("PA", 2, "Parlante", "JBL", "Flip 6")
            ).forEach { ids[it.codigoInterno] = equipoDao.insertar(it) }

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

        reservaDao.insertar(Reserva(equipoId = ids.getValue("PR-01"), docenteId = carlos, curso = "3° Medio B", fecha = hoy.toString(), bloqueInicio = 5, bloqueFin = 6))
        reservaDao.insertar(Reserva(equipoId = ids.getValue("TB-02"), docenteId = andrea, curso = "1° Básico A", fecha = hoy.toString(), bloqueInicio = 7, bloqueFin = 8))
        reservaDao.insertar(Reserva(equipoId = ids.getValue("NB-01"), docenteId = maria, curso = "8° Básico B", fecha = hoy.plusDays(1).toString(), bloqueInicio = 3, bloqueFin = 4))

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
