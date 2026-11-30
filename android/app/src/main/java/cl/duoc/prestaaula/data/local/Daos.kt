package cl.duoc.prestaaula.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import cl.duoc.prestaaula.data.model.Conteo
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.EstadoReserva
import cl.duoc.prestaaula.data.model.HorarioDocente
import cl.duoc.prestaaula.data.model.IncidenciaEquipo
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.model.PrestamoDetalle
import cl.duoc.prestaaula.data.model.Reserva
import cl.duoc.prestaaula.data.model.ReservaDetalle
import cl.duoc.prestaaula.data.model.TipoConStock
import cl.duoc.prestaaula.data.model.TipoEquipo
import cl.duoc.prestaaula.data.model.Usuario
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {
    @Insert
    suspend fun insertar(usuario: Usuario): Long

    @Insert
    suspend fun insertarHorarios(horarios: List<HorarioDocente>)

    @Query("SELECT * FROM usuarios WHERE lower(correo) = lower(:correo) AND pin = :pin AND activo = 1 LIMIT 1")
    suspend fun login(correo: String, pin: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE rol = 'DOCENTE' AND activo = 1 ORDER BY nombre")
    fun observarDocentes(): Flow<List<Usuario>>

    @Query("SELECT * FROM usuarios WHERE activo = 1 ORDER BY nombre")
    fun observarPersonas(): Flow<List<Usuario>>

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun porId(id: Long): Usuario?

    @Query("SELECT COUNT(*) > 0 FROM usuarios WHERE lower(correo) = lower(:correo)")
    suspend fun existeCorreo(correo: String): Boolean

    @Query("SELECT COUNT(*) > 0 FROM usuarios WHERE lower(correo) = lower(:correo) AND id != :id")
    suspend fun existeCorreoDeOtro(correo: String, id: Long): Boolean

    @Update
    suspend fun actualizar(usuario: Usuario)

    @Query("UPDATE usuarios SET activo = 0 WHERE id = :id")
    suspend fun desactivar(id: Long)

    @Query("DELETE FROM usuarios WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int

    @Query("SELECT * FROM horarios_docente WHERE docenteId = :docenteId AND diaSemana = :dia ORDER BY bloque")
    suspend fun horarioDelDia(docenteId: Long, dia: Int): List<HorarioDocente>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(usuarios: List<Usuario>)

    @Query("DELETE FROM usuarios")
    suspend fun borrarTodos()

    @Query("DELETE FROM horarios_docente")
    suspend fun borrarHorarios()

    @Query("DELETE FROM horarios_docente WHERE docenteId = :docenteId")
    suspend fun borrarHorariosDe(docenteId: Long)
}

@Dao
interface TipoEquipoDao {
    @Query(
        """SELECT t.*,
                  (SELECT COUNT(*) FROM equipos e WHERE lower(e.tipo) = lower(t.nombre) AND e.estado != 'DE_BAJA') AS total,
                  (SELECT COUNT(*) FROM equipos e WHERE lower(e.tipo) = lower(t.nombre) AND e.estado = 'DISPONIBLE') AS disponibles
           FROM tipos_equipo t ORDER BY t.nombre"""
    )
    fun observarConStock(): Flow<List<TipoConStock>>

    @Query("SELECT * FROM tipos_equipo WHERE id = :id")
    suspend fun porId(id: Long): TipoEquipo?

    @Query("SELECT * FROM tipos_equipo WHERE lower(nombre) = lower(:nombre) LIMIT 1")
    suspend fun porNombre(nombre: String): TipoEquipo?

    @Query("SELECT COUNT(*) > 0 FROM tipos_equipo WHERE lower(nombre) = lower(:nombre)")
    suspend fun existeNombre(nombre: String): Boolean

    @Query("SELECT COUNT(*) > 0 FROM tipos_equipo WHERE upper(prefijo) = upper(:prefijo)")
    suspend fun existePrefijo(prefijo: String): Boolean

    @Query("SELECT COUNT(*) > 0 FROM tipos_equipo WHERE lower(nombre) = lower(:nombre) AND id != :id")
    suspend fun existeNombreDeOtro(nombre: String, id: Long): Boolean

    @Query("SELECT COUNT(*) > 0 FROM tipos_equipo WHERE upper(prefijo) = upper(:prefijo) AND id != :id")
    suspend fun existePrefijoDeOtro(prefijo: String, id: Long): Boolean

    @Insert
    suspend fun insertar(tipo: TipoEquipo): Long

    @Update
    suspend fun actualizar(tipo: TipoEquipo)

    @Query("DELETE FROM tipos_equipo WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(tipos: List<TipoEquipo>)

    @Query("DELETE FROM tipos_equipo")
    suspend fun borrarTodos()
}

@Dao
interface EquipoDao {
    @Query("SELECT * FROM equipos ORDER BY tipo, codigoInterno")
    fun observarTodos(): Flow<List<Equipo>>

    @Query("SELECT * FROM equipos WHERE id = :id")
    fun observar(id: Long): Flow<Equipo?>

    @Query("SELECT * FROM equipos WHERE id = :id")
    suspend fun porId(id: Long): Equipo?

    @Insert
    suspend fun insertar(equipo: Equipo): Long

    @Update
    suspend fun actualizar(equipo: Equipo)

    @Query("UPDATE equipos SET estado = :estado WHERE id = :id")
    suspend fun cambiarEstado(id: Long, estado: EstadoEquipo)

    @Query("DELETE FROM equipos WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Query("UPDATE equipos SET tipo = :nuevo WHERE lower(tipo) = lower(:anterior)")
    suspend fun renombrarTipo(anterior: String, nuevo: String)

    @Query("SELECT COUNT(*) FROM equipos WHERE lower(tipo) = lower(:tipo)")
    suspend fun contarDeTipo(tipo: String): Int

    @Query("SELECT * FROM equipos WHERE lower(tipo) = lower(:tipo)")
    suspend fun deTipo(tipo: String): List<Equipo>

    @Query("SELECT codigoInterno FROM equipos WHERE codigoInterno LIKE :prefijo || '%'")
    suspend fun codigosConPrefijo(prefijo: String): List<String>

    @Query("SELECT * FROM equipos WHERE lower(tipo) = lower(:tipo) AND estado = 'DISPONIBLE' ORDER BY codigoInterno DESC")
    suspend fun disponiblesDeTipo(tipo: String): List<Equipo>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(equipos: List<Equipo>)

    @Query("DELETE FROM equipos")
    suspend fun borrarTodos()
}

const val SQL_RESERVA_DETALLE = """
    SELECT r.*, e.codigoInterno AS codigoEquipo, e.tipo AS tipoEquipo, e.marca AS marcaEquipo,
           u.nombre AS nombreDocente
    FROM reservas r
    INNER JOIN equipos e ON e.id = r.equipoId
    INNER JOIN usuarios u ON u.id = r.docenteId
"""

@Dao
interface ReservaDao {
    @Insert
    suspend fun insertar(reserva: Reserva): Long

    @Query("SELECT * FROM reservas WHERE id = :id")
    suspend fun porId(id: Long): Reserva?

    @Query("UPDATE reservas SET estado = :estado WHERE id = :id")
    suspend fun cambiarEstado(id: Long, estado: EstadoReserva)

    @Query(
        """SELECT COUNT(*) FROM reservas
           WHERE equipoId = :equipoId AND fecha = :fecha
             AND estado IN ('PENDIENTE', 'RETIRADA')
             AND bloqueInicio <= :fin AND bloqueFin >= :inicio"""
    )
    suspend fun contarChoques(equipoId: Long, fecha: String, inicio: Int, fin: Int): Int

    @Query(SQL_RESERVA_DETALLE + " WHERE r.fecha = :fecha AND r.estado IN ('PENDIENTE', 'RETIRADA')")
    fun observarActivasPorFecha(fecha: String): Flow<List<ReservaDetalle>>

    @Query(SQL_RESERVA_DETALLE + " WHERE r.docenteId = :docenteId AND r.fecha >= :desde ORDER BY r.fecha, r.bloqueInicio")
    fun observarDeDocente(docenteId: Long, desde: String): Flow<List<ReservaDetalle>>

    @Query(SQL_RESERVA_DETALLE + " WHERE r.fecha = :fecha AND r.estado = 'PENDIENTE' ORDER BY r.bloqueInicio")
    fun observarPendientesDelDia(fecha: String): Flow<List<ReservaDetalle>>

    @Query("UPDATE reservas SET estado = 'NO_RETIRADA' WHERE estado = 'PENDIENTE' AND fecha < :hoy")
    suspend fun marcarNoRetiradas(hoy: String)

    @Query("SELECT COUNT(*) FROM reservas WHERE equipoId = :equipoId")
    suspend fun contarDeEquipo(equipoId: Long): Int

    @Query("SELECT COUNT(*) FROM reservas WHERE docenteId = :docenteId")
    suspend fun contarDeDocente(docenteId: Long): Int

    @Query("UPDATE reservas SET estado = 'CANCELADA' WHERE docenteId = :docenteId AND estado = 'PENDIENTE'")
    suspend fun cancelarPendientesDeDocente(docenteId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodas(reservas: List<Reserva>)

    @Query("DELETE FROM reservas")
    suspend fun borrarTodas()
}

const val SQL_PRESTAMO_DETALLE = """
    SELECT p.*, e.codigoInterno AS codigoEquipo, e.tipo AS tipoEquipo, e.marca AS marcaEquipo,
           u.nombre AS nombreDocente, r.fecha AS fechaReserva, r.bloqueFin AS bloqueFinReserva
    FROM prestamos p
    INNER JOIN equipos e ON e.id = p.equipoId
    INNER JOIN usuarios u ON u.id = p.docenteId
    LEFT JOIN reservas r ON r.id = p.reservaId
"""

@Dao
interface PrestamoDao {
    @Insert
    suspend fun insertar(prestamo: Prestamo): Long

    @Update
    suspend fun actualizar(prestamo: Prestamo)

    @Query("SELECT * FROM prestamos WHERE id = :id")
    suspend fun porId(id: Long): Prestamo?

    @Query("SELECT * FROM prestamos WHERE equipoId = :equipoId AND devolucion IS NULL LIMIT 1")
    suspend fun activoDeEquipo(equipoId: Long): Prestamo?

    @Query("SELECT COUNT(*) FROM prestamos WHERE equipoId = :equipoId")
    suspend fun contarDeEquipo(equipoId: Long): Int

    @Query("SELECT COUNT(*) FROM prestamos WHERE docenteId = :docenteId")
    suspend fun contarDeDocente(docenteId: Long): Int

    @Query("SELECT COUNT(*) FROM prestamos WHERE docenteId = :docenteId AND devolucion IS NULL")
    suspend fun contarActivosDeDocente(docenteId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(prestamos: List<Prestamo>)

    @Query("DELETE FROM prestamos")
    suspend fun borrarTodos()

    @Query(SQL_PRESTAMO_DETALLE + " WHERE p.devolucion IS NULL ORDER BY p.retiro")
    fun observarActivos(): Flow<List<PrestamoDetalle>>

    @Query(SQL_PRESTAMO_DETALLE + " WHERE p.docenteId = :docenteId ORDER BY p.retiro DESC LIMIT 50")
    fun observarDeDocente(docenteId: Long): Flow<List<PrestamoDetalle>>

    @Query(SQL_PRESTAMO_DETALLE + " WHERE p.equipoId = :equipoId ORDER BY p.retiro DESC")
    fun observarHistorialEquipo(equipoId: Long): Flow<List<PrestamoDetalle>>

    @Query(SQL_PRESTAMO_DETALLE + " WHERE p.condicionDevolucion IS NOT NULL AND p.condicionDevolucion != 'BUENO' AND p.retiro >= :desde ORDER BY p.devolucion DESC LIMIT 30")
    fun observarIncidencias(desde: Long): Flow<List<PrestamoDetalle>>

    @Query("SELECT COUNT(*) FROM prestamos WHERE retiro >= :desde")
    fun contarDesde(desde: Long): Flow<Int>

    @Query(
        """SELECT e.tipo AS etiqueta, COUNT(p.id) AS total FROM prestamos p
           INNER JOIN equipos e ON e.id = p.equipoId
           WHERE p.retiro >= :desde GROUP BY e.tipo ORDER BY total DESC"""
    )
    fun usoPorTipo(desde: Long): Flow<List<Conteo>>

    @Query(
        """SELECT u.nombre AS etiqueta, COUNT(p.id) AS total FROM prestamos p
           INNER JOIN usuarios u ON u.id = p.docenteId
           WHERE p.retiro >= :desde GROUP BY u.id ORDER BY total DESC LIMIT 10"""
    )
    fun usoPorDocente(desde: Long): Flow<List<Conteo>>

    @Query(
        """SELECT e.id AS equipoId, e.codigoInterno AS codigo, e.tipo AS tipo, e.marca AS marca,
                  COUNT(p.id) AS total
           FROM prestamos p INNER JOIN equipos e ON e.id = p.equipoId
           WHERE p.condicionDevolucion IS NOT NULL AND p.condicionDevolucion != 'BUENO'
             AND p.retiro >= :desde
           GROUP BY e.id ORDER BY total DESC LIMIT 10"""
    )
    fun equiposConIncidencias(desde: Long): Flow<List<IncidenciaEquipo>>
}
