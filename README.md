# PrestaAula

**Sistema móvil de gestión de préstamos de recursos tecnológicos para el CRA del Colegio Marcela Paz**

| |                                              |
|---|----------------------------------------------|
| **Asignatura** | Desarrollo de Aplicaciones Móviles (DSY1105) |
| **Carrera** | Ingeniería en Informática                    |
| **Institución** | Duoc UC                                      |
| **Integrantes** | *Juan Pablo Jofre<br/>*                      |
| **Docente** | *Sting Adams Natanael Parra Silva*           |

## 1. Introducción

El presente proyecto corresponde al desarrollo de una aplicación móvil nativa para Android, construida en Kotlin, cuyo propósito es apoyar la gestión de reservas, préstamos y devoluciones de los recursos tecnológicos del Centro de Recursos para el Aprendizaje (CRA) del Colegio Marcela Paz.

La solución busca reemplazar un proceso que actualmente se realiza de forma manual, el cual presenta problemas de coordinación entre docentes, falta de trazabilidad sobre el estado de los equipos y un inventario que no refleja la situación real de los recursos.

## 2. Problemática

A partir del análisis del caso se identificaron los siguientes problemas principales:

1. **Choques de horario:** dos o más docentes pueden solicitar el mismo equipo para el mismo bloque, lo que genera conflictos al momento del retiro.
2. **Falta de trazabilidad:** cuando un equipo vuelve dañado o incompleto, no existe un registro confiable que permita identificar al responsable.
3. **Inventario desactualizado:** el estado de los equipos (disponible, prestado, en mantención) no se actualiza en el momento en que ocurre cada movimiento.
4. **Tiempo limitado entre clases:** el proceso de entrega y devolución debe ser rápido, ya que ocurre en los recreos o cambios de bloque.

## 3. Objetivos

### 3.1 Objetivo general

Desarrollar una aplicación móvil que permita gestionar el ciclo completo de reserva, préstamo y devolución de los recursos tecnológicos del CRA, asegurando la disponibilidad de los equipos, la trazabilidad de los responsables y la actualización inmediata del inventario.

### 3.2 Objetivos específicos

1. Implementar un módulo de reservas que impida asignar un mismo equipo a más de un docente en un mismo bloque horario.
2. Registrar en cada préstamo el docente responsable, el curso, los horarios de retiro y devolución, y el estado del equipo en ambos momentos.
3. Actualizar automáticamente el estado del inventario con cada entrega y devolución.
4. Diferenciar las funcionalidades disponibles según el perfil de cada usuario.
5. Generar reportes de uso e incidencias que apoyen la toma de decisiones de UTP y Administración.

## 4. Alcance

La aplicación considera cuatro perfiles de usuario, cada uno con acceso a funcionalidades específicas:

| Perfil | Funcionalidades |
|---|---|
| **Docente** | Consulta de disponibilidad por fecha y bloque, reserva de equipos (con sugerencia de curso según su horario), cancelación de reservas, confirmación de retiro y aviso de devolución. |
| **Encargado CRA** | Entrega de equipos reservados, préstamo directo sin reserva previa, recepción de devoluciones con registro del estado del equipo, administración del inventario y consulta del historial por equipo. |
| **Jefe UTP** | Reportes de uso por tipo de equipo y por docente, equipos con incidencias frecuentes, devoluciones atrasadas e inventario. |
| **Jefe de Administración y Finanzas** | Mismos reportes que UTP, orientados al control del estado y pérdida de los recursos. |

## 5. Tecnologías utilizadas

| Tecnología | Versión | Uso en el proyecto |
|---|---|---|
| Kotlin | 2.0.21 | Lenguaje de programación |
| Jetpack Compose (Material 3) | BOM 2024.12.01 | Construcción de la interfaz de usuario |
| Room | 2.6.1 | Persistencia local sobre SQLite |
| Navigation Compose | 2.8.5 | Navegación entre pantallas |
| Kotlin Coroutines y Flow | | Operaciones asíncronas y actualización reactiva de la interfaz |
| Android Gradle Plugin | 8.7.3 | Compilación del proyecto |

**Requisito mínimo:** Android 8.0 (API 26).

## 6. Arquitectura

El proyecto se basa en el patrón **MVVM (Model, View, ViewModel)** complementado con el patrón **Repository**, siguiendo las recomendaciones de la guía oficial de arquitectura de Android.

| Capa | Responsabilidad |
|---|---|
| **View** (pantallas en Compose) | Muestra la información y captura las acciones del usuario. No contiene lógica de negocio. |
| **ViewModel** | Mantiene el estado de cada pantalla mediante `StateFlow` y traduce las acciones del usuario en llamadas al repositorio. |
| **Repository** | Punto único de acceso a los datos. Concentra las reglas de negocio y las validaciones. |
| **Data** (Room: entidades y DAO) | Define las tablas y las consultas SQL a la base de datos local. |

El flujo de datos es unidireccional: la vista observa el estado expuesto por el ViewModel, y cualquier cambio en la base de datos se propaga automáticamente a la interfaz gracias a que los DAO retornan `Flow`.

La inyección de dependencias se realiza de forma manual a través de la clase `PrestaAulaApp`, que crea una única instancia de la base de datos y del repositorio.

### 6.1 Estructura de paquetes

