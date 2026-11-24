package cl.duoc.prestaaula.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import cl.duoc.prestaaula.BuildConfig
import cl.duoc.prestaaula.data.model.Prestamo
import cl.duoc.prestaaula.data.remote.RetrofitInstance
import java.io.File

object Fotos {

    // Archivo temporal donde la camara deja la foto
    fun nuevoArchivo(context: Context): File {
        val carpeta = File(context.cacheDir, "fotos").apply { mkdirs() }
        return File(carpeta, "devolucion_${System.currentTimeMillis()}.jpg")
    }

    // La camara no puede escribir en los archivos de la app, el FileProvider le da permiso por una Uri
    fun uri(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fotos", archivo)

    // Las fotos de la camara pesan varios MB, se achican a 1280 px para subirlas rapido.
    // Tambien se corrige la rotacion, porque muchas camaras guardan la foto girada.
    fun comprimir(archivo: File, ladoMaximo: Int = 1280): File {
        val grados = when (ExifInterface(archivo.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.path, medidas)
        var muestra = 1
        while (maxOf(medidas.outWidth, medidas.outHeight) / (muestra * 2) >= ladoMaximo) muestra *= 2
        val original = BitmapFactory.decodeFile(archivo.path, BitmapFactory.Options().apply { inSampleSize = muestra })
            ?: return archivo

        val escala = minOf(1f, ladoMaximo.toFloat() / maxOf(original.width, original.height))
        val matriz = Matrix().apply {
            postScale(escala, escala)
            postRotate(grados)
        }
        val final = Bitmap.createBitmap(original, 0, 0, original.width, original.height, matriz, true)
        archivo.outputStream().use { final.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        return archivo
    }

    // Lo que se le pasa a Coil para mostrar la foto: la URL del backend o el archivo local
    fun de(prestamo: Prestamo): Any? {
        val foto = prestamo.fotoDevolucion ?: return null
        return if (BuildConfig.USAR_API) "${RetrofitInstance.url}api/v1/prestamos/${prestamo.id}/foto" else File(foto)
    }
}
