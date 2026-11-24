package cl.duoc.prestaaula

import android.app.Application
import cl.duoc.prestaaula.data.Sesion
import cl.duoc.prestaaula.data.local.AppDatabase
import cl.duoc.prestaaula.data.remote.RetrofitInstance
import cl.duoc.prestaaula.repository.PrestaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

// Clase que se crea al abrir la app. Aqui armamos el repositorio y la sesion una sola vez
// y los ViewModels los sacan de aca (inyeccion de dependencias manual, sin Hilt)
class PrestaAulaApp : Application() {
    lateinit var repo: PrestaRepository
        private set
    val sesion = Sesion()
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Con USAR_API en false la app trabaja solo con la base local
        val api = if (BuildConfig.USAR_API) RetrofitInstance.api else null
        repo = PrestaRepository(AppDatabase.obtener(this), api, File(filesDir, "fotos"))
        // Se ejecuta en segundo plano para no trabar la pantalla mientras carga los datos
        appScope.launch { repo.inicializar() }
    }
}
