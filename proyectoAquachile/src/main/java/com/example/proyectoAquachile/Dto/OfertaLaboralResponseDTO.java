package com.example.proyectoAquachile.Dto;

import com.example.proyectoAquachile.Model.OfertaLaboral;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(name = "OfertaLaboralResponse", description = "Representación completa de una oferta laboral registrada en el sistema.")
public class OfertaLaboralResponseDTO {

    @Schema(description = "Identificador único de la oferta laboral.", example = "1")
    private Long id;

    @Schema(description = "Nombre del cargo.", example = "Jefe de Centro de Cultivo")
    private String cargo;

    @Schema(description = "Categoría o familia del cargo.", example = "Operaciones Mar")
    private String categoria;

    @Schema(description = "Ubicación geográfica o planta.", example = "Calbuco, Región de Los Lagos")
    private String ubicacion;

    @Schema(description = "Modalidad de trabajo.", example = "Presencial")
    private String modalidad;

    @Schema(description = "Fecha y hora de publicación.", example = "2026-11-29T10:30:00")
    private LocalDateTime fechaPublicacion;

    @Schema(description = "Cantidad de cupos disponibles.", example = "2")
    private Integer cupos;

    @Schema(description = "Descripción general del puesto.", example = "Liderar la operación productiva, sanitaria y ambiental del centro.")
    private String descripcion;

    @Schema(description = "Funciones principales del cargo.", example = "Planificar alimentación y biomasa; supervisar indicadores sanitarios.")
    private String funciones;

    @Schema(description = "Requisitos de postulación.", example = "Título en Ingeniería en Acuicultura o Biología Marina.")
    private String requisitos;

    @Schema(description = "Beneficios ofrecidos.", example = "Seguro complementario de salud, bono por desempeño y alimentación.")
    private String beneficios;

    @Schema(description = "Rango salarial referencial.", example = "$2.400.000 - $2.900.000 CLP")
    private String rangoSalarial;

    @Schema(description = "Estado actual de publicación.", example = "PUBLICADA", allowableValues = {"PUBLICADA", "DESPUBLICADA", "BORRADOR", "CERRADA"})
    private String estadoPublicacion;

    @Schema(description = "Total de postulaciones recibidas para esta oferta (en consultas administrativas).", example = "4")
    private long cantidadPostulaciones;

    public OfertaLaboralResponseDTO() {}

    public static OfertaLaboralResponseDTO desdeEntidad(OfertaLaboral oferta, long cantidadPostulaciones) {
        OfertaLaboralResponseDTO dto = new OfertaLaboralResponseDTO();
        dto.setId(oferta.getId());
        dto.setCargo(oferta.getCargo());
        dto.setCategoria(oferta.getCategoria());
        dto.setUbicacion(oferta.getUbicacion());
        dto.setModalidad(oferta.getModalidad());
        dto.setFechaPublicacion(oferta.getFechaPublicacion());
        dto.setCupos(oferta.getCupos());
        dto.setDescripcion(oferta.getDescripcion());
        dto.setFunciones(oferta.getFunciones());
        dto.setRequisitos(oferta.getRequisitos());
        dto.setBeneficios(oferta.getBeneficios());
        dto.setRangoSalarial(oferta.getRangoSalarial());
        dto.setEstadoPublicacion(oferta.getEstadoPublicacion());
        dto.setCantidadPostulaciones(cantidadPostulaciones);
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }

    public String getModalidad() { return modalidad; }
    public void setModalidad(String modalidad) { this.modalidad = modalidad; }

    public LocalDateTime getFechaPublicacion() { return fechaPublicacion; }
    public void setFechaPublicacion(LocalDateTime fechaPublicacion) { this.fechaPublicacion = fechaPublicacion; }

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

    public long getCantidadPostulaciones() { return cantidadPostulaciones; }
    public void setCantidadPostulaciones(long cantidadPostulaciones) { this.cantidadPostulaciones = cantidadPostulaciones; }
}