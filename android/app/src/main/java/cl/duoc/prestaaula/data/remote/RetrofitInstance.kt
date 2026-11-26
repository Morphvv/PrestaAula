package cl.duoc.prestaaula.data.remote

import android.os.Build
import cl.duoc.prestaaula.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstance {
    val url: String by lazy {
        BuildConfig.API_URL.ifBlank { if (esEmulador()) "http://10.0.2.2:9050/" else "http://localhost:9050/" }
    }

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(url)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    private fun esEmulador(): Boolean =
        Build.FINGERPRINT.contains("generic") || Build.HARDWARE.contains("ranchu") ||
            Build.HARDWARE.contains("goldfish") || Build.MODEL.contains("sdk_gphone")
}
