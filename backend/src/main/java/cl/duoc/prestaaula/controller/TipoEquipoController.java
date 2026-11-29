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
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.prestaaula.model.TipoEquipo;
import cl.duoc.prestaaula.service.TipoEquipoService;

@RestController
@RequestMapping("/api/v1/tipos")
public class TipoEquipoController {

    @Autowired
    private TipoEquipoService tipoEquipoService;

    @GetMapping
    public ResponseEntity<List<TipoEquipo>> listarTipos() {
        return ResponseEntity.ok(tipoEquipoService.listarTipos());
    }

    @PostMapping
    public ResponseEntity<TipoEquipo> crearTipo(@RequestBody TipoEquipo tipo) {
        TipoEquipo nuevo = tipoEquipoService.crearTipo(tipo);
        return ResponseEntity.created(URI.create("/api/v1/tipos/" + nuevo.getId())).body(nuevo);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TipoEquipo> actualizarTipo(@PathVariable Long id, @RequestBody TipoEquipo tipo) {
        return ResponseEntity.ok(tipoEquipoService.actualizarTipo(id, tipo));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarTipo(@PathVariable Long id) {
        tipoEquipoService.eliminarTipo(id);
        return ResponseEntity.noContent().build();
    }
}
