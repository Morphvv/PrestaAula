package cl.duoc.prestaaula.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "horarios_docente",
    foreignKeys = [ForeignKey(entity = Usuario::class, parentColumns = ["id"], childColumns = ["docenteId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("docenteId")]
)
data class HorarioDocente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val docenteId: Long,
    val diaSemana: Int,         // 1 es lunes y 5 es viernes
    val bloque: Int,
    val curso: String,
    val asignatura: String
)
