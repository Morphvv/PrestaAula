package cl.duoc.prestaaula.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.prestaaula.dto.ReservaRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.EstadoReserva;
import cl.duoc.prestaaula.model.Reserva;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.UsuarioRepository;
import cl.duoc.prestaaula.util.Horario;

@Service
public class ReservaService {

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private Clock reloj;

    @Transactional
    public List<Reserva> listarReservas() {
        // Las reservas de dias pasados que nunca se retiraron quedan como no retiradas
        reservaRepository.marcarNoRetiradas(LocalDate.now(reloj).toString());
        return reservaRepository.findAll();
    }

    // Regla principal del caso: reservar sin choques de horario
    @Transactional
    public Reserva reservar(ReservaRequest datos) {
        String curso = datos.getCurso() == null ? "" : datos.getCurso().trim();
        if (curso.isEmpty()) throw ApiException.solicitudInvalida("Indica el curso");
        Integer inicio = datos.getBloqueInicio();
        Integer fin = datos.getBloqueFin();
        if (!Horario.esValido(inicio) || !Horario.esValido(fin) || inicio > fin)
            throw ApiException.solicitudInvalida("Rango de bloques inválido");
        LocalDate fecha = leerFecha(datos.getFecha());
        LocalDate hoy = LocalDate.now(reloj);
        if (fecha.isBefore(hoy)) throw ApiException.solicitudInvalida("No puedes reservar en una fecha pasada");
        if (fecha.getDayOfWeek() == DayOfWeek.SATURDAY || fecha.getDayOfWeek() == DayOfWeek.SUNDAY)
            throw ApiException.solicitudInvalida("Solo se puede reservar de lunes a viernes");
        if (fecha.equals(hoy) && !LocalTime.now(reloj).isBefore(Horario.fin(fin)))
            throw ApiException.solicitudInvalida("Ese bloque ya terminó hoy");
        if (datos.getDocenteId() == null || !usuarioRepository.existsById(datos.getDocenteId()))
            throw ApiException.noEncontrado("Docente no encontrado");

        Equipo equipo = equipoRepository.buscarParaActualizar(datos.getEquipoId())
                .orElseThrow(() -> ApiException.noEncontrado("Equipo no encontrado"));
        if (Set.of(EstadoEquipo.MANTENCION, EstadoEquipo.EXTRAVIADO, EstadoEquipo.DE_BAJA).contains(equipo.getEstado()))
            throw ApiException.conflicto(equipo.getCodigoInterno() + " no está disponible ("
                    + equipo.getEstado().getEtiqueta().toLowerCase(Locale.ROOT) + ")");
        if (reservaRepository.contarChoques(equipo.getId(), fecha.toString(), inicio, fin) > 0)
            throw ApiException.conflicto(equipo.getCodigoInterno() + " ya está reservado en ese horario. Elige otro equipo o bloque.");

        Reserva reserva = new Reserva(null, equipo.getId(), datos.getDocenteId(), curso, fecha.toString(),
                inicio, fin, EstadoReserva.PENDIENTE, reloj.millis());
        return reservaRepository.save(reserva);
    }

    @Transactional
    public Reserva cancelarReserva(Long id, Long docenteId) {
        Reserva reserva = reservaRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Reserva no encontrada"));
        if (!reserva.getDocenteId().equals(docenteId))
            throw ApiException.conflicto("Solo puedes cancelar tus propias reservas");
        if (reserva.getEstado() != EstadoReserva.PENDIENTE)
            throw ApiException.conflicto("Solo se pueden cancelar reservas pendientes");
        reserva.setEstado(EstadoReserva.CANCELADA);
        return reservaRepository.save(reserva);
    }

    private LocalDate leerFecha(String fecha) {
        try {
            return LocalDate.parse(fecha);
        } catch (DateTimeParseException | NullPointerException e) {
            throw ApiException.solicitudInvalida("La fecha debe tener el formato yyyy-MM-dd");
        }
    }
}
