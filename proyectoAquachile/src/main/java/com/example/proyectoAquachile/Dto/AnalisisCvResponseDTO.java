package com.example.proyectoAquachile.Dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(name = "AnalisisCvResponse", description = "Respuesta completa del análisis documental de CV con trazabilidad, modelo IA utilizado y estado de validación humana.")
public record AnalisisCvResponseDTO(
        @Schema(description = "ID único del registro de análisis.", example = "12")
        Long analisisId,

        @Schema(description = "ID de la postulación asociada (cuando el flujo proviene del portal público).", example = "5", nullable = true)
        Long postulacionId,

        @Schema(description = "ID del candidato asociado.", example = "8")
        Long candidatoId,

        @Schema(description = "Nombre interno del candidato registrado en el sistema.", example = "Sofía Valenzuela Soto")
        String nombreCandidatoInterno,

        @Schema(description = "Cargo al que postula el candidato.", example = "Jefe de Centro de Cultivo")
        String cargoPostula,

        @Schema(description = "Familia funcional del cargo.", example = "Operaciones Mar")
        String familiaCargo,

        @Schema(description = "Nombre original del archivo PDF analizado.", example = "CV_Sofia_Valenzuela.pdf")
        String nombreArchivoAnalizado,

        @Schema(description = "Hash SHA-256 del documento analizado para control de integridad.", example = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
        String hashDocumento,

        @Schema(description = "Identificador del modelo de IA utilizado en la inferencia.", example = "gemini-2.5-flash-lite")
        String modeloUtilizado,

        @Schema(description = "Fecha y hora de generación del análisis.", example = "2026-11-29T11:15:00")
        LocalDateTime fechaGeneracion,

        @Schema(description = "Estado técnico de ejecución del análisis.", example = "COMPLETADO", allowableValues = {"COMPLETADO", "ERROR"})
        String estadoAnalisis,

        @Schema(description = "Estado de supervisión humana.", example = "VALIDADO", allowableValues = {"PENDIENTE_REVISION", "EN_REVISION", "VALIDADO"})
        String estadoRevision,

        @Schema(description = "Username del analista que validó el informe.", example = "analista.demo", nullable = true)
        String usuarioValidador,

        @Schema(description = "Fecha y hora de validación humana.", example = "2026-11-29T11:40:00", nullable = true)
        LocalDateTime fechaValidacion,

        @Schema(description = "Notas u observaciones registradas por el analista.", example = "Experiencia verificada; apto para avanzar a evaluación psicolaboral.", nullable = true)
        String observacionesAnalista,

        @Schema(description = "Resultado estructurado original producido por la IA (inmutable para auditoría).")
        AnalisisCvDTO resultadoIaOriginal,

        @Schema(description = "Versión vigente tras las correcciones o aprobaciones del analista.")
        AnalisisCvDTO datosActuales,

        @Schema(description = "Preguntas sugeridas generadas para la entrevista psicolaboral.", nullable = true)
        PreguntasApoyoDTO preguntasApoyo
) {
    public AnalisisCvResponseDTO(
            Long analisisId,
            Long candidatoId,
            String nombreCandidatoInterno,
            String cargoPostula,
            String familiaCargo,
            String nombreArchivoAnalizado,
            String hashDocumento,
            String modeloUtilizado,
            LocalDateTime fechaGeneracion,
            String estadoAnalisis,
            String estadoRevision,
            String usuarioValidador,
            LocalDateTime fechaValidacion,
            String observacionesAnalista,
            AnalisisCvDTO resultadoIaOriginal,
            AnalisisCvDTO datosActuales,
            PreguntasApoyoDTO preguntasApoyo
    ) {
        this(
                analisisId, null, candidatoId, nombreCandidatoInterno, cargoPostula, familiaCargo,
                nombreArchivoAnalizado, hashDocumento, modeloUtilizado, fechaGeneracion,
                estadoAnalisis, estadoRevision, usuarioValidador, fechaValidacion,
                observacionesAnalista, resultadoIaOriginal, datosActuales, preguntasApoyo
        );
    }
}