package cl.duoc.prestaaula.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "prestamos",
    foreignKeys = [
        ForeignKey(entity = Equipo::class, parentColumns = ["id"], childColumns = ["equipoId"]),
        ForeignKey(entity = Usuario::class, parentColumns = ["id"], childColumns = ["docenteId"])
    ],
    indices = [Index("equipoId"), Index("docenteId"), Index("reservaId")]
)
data class Prestamo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val equipoId: Long,
    val docenteId: Long,
    val reservaId: Long?,
    val curso: String,
    val retiro: Long,
    val devolucion: Long? = null,
    val condicionEntrega: Condicion = Condicion.BUENO,
    val condicionDevolucion: Condicion? = null,
    val observacionesEntrega: String = "",
    val observacionesDevolucion: String = "",
    val entregadoPorId: Long,
    val recibidoPorId: Long? = null,
    val retiroConfirmado: Boolean = false,
    val devolucionAvisada: Long? = null,
    val fotoDevolucion: String? = null
)
