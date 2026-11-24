package cl.duoc.prestaaula.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import cl.duoc.prestaaula.exception.ApiException;

@Service
public class ArchivoFotoService {

    public static final long TAMANO_MAXIMO = 5 * 1024 * 1024;

    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png");

    @Value("${prestaaula.fotos.carpeta:uploads/devoluciones}")
    private String carpeta;

    // Guarda el archivo con un nombre unico y devuelve ese nombre
    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) throw ApiException.solicitudInvalida("Adjunta la foto del equipo");
        String extension = EXTENSIONES.get(archivo.getContentType());
        if (extension == null) throw ApiException.solicitudInvalida("Formato no permitido. Usa JPG o PNG.");
        if (archivo.getSize() > TAMANO_MAXIMO) throw ApiException.solicitudInvalida("La foto supera los 5 MB");

        String nombre = UUID.randomUUID() + extension;
        try (InputStream entrada = archivo.getInputStream()) {
            Path destino = directorio();
            Files.createDirectories(destino);
            Files.copy(entrada, destino.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la foto.", e);
        }
        return nombre;
    }

    public Optional<Resource> cargar(String nombre) {
        if (nombre == null || nombre.contains("..") || nombre.contains("/") || nombre.contains("\\")) {
            return Optional.empty();
        }
        Path ruta = directorio().resolve(nombre);
        return Files.isRegularFile(ruta) ? Optional.of(new PathResource(ruta)) : Optional.empty();
    }

    public String tipoDe(String nombre) {
        return EXTENSIONES.entrySet().stream()
                .filter(e -> nombre.endsWith(e.getValue()))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("application/octet-stream");
    }

    private Path directorio() {
        return Paths.get(carpeta).toAbsolutePath().normalize();
    }
}
