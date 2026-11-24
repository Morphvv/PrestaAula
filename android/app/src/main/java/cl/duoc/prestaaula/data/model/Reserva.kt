package cl.duoc.prestaaula.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reservas",
    foreignKeys = [
        ForeignKey(entity = Equipo::class, parentColumns = ["id"], childColumns = ["equipoId"]),
        ForeignKey(entity = Usuario::class, parentColumns = ["id"], childColumns = ["docenteId"])
    ],
    indices = [Index("equipoId"), Index("docenteId"), Index("fecha")]
)
data class Reserva(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val equipoId: Long,
    val docenteId: Long,
    val curso: String,
    val fecha: String,          // formato yyyy-MM-dd
    val bloqueInicio: Int,
    val bloqueFin: Int,
    val estado: EstadoReserva = EstadoReserva.PENDIENTE,
    val creadaEn: Long = System.currentTimeMillis()
)
