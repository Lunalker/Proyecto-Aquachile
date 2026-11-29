package com.example.proyectoAquachile.Dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "OfertaLaboralRequest", description = "Datos requeridos para crear o actualizar una oferta laboral en AquaChile.")
public class OfertaLaboralRequestDTO {

    @Schema(description = "Nombre del cargo vacante.", example = "Analista de Control de Calidad", requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 150)
    private String cargo;

    @Schema(description = "Categoría o familia funcional del cargo.", example = "Procesos y Planta", requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 120)
    private String categoria;

    @Schema(description = "Ciudad, planta o centro de trabajo.", example = "Puerto Montt, Región de Los Lagos", requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 150)
    private String ubicacion;

    @Schema(description = "Modalidad de desempeño.", example = "Presencial", allowableValues = {"Presencial", "Híbrida", "Remota"}, requiredMode = Schema.RequiredMode.REQUIRED)
    private String modalidad;

    @Schema(description = "Fecha de publicación en formato YYYY-MM-DD o ISO-8601.", example = "2026-11-29", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fechaPublicacion;

    @Schema(description = "Cantidad de vacantes disponibles (entre 1 y 999).", example = "2", minimum = "1", maximum = "999", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer cupos;

    @Schema(description = "Resumen general del propósito y contexto del puesto.", example = "Asegurar el cumplimiento de estándares HACCP y calidad en líneas de proceso.", requiredMode = Schema.RequiredMode.REQUIRED)
    private String descripcion;

    @Schema(description = "Principales responsabilidades y funciones diarias.", example = "Auditar líneas de proceso; validar registros de trazabilidad y temperatura.", requiredMode = Schema.RequiredMode.REQUIRED)
    private String funciones;

    @Schema(description = "Formación académica, experiencia y competencias exigidas.", example = "Ingeniería en Alimentos o afín; experiencia en normativa HACCP.", requiredMode = Schema.RequiredMode.REQUIRED)
    private String requisitos;

    @Schema(description = "Beneficios asociados al cargo.", example = "Casino corporativo, bus de acercamiento y seguro complementario.", requiredMode = Schema.RequiredMode.REQUIRED)
    private String beneficios;

    @Schema(description = "Sueldo líquido/bruto o rango salarial referencial.", example = "$1.450.000 - $1.750.000 CLP", requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 120)
    private String rangoSalarial;

    @Schema(description = "Estado de visibilidad de la oferta.", example = "PUBLICADA", allowableValues = {"PUBLICADA", "DESPUBLICADA"}, requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String estadoPublicacion;

    public OfertaLaboralRequestDTO() {}

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }

    public String getModalidad() { return modalidad; }
    public void setModalidad(String modalidad) { this.modalidad = modalidad; }

    public String getFechaPublicacion() { return fechaPublicacion; }
    public void setFechaPublicacion(String fechaPublicacion) { this.fechaPublicacion = fechaPublicacion; }

    public Integer getCupos() { return cupos; }
    public void setCupos(Integer cupos) { this.cupos = cupos; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getFunciones() { return funciones; }
    public void setFunciones(String funciones) { this.funciones = funciones; }

    public String getRequisitos() { return requisitos; }
    public void setRequisitos(String requisitos) { this.requisitos = requisitos; }

    public String getBeneficios() { return beneficios; }
    public void setBeneficios(String beneficios) { this.beneficios = beneficios; }

    public String getRangoSalarial() { return rangoSalarial; }
    public void setRangoSalarial(String rangoSalarial) { this.rangoSalarial = rangoSalarial; }

    public String getEstadoPublicacion() { return estadoPublicacion; }
    public void setEstadoPublicacion(String estadoPublicacion) { this.estadoPublicacion = estadoPublicacion; }
}