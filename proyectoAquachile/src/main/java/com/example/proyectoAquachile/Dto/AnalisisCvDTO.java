package com.example.proyectoAquachile.Dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Estructura profesional del análisis documental asistido por IA con evidencias verificables,
 * matriz de requisitos del cargo y estados de revisión humana por antecedente.
 */
@Schema(name = "AnalisisCvDetalle", description = "Estructura detallada de antecedentes extraídos del CV, evidencias verificadas y matriz de cumplimiento del cargo.")
public record AnalisisCvDTO(
        @Schema(description = "Nombre o identificador anonimizado detectado en el documento.", example = "POSTULANTE_ANONIMIZADO")
        String nombreDetectado,

        @Schema(description = "Título profesional o técnico principal identificado.", example = "Ingeniero en Acuicultura")
        String tituloProfesional,

        @Schema(description = "Síntesis objetiva del perfil profesional extraída exclusivamente de evidencia verificable.", example = "Profesional con 4 años de experiencia en operación y control sanitario de centros de cultivo en la Región de Los Lagos.")
        String resumenProfesionalObjetivo,

        @Schema(description = "Antecedentes de formación académica detectados.")
        List<FormacionItemDTO> formacionAcademica,

        @Schema(description = "Trayectoria laboral con duración calculada y funciones respaldadas.")
        List<ExperienciaItemDTO> experienciasLaborales,

        @Schema(description = "Herramientas, software y habilidades técnicas identificadas.")
        List<HabilidadItemDTO> habilidadesTecnicas,

        @Schema(description = "Competencias transversales o conductuales declaradas.")
        List<CompetenciaItemDTO> competenciasDeclaradas,

        @Schema(description = "Certificaciones, cursos y licencias relevantes.")
        List<CertificacionItemDTO> certificacionesYLicencias,

        @Schema(description = "Contraste itemizado contra los requisitos definidos para el cargo.")
        List<RequisitoMatrizItemDTO> matrizRequisitos,

        @Schema(description = "Antecedentes ausentes, ambiguos o sin respaldo explícito que requieren verificación humana.")
        List<DatoFaltanteItemDTO> datosFaltantesOAmbiguos
) {
    @Schema(name = "EvidenciaDocumental", description = "Cita textual y ubicación en el PDF que respalda un antecedente.")
    public record EvidenciaDTO(
            @Schema(description = "Número de página del PDF donde aparece el fragmento.", example = "1")
            Integer pagina,
            @Schema(description = "Fragmento literal extraído del currículum.", example = "Jefe de Centro de Cultivo - Pesquera Austral (2022 - 2025)")
            String fragmento,
            @Schema(description = "Categoría del antecedente respaldado.", example = "EXPERIENCIA")
            String tipoAntecedente,
            @Schema(description = "Resultado de verificación cruzada contra el texto real del PDF.", example = "VERIFICADO", allowableValues = {"VERIFICADO", "PARCIAL", "NO_VERIFICADO"})
            String estadoVerificacion
    ) {}

    @Schema(name = "FormacionItem", description = "Registro de formación académica detectado en el CV.")
    public record FormacionItemDTO(
            @Schema(description = "Nombre del título o grado académico.", example = "Ingeniería en Acuicultura")
            String titulo,
            @Schema(description = "Institución educativa.", example = "Universidad Austral de Chile")
            String institucion,
            @Schema(description = "Período de estudios.", example = "2016 - 2021")
            String periodo,
            @Schema(description = "Estado académico declarado.", example = "Titulado")
            String estadoAcademico,
            EvidenciaDTO evidencia,
            @Schema(description = "Estado de revisión del analista humano.", example = "PENDIENTE", allowableValues = {"PENDIENTE", "APROBADO", "OBSERVADO", "DESCARTADO"})
            String estadoRevisionItem
    ) {}

    @Schema(name = "ExperienciaItem", description = "Experiencia laboral detectada con cálculo determinístico de duración.")
    public record ExperienciaItemDTO(
            @Schema(description = "Cargo desempeñado.", example = "Asistente de Centro de Cultivo")
            String cargo,
            @Schema(description = "Empresa o institución empleadora.", example = "Cultivos Marinos del Sur")
            String empresa,
            @Schema(description = "Rango de fechas declarado.", example = "Marzo 2022 - Octubre 2025")
            String periodo,
            @Schema(description = "Duración calculada en años y meses.", example = "3 años, 7 meses")
            String duracionCalculada,
            @Schema(description = "Lista de funciones y responsabilidades respaldadas.")
            List<String> funciones,
            EvidenciaDTO evidencia,
            @Schema(description = "Estado de revisión del analista humano.", example = "PENDIENTE", allowableValues = {"PENDIENTE", "APROBADO", "OBSERVADO", "DESCARTADO"})
            String estadoRevisionItem
    ) {}

    @Schema(name = "HabilidadItem", description = "Habilidad técnica o manejo de herramientas.")
    public record HabilidadItemDTO(
            @Schema(description = "Nombre de la habilidad o herramienta.", example = "Excel Avanzado / Control de Biomasa")
            String nombre,
            @Schema(description = "Contexto en el que fue aplicada.", example = "Reportes diarios de alimentación y mortalidad")
            String contextoUso,
            EvidenciaDTO evidencia,
            @Schema(description = "Estado de revisión del analista humano.", example = "PENDIENTE", allowableValues = {"PENDIENTE", "APROBADO", "OBSERVADO", "DESCARTADO"})
            String estadoRevisionItem
    ) {}

    @Schema(name = "CompetenciaItem", description = "Competencia conductual o transversal.")
    public record CompetenciaItemDTO(
            @Schema(description = "Nombre de la competencia.", example = "Liderazgo de equipos operativos")
            String nombre,
            EvidenciaDTO evidencia,
            @Schema(description = "Estado de revisión del analista humano.", example = "PENDIENTE", allowableValues = {"PENDIENTE", "APROBADO", "OBSERVADO", "DESCARTADO"})
            String estadoRevisionItem
    ) {}

    @Schema(name = "CertificacionItem", description = "Certificación, licencia o curso acreditado.")
    public record CertificacionItemDTO(
            @Schema(description = "Nombre de la certificación o licencia.", example = "Curso Prevención de Riesgos en Centros de Cultivo")
            String nombre,
            @Schema(description = "Entidad certificadora.", example = "ACHS")
            String entidadEmisora,
            @Schema(description = "Año o vigencia declarada.", example = "2024")
            String vigencia,
            EvidenciaDTO evidencia,
            @Schema(description = "Estado de revisión del analista humano.", example = "PENDIENTE", allowableValues = {"PENDIENTE", "APROBADO", "OBSERVADO", "DESCARTADO"})
            String estadoRevisionItem
    ) {}

    @Schema(name = "RequisitoMatrizItem", description = "Resultado de evaluación de un requisito específico del cargo.")
    public record RequisitoMatrizItemDTO(
            @Schema(description = "ID del requisito configurado en el sistema (puede ser null si es criterio general).", example = "3")
            Long requisitoId,
            @Schema(description = "Descripción del requisito evaluado.", example = "Experiencia laboral previa en funciones equivalentes al cargo")
            String requisito,
            @Schema(description = "Indica si el requisito es excluyente/obligatorio.", example = "true")
            boolean obligatorio,
            @Schema(description = "Nivel de cumplimiento determinado.", example = "CUMPLIDO", allowableValues = {"CUMPLIDO", "PARCIAL", "NO_CUMPLIDO", "SIN_EVIDENCIA"})
            String resultadoAnalisis,
            @Schema(description = "Justificación basada en la evidencia encontrada.", example = "Acredita 3 años y 7 meses en centro de cultivo.")
            String observacionEvidencia,
            EvidenciaDTO evidencia,
            @Schema(description = "Estado de revisión del analista humano.", example = "PENDIENTE", allowableValues = {"PENDIENTE", "APROBADO", "OBSERVADO", "DESCARTADO"})
            String estadoRevisionItem
    ) {}

    @Schema(name = "DatoFaltanteItem", description = "Brecha o ambigüedad detectada que debe explorarse en entrevista.")
    public record DatoFaltanteItemDTO(
            @Schema(description = "Antecedente faltante o impreciso.", example = "Licencia de conducir clase B")
            String antecedente,
            @Schema(description = "Motivo de la observación.", example = "No se menciona explícitamente en el CV.")
            String motivo,
            @Schema(description = "Indica si requiere confirmación durante la entrevista.", example = "true")
            boolean requiereRevisionHumana
    ) {}
}