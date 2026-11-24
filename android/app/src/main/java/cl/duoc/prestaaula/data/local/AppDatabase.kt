package cl.duoc.prestaaula.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.duoc.prestaaula.data.model.Equipo
import cl.duoc.prestaaula.data.model.HorarioDocente
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.model.Reserva
import cl.duoc.prestaaula.data.model.Usuario

// Base de datos local de la app, aqui se registran todas las tablas y sus DAO
@Database(
    entities = [Usuario::class, Equipo::class, HorarioDocente::class, Reserva::class, Prestamo::class],
    version = 2,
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

        // La version 2 agrega la foto de la devolucion sin borrar los datos que ya existen
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE prestamos ADD COLUMN fotoDevolucion TEXT")
            }
        }

        // Singleton: se crea una sola instancia de la base para toda la app.
        // El synchronized evita que dos hilos la creen al mismo tiempo.
        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "prestaaula.db"
                ).addMigrations(MIGRACION_1_2).build().also { instancia = it }
            }
    }
}
