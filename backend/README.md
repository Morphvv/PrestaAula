# PrestaAula — Backend

API REST de PrestaAula hecha con Spring Boot.
La app Android la consume en `http://localhost:9050/api/v1`.

## Requisitos

- Java entre 17 y 25. Sirve el que trae Android Studio, `iniciar.bat` lo busca solo.
- MySQL en el puerto 3306 (opcional, por ejemplo XAMPP). Usuario `root` sin contraseña.

## Ejecutar

Doble clic en `iniciar.bat`.

- Si MySQL está encendido, usa la base `prestaaula` (se crea sola).
- Si no, usa una base local en la carpeta `data`, así funciona en cualquier PC sin instalar nada más.

La primera vez descarga Maven y las librerías, por lo que necesita internet y tarda unos minutos.
El backend queda listo cuando aparece `Started PrestaAulaApplication`. Para detenerlo, cerrar la ventana.

Swagger queda en `http://localhost:9050/doc/swagger-ui.html`.

Si el usuario `root` de MySQL tiene contraseña, en una terminal:

```powershell
$env:DB_PASSWORD="tuClave"
.\iniciar.bat
```

## Datos

Al arrancar, si la base está vacía, se cargan 6 usuarios, 26 equipos, los horarios de los docentes,
reservas para hoy y mañana, un préstamo en curso y un historial con incidencias.
Si ya hay datos, no se toca nada.

Para volver a los datos iniciales: detener el backend y borrar la base `prestaaula` en phpMyAdmin
(o la carpeta `data` si se usa la base local), y volver a iniciarlo.

Las fotos de las devoluciones quedan en `uploads/devoluciones`.

## Endpoints

| Método | Ruta | Uso |
|---|---|---|
| POST | `/usuarios/login` | Iniciar sesión |
| GET, POST | `/usuarios` | Listar y agregar personas (con su rol) |
| PUT, DELETE | `/usuarios/{id}` | Editar y quitar una persona |
| GET | `/horarios` | Horario de los docentes |
| GET, POST | `/equipos` | Listar y agregar equipos |
| GET, PUT, DELETE | `/equipos/{id}` | Ver, editar y eliminar un equipo |
| PUT | `/equipos/{id}/estado?estado=` | Cambiar estado |
| POST, DELETE | `/equipos/stock` | Agregar y quitar stock de un tipo |
| GET, POST | `/tipos` | Listar y agregar tipos de equipo |
| PUT, DELETE | `/tipos/{id}` | Editar y eliminar un tipo de equipo |
| GET, POST | `/reservas` | Listar y reservar |
| PUT | `/reservas/{id}/cancelar?docenteId=` | Cancelar reserva |
| GET, POST | `/prestamos` | Listar y préstamo directo |
| POST | `/prestamos/entrega` | Entregar equipo reservado |
| PUT | `/prestamos/{id}/devolucion` | Recibir devolución |
| POST, GET | `/prestamos/{id}/foto` | Subir y ver la foto de la devolución |
| PUT | `/prestamos/{id}/confirmar?docenteId=` | Docente confirma el retiro |
| PUT | `/prestamos/{id}/aviso?docenteId=` | Docente avisa la devolución |

Los errores responden con el campo `mensaje`, que la app muestra tal cual.

## Pruebas

Doble clic en `pruebas.bat`. No necesitan MySQL ni internet (después de la primera descarga).
Usan una fecha y hora fijas (miércoles 2 de diciembre de 2026, 10:00), así dan el mismo resultado en cualquier PC y a cualquier hora.

- `*ServiceTest`: reglas de negocio con JUnit 5 y Mockito.
- `*ControllerTest`: endpoints con MockMvc.
- `*ControllerIT`: flujos completos con H2 en memoria.

La cobertura de JaCoCo queda en `target/site/jacoco/index.html`.

## Si algo falla

| Problema | Solución |
|---|---|
| No se encontró Java | Instalar el JDK 21 desde [adoptium.net](https://adoptium.net) |
| El puerto 9050 ya está en uso | Cerrar la otra ventana del backend |
| `Access denied for user 'root'` | MySQL tiene contraseña: usar `DB_PASSWORD` (ver arriba) o apagar MySQL para usar la base local |
| Se queda descargando | Revisar la conexión a internet; solo pasa la primera vez |

## Estructura de `src/main/java/cl/duoc/prestaaula`

- `model/`: entidades JPA y enums
- `dto/`: cuerpos de las solicitudes
- `repository/`, `service/`, `controller/`
- `exception/`: errores con mensaje para la app
- `datos/`: carga inicial
- `util/`: bloques horarios del colegio
