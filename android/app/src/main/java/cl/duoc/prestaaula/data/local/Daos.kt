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
import cl.duoc.prestaaula.data.model.Usuario
import kotlinx.coroutines.flow.Flow

// Las funciones que devuelven Flow se actualizan solas cuando cambia la tabla,
// asi la interfaz siempre muestra los datos al dia sin tener que recargar

@Dao
interface UsuarioDao {
    @Insert
    suspend fun insertar(usuario: Usuario): Long

    @Insert
    suspend fun insertarHorarios(horarios: List<HorarioDocente>)

    // Login simple con correo y PIN, el correo se compara sin importar mayusculas
    @Query("SELECT * FROM usuarios WHERE lower(correo) = lower(:correo) AND pin = :pin LIMIT 1")
    suspend fun login(correo: String, pin: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE rol = 'DOCENTE' ORDER BY nombre")
    fun observarDocentes(): Flow<List<Usuario>>

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int

    @Query("SELECT * FROM horarios_docente WHERE docenteId = :docenteId AND diaSemana = :dia ORDER BY bloque")
    suspend fun horarioDelDia(docenteId: Long, dia: Int): List<HorarioDocente>

    // Para reemplazar los datos locales con los del servidor
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(usuarios: List<Usuario>)

    @Query("DELETE FROM usuarios")
    suspend fun borrarTodos()

    @Query("DELETE FROM horarios_docente")
    suspend fun borrarHorarios()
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(equipos: List<Equipo>)

    @Query("DELETE FROM equipos")
    suspend fun borrarTodos()
}

// Consulta base que junta la reserva con el equipo y el docente, se reutiliza en varias queries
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

    // Cuenta las reservas activas del mismo equipo que se cruzan con los bloques pedidos.
    // Dos rangos se cruzan si uno empieza antes de que termine el otro y viceversa.
    // Si devuelve mas de 0 hay choque de horario y no se puede reservar.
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

    // Las reservas de dias pasados que nunca se retiraron quedan como no retiradas
    @Query("UPDATE reservas SET estado = 'NO_RETIRADA' WHERE estado = 'PENDIENTE' AND fecha < :hoy")
    suspend fun marcarNoRetiradas(hoy: String)

    @Query("SELECT COUNT(*) FROM reservas WHERE equipoId = :equipoId")
    suspend fun contarDeEquipo(equipoId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodas(reservas: List<Reserva>)

    @Query("DELETE FROM reservas")
    suspend fun borrarTodas()
}

// Consulta base del prestamo con su equipo, docente y reserva (LEFT JOIN porque puede no tener reserva)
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

    // Un prestamo sin fecha de devolucion significa que el equipo sigue afuera
    @Query("SELECT * FROM prestamos WHERE equipoId = :equipoId AND devolucion IS NULL LIMIT 1")
    suspend fun activoDeEquipo(equipoId: Long): Prestamo?

    @Query("SELECT COUNT(*) FROM prestamos WHERE equipoId = :equipoId")
    suspend fun contarDeEquipo(equipoId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(prestamos: List<Prestamo>)

    @Query("DELETE FROM prestamos")
    suspend fun borrarTodos()

    @Query(SQL_PRESTAMO_DETALLE + " WHERE p.devolucion IS NULL ORDER BY p.retiro")
    fun observarActivos(): Flow<List<PrestamoDetalle>>

    @Query(SQL_PRESTAMO_DETALLE + " WHERE p.docenteId = :docenteId ORDER BY p.retiro DESC LIMIT 50")
    fun observarDeDocente(docenteId: Long): Flow<List<PrestamoDetalle>>

    // Historial completo del equipo, sirve para saber quien fue el responsable de cada daño
    @Query(SQL_PRESTAMO_DETALLE + " WHERE p.equipoId = :equipoId ORDER BY p.retiro DESC")
    fun observarHistorialEquipo(equipoId: Long): Flow<List<PrestamoDetalle>>

    @Query(SQL_PRESTAMO_DETALLE + " WHERE p.condicionDevolucion IS NOT NULL AND p.condicionDevolucion != 'BUENO' AND p.retiro >= :desde ORDER BY p.devolucion DESC LIMIT 30")
    fun observarIncidencias(desde: Long): Flow<List<PrestamoDetalle>>

    // Consultas de los reportes, todas filtran desde la fecha del periodo elegido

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
