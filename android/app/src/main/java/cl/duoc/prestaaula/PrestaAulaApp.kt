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

class PrestaAulaApp : Application() {
    lateinit var repo: PrestaRepository
        private set
    val sesion = Sesion()
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val api = if (BuildConfig.USAR_API) RetrofitInstance.api else null
        repo = PrestaRepository(AppDatabase.obtener(this), api, File(filesDir, "fotos"), RetrofitInstance.externa)
        appScope.launch { repo.inicializar() }
    }
}
