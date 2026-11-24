package cl.duoc.prestaaula.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.prestaaula.PrestaAulaApp
import cl.duoc.prestaaula.ui.screens.EquipoDetalleScreen
import cl.duoc.prestaaula.ui.screens.EquipoFormScreen
import cl.duoc.prestaaula.ui.screens.LoginScreen
import cl.duoc.prestaaula.ui.screens.MainScreen

// Rutas de navegacion de la app, el id del equipo viaja como parametro en la ruta
object Rutas {
    const val LOGIN = "login"
    const val MAIN = "main"
    const val EQUIPO = "equipo/{id}"
    const val EQUIPO_FORM = "equipo_form?id={id}"
    fun equipo(id: Long) = "equipo/$id"
    fun equipoForm(id: Long? = null) = if (id == null) "equipo_form" else "equipo_form?id=$id"
}

@Composable
fun AppNavHost() {
    val nav = rememberNavController()
    val sesion = (LocalContext.current.applicationContext as PrestaAulaApp).sesion

    NavHost(navController = nav, startDestination = Rutas.LOGIN) {
        // popUpTo saca el login de la pila, asi el boton atras no vuelve al login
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
                onNuevoEquipo = { nav.navigate(Rutas.equipoForm()) }
            )
        }
        composable(Rutas.EQUIPO, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
            EquipoDetalleScreen(
                onVolver = { nav.popBackStack() },
                onEditar = { nav.navigate(Rutas.equipoForm(it)) }
            )
        }
        // Si no viene id se usa -1, que el formulario entiende como equipo nuevo
        composable(
            Rutas.EQUIPO_FORM,
            arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })
        ) {
            EquipoFormScreen(onVolver = { nav.popBackStack() })
        }
    }
}
