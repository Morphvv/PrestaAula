package cl.duoc.prestaaula.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.prestaaula.PrestaAulaApp
import cl.duoc.prestaaula.ui.screens.ApiExternaScreen
import cl.duoc.prestaaula.ui.screens.EquipoDetalleScreen
import cl.duoc.prestaaula.ui.screens.EquipoFormScreen
import cl.duoc.prestaaula.ui.screens.LoginScreen
import cl.duoc.prestaaula.ui.screens.MainScreen
import cl.duoc.prestaaula.ui.screens.StockScreen

object Rutas {
    const val LOGIN = "login"
    const val MAIN = "main"
    const val EQUIPO = "equipo/{id}"
    const val EQUIPO_FORM = "equipo_form?id={id}"
    const val STOCK = "stock"
    const val API_EXTERNA = "api_externa"
    fun equipo(id: Long) = "equipo/$id"
    fun equipoForm(id: Long? = null) = if (id == null) "equipo_form" else "equipo_form?id=$id"
}

@Composable
fun AppNavHost() {
    val nav = rememberNavController()
    val sesion = (LocalContext.current.applicationContext as PrestaAulaApp).sesion

    NavHost(navController = nav, startDestination = Rutas.LOGIN) {
        composable(Rutas.LOGIN) {
            LoginScreen(onIngresar = {
                nav.navigate(Rutas.MAIN) { popUpTo(Rutas.LOGIN) { inclusive = true } }
            })
        }
        composable(Rutas.MAIN) {
            MainScreen(
                sesion = sesion,
                onCerrarSesion = {
                    nav.navigate(Rutas.LOGIN) { popUpTo(Rutas.MAIN) { inclusive = true } }
                    sesion.cerrar()
                },
                onAbrirEquipo = { nav.navigate(Rutas.equipo(it)) },
                onNuevoEquipo = { nav.navigate(Rutas.equipoForm()) },
                onAbrirStock = { nav.navigate(Rutas.STOCK) },
                onAbrirApiExterna = { nav.navigate(Rutas.API_EXTERNA) }
            )
        }
        composable(Rutas.STOCK) {
            StockScreen(onVolver = { nav.popBackStack() })
        }
        composable(Rutas.API_EXTERNA) {
            ApiExternaScreen(onVolver = { nav.popBackStack() })
        }
        composable(Rutas.EQUIPO, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
            EquipoDetalleScreen(
                onVolver = { nav.popBackStack() },
                onEditar = { nav.navigate(Rutas.equipoForm(it)) }
            )
        }
        composable(
            Rutas.EQUIPO_FORM,
            arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })
        ) {
            EquipoFormScreen(onVolver = { nav.popBackStack() })
        }
    }
}
