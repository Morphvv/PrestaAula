package cl.duoc.prestaaula.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "equipos", indices = [Index(value = ["codigoInterno"], unique = true)])
data class Equipo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val codigoInterno: String,
    val tipo: String,
    val marca: String,
    val modelo: String = "",
    val estado: EstadoEquipo = EstadoEquipo.DISPONIBLE,
    val notas: String = ""
)
