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
import cl.duoc.prestaaula.data.model.TIPOS_BASE
import cl.duoc.prestaaula.data.model.TipoEquipo
import cl.duoc.prestaaula.data.model.Usuario

@Database(
    entities = [Usuario::class, Equipo::class, HorarioDocente::class, Reserva::class, Prestamo::class, TipoEquipo::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun equipoDao(): EquipoDao
    abstract fun reservaDao(): ReservaDao
    abstract fun prestamoDao(): PrestamoDao
    abstract fun tipoEquipoDao(): TipoEquipoDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE prestamos ADD COLUMN fotoDevolucion TEXT")
            }
        }

        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usuarios ADD COLUMN activo INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tipos_equipo` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`nombre` TEXT NOT NULL, `prefijo` TEXT NOT NULL)"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tipos_equipo_nombre` ON `tipos_equipo` (`nombre`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tipos_equipo_prefijo` ON `tipos_equipo` (`prefijo`)")
                TIPOS_BASE.forEach {
                    db.execSQL("INSERT OR IGNORE INTO tipos_equipo (nombre, prefijo) VALUES (?, ?)", arrayOf(it.nombre, it.prefijo))
                }
            }
        }

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "prestaaula.db"
                ).addMigrations(MIGRACION_1_2, MIGRACION_2_3).build().also { instancia = it }
            }
    }
}
