package cl.duoc.prestaaula.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import cl.duoc.prestaaula.data.model.Condicion
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.data.model.EstadoReserva

private val Claro = lightColorScheme(
    primary = Color(0xFF1B4F8A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E3FF),
    onPrimaryContainer = Color(0xFF001C3B),
    secondary = Color(0xFF2E7D6B),
    secondaryContainer = Color(0xFFCDEDE3),
    tertiary = Color(0xFFB26A00),
    background = Color(0xFFF7F8FC),
    surface = Color(0xFFF7F8FC)
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFFA7C8FF),
    primaryContainer = Color(0xFF00468A),
    secondary = Color(0xFF9FD4C3),
    tertiary = Color(0xFFFFB866)
)

// Usa el tema claro u oscuro segun la configuracion del celular
@Composable
fun PrestaAulaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro, content = content)
}

// Colores de las etiquetas segun el estado, verde es bueno y rojo es problema
object ColoresEstado {
    val verde = Color(0xFF2E7D32)
    val azul = Color(0xFF1565C0)
    val naranjo = Color(0xFFEF6C00)
    val rojo = Color(0xFFC62828)
    val gris = Color(0xFF616161)

    fun equipo(e: EstadoEquipo): Color = when (e) {
        EstadoEquipo.DISPONIBLE -> verde
        EstadoEquipo.PRESTADO -> azul
        EstadoEquipo.MANTENCION -> naranjo
        EstadoEquipo.EXTRAVIADO -> rojo
        EstadoEquipo.DE_BAJA -> gris
    }

    fun condicion(c: Condicion): Color = when (c) {
        Condicion.BUENO -> verde
        Condicion.CON_OBSERVACIONES -> naranjo
        Condicion.DANADO, Condicion.INCOMPLETO, Condicion.EXTRAVIADO -> rojo
    }

    fun reserva(e: EstadoReserva): Color = when (e) {
        EstadoReserva.PENDIENTE -> azul
        EstadoReserva.RETIRADA -> naranjo
        EstadoReserva.FINALIZADA -> verde
        EstadoReserva.CANCELADA, EstadoReserva.NO_RETIRADA -> gris
    }
}
