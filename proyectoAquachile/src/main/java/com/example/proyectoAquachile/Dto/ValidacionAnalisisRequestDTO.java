package com.example.proyectoAquachile.Dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Solicitud enviada por el ANALISTA para guardar correcciones o validar los antecedentes extraídos.
 */
@Schema(name = "ValidacionAnalisisRequest", description = "Payload para guardar revisión parcial o confirmar la validación humana de un análisis de CV.")
public record ValidacionAnalisisRequestDTO(
        @Schema(description = "Estructura del análisis con los estados de revisión o textos corregidos por el analista.")
        AnalisisCvDTO datosRevisados,

        @Schema(description = "Observaciones generales del analista sobre el perfil del candidato.", example = "Antecedentes verificados con respaldo documental. Se autoriza visibilidad al evaluador.")
        String observacionesAnalista,

        @Schema(description = "Si es true, marca el análisis como VALIDADO y lo habilita para consulta del evaluador; si es false, guarda un borrador de revisión.", example = "true")
        boolean confirmarValidacion
) {}