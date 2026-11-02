package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.data.Fechas
import cl.duoc.prestaaula.data.estaAtrasado
import cl.duoc.prestaaula.data.model.Conteo
import cl.duoc.prestaaula.data.model.EstadoEquipo
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.TituloSeccion
import cl.duoc.prestaaula.ui.theme.ColoresEstado
import cl.duoc.prestaaula.ui.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.ui.viewmodel.Periodo
import cl.duoc.prestaaula.ui.viewmodel.ReportesViewModel

// Pantalla de reportes: estado del inventario, atrasos, uso de recursos e incidencias
@Composable
fun ReportesScreen(
    onAbrirEquipo: (Long) -> Unit,
    vm: ReportesViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val periodo by vm.periodo.collectAsStateWithLifecycle()
    val total by vm.totalPrestamos.collectAsStateWithLifecycle()
    val porTipo by vm.usoPorTipo.collectAsStateWithLifecycle()
    val porDocente by vm.usoPorDocente.collectAsStateWithLifecycle()
    val incidenciasEquipo by vm.equiposIncidencias.collectAsStateWithLifecycle()
    val ultimas by vm.ultimasIncidencias.collectAsStateWithLifecycle()
    val inventario by vm.resumenInventario.collectAsStateWithLifecycle()
    val activos by vm.activos.collectAsStateWithLifecycle()
    val atrasados = activos.filter { it.estaAtrasado() }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { TituloSeccion("Inventario en este momento") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Indicador("Disponibles", inventario[EstadoEquipo.DISPONIBLE] ?: 0, ColoresEstado.verde, Modifier.weight(1f))
                Indicador("Prestados", inventario[EstadoEquipo.PRESTADO] ?: 0, ColoresEstado.azul, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Indicador("En mantención", inventario[EstadoEquipo.MANTENCION] ?: 0, ColoresEstado.naranjo, Modifier.weight(1f))
                Indicador("Extraviados", inventario[EstadoEquipo.EXTRAVIADO] ?: 0, ColoresEstado.rojo, Modifier.weight(1f))
            }
        }
        // Solo aparece si hay equipos que no se devolvieron a tiempo
        if (atrasados.isNotEmpty()) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Devoluciones atrasadas (${atrasados.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        atrasados.forEach {
                            Text(
                                "• ${it.codigoEquipo} — ${it.nombreDocente} (${it.prestamo.curso})",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.clickable { onAbrirEquipo(it.prestamo.equipoId) }
                            )
                        }
                    }
                }
            }
        }

        item { TituloSeccion("Uso de recursos") }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Periodo.entries.forEach { p ->
                    FilterChip(selected = periodo == p, onClick = { vm.periodo.value = p }, label = { Text(p.etiqueta) })
                }
            }
        }
        item { Indicador("Préstamos en el período", total, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth()) }
        item { Ranking("Préstamos por tipo de equipo", porTipo) }
        item { Ranking("Docentes que más solicitan", porDocente) }

        item { TituloSeccion("Equipos con incidencias frecuentes") }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    if (incidenciasEquipo.isEmpty()) EstadoVacio("Sin incidencias en el período")
                    incidenciasEquipo.forEach { i ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onAbrirEquipo(i.equipoId) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${i.codigo} · ${i.tipo}", style = MaterialTheme.typography.titleSmall)
                                Text(i.marca, style = MaterialTheme.typography.bodySmall)
                            }
                            Etiqueta(if (i.total == 1) "1 incidencia" else "${i.total} incidencias", ColoresEstado.rojo)
                        }
                    }
                }
            }
        }

        // Cada incidencia muestra el docente que tenia el equipo, asi queda claro quien es responsable
        item { TituloSeccion("Últimas incidencias y su responsable") }
        if (ultimas.isEmpty()) item { EstadoVacio("Sin incidencias registradas") }
        items(ultimas, key = { it.prestamo.id }) { d ->
            val c = d.prestamo.condicionDevolucion
            Card(Modifier.fillMaxWidth().clickable { onAbrirEquipo(d.prestamo.equipoId) }) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${d.codigoEquipo} · ${d.tipoEquipo}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        if (c != null) Etiqueta(c.etiqueta, ColoresEstado.condicion(c))
                    }
                    Text("Responsable: ${d.nombreDocente} (${d.prestamo.curso})", style = MaterialTheme.typography.bodySmall)
                    d.prestamo.devolucion?.let { Text("Devuelto: ${Fechas.fechaHora(it)}", style = MaterialTheme.typography.bodySmall) }
                    if (d.prestamo.observacionesDevolucion.isNotBlank())
                        Text(d.prestamo.observacionesDevolucion, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun Indicador(titulo: String, valor: Int, color: Color, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text("$valor", style = MaterialTheme.typography.headlineMedium, color = color, fontWeight = FontWeight.Bold)
            Text(titulo, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// Grafico de barras simple hecho con LinearProgressIndicator, la barra mas larga es el maximo
@Composable
private fun Ranking(titulo: String, datos: List<Conteo>) {
    val maximo = (datos.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall)
            if (datos.isEmpty()) Text("Sin datos en el período", style = MaterialTheme.typography.bodySmall)
            datos.forEach { d ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(d.etiqueta, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(120.dp))
                    LinearProgressIndicator(
                        progress = { d.total / maximo.toFloat() },
                        modifier = Modifier.weight(1f).height(8.dp)
                    )
                    Text("${d.total}", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
                }
            }
        }
    }
}