```
cl.duoc.prestaaula
├── PrestaAulaApp.kt            Clase Application, inicializa base de datos y repositorio
├── MainActivity.kt             Actividad única de la aplicación
├── data
│   ├── model/                  Entidades, enumeraciones y resultados de consultas (una clase por archivo)
│   ├── db/                     DAO y configuración de la base de datos Room
│   ├── repository/             Reglas de negocio y datos de demostración
│   ├── Horario.kt              Bloques horarios del colegio y utilidades de fecha
│   └── Sesion.kt               Usuario autenticado y canal de mensajes
└── ui
    ├── viewmodel/              Un ViewModel por pantalla
    ├── screens/                Pantallas en Jetpack Compose
    ├── components/             Componentes reutilizables
    ├── navigation/             Definición de rutas y navegación
    └── theme/                  Colores y tema de la aplicación
```

## 7. Modelo de datos

La base de datos local está compuesta por cinco tablas:

| Tabla | Descripción | Relaciones |
|---|---|---|
| `usuarios` | Usuarios del sistema y su perfil. El correo es único. | |
| `equipos` | Inventario de recursos. El código interno es único. | |
| `horarios_docente` | Bloques y cursos que dicta cada docente. | `usuarios` |
| `reservas` | Solicitud anticipada de un equipo para una fecha y rango de bloques. | `equipos`, `usuarios` |
| `prestamos` | Registro real de salida y devolución del equipo, con su estado y observaciones. | `equipos`, `usuarios`, `reservas` |

Se distingue entre **reserva** (intención de uso) y **préstamo** (movimiento físico del equipo). Esta separación permite registrar reservas que nunca se retiraron y préstamos realizados sin reserva previa.

## 8. Reglas de negocio implementadas

Las reglas se encuentran centralizadas en la clase `PrestaRepository`.

| Regla | Implementación |
|---|---|
| **RN1.** Un equipo no puede reservarse en un bloque que se superponga con otra reserva vigente. | Antes de insertar se ejecuta una consulta de traslape de rangos dentro de una transacción, lo que evita que dos solicitudes simultáneas obtengan el mismo equipo. |
| **RN2.** Solo se reserva de lunes a viernes, en fechas y bloques que aún no han terminado. | Validación previa en el repositorio y restricción en el selector de fecha. |
| **RN3.** Cada entrega cambia el estado del equipo a *Prestado*. | Se actualiza en la misma transacción que registra el préstamo. |
| **RN4.** Cada devolución actualiza el inventario según el estado informado. | *Bueno* o *con observaciones* deja el equipo **Disponible**; *dañado* o *incompleto* lo envía a **Mantención**; *extraviado* lo marca como **Extraviado**. |
| **RN5.** Si el equipo no se entrega o recibe en buen estado, las observaciones son obligatorias. | Validación en el diálogo y en el repositorio. |
| **RN6.** El estado *Prestado* no puede asignarse manualmente. | El formulario de inventario no lo ofrece y el repositorio rechaza el cambio. |
| **RN7.** Las reservas no retiradas de días anteriores se marcan como *No retirada*. | Se ejecuta al iniciar la aplicación. |
| **RN8.** Un préstamo se considera atrasado 15 minutos después del término del último bloque reservado. | Cálculo en `Horario.kt`, visible para el CRA y en los reportes. |

## 9. Instalación y ejecución

1. Abrir Android Studio y seleccionar **File › Open**, eligiendo la carpeta `PrestaAula` que contiene el archivo `settings.gradle.kts`.
2. Esperar a que finalice la sincronización de Gradle. Si se solicita, configurar el JDK 17 en *Settings › Build Tools › Gradle › Gradle JDK*.
3. Ejecutar la aplicación en un emulador o dispositivo físico con Android 8.0 o superior.

### 9.1 Usuarios de prueba

Al iniciar por primera vez, la aplicación carga automáticamente datos de demostración: 26 equipos, horarios docentes, reservas para el día actual y el siguiente, un préstamo en curso y un historial con incidencias.

| Perfil | Correo | PIN |
|---|---|---|
| Encargado CRA | cra@marcelapaz.cl | 1234 |
| Docente | mfuentes@marcelapaz.cl | 1111 |
| Docente | csilva@marcelapaz.cl | 2222 |
| Docente | amunoz@marcelapaz.cl | 3333 |
| Jefe UTP | utp@marcelapaz.cl | 5555 |
| Jefe Adm. y Finanzas | admin@marcelapaz.cl | 6666 |

## 10. Limitaciones

1. **Almacenamiento local:** los datos se guardan únicamente en el dispositivo mediante Room. En un escenario real, docentes y encargado CRA utilizarían dispositivos distintos, por lo que sería necesario un servidor central para compartir la información.
2. **Autenticación simplificada:** el inicio de sesión utiliza correo y PIN almacenados en texto plano, lo que es adecuado para una demostración académica pero no para un entorno productivo.
3. **Bloques horarios fijos:** la jornada está definida en el código (`Horario.kt`) y no puede modificarse desde la aplicación.

## 11. Trabajo futuro

1. Sincronización entre dispositivos mediante una API REST o Firebase.
2. Autenticación con las cuentas institucionales del colegio y almacenamiento seguro de credenciales.
3. Notificaciones de devoluciones atrasadas para docentes y encargado CRA.
4. Identificación de equipos mediante código QR para agilizar entregas y devoluciones.
5. Exportación de reportes a PDF o Excel.
