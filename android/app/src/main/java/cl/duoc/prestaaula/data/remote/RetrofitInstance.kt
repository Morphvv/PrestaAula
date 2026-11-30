package cl.duoc.prestaaula.data.remote

import android.os.Build
import cl.duoc.prestaaula.BuildConfig
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {
    const val URL_EXTERNA = "https://eduforal.com/api/practica/v1/"

    val url: String by lazy {
        BuildConfig.API_URL.ifBlank { if (esEmulador()) "http://10.0.2.2:9050/" else "http://localhost:9050/" }
    }

    private val cliente: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .retryOnConnectionFailure(true)
            .build()
    }

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(url)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    val externa: EquiposApi by lazy {
        Retrofit.Builder()
            .baseUrl(URL_EXTERNA)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EquiposApi::class.java)
    }

    private fun esEmulador(): Boolean =
        Build.FINGERPRINT.contains("generic") || Build.HARDWARE.contains("ranchu") ||
            Build.HARDWARE.contains("goldfish") || Build.MODEL.contains("sdk_gphone")
}
