package cl.duoc.prestaaula.datos;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.prestaaula.model.Condicion;
import cl.duoc.prestaaula.model.Equipo;
import cl.duoc.prestaaula.model.EstadoEquipo;
import cl.duoc.prestaaula.model.EstadoReserva;
import cl.duoc.prestaaula.model.HorarioDocente;
import cl.duoc.prestaaula.model.Prestamo;
import cl.duoc.prestaaula.model.Reserva;
import cl.duoc.prestaaula.model.Rol;
import cl.duoc.prestaaula.model.TipoEquipo;
import cl.duoc.prestaaula.model.Usuario;
import cl.duoc.prestaaula.repository.EquipoRepository;
import cl.duoc.prestaaula.repository.HorarioDocenteRepository;
import cl.duoc.prestaaula.repository.PrestamoRepository;
import cl.duoc.prestaaula.repository.ReservaRepository;
import cl.duoc.prestaaula.repository.TipoEquipoRepository;
import cl.duoc.prestaaula.repository.UsuarioRepository;

@Component
@ConditionalOnProperty(name = "prestaaula.carga-inicial", havingValue = "true", matchIfMissing = true)
public class CargaInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private final UsuarioRepository usuarioRepository;
    private final HorarioDocenteRepository horarioRepository;
    private final EquipoRepository equipoRepository;
    private final ReservaRepository reservaRepository;
    private final PrestamoRepository prestamoRepository;
    private final TipoEquipoRepository tipoEquipoRepository;
    private final Clock reloj;

    private final Map<String, Equipo> equipos = new HashMap<>();
    private Long cra;

    public CargaInicial(UsuarioRepository usuarioRepository, HorarioDocenteRepository horarioRepository,
            EquipoRepository equipoRepository, ReservaRepository reservaRepository, PrestamoRepository prestamoRepository,
            TipoEquipoRepository tipoEquipoRepository, Clock reloj) {
        this.usuarioRepository = usuarioRepository;
        this.horarioRepository = horarioRepository;
        this.equipoRepository = equipoRepository;
        this.reservaRepository = reservaRepository;
        this.prestamoRepository = prestamoRepository;
        this.tipoEquipoRepository = tipoEquipoRepository;
        this.reloj = reloj;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (tipoEquipoRepository.count() == 0) {
            tipo("Notebook", "NB");
            tipo("Tablet", "TB");
            tipo("Proyector", "PR");
            tipo("Cable HDMI", "HD");
            tipo("Parlante", "PA");
            tipo("Cámara documental", "CD");
        }
        if (usuarioRepository.count() > 0) return;

        cra = usuario("Patricia Rojas", "cra@marcelapaz.cl", "1234", Rol.ENCARGADO_CRA);
        Long maria = usuario("María Fuentes", "mfuentes@marcelapaz.cl", "1111", Rol.DOCENTE);
        Long carlos = usuario("Carlos Silva", "csilva@marcelapaz.cl", "2222", Rol.DOCENTE);
        Long andrea = usuario("Andrea Muñoz", "amunoz@marcelapaz.cl", "3333", Rol.DOCENTE);
        usuario("Jorge Contreras", "utp@marcelapaz.cl", "5555", Rol.JEFE_UTP);
        usuario("Lorena Vega", "admin@marcelapaz.cl", "6666", Rol.ADMINISTRACION);

        horario(maria, 1, 2, "7° Básico A", "Lenguaje");
        horario(maria, 3, 4, "8° Básico B", "Lenguaje");
        horario(carlos, 1, 2, "2° Medio A", "Historia");
        horario(carlos, 5, 6, "3° Medio B", "Historia");
        horario(andrea, 3, 4, "Kínder A", "Párvulo");
        horario(andrea, 7, 8, "1° Básico A", "Matemática");

        lote("NB", 8, "Notebook", "Lenovo", "ThinkPad E14");
        lote("TB", 6, "Tablet", "Samsung", "Galaxy Tab A9");
        lote("PR", 4, "Proyector", "Epson", "PowerLite X49");
        lote("HD", 6, "Cable HDMI", "Genérico", "3 metros");
        lote("PA", 2, "Parlante", "JBL", "Flip 6");

        LocalDate hoy = LocalDate.now(reloj);
        historico("NB-01", maria, "7° Básico A", 20, Condicion.BUENO, "");
        historico("NB-03", carlos, "2° Medio A", 18, Condicion.DANADO, "Bisagra izquierda suelta");
        historico("PR-01", carlos, "3° Medio B", 15, Condicion.BUENO, "");
        historico("PR-02", andrea, "1° Básico A", 14, Condicion.INCOMPLETO, "Falta control remoto");
        historico("TB-01", andrea, "Kínder A", 12, Condicion.BUENO, "");
        historico("TB-02", andrea, "Kínder A", 12, Condicion.CON_OBSERVACIONES, "Rayón leve en la carcasa");
        historico("HD-01", maria, "8° Básico B", 9, Condicion.DANADO, "Conector doblado");
        historico("PR-01", maria, "7° Básico A", 7, Condicion.BUENO, "");
        historico("NB-02", carlos, "3° Medio B", 6, Condicion.BUENO, "");
        historico("NB-03", maria, "8° Básico B", 4, Condicion.DANADO, "Pantalla trizada en esquina inferior");
        historico("PA-01", andrea, "1° Básico A", 3, Condicion.BUENO, "");
        historico("PR-03", carlos, "2° Medio A", 2, Condicion.BUENO, "");
        cambiarEstado("NB-03", EstadoEquipo.MANTENCION);

        reserva("PR-01", carlos, "3° Medio B", hoy, 5, 6, EstadoReserva.PENDIENTE);
        reserva("TB-02", andrea, "1° Básico A", hoy, 7, 8, EstadoReserva.PENDIENTE);
        reserva("NB-01", maria, "8° Básico B", hoy.plusDays(1), 3, 4, EstadoReserva.PENDIENTE);

        Reserva reservaHd = reserva("HD-02", maria, "7° Básico A", hoy, 1, 2, EstadoReserva.RETIRADA);
        Prestamo enCurso = new Prestamo();
        enCurso.setEquipoId(equipos.get("HD-02").getId());
        enCurso.setDocenteId(maria);
        enCurso.setReservaId(reservaHd.getId());
        enCurso.setCurso("7° Básico A");
        enCurso.setRetiro(millis(hoy, LocalTime.of(7, 55)));
        enCurso.setEntregadoPorId(cra);
        prestamoRepository.save(enCurso);
        cambiarEstado("HD-02", EstadoEquipo.PRESTADO);

        log.info("Carga inicial: {} usuarios, {} equipos", usuarioRepository.count(), equipoRepository.count());
    }

    private void tipo(String nombre, String prefijo) {
        tipoEquipoRepository.save(new TipoEquipo(null, nombre, prefijo));
    }

    private Long usuario(String nombre, String correo, String pin, Rol rol) {
        return usuarioRepository.save(new Usuario(null, nombre, correo, pin, rol)).getId();
    }

    private void horario(Long docente, int desde, int hasta, String curso, String asignatura) {
        for (int dia = 1; dia <= 5; dia++) {
            for (int bloque = desde; bloque <= hasta; bloque++) {
                horarioRepository.save(new HorarioDocente(null, docente, dia, bloque, curso, asignatura));
            }
        }
    }

    private void lote(String prefijo, int cantidad, String tipo, String marca, String modelo) {
        for (int n = 1; n <= cantidad; n++) {
            String codigo = String.format("%s-%02d", prefijo, n);
            equipos.put(codigo, equipoRepository.save(new Equipo(null, codigo, tipo, marca, modelo, EstadoEquipo.DISPONIBLE, "")));
        }
    }

    private void historico(String codigo, Long docente, String curso, int diasAtras, Condicion condicion, String obs) {
        long retiro = millis(LocalDate.now(reloj).minusDays(diasAtras), LocalTime.of(8, 5));
        Prestamo p = new Prestamo();
        p.setEquipoId(equipos.get(codigo).getId());
        p.setDocenteId(docente);
        p.setCurso(curso);
        p.setRetiro(retiro);
        p.setDevolucion(retiro + 95 * 60_000L);
        p.setCondicionDevolucion(condicion);
        p.setObservacionesDevolucion(obs);
        p.setEntregadoPorId(cra);
        p.setRecibidoPorId(cra);
        p.setRetiroConfirmado(true);
        prestamoRepository.save(p);
    }

    private Reserva reserva(String codigo, Long docente, String curso, LocalDate fecha, int inicio, int fin, EstadoReserva estado) {
        return reservaRepository.save(new Reserva(null, equipos.get(codigo).getId(), docente, curso, fecha.toString(),
                inicio, fin, estado, reloj.millis()));
    }

    private void cambiarEstado(String codigo, EstadoEquipo estado) {
        Equipo equipo = equipos.get(codigo);
        equipo.setEstado(estado);
        equipoRepository.save(equipo);
    }

    private long millis(LocalDate fecha, LocalTime hora) {
        return fecha.atTime(hora).atZone(reloj.getZone()).toInstant().toEpochMilli();
    }
}
