package cl.duoc.prestaaula

import android.app.Application
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.db.AppDatabase
import cl.duoc.prestaaula.data.repository.PrestaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

// Clase que se crea al abrir la app. Aqui armamos el repositorio y la sesion una sola vez
// y los ViewModels los sacan de aca (inyeccion de dependencias manual, sin Hilt)
class PrestaAulaApp : Application() {
    lateinit var repo: PrestaRepository
        private set
    val sesion = Sesion()
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        repo = PrestaRepository(AppDatabase.obtener(this))
        // Se ejecuta en segundo plano para no trabar la pantalla al cargar los datos demo
        appScope.launch { repo.inicializar() }
    }
}
