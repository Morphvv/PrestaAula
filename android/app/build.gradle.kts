plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "cl.duoc.prestaaula"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.duoc.prestaaula"
        // API 26 es Android 8.0, la necesitamos por java.time
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        // true usa el backend Spring Boot, false trabaja solo con Room
        buildConfigField("boolean", "USAR_API", "true")
        // Vacio elige solo: 10.0.2.2 en el emulador y localhost en un celular por USB (conectar-celular.bat).
        // Para un celular por wifi, poner la IP del PC, por ejemplo "http://192.168.1.10:9050/"
        buildConfigField("String", "API_URL", "\"\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose para la interfaz
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // Room para la base de datos local, KSP genera el codigo de los DAO
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Retrofit para consumir la API REST, Gson convierte el JSON a las clases del modelo
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.okhttp)

    // Coil muestra las fotos de las devoluciones (desde el archivo o desde el backend)
    implementation(libs.coil.compose)

    debugImplementation(libs.androidx.ui.tooling)

    // Pruebas unitarias: JUnit, MockK para simular dependencias,
    // coroutines-test para los ViewModels y MockWebServer para la API
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockwebserver)
}
