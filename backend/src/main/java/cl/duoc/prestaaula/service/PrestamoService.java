package cl.duoc.prestaaula.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import cl.duoc.prestaaula.dto.DevolucionRequest;
import cl.duoc.prestaaula.dto.EntregaRequest;
import cl.duoc.prestaaula.dto.PrestamoDirectoRequest;
import cl.duoc.prestaaula.exception.ApiException;
import cl.duoc.prestaaula.model.Condicion;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.EstadoReserva;
import cl.duoc.prestaaula.model.Prestamo;
import cl.duoc.prestaaula.model.Reserva;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.UsuarioRepository;
import cl.duoc.prestaaula.util.Horario;

@Service
public class PrestamoService {

    @Autowired
    private PrestamoRepository prestamoRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ArchivoFotoService archivoFotoService;

    @Autowired
    private Clock reloj;

    public List<Prestamo> listarPrestamos() {
        return prestamoRepository.findAll();
    }

    // El encargado CRA entrega un equipo que el docente habia reservado
    @Transactional
    public Prestamo entregarReserva(EntregaRequest datos) {
        validarObservaciones(datos.getCondicion(), datos.getObservaciones());
        Reserva reserva = reservaRepository.findById(datos.getReservaId())
                .orElseThrow(() -> ApiException.noEncontrado("Reserva no encontrada"));
        if (reserva.getEstado() != EstadoReserva.PENDIENTE) throw ApiException.conflicto("Esta reserva ya fue procesada");
        Equipo equipo = buscarEquipo(reserva.getEquipoId());
        Prestamo prestamo = registrarSalida(equipo, reserva.getDocenteId(), reserva.getCurso(), reserva.getId(),
                datos.getCondicion(), datos.getObservaciones(), datos.getEncargadoId());
        reserva.setEstado(EstadoReserva.RETIRADA);
        reservaRepository.save(reserva);
        return prestamo;
    }

    // Prestamo sin reserva previa: se crea la reserva del dia y el equipo se entrega de inmediato
    @Transactional
    public Prestamo prestamoDirecto(PrestamoDirectoRequest datos) {
        String curso = datos.getCurso() == null ? "" : datos.getCurso().trim();
        if (curso.isEmpty()) throw ApiException.solicitudInvalida("Indica el curso");
        validarObservaciones(datos.getCondicion(), datos.getObservaciones());
        if (datos.getDocenteId() == null || !usuarioRepository.existsById(datos.getDocenteId()))
            throw ApiException.noEncontrado("Docente no encontrado");
        String hoy = LocalDate.now(reloj).toString();
        Integer actual = Horario.bloqueActual(LocalTime.now(reloj));
        int inicio = actual == null ? Horario.ULTIMO : actual;
        int hasta = Horario.esValido(datos.getHastaBloque()) ? datos.getHastaBloque() : inicio;
        int fin = Math.max(hasta, inicio);

        Equipo equipo = buscarEquipo(datos.getEquipoId());
        // Tambien se revisa el choque, para no pasar a llevar la reserva de otro docente
        if (reservaRepository.contarChoques(equipo.getId(), hoy, inicio, fin) > 0)
            throw ApiException.conflicto(equipo.getCodigoInterno()
                    + " tiene una reserva en ese horario. Si es de este docente, entrégalo desde «Entregas de hoy».");
        Reserva reserva = reservaRepository.save(new Reserva(null, equipo.getId(), datos.getDocenteId(), curso, hoy,
                inicio, fin, EstadoReserva.RETIRADA, reloj.millis()));
        return registrarSalida(equipo, datos.getDocenteId(), curso, reserva.getId(),
                datos.getCondicion(), datos.getObservaciones(), datos.getEncargadoId());
    }

    // El encargado CRA recibe el equipo y registra en que estado volvio
    @Transactional
    public Prestamo recibirDevolucion(Long id, DevolucionRequest datos) {
        validarObservaciones(datos.getCondicion(), datos.getObservaciones());
        Prestamo prestamo = buscarPrestamo(id);
        if (prestamo.getDevolucion() != null) throw ApiException.conflicto("Esta devolución ya fue registrada");
        prestamo.setDevolucion(reloj.millis());
        prestamo.setCondicionDevolucion(datos.getCondicion());
        prestamo.setObservacionesDevolucion(texto(datos.getObservaciones()));
        prestamo.setRecibidoPorId(datos.getEncargadoId());

        // Segun como vuelve el equipo se actualiza el inventario automaticamente
        EstadoEquipo nuevoEstado = switch (datos.getCondicion()) {
            case BUENO, CON_OBSERVACIONES -> EstadoEquipo.DISPONIBLE;
            case DANADO, INCOMPLETO -> EstadoEquipo.MANTENCION;
            case EXTRAVIADO -> EstadoEquipo.EXTRAVIADO;
        };
        Equipo equipo = buscarEquipo(prestamo.getEquipoId());
        equipo.setEstado(nuevoEstado);
        equipoRepository.save(equipo);
        if (prestamo.getReservaId() != null) {
            reservaRepository.findById(prestamo.getReservaId()).ifPresent(r -> {
                r.setEstado(EstadoReserva.FINALIZADA);
                reservaRepository.save(r);
            });
        }
        return prestamoRepository.save(prestamo);
    }

