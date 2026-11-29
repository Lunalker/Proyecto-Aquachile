package com.example.proyectoAquachile.Dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Preguntas sugeridas para apoyar la entrevista o evaluación profesional del EVALUADOR,
 * derivadas de brechas, ambigüedades o requisitos pendientes de verificación.
 */
@Schema(name = "PreguntasApoyo", description = "Batería de preguntas sugeridas por IA para apoyar la entrevista del evaluador.")
public record PreguntasApoyoDTO(
        @Schema(description = "Fecha y hora en que se generaron las preguntas.", example = "2026-11-29T11:45:00")
        LocalDateTime fechaGeneracion,

        @Schema(description = "Modelo de IA que generó las preguntas.", example = "gemini-2.5-flash-lite")
        String modeloUtilizado,

        @Schema(description = "Listado de preguntas enfocadas en brechas o antecedentes a profundizar.")
        List<PreguntaSugeridaItem> preguntas
) {
    @Schema(name = "PreguntaSugeridaItem", description = "Pregunta individual con su objetivo de verificación.")
    public record PreguntaSugeridaItem(
            @Schema(description = "Pregunta sugerida para formular al candidato.", example = "¿Qué protocolos de bioseguridad y control de mortalidad aplicaste directamente en tu última experiencia en centro de cultivo?")
            String pregunta,
            @Schema(description = "Propósito técnico o conductual de la pregunta.", example = "Verificar profundidad práctica en normativa sanitaria.")
            String objetivoVerificacion,
            @Schema(description = "Antecedente o brecha del CV que motiva la pregunta.", example = "Experiencia en centro de cultivo sin detalle de protocolos sanitarios.")
            String antecedenteRelacionado
    ) {}
}