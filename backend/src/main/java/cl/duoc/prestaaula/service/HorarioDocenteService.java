package cl.duoc.prestaaula.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import cl.duoc.prestaaula.model.HorarioDocente;
import cl.duoc.prestaaula.repository.HorarioDocenteRepository;

@Service
public class HorarioDocenteService {

    @Autowired
    private HorarioDocenteRepository horarioDocenteRepository;

    public List<HorarioDocente> listarHorarios() {
        return horarioDocenteRepository.findAll();
    }
}
