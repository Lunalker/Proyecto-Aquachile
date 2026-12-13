package com.example.proyectoAquachile.Dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record JefaturaDashboardDTO(
        LocalDateTime actualizadoEn,
        LocalDate desde,
        LocalDate hasta,
        Kpis kpis,
        List<EvaluadorOption> evaluadores,
        List<String> responsables,
        List<EstadoCount> solicitudesPorEstado,
        List<CargaPersona> cargaPorEvaluador,
        List<CargaPersona> cargaPorResponsable,
        ResumenPlazos plazos,
        List<SolicitudResumen> solicitudes,
        List<SolicitudResumen> alertas
) {
    public record Kpis(
            long postulaciones,
            long solicitudesPendientes,
            long entrevistasAgendadas,
            long procesosEnCurso,
            long evaluacionesFinalizadas
    ) {}

    public record EvaluadorOption(Long id, String nombre, String username) {}
    public record EstadoCount(String estado, long cantidad) {}

    public record CargaPersona(
            String clave,
            String nombre,
            long total,
            long pendientes,
            long enProceso,
            long finalizadas,
            long atrasadas
    ) {}

    public record ResumenPlazos(
            long enPlazo,
            long proximasVencer,
            long atrasadas,
            long sinPlazo
    ) {}

    public record SolicitudResumen(
            Long id,
            String codigo,
            String candidato,
            String cargo,
            String responsable,
            String evaluador,
            String estado,
            LocalDate fechaSolicitud,
            LocalDate fechaLimite,
            String situacion
    ) {}
}
