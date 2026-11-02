@file:OptIn(ExperimentalLayoutApi::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.Horario
import cl.duoc.prestaaula.data.estaAtrasado
import cl.duoc.prestaaula.data.model.EstadoReserva
import cl.duoc.prestaaula.data.model.PrestamoDetalle
import cl.duoc.prestaaula.data.model.ReservaDetalle
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.IconoTipo
import cl.duoc.prestaaula.ui.components.TituloSeccion
import cl.duoc.prestaaula.ui.theme.ColoresEstado
import cl.duoc.prestaaula.ui.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.ui.viewmodel.DocenteViewModel

// Pestaña Mis reservas: las vigentes arriba y las de las ultimas dos semanas abajo
@Composable
fun MisReservasScreen(vm: DocenteViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val reservas by vm.reservas.collectAsStateWithLifecycle()
    val vigentes = reservas.filter { it.reserva.estado == EstadoReserva.PENDIENTE || it.reserva.estado == EstadoReserva.RETIRADA }
    val anteriores = reservas.filterNot { it in vigentes }
        .sortedWith(compareByDescending<ReservaDetalle> { it.reserva.fecha }.thenByDescending { it.reserva.bloqueInicio })
    var aCancelar by remember { mutableStateOf<ReservaDetalle?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { TituloSeccion("Próximas y en curso") }
        if (vigentes.isEmpty()) item { EstadoVacio("No tienes reservas próximas.\nRevisa la pestaña Disponibilidad para reservar.") }
        // Solo se pueden cancelar las reservas que aun no se retiran
        items(vigentes, key = { it.reserva.id }) { r ->
            TarjetaReserva(r, onCancelar = if (r.reserva.estado == EstadoReserva.PENDIENTE) ({ aCancelar = r }) else null)
        }
        if (anteriores.isNotEmpty()) {
            item { TituloSeccion("Últimas dos semanas") }
            items(anteriores, key = { it.reserva.id }) { r -> TarjetaReserva(r, onCancelar = null) }
        }
    }

    aCancelar?.let { r ->
        AlertDialog(
            onDismissRequest = { aCancelar = null },
            title = { Text("¿Cancelar reserva?") },
            text = { Text("${r.codigoEquipo} · ${Fechas.corta(r.reserva.fecha)} · ${Horario.rango(r.reserva.bloqueInicio, r.reserva.bloqueFin)}\nEl equipo quedará libre para otros docentes.") },
            confirmButton = { Button(onClick = { vm.cancelar(r.reserva.id); aCancelar = null }) { Text("Sí, cancelar") } },
            dismissButton = { TextButton(onClick = { aCancelar = null }) { Text("Volver") } }
        )
    }
}

@Composable
private fun TarjetaReserva(r: ReservaDetalle, onCancelar: (() -> Unit)?) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoTipo(r.tipoEquipo)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${r.codigoEquipo} · ${r.tipoEquipo}", style = MaterialTheme.typography.titleSmall)
                Text("${Fechas.corta(r.reserva.fecha)} · ${Horario.rango(r.reserva.bloqueInicio, r.reserva.bloqueFin)}", style = MaterialTheme.typography.bodySmall)
                Text("Curso: ${r.reserva.curso}", style = MaterialTheme.typography.bodySmall)
                Etiqueta(r.reserva.estado.etiqueta, ColoresEstado.reserva(r.reserva.estado), Modifier.padding(top = 4.dp))
            }
            if (onCancelar != null) TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    }
}

// Pestaña Mis prestamos: equipos que el docente tiene en su poder y los ya devueltos
@Composable
fun MisPrestamosScreen(vm: DocenteViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val prestamos by vm.prestamos.collectAsStateWithLifecycle()
    val activos = prestamos.filter { it.prestamo.devolucion == null }
    val cerrados = prestamos.filter { it.prestamo.devolucion != null }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { TituloSeccion("Equipos a tu cargo") }
        if (activos.isEmpty()) item { EstadoVacio("No tienes equipos en tu poder.") }
        items(activos, key = { it.prestamo.id }) { p ->
            TarjetaPrestamoDocente(p, { vm.confirmarRetiro(p.prestamo.id) }, { vm.avisarDevolucion(p.prestamo.id) })
        }
        if (cerrados.isNotEmpty()) {
            item { TituloSeccion("Devoluciones registradas") }
            items(cerrados, key = { it.prestamo.id }) { p -> TarjetaPrestamoDocente(p, {}, {}) }
        }
    }
}

@Composable
private fun TarjetaPrestamoDocente(d: PrestamoDetalle, onConfirmar: () -> Unit, onAvisar: () -> Unit) {
    val p = d.prestamo
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoTipo(d.tipoEquipo)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${d.codigoEquipo} · ${d.tipoEquipo}", style = MaterialTheme.typography.titleSmall)
                    Text("Curso ${p.curso} · retirado ${Fechas.fechaHora(p.retiro)}", style = MaterialTheme.typography.bodySmall)
                    Text("Entregado: ${p.condicionEntrega.etiqueta.lowercase()}" + if (p.observacionesEntrega.isNotBlank()) " (${p.observacionesEntrega})" else "", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (p.devolucion == null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (d.estaAtrasado()) Etiqueta("Devolución atrasada", ColoresEstado.rojo)
                    if (p.retiroConfirmado) Etiqueta("Retiro confirmado", ColoresEstado.verde)
                    if (p.devolucionAvisada != null) Etiqueta("Devolución avisada · pendiente revisión CRA", ColoresEstado.azul)
                }
                // Los botones desaparecen una vez que el docente ya hizo esa accion
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!p.retiroConfirmado) OutlinedButton(onClick = onConfirmar) { Text("Confirmar retiro") }
                    if (p.devolucionAvisada == null) Button(onClick = onAvisar) { Text("Ya lo devolví") }
                }
            } else {
                val c = p.condicionDevolucion
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Devuelto ${Fechas.fechaHora(p.devolucion)}", style = MaterialTheme.typography.bodySmall)
                    if (c != null) Etiqueta(c.etiqueta, ColoresEstado.condicion(c))
                }
                if (p.observacionesDevolucion.isNotBlank())
                    Text("Obs. CRA: ${p.observacionesDevolucion}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
