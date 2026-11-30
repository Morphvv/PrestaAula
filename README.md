# PrestaAula #

# Integrantes:
# Juan Pablo Jofre Carcamo

App Android (Kotlin + Jetpack Compose) para el préstamo de recursos tecnológicos del CRA del Colegio Marcela Paz,
conectada a un backend propio en Spring Boot y a una API externa.

## Funcionalidades

- **Inicio de sesión** con correo y PIN. Cada rol ve sus propias pestañas.
- **Docente**: ve la disponibilidad de equipos por bloque, reserva, cancela sus reservas, confirma el retiro y avisa la devolución.
- **Encargado CRA**: entrega reservas, hace préstamos directos y recibe devoluciones con foto (cámara).
- **Inventario**: búsqueda y filtros por estado y categoría, detalle con historial, agregar, editar, cambiar estado y eliminar equipos.
- **Equipos y stock**: crear, editar y eliminar tipos de equipo, y agregar o quitar unidades.
- **Personas**: agregar personas eligiendo su rol, editarlas, quitarlas y buscarlas por nombre o categoría.
- **Reportes** (Jefe UTP y Administración): préstamos por período, uso por tipo y por docente, incidencias.
- **API externa EduForal**: equipos (búsqueda, filtro de disponibles y consulta por ID) y productos que se pueden agregar al inventario.

## Endpoints utilizados

### Microservicio propio (Spring Boot, puerto 9050)

Base: `http://localhost:9050/api/v1`

| Método | Ruta | Uso |
|---|---|---|
| POST | `/usuarios/login` | Iniciar sesión |
| GET, POST | `/usuarios` | Listar y agregar personas |
| PUT, DELETE | `/usuarios/{id}` | Editar y quitar una persona |
| GET | `/horarios` | Horario de los docentes |
| GET, POST | `/tipos` | Listar y agregar tipos de equipo |
| PUT, DELETE | `/tipos/{id}` | Editar y eliminar un tipo |
| GET, POST | `/equipos` | Listar y agregar equipos |
| PUT, DELETE | `/equipos/{id}` | Editar y eliminar un equipo |
| PUT | `/equipos/{id}/estado?estado=` | Cambiar estado |
| POST, DELETE | `/equipos/stock` | Agregar y quitar stock |
| GET, POST | `/reservas` | Listar y reservar |
| PUT | `/reservas/{id}/cancelar?docenteId=` | Cancelar reserva |
| GET, POST | `/prestamos` | Listar y préstamo directo |
| POST | `/prestamos/entrega` | Entregar equipo reservado |
| PUT | `/prestamos/{id}/devolucion` | Recibir devolución |
| POST | `/prestamos/{id}/foto` | Subir la foto de la devolución |
| PUT | `/prestamos/{id}/confirmar?docenteId=` | Docente confirma el retiro |
| PUT | `/prestamos/{id}/aviso?docenteId=` | Docente avisa la devolución |

### API externa (EduForal)

Base: `https://eduforal.com/api/practica/v1/` (se consume con Retrofit)

| Método | Ruta | Uso |
|---|---|---|
| GET | `/equipos?q=&disponible=` | Listar equipos, buscar por nombre y filtrar por disponibilidad |
| GET | `/equipos/{id}` | Consultar un equipo por ID |
| GET | `/productos?q=&categoria=` | Listar productos, buscar y filtrar por categoría |

## Cómo ejecutar

Requisitos: Android Studio. Si no está instalado, JDK 21 ([adoptium.net](https://adoptium.net)).
MySQL (XAMPP) es opcional.

1. (Opcional) Encender MySQL en XAMPP. Si no está encendido, el backend usa una base local.
2. Backend: doble clic en `backend\iniciar.bat` y esperar el mensaje `Started PrestaAulaApplication`.
3. App: en Android Studio, **File › Open** y elegir la carpeta `android`.
4. Ejecutar en el emulador e ingresar con un usuario de prueba (ver `android/README.md`).

El backend usa el puerto 9050. La API externa necesita internet.

## Pruebas

- App: doble clic en `android\pruebas.bat`. Corre las pruebas (JUnit + MockK) y abre el informe de cobertura
  (`android/app/build/reports/jacoco/coberturaPruebas/html/index.html`), que mide ViewModel y Repository.
- Backend: doble clic en `backend\pruebas.bat` (JUnit 5 + Mockito).

## APK firmado

- APK: `apk/PrestaAula.apk`
- Llave: `android/keystore/prestaaula.jks` (alias `prestaaula`, contraseña `prestaaula2026`)
- Configuración: `signingConfigs` en `android/app/build.gradle.kts`

Para generarlo de nuevo: doble clic en `android\generar-apk.bat` (o **Build › Generate Signed App Bundle / APK** en Android Studio).

![APK firmado](docs/apk-firmado.png)

![Llave .jks](docs/jks.png)
