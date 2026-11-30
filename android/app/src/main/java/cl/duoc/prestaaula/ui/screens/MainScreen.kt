@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.model.Rol
import cl.duoc.prestaaula.viewmodel.AppViewModelProvider
import cl.duoc.prestaaula.viewmodel.MainViewModel

enum class Pestana(val titulo: String, val icono: ImageVector) {
    DISPONIBILIDAD("Disponibilidad", Icons.Filled.EventAvailable),
    MIS_RESERVAS("Mis reservas", Icons.AutoMirrored.Filled.Assignment),
    MIS_PRESTAMOS("Mis préstamos", Icons.Filled.SwapHoriz),
    PRESTAMOS("Préstamos", Icons.Filled.SwapHoriz),
    INVENTARIO("Inventario", Icons.Filled.Inventory2),
    REPORTES("Reportes", Icons.Filled.Assessment),
    PERSONAS("Personas", Icons.Filled.Groups)
}

fun pestanasPara(rol: Rol): List<Pestana> = when (rol) {
    Rol.DOCENTE -> listOf(Pestana.DISPONIBILIDAD, Pestana.MIS_RESERVAS, Pestana.MIS_PRESTAMOS)
    Rol.ENCARGADO_CRA -> listOf(Pestana.PRESTAMOS, Pestana.DISPONIBILIDAD, Pestana.INVENTARIO, Pestana.REPORTES, Pestana.PERSONAS)
    Rol.JEFE_UTP, Rol.ADMINISTRACION -> listOf(Pestana.REPORTES, Pestana.INVENTARIO, Pestana.DISPONIBILIDAD, Pestana.PERSONAS)
}

@Composable
fun MainScreen(
    sesion: Sesion,
    onCerrarSesion: () -> Unit,
    onAbrirEquipo: (Long) -> Unit,
    onNuevoEquipo: () -> Unit,
    onAbrirStock: () -> Unit,
    onAbrirApiExterna: () -> Unit,
    vm: MainViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val usuario by sesion.usuario.collectAsStateWithLifecycle()
    val u = usuario ?: return
    val pestanas = remember(u.rol) { pestanasPara(u.rol) }
    var indice by rememberSaveable { mutableIntStateOf(0) }
    val actual = pestanas[indice.coerceIn(0, pestanas.lastIndex)]

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(actual.titulo)
                        Text(
                            "${u.nombre} · ${u.rol.etiqueta}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (vm.usaApi) {
                        IconButton(onClick = { vm.actualizar() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                        }
                    }
                    IconButton(onClick = onCerrarSesion) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                pestanas.forEachIndexed { i, p ->
                    NavigationBarItem(
                        selected = p == actual,
                        onClick = { indice = i },
                        icon = { Icon(p.icono, contentDescription = null) },
                        label = { Text(p.titulo) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (actual) {
                Pestana.DISPONIBILIDAD -> DisponibilidadScreen()
                Pestana.MIS_RESERVAS -> MisReservasScreen()
                Pestana.MIS_PRESTAMOS -> MisPrestamosScreen()
                Pestana.PRESTAMOS -> PrestamosCraScreen()
                Pestana.INVENTARIO -> InventarioScreen(
                    puedeEditar = u.rol == Rol.ENCARGADO_CRA,
                    onAbrirEquipo = onAbrirEquipo,
                    onNuevoEquipo = onNuevoEquipo,
                    onAbrirStock = onAbrirStock,
                    onAbrirApiExterna = onAbrirApiExterna
                )
                Pestana.REPORTES -> ReportesScreen(onAbrirEquipo = onAbrirEquipo)
                Pestana.PERSONAS -> PersonasScreen()
            }
        }
    }
}
