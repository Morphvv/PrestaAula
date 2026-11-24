package cl.duoc.prestaaula.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import cl.duoc.prestaaula.exception.ApiException;

class ArchivoFotoServiceTest {

    @TempDir
    Path carpeta;

    private ArchivoFotoService archivoFotoService;

    @BeforeEach
    void setUp() {
        archivoFotoService = new ArchivoFotoService();
        ReflectionTestUtils.setField(archivoFotoService, "carpeta", carpeta.toString());
    }

    @Test
    void guardarFoto() {
        MockMultipartFile archivo = new MockMultipartFile("foto", "devolucion.jpg", "image/jpeg", new byte[] { 1, 2, 3 });

        String nombre = archivoFotoService.guardar(archivo);

        assertTrue(nombre.endsWith(".jpg"));
        assertTrue(Files.exists(carpeta.resolve(nombre)));
    }

    @Test
    void guardarFormatoNoPermitido() {
        MockMultipartFile archivo = new MockMultipartFile("foto", "nota.txt", "text/plain", new byte[] { 1 });

        ApiException ex = assertThrows(ApiException.class, () -> archivoFotoService.guardar(archivo));

        assertEquals("Formato no permitido. Usa JPG o PNG.", ex.getMessage());
    }

    @Test
    void guardarArchivoVacio() {
        MockMultipartFile archivo = new MockMultipartFile("foto", "devolucion.jpg", "image/jpeg", new byte[0]);

        ApiException ex = assertThrows(ApiException.class, () -> archivoFotoService.guardar(archivo));

        assertEquals("Adjunta la foto del equipo", ex.getMessage());
    }

    @Test
    void guardarArchivoMuyGrande() {
        byte[] datos = new byte[(int) ArchivoFotoService.TAMANO_MAXIMO + 1];
        MockMultipartFile archivo = new MockMultipartFile("foto", "devolucion.jpg", "image/jpeg", datos);

        ApiException ex = assertThrows(ApiException.class, () -> archivoFotoService.guardar(archivo));

        assertEquals("La foto supera los 5 MB", ex.getMessage());
    }

    @Test
    void cargarFotoGuardada() {
        String nombre = archivoFotoService.guardar(new MockMultipartFile("foto", "devolucion.png", "image/png", new byte[] { 1 }));

        assertTrue(archivoFotoService.cargar(nombre).isPresent());
        assertEquals("image/png", archivoFotoService.tipoDe(nombre));
    }

    @Test
    void cargarRutaInvalida() {
        assertTrue(archivoFotoService.cargar("../application.properties").isEmpty());
        assertTrue(archivoFotoService.cargar("nada.jpg").isEmpty());
        assertTrue(archivoFotoService.cargar(null).isEmpty());
    }
}
