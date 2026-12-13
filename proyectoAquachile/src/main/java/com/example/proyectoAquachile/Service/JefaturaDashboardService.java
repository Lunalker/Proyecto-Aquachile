package com.example.proyectoAquachile.Service;

import com.example.proyectoAquachile.Dto.JefaturaDashboardDTO;
import com.example.proyectoAquachile.Model.Evaluacion;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Repository.CandidatoRepository;
import com.example.proyectoAquachile.Repository.EvaluacionRepository;
import com.example.proyectoAquachile.Repository.PostulacionRepository;
import com.example.proyectoAquachile.Repository.SolicitudEvaluacionRepository;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class JefaturaDashboardService {

    private static final ZoneId ZONA_CHILE = ZoneId.of("America/Santiago");
    private static final int DIAS_AVISO_VENCIMIENTO = 3;

    private final SolicitudEvaluacionRepository solicitudRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final PostulacionRepository postulacionRepository;
    private final CandidatoRepository candidatoRepository;
    private final UsuarioRepository usuarioRepository;

    public JefaturaDashboardService(
            SolicitudEvaluacionRepository solicitudRepository,
            EvaluacionRepository evaluacionRepository,
            PostulacionRepository postulacionRepository,
            CandidatoRepository candidatoRepository,
            UsuarioRepository usuarioRepository) {
        this.solicitudRepository = solicitudRepository;
        this.evaluacionRepository = evaluacionRepository;
        this.postulacionRepository = postulacionRepository;
        this.candidatoRepository = candidatoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public JefaturaDashboardDTO obtenerDashboard(
            LocalDate desdeSolicitado,
            LocalDate hastaSolicitado,
            String evaluadorFiltro,
            String responsableFiltro,
            String estadoFiltro) {

        LocalDateTime ahora = LocalDateTime.now(ZONA_CHILE);
        LocalDate hoy = ahora.toLocalDate();
        LocalDate desde = desdeSolicitado == null ? hoy.minusDays(29) : desdeSolicitado;
        LocalDate hasta = hastaSolicitado == null ? hoy : hastaSolicitado;

        if (desde.isAfter(hasta)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha inicial no puede ser posterior a la fecha final.");
        }
        if (desde.plusDays(365).isBefore(hasta)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rango de consulta no puede superar 366 días.");
        }

        String evaluadorSeleccionado = limpiar(evaluadorFiltro);
        String responsableSeleccionado = limpiar(responsableFiltro);
        String estadoSeleccionado = limpiar(estadoFiltro);

        List<SolicitudEvaluacion> todas = solicitudRepository.findAllWithCandidato();
        Map<Long, Evaluacion> evaluaciones = evaluacionRepository.findAllWithSolicitud().stream()
                .filter(e -> e.getSolicitud() != null && e.getSolicitud().getId() != null)
                .collect(Collectors.toMap(e -> e.getSolicitud().getId(), Function.identity(), (a, b) -> a));

        Map<String, String> nombresEvaluadores = usuarioRepository.findByRolAndActivoTrue("EVALUADOR").stream()
                .collect(Collectors.toMap(
                        u -> normalizarClave(u.getUsername()),
                        u -> u.getNombreCompleto(),
                        (a, b) -> a
                ));

        List<SolicitudEvaluacion> actualesFiltradas = todas.stream()
                .filter(s -> coincideFiltros(s, evaluadorSeleccionado, responsableSeleccionado, estadoSeleccionado))
                .toList();

        List<SolicitudEvaluacion> solicitudesPeriodo = actualesFiltradas.stream()
                .filter(s -> s.getFechaSolicitud() != null)
                .filter(s -> !s.getFechaSolicitud().isBefore(desde) && !s.getFechaSolicitud().isAfter(hasta))
                .toList();

        long postulaciones = postulacionRepository.countByFechaPostulacionGreaterThanEqualAndFechaPostulacionLessThan(
                desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());

        long entrevistasAgendadas = candidatoRepository.findCitasParaDashboard().stream()
                .filter(cita -> !esCitaCancelada(cita.getEstadoCita()))
                .map(cita -> parsearFechaHoraCita(cita.getFechaCita(), cita.getHoraCita()))
                .flatMap(java.util.Optional::stream)
                .filter(fecha -> !fecha.isBefore(ahora))
                .count();

        long pendientes = actualesFiltradas.stream().filter(s -> esPendiente(s.getEstado())).count();
        long enProceso = actualesFiltradas.stream().filter(s -> esEnProceso(s.getEstado())).count();
        long finalizadas = solicitudesPeriodo.stream()
                .filter(s -> esFinalizada(s.getEstado()))
                .filter(s -> tieneResultado(evaluaciones.get(s.getId())))
                .count();

        List<JefaturaDashboardDTO.EstadoCount> porEstado = List.of(
                new JefaturaDashboardDTO.EstadoCount("Pendiente", solicitudesPeriodo.stream().filter(s -> esPendiente(s.getEstado())).count()),
                new JefaturaDashboardDTO.EstadoCount("En proceso", solicitudesPeriodo.stream().filter(s -> esEnProceso(s.getEstado())).count()),
                new JefaturaDashboardDTO.EstadoCount("Finalizada", solicitudesPeriodo.stream().filter(s -> esFinalizada(s.getEstado())).count())
        );

        List<SolicitudEvaluacion> activas = actualesFiltradas.stream()
                .filter(s -> !esFinalizada(s.getEstado()))
                .toList();

        JefaturaDashboardDTO.ResumenPlazos resumenPlazos = new JefaturaDashboardDTO.ResumenPlazos(
                activas.stream().filter(s -> "EN PLAZO".equals(situacion(s, hoy))).count(),
                activas.stream().filter(s -> "PRÓXIMA A VENCER".equals(situacion(s, hoy))).count(),
                activas.stream().filter(s -> "ATRASADA".equals(situacion(s, hoy))).count(),
                activas.stream().filter(s -> "SIN PLAZO DEFINIDO".equals(situacion(s, hoy))).count()
        );

        List<JefaturaDashboardDTO.CargaPersona> cargaEvaluadores = agruparCarga(
                actualesFiltradas,
                SolicitudEvaluacion::getEvaluadorAsignado,
                clave -> clave == null || clave.isBlank()
                        ? "Sin evaluador asignado"
                        : nombresEvaluadores.getOrDefault(normalizarClave(clave), clave),
                hoy,
                evaluaciones
        );

        List<JefaturaDashboardDTO.CargaPersona> cargaResponsables = agruparCarga(
                actualesFiltradas,
                SolicitudEvaluacion::getProfesionalResponsable,
                clave -> clave == null || clave.isBlank() ? "Sin responsable" : clave,
                hoy,
                evaluaciones
        );

        List<JefaturaDashboardDTO.SolicitudResumen> filas = solicitudesPeriodo.stream()
                .sorted(Comparator.comparing(SolicitudEvaluacion::getFechaSolicitud,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(s -> convertirFila(s, nombresEvaluadores, hoy))
                .toList();

        List<JefaturaDashboardDTO.SolicitudResumen> alertas = activas.stream()
                .filter(s -> situacion(s, hoy).equals("ATRASADA")
                        || situacion(s, hoy).equals("PRÓXIMA A VENCER")
                        || situacion(s, hoy).equals("SIN PLAZO DEFINIDO"))
                .sorted(Comparator.comparing(SolicitudEvaluacion::getFechaLimite,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(s -> convertirFila(s, nombresEvaluadores, hoy))
                .toList();

        List<JefaturaDashboardDTO.EvaluadorOption> evaluadoresDisponibles = usuarioRepository
                .findByRolAndActivoTrue("EVALUADOR").stream()
                .map(u -> new JefaturaDashboardDTO.EvaluadorOption(u.getId(), u.getNombreCompleto(), u.getUsername()))
                .sorted(Comparator.comparing(JefaturaDashboardDTO.EvaluadorOption::nombre,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();

        List<String> responsables = todas.stream()
                .map(SolicitudEvaluacion::getProfesionalResponsable)
                .filter(v -> v != null && !v.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        return new JefaturaDashboardDTO(
                LocalDateTime.now(ZONA_CHILE),
                desde,
                hasta,
                new JefaturaDashboardDTO.Kpis(postulaciones, pendientes, entrevistasAgendadas, enProceso, finalizadas),
                evaluadoresDisponibles,
                responsables,
                porEstado,
                cargaEvaluadores,
                cargaResponsables,
                resumenPlazos,
                filas,
                alertas
        );
    }

    private boolean coincideFiltros(SolicitudEvaluacion s, String evaluador, String responsable, String estado) {
        if (!evaluador.isEmpty()) {
            String asignado = limpiar(s.getEvaluadorAsignado());
            if ("SIN_ASIGNAR".equalsIgnoreCase(evaluador)) {
                if (!asignado.isEmpty()) return false;
            } else if (!asignado.equalsIgnoreCase(evaluador)) {
                return false;
            }
        }
        if (!responsable.isEmpty()) {
            String asignado = limpiar(s.getProfesionalResponsable());
            if ("SIN_RESPONSABLE".equalsIgnoreCase(responsable)) {
                if (!asignado.isEmpty()) return false;
            } else if (!asignado.equalsIgnoreCase(responsable)) {
                return false;
            }
        }
        if (!estado.isEmpty() && !estadoCanonico(s.getEstado()).equals(estadoCanonico(estado))) return false;
        return true;
    }

    private List<JefaturaDashboardDTO.CargaPersona> agruparCarga(
            List<SolicitudEvaluacion> solicitudes,
            Function<SolicitudEvaluacion, String> claveFuncion,
            Function<String, String> nombreFuncion,
            LocalDate hoy,
            Map<Long, Evaluacion> evaluaciones) {

        Map<String, List<SolicitudEvaluacion>> grupos = new LinkedHashMap<>();
        for (SolicitudEvaluacion s : solicitudes) {
            String claveOriginal = claveFuncion.apply(s);
            String clave = claveOriginal == null || claveOriginal.isBlank()
                    ? "__SIN_ASIGNAR__"
                    : claveOriginal.trim();
            grupos.computeIfAbsent(clave, ignored -> new ArrayList<>()).add(s);
        }

        return grupos.entrySet().stream()
                .map(entry -> {
                    List<SolicitudEvaluacion> grupo = entry.getValue();
                    return new JefaturaDashboardDTO.CargaPersona(
                            entry.getKey(),
                            nombreFuncion.apply("__SIN_ASIGNAR__".equals(entry.getKey()) ? null : entry.getKey()),
                            grupo.size(),
                            grupo.stream().filter(s -> esPendiente(s.getEstado())).count(),
                            grupo.stream().filter(s -> esEnProceso(s.getEstado())).count(),
                            grupo.stream().filter(s -> esFinalizada(s.getEstado()))
                                    .filter(s -> tieneResultado(evaluaciones.get(s.getId()))).count(),
                            grupo.stream().filter(s -> !esFinalizada(s.getEstado()) && "ATRASADA".equals(situacion(s, hoy))).count()
                    );
                })
                .sorted(Comparator.comparingLong(JefaturaDashboardDTO.CargaPersona::total).reversed()
                        .thenComparing(JefaturaDashboardDTO.CargaPersona::nombre, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private JefaturaDashboardDTO.SolicitudResumen convertirFila(
            SolicitudEvaluacion s,
            Map<String, String> nombresEvaluadores,
            LocalDate hoy) {
        String evaluador = limpiar(s.getEvaluadorAsignado()).isEmpty()
                ? null
                : nombresEvaluadores.getOrDefault(normalizarClave(s.getEvaluadorAsignado()), s.getEvaluadorAsignado());
        String candidato = s.getCandidato() == null ? null : s.getCandidato().getNombre();
        return new JefaturaDashboardDTO.SolicitudResumen(
                s.getId(),
                "SOL-" + String.format(Locale.ROOT, "%06d", s.getId()),
                candidato,
                s.getCargo(),
                s.getProfesionalResponsable(),
                evaluador,
                s.getEstado(),
                s.getFechaSolicitud(),
                s.getFechaLimite(),
                situacion(s, hoy)
        );
    }

    private String situacion(SolicitudEvaluacion s, LocalDate hoy) {
        if (esFinalizada(s.getEstado())) return "FINALIZADA";
        if (s.getFechaLimite() == null) return "SIN PLAZO DEFINIDO";
        if (s.getFechaLimite().isBefore(hoy)) return "ATRASADA";
        if (!s.getFechaLimite().isAfter(hoy.plusDays(DIAS_AVISO_VENCIMIENTO))) return "PRÓXIMA A VENCER";
        return "EN PLAZO";
    }

    private boolean tieneResultado(Evaluacion evaluacion) {
        return evaluacion != null && evaluacion.getResultado() != null && !evaluacion.getResultado().isBlank();
    }

    private boolean esCitaCancelada(String estadoCita) {
        return estadoCita != null && "CANCELADA".equals(normalizarClave(estadoCita));
    }

    private java.util.Optional<LocalDateTime> parsearFechaHoraCita(String fechaCita, String horaCita) {
        try {
            if (fechaCita == null || horaCita == null) {
                return java.util.Optional.empty();
            }
            LocalDate fecha = LocalDate.parse(fechaCita.substring(0, 10));
            java.time.LocalTime hora = java.time.LocalTime.parse(horaCita.trim().substring(0, 5));
            return java.util.Optional.of(LocalDateTime.of(fecha, hora));
        } catch (RuntimeException ex) {
            return java.util.Optional.empty();
        }
    }

    private String estadoCanonico(String estado) {
        if (esPendiente(estado)) return "PENDIENTE";
        if (esEnProceso(estado)) return "EN PROCESO";
        if (esFinalizada(estado)) return "FINALIZADA";
        return normalizarClave(estado).replace('_', ' ');
    }

    private boolean esPendiente(String estado) {
        return normalizarClave(estado).equals("PENDIENTE");
    }

    private boolean esEnProceso(String estado) {
        String normalizado = normalizarClave(estado);
        return normalizado.equals("EN PROCESO") || normalizado.equals("EN_PROCESO");
    }

    private boolean esFinalizada(String estado) {
        String normalizado = normalizarClave(estado);
        return normalizado.equals("FINALIZADA") || normalizado.equals("COMPLETADA");
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private String normalizarClave(String valor) {
        return Normalizer.normalize(limpiar(valor), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toUpperCase(Locale.ROOT);
    }
}
