package cl.duoc.prestaaula.data.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tipos_equipo",
    indices = [Index(value = ["nombre"], unique = true), Index(value = ["prefijo"], unique = true)]
)
data class TipoEquipo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val prefijo: String
)

data class TipoConStock(
    @Embedded val tipo: TipoEquipo,
    val total: Int,
    val disponibles: Int
)

val TIPOS_BASE = listOf(
    TipoEquipo(nombre = "Notebook", prefijo = "NB"),
    TipoEquipo(nombre = "Tablet", prefijo = "TB"),
    TipoEquipo(nombre = "Proyector", prefijo = "PR"),
    TipoEquipo(nombre = "Cable HDMI", prefijo = "HD"),
    TipoEquipo(nombre = "Parlante", prefijo = "PA"),
    TipoEquipo(nombre = "Cámara documental", prefijo = "CD")
)
