package cl.duoc.prestaaula.controller;

import java.net.URI;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.prestaaula.dto.StockRequest;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.service.EquipoService;

@RestController
@RequestMapping("/api/v1/equipos")
public class EquipoController {

    @Autowired
    private EquipoService equipoService;

    @GetMapping
    public ResponseEntity<List<Equipo>> listarEquipos() {
        return ResponseEntity.ok(equipoService.listarEquipos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Equipo> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(equipoService.obtenerPorId(id));
    }

    @PostMapping
    public ResponseEntity<Equipo> crearEquipo(@RequestBody Equipo equipo) {
        Equipo nuevo = equipoService.crearEquipo(equipo);
        return ResponseEntity.created(URI.create("/api/v1/equipos/" + nuevo.getId())).body(nuevo);
    }

    @PostMapping("/stock")
    public ResponseEntity<List<Equipo>> agregarStock(@RequestBody StockRequest datos) {
        return ResponseEntity.ok(equipoService.agregarStock(datos));
    }

    @DeleteMapping("/stock")
    public ResponseEntity<Void> quitarStock(@RequestParam String tipo, @RequestParam Integer cantidad) {
        equipoService.quitarStock(tipo, cantidad);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Equipo> actualizarEquipo(@PathVariable Long id, @RequestBody Equipo equipo) {
        return ResponseEntity.ok(equipoService.actualizarEquipo(id, equipo));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<Equipo> cambiarEstado(@PathVariable Long id, @RequestParam EstadoEquipo estado) {
        return ResponseEntity.ok(equipoService.cambiarEstado(id, estado));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarEquipo(@PathVariable Long id) {
        equipoService.eliminarEquipo(id);
        return ResponseEntity.noContent().build();
    }
}
