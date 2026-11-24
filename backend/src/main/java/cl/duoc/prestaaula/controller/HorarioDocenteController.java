package cl.duoc.prestaaula.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.prestaaula.model.HorarioDocente;
import cl.duoc.prestaaula.service.HorarioDocenteService;

@RestController
@RequestMapping("/api/v1/horarios")
public class HorarioDocenteController {

    @Autowired
    private HorarioDocenteService horarioDocenteService;

    @GetMapping
    public ResponseEntity<List<HorarioDocente>> listarHorarios() {
        return ResponseEntity.ok(horarioDocenteService.listarHorarios());
    }
}
