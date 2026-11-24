package cl.duoc.prestaaula.controller;

import java.net.URI;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import cl.duoc.prestaaula.dto.DevolucionRequest;
import cl.duoc.prestaaula.dto.EntregaRequest;
import cl.duoc.prestaaula.dto.PrestamoDirectoRequest;
import cl.duoc.prestaaula.model.Prestamo;
import cl.duoc.prestaaula.service.PrestamoService;

@RestController
@RequestMapping("/api/v1/prestamos")
public class PrestamoController {

    @Autowired
    private PrestamoService prestamoService;

    @GetMapping
    public ResponseEntity<List<Prestamo>> listarPrestamos() {
        return ResponseEntity.ok(prestamoService.listarPrestamos());
    }

    @PostMapping
    public ResponseEntity<Prestamo> prestamoDirecto(@RequestBody PrestamoDirectoRequest datos) {
        return creado(prestamoService.prestamoDirecto(datos));
    }

    @PostMapping("/entrega")
    public ResponseEntity<Prestamo> entregarReserva(@RequestBody EntregaRequest datos) {
        return creado(prestamoService.entregarReserva(datos));
    }

    @PutMapping("/{id}/devolucion")
    public ResponseEntity<Prestamo> recibirDevolucion(@PathVariable Long id, @RequestBody DevolucionRequest datos) {
        return ResponseEntity.ok(prestamoService.recibirDevolucion(id, datos));
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Prestamo> subirFotoDevolucion(@PathVariable Long id, @RequestParam("foto") MultipartFile foto) {
        return ResponseEntity.ok(prestamoService.guardarFotoDevolucion(id, foto));
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<Resource> obtenerFotoDevolucion(@PathVariable Long id) {
        Resource foto = prestamoService.cargarFotoDevolucion(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(prestamoService.tipoFotoDevolucion(id)))
                .body(foto);
    }

    @PutMapping("/{id}/confirmar")
    public ResponseEntity<Prestamo> confirmarRetiro(@PathVariable Long id, @RequestParam Long docenteId) {
        return ResponseEntity.ok(prestamoService.confirmarRetiro(id, docenteId));
    }

    @PutMapping("/{id}/aviso")
    public ResponseEntity<Prestamo> avisarDevolucion(@PathVariable Long id, @RequestParam Long docenteId) {
        return ResponseEntity.ok(prestamoService.avisarDevolucion(id, docenteId));
    }

    private ResponseEntity<Prestamo> creado(Prestamo prestamo) {
        return ResponseEntity.created(URI.create("/api/v1/prestamos/" + prestamo.getId())).body(prestamo);
    }
}
