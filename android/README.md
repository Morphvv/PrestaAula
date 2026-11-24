# PrestaAula — App Android

App en Kotlin con Jetpack Compose para el préstamo de recursos del CRA del Colegio Marcela Paz.
Consume el backend con Retrofit en el puerto 9050.

## Requisitos

- Android Studio Ladybug (2024.2) o más nuevo
- El backend levantado (ver `backend/README.md`)

## Ejecutar

1. En Android Studio, **File › Open** y elegir esta carpeta.
2. Esperar la sincronización de Gradle (la primera vez necesita internet).
3. Ejecutar en un emulador con Android 8.0 o superior.

### Sin emulador (celular por USB)

Si el emulador no abre en el PC:

1. Activar la depuración USB en el celular y conectarlo.
2. Doble clic en `conectar-celular.bat`.
3. Ejecutar la app eligiendo el celular en Android Studio.

`conectar-celular.bat` hay que ejecutarlo cada vez que se conecta el celular.

## Usuarios de prueba

| Perfil | Correo | PIN |
|---|---|---|
| Encargado CRA | cra@marcelapaz.cl | 1234 |
| Docente | mfuentes@marcelapaz.cl | 1111 |
| Docente | csilva@marcelapaz.cl | 2222 |
| Docente | amunoz@marcelapaz.cl | 3333 |
| Jefe UTP | utp@marcelapaz.cl | 5555 |
| Jefe Adm. y Finanzas | admin@marcelapaz.cl | 6666 |

## Configuración (opcional)

En `app/build.gradle.kts`:

| Variable | Por defecto | Uso |
|---|---|---|
| `USAR_API` | `true` | `false` para trabajar sin backend (datos locales con Room) |
| `API_URL` | vacío | Vacío elige solo: `10.0.2.2:9050` en el emulador y `localhost:9050` en el celular por USB. Para un celular por wifi, poner la IP del PC, por ejemplo `http://192.168.1.10:9050/` |

## Cámara

Al recibir una devolución, el Encargado CRA puede tomar una foto del equipo.
La app pide el permiso de cámara la primera vez. En el emulador, para usar la cámara del PC:
**Device Manager › Edit › Advanced › Back camera: Webcam0**.

## Pruebas

Doble clic en `pruebas.bat`, o en una terminal:

```powershell
.\gradlew testDebugUnitTest
```

También desde Android Studio: clic derecho sobre `app/src/test` › **Run Tests**. No necesitan el backend.
Usan una fecha y hora fijas (miércoles 2 de diciembre de 2026, 10:00), así dan el mismo resultado en cualquier PC y a cualquier hora.

- `ApiServiceTest`: cada endpoint con MockWebServer.
- `PrestaRepositoryTest`: reglas, envío al backend y errores, con MockK.
- `*ViewModelTest`: pantallas y mensajes al usuario.

## Si algo falla

| Problema | Solución |
|---|---|
| Gradle pide otro JDK o falla al sincronizar | *Settings › Build Tools › Gradle › Gradle JDK*: elegir **jbr-21** (el que trae Android Studio) |
| "No se pudo conectar con el servidor" | Revisar que el backend esté encendido (`backend\iniciar.bat`). En celular por USB, ejecutar `conectar-celular.bat` |
| El emulador no abre | Usar un celular por USB (ver arriba) |
| `gradlew` falla con un número (por ejemplo `26`) | La terminal usa un Java demasiado nuevo. Usar `pruebas.bat`, o antes de `gradlew`: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"` |
| Falla después de cambiar `build.gradle.kts` | **File › Sync Project with Gradle Files** |

## Estructura de `cl.duoc.prestaaula`

- `data/model/`: entidades y enums
- `data/local/`: Room (base de datos y DAO)
- `data/remote/`: `ApiService`, `RetrofitInstance` y cuerpos de las solicitudes
- `repository/`: acceso a los datos
- `viewmodel/`: un ViewModel por pantalla
- `ui/`: pantallas, componentes, navegación y tema
