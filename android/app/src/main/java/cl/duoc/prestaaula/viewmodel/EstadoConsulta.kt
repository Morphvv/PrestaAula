package cl.duoc.prestaaula.viewmodel

sealed interface EstadoConsulta<out T> {
    data object Cargando : EstadoConsulta<Nothing>
    data object Vacio : EstadoConsulta<Nothing>
    data class Datos<T>(val valor: T) : EstadoConsulta<T>
    data class Error(val mensaje: String) : EstadoConsulta<Nothing>
}
