package com.example.proyectoAquachile.Service;

import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Repository.CandidatoRepository;
import com.example.proyectoAquachile.Repository.EvaluacionRepository;
import com.example.proyectoAquachile.Repository.PostulacionRepository;
import com.example.proyectoAquachile.Repository.SolicitudEvaluacionRepository;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JefaturaDashboardServiceTest {

    @Mock private SolicitudEvaluacionRepository solicitudRepository;
    @Mock private EvaluacionRepository evaluacionRepository;
    @Mock private PostulacionRepository postulacionRepository;
    @Mock private CandidatoRepository candidatoRepository;
    @Mock private UsuarioRepository usuarioRepository;

    @InjectMocks private JefaturaDashboardService service;

    @Test
    void agregaEstadosYNoCuentaFinalizadasSinResultado() {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Santiago"));

        SolicitudEvaluacion pendiente = solicitud(1L, "Pendiente", hoy);
        SolicitudEvaluacion enProceso = solicitud(2L, "En proceso", hoy);
        SolicitudEvaluacion finalizadaSinResultado = solicitud(3L, "Finalizada", hoy);

        when(solicitudRepository.findAllWithCandidato()).thenReturn(List.of(pendiente, enProceso, finalizadaSinResultado));
        when(evaluacionRepository.findAllWithSolicitud()).thenReturn(List.of());
        when(postulacionRepository.countByFechaPostulacionGreaterThanEqualAndFechaPostulacionLessThan(
                hoy.minusDays(29).atStartOfDay(), hoy.plusDays(1).atStartOfDay())).thenReturn(4L);
        when(candidatoRepository.findCitasParaDashboard()).thenReturn(List.of());
        when(usuarioRepository.findByRolAndActivoTrue("EVALUADOR")).thenReturn(List.of());

        var response = service.obtenerDashboard(hoy.minusDays(29), hoy, null, null, null);

        assertEquals(4L, response.kpis().postulaciones());
        assertEquals(1L, response.kpis().solicitudesPendientes());
        assertEquals(1L, response.kpis().procesosEnCurso());
        assertEquals(0L, response.kpis().evaluacionesFinalizadas());
        assertEquals(3L, response.solicitudesPorEstado().stream().mapToLong(x -> x.cantidad()).sum());
    }

    @Test
    void clasificaSolicitudesSinFechaLimiteSinMarcarlasComoAtrasadas() {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Santiago"));
        SolicitudEvaluacion solicitud = solicitud(4L, "Pendiente", hoy);

        when(solicitudRepository.findAllWithCandidato()).thenReturn(List.of(solicitud));
        when(evaluacionRepository.findAllWithSolicitud()).thenReturn(List.of());
        when(postulacionRepository.countByFechaPostulacionGreaterThanEqualAndFechaPostulacionLessThan(
                hoy.minusDays(29).atStartOfDay(), hoy.plusDays(1).atStartOfDay())).thenReturn(0L);
        when(candidatoRepository.findCitasParaDashboard()).thenReturn(List.of());
        when(usuarioRepository.findByRolAndActivoTrue("EVALUADOR")).thenReturn(List.of());

        var response = service.obtenerDashboard(hoy.minusDays(29), hoy, null, null, null);

        assertEquals(1L, response.plazos().sinPlazo());
        assertEquals(0L, response.plazos().atrasadas());
    }

    @Test
    void cuentaSoloEntrevistasFuturasConHoraYNoCanceladas() {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Santiago"));
        Candidato agendada = new Candidato();
        agendada.setFechaCita(hoy.plusDays(2).toString());
        agendada.setHoraCita("10:30");
        agendada.setEstadoCita("AGENDADA");

        Candidato cancelada = new Candidato();
        cancelada.setFechaCita(hoy.plusDays(2).toString());
        cancelada.setHoraCita("11:00");
        cancelada.setEstadoCita("CANCELADA");

        Candidato sinHora = new Candidato();
        sinHora.setFechaCita(hoy.plusDays(3).toString());

        var filaAgendada = cita(agendada.getFechaCita(), agendada.getHoraCita(), agendada.getEstadoCita());
        var filaCancelada = cita(cancelada.getFechaCita(), cancelada.getHoraCita(), cancelada.getEstadoCita());
        var filaSinHora = cita(sinHora.getFechaCita(), sinHora.getHoraCita(), sinHora.getEstadoCita());

        when(solicitudRepository.findAllWithCandidato()).thenReturn(List.of());
        when(evaluacionRepository.findAllWithSolicitud()).thenReturn(List.of());
        when(postulacionRepository.countByFechaPostulacionGreaterThanEqualAndFechaPostulacionLessThan(
                hoy.minusDays(29).atStartOfDay(), hoy.plusDays(1).atStartOfDay())).thenReturn(0L);
        when(candidatoRepository.findCitasParaDashboard()).thenReturn(List.of(
                filaAgendada,
                filaCancelada,
                filaSinHora
        ));
        when(usuarioRepository.findByRolAndActivoTrue("EVALUADOR")).thenReturn(List.of());

        var response = service.obtenerDashboard(hoy.minusDays(29), hoy, null, null, null);

        assertEquals(1L, response.kpis().entrevistasAgendadas());
    }

    @Test
    void mantienePendientesActualesAunqueSeanAnterioresAlPeriodo() {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Santiago"));
        SolicitudEvaluacion antigua = solicitud(8L, "Pendiente", hoy.minusDays(90));

        when(solicitudRepository.findAllWithCandidato()).thenReturn(List.of(antigua));
        when(evaluacionRepository.findAllWithSolicitud()).thenReturn(List.of());
        when(postulacionRepository.countByFechaPostulacionGreaterThanEqualAndFechaPostulacionLessThan(
                hoy.minusDays(29).atStartOfDay(), hoy.plusDays(1).atStartOfDay())).thenReturn(0L);
        when(candidatoRepository.findCitasParaDashboard()).thenReturn(List.of());
        when(usuarioRepository.findByRolAndActivoTrue("EVALUADOR")).thenReturn(List.of());

        var response = service.obtenerDashboard(hoy.minusDays(29), hoy, null, null, null);

        assertEquals(1L, response.kpis().solicitudesPendientes());
        assertEquals(0, response.solicitudes().size());
        assertEquals(0L, response.solicitudesPorEstado().stream().mapToLong(x -> x.cantidad()).sum());
    }

    private CandidatoRepository.CitaDashboardRow cita(String fecha, String hora, String estado) {
        CandidatoRepository.CitaDashboardRow cita = mock(CandidatoRepository.CitaDashboardRow.class);
        lenient().when(cita.getFechaCita()).thenReturn(fecha);
        lenient().when(cita.getHoraCita()).thenReturn(hora);
        lenient().when(cita.getEstadoCita()).thenReturn(estado);
        return cita;
    }

    private SolicitudEvaluacion solicitud(Long id, String estado, LocalDate fecha) {
        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setId(id);
        solicitud.setEstado(estado);
        solicitud.setFechaSolicitud(fecha);
        Candidato candidato = new Candidato();
        candidato.setNombre("Candidato Demo");
        solicitud.setCandidato(candidato);
        return solicitud;
    }
}