package cl.duoc.prestaaula.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.HorarioDocente
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.model.Reserva
import cl.duoc.prestaaula.data.model.Usuario

// Base de datos local de la app, aqui se registran todas las tablas y sus DAO
@Database(
    entities = [Usuario::class, Equipo::class, HorarioDocente::class, Reserva::class, Prestamo::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun equipoDao(): EquipoDao
    abstract fun reservaDao(): ReservaDao
    abstract fun prestamoDao(): PrestamoDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        // Singleton: se crea una sola instancia de la base para toda la app.
        // El synchronized evita que dos hilos la creen al mismo tiempo.
        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "prestaaula.db"
                ).build().also { instancia = it }
            }
    }
}