    // Foto que toma el encargado CRA al recibir el equipo, sirve de respaldo si vuelve con daño
    @Transactional
    public Prestamo guardarFotoDevolucion(Long id, MultipartFile foto) {
        Prestamo prestamo = buscarPrestamo(id);
        if (prestamo.getDevolucion() == null) throw ApiException.conflicto("Registra primero la devolución del equipo");
        prestamo.setFotoDevolucion(archivoFotoService.guardar(foto));
        return prestamoRepository.save(prestamo);
    }

    public Resource cargarFotoDevolucion(Long id) {
        Prestamo prestamo = buscarPrestamo(id);
        if (prestamo.getFotoDevolucion() == null) throw ApiException.noEncontrado("Este préstamo no tiene foto");
        return archivoFotoService.cargar(prestamo.getFotoDevolucion())
                .orElseThrow(() -> ApiException.noEncontrado("No se encontró el archivo de la foto"));
    }

    public String tipoFotoDevolucion(Long id) {
        return archivoFotoService.tipoDe(buscarPrestamo(id).getFotoDevolucion());
    }

    // El docente confirma que recibio el equipo y queda como responsable
    @Transactional
    public Prestamo confirmarRetiro(Long id, Long docenteId) {
        Prestamo prestamo = prestamoPropio(id, docenteId);
        prestamo.setRetiroConfirmado(true);
        return prestamoRepository.save(prestamo);
    }

    // El docente avisa que dejo el equipo, el prestamo se cierra recien cuando el encargado lo revisa
    @Transactional
    public Prestamo avisarDevolucion(Long id, Long docenteId) {
        Prestamo prestamo = prestamoPropio(id, docenteId);
        if (prestamo.getDevolucion() != null) throw ApiException.conflicto("Este préstamo ya fue cerrado");
        prestamo.setDevolucionAvisada(reloj.millis());
        prestamo.setRetiroConfirmado(true);
        return prestamoRepository.save(prestamo);
    }

    // Registra la salida del equipo y lo deja como Prestado, solo si estaba disponible
    private Prestamo registrarSalida(Equipo equipo, Long docenteId, String curso, Long reservaId,
            Condicion condicion, String observaciones, Long encargadoId) {
        if (equipo.getEstado() == EstadoEquipo.PRESTADO)
            throw ApiException.conflicto(equipo.getCodigoInterno() + " aún no ha sido devuelto del préstamo anterior");
        if (equipo.getEstado() != EstadoEquipo.DISPONIBLE)
            throw ApiException.conflicto(equipo.getCodigoInterno() + " no se puede prestar: "
                    + equipo.getEstado().getEtiqueta().toLowerCase(Locale.ROOT));
        if (encargadoId == null) throw ApiException.solicitudInvalida("Falta el encargado que entrega el equipo");
        Prestamo prestamo = new Prestamo();
        prestamo.setEquipoId(equipo.getId());
        prestamo.setDocenteId(docenteId);
        prestamo.setReservaId(reservaId);
        prestamo.setCurso(curso);
        prestamo.setRetiro(reloj.millis());
        prestamo.setCondicionEntrega(condicion);
        prestamo.setObservacionesEntrega(texto(observaciones));
        prestamo.setEntregadoPorId(encargadoId);
        equipo.setEstado(EstadoEquipo.PRESTADO);
        equipoRepository.save(equipo);
        return prestamoRepository.save(prestamo);
    }

    // Si el equipo no esta en buen estado hay que describir que tiene
    private void validarObservaciones(Condicion condicion, String observaciones) {
        if (condicion == null) throw ApiException.solicitudInvalida("Indica el estado del equipo");
        if (condicion != Condicion.BUENO && texto(observaciones).isEmpty())
            throw ApiException.solicitudInvalida("Describe el estado del equipo en las observaciones");
    }

    private Prestamo prestamoPropio(Long id, Long docenteId) {
        Prestamo prestamo = buscarPrestamo(id);
        if (!prestamo.getDocenteId().equals(docenteId)) throw ApiException.conflicto("Este préstamo no está a tu nombre");
        return prestamo;
    }

    private Prestamo buscarPrestamo(Long id) {
        return prestamoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Préstamo no encontrado"));
    }

    private Equipo buscarEquipo(Long id) {
        if (id == null) throw ApiException.noEncontrado("Equipo no encontrado");
        return equipoRepository.buscarParaActualizar(id)
                .orElseThrow(() -> ApiException.noEncontrado("Equipo no encontrado"));
    }

    private String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
