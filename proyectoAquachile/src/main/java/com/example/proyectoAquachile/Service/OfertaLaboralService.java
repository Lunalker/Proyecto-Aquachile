package com.example.proyectoAquachile.Service;

import com.example.proyectoAquachile.Dto.OfertaLaboralRequestDTO;
import com.example.proyectoAquachile.Dto.OfertaLaboralResponseDTO;
import com.example.proyectoAquachile.Model.OfertaLaboral;
import com.example.proyectoAquachile.Repository.OfertaLaboralRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class OfertaLaboralService {

    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            OfertaLaboral.ESTADO_PUBLICADA,
            OfertaLaboral.ESTADO_DESPUBLICADA,
            OfertaLaboral.ESTADO_BORRADOR,
            OfertaLaboral.ESTADO_CERRADA
    );

    private final OfertaLaboralRepository ofertaRepository;

    public OfertaLaboralService(OfertaLaboralRepository ofertaRepository) {
        this.ofertaRepository = ofertaRepository;
    }

    public static class OfertaNoEncontradaException extends RuntimeException {
        public OfertaNoEncontradaException(String mensaje) {
            super(mensaje);
        }
    }

    public static class ValidacionOfertaException extends RuntimeException {
        private final Map<String, String> errores;

        public ValidacionOfertaException(String mensaje, Map<String, String> errores) {
            super(mensaje);
            this.errores = errores;
        }

        public Map<String, String> getErrores() {
            return errores;
        }
    }

    @Transactional(readOnly = true)
    public List<OfertaLaboralResponseDTO> listarTodas() {
        Map<Long, Long> conteoPostulaciones = obtenerConteoPostulaciones();
        return ofertaRepository.findAllByOrderByFechaPublicacionDescIdDesc().stream()
                .map(oferta -> OfertaLaboralResponseDTO.desdeEntidad(
                        oferta, conteoPostulaciones.getOrDefault(oferta.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public OfertaLaboralResponseDTO obtenerPorId(Long id) {
        OfertaLaboral oferta = buscarEntidadPorId(id);
        long conteo = obtenerConteoPostulaciones().getOrDefault(id, 0L);
        return OfertaLaboralResponseDTO.desdeEntidad(oferta, conteo);
    }

    @Transactional(readOnly = true)
    public List<OfertaLaboralResponseDTO> listarPublicas() {
        return ofertaRepository.findByEstadoPublicacionOrderByFechaPublicacionDesc(OfertaLaboral.ESTADO_PUBLICADA).stream()
                .map(oferta -> OfertaLaboralResponseDTO.desdeEntidad(oferta, 0L))
                .toList();
    }

    @Transactional(readOnly = true)
    public OfertaLaboralResponseDTO obtenerPublicaPorId(Long id) {
        OfertaLaboral oferta = ofertaRepository.findByIdAndEstadoPublicacion(id, OfertaLaboral.ESTADO_PUBLICADA)
                .orElseThrow(() -> new OfertaNoEncontradaException("Oferta laboral no disponible."));
        return OfertaLaboralResponseDTO.desdeEntidad(oferta, 0L);
    }

    @Transactional
    public OfertaLaboralResponseDTO crear(OfertaLaboralRequestDTO request) {
        LocalDateTime fechaPublicacion = validarYAplicarDatos(request, new OfertaLaboral(), true);
        OfertaLaboral nueva = new OfertaLaboral();
        aplicarCampos(nueva, request, fechaPublicacion, true);
        OfertaLaboral guardada = ofertaRepository.save(nueva);
        return OfertaLaboralResponseDTO.desdeEntidad(guardada, 0L);
    }

    @Transactional
    public OfertaLaboralResponseDTO actualizar(Long id, OfertaLaboralRequestDTO request) {
        OfertaLaboral existente = buscarEntidadPorId(id);
        LocalDateTime fechaPublicacion = validarYAplicarDatos(request, existente, false);
        aplicarCampos(existente, request, fechaPublicacion, false);
        OfertaLaboral actualizada = ofertaRepository.save(existente);
        long conteo = obtenerConteoPostulaciones().getOrDefault(id, 0L);
        return OfertaLaboralResponseDTO.desdeEntidad(actualizada, conteo);
    }

    @Transactional
    public OfertaLaboralResponseDTO publicar(Long id) {
        OfertaLaboral oferta = buscarEntidadPorId(id);
        oferta.setEstadoPublicacion(OfertaLaboral.ESTADO_PUBLICADA);
        if (oferta.getFechaPublicacion() == null) {
            oferta.setFechaPublicacion(LocalDateTime.now());
        }
        OfertaLaboral guardada = ofertaRepository.save(oferta);
        long conteo = obtenerConteoPostulaciones().getOrDefault(id, 0L);
        return OfertaLaboralResponseDTO.desdeEntidad(guardada, conteo);
    }

    @Transactional
    public OfertaLaboralResponseDTO despublicar(Long id) {
        OfertaLaboral oferta = buscarEntidadPorId(id);
        oferta.setEstadoPublicacion(OfertaLaboral.ESTADO_DESPUBLICADA);
        OfertaLaboral guardada = ofertaRepository.save(oferta);
        long conteo = obtenerConteoPostulaciones().getOrDefault(id, 0L);
        return OfertaLaboralResponseDTO.desdeEntidad(guardada, conteo);
    }

    private OfertaLaboral buscarEntidadPorId(Long id) {
        return ofertaRepository.findById(id)
                .orElseThrow(() -> new OfertaNoEncontradaException("No se encontró la oferta laboral con ID " + id + "."));
    }

    private Map<Long, Long> obtenerConteoPostulaciones() {
        Map<Long, Long> mapa = new HashMap<>();
        for (Object[] fila : ofertaRepository.contarPostulacionesPorOferta()) {
            if (fila != null && fila.length >= 2 && fila[0] instanceof Number ofertaId && fila[1] instanceof Number total) {
                mapa.put(ofertaId.longValue(), total.longValue());
            }
        }
        return mapa;
    }

    private LocalDateTime validarYAplicarDatos(OfertaLaboralRequestDTO dto, OfertaLaboral destino, boolean esCreacion) {
        if (dto == null) {
            throw new ValidacionOfertaException("El cuerpo de la solicitud no puede estar vacío.", Map.of("general", "Datos requeridos"));
        }

        Map<String, String> errores = new LinkedHashMap<>();

        validarTextoObligatorio(dto.getCargo(), "cargo", "El cargo es obligatorio.", 150, errores);
        validarTextoObligatorio(dto.getCategoria(), "categoria", "La categoría o familia es obligatoria.", 120, errores);
        validarTextoObligatorio(dto.getUbicacion(), "ubicacion", "La ubicación es obligatoria.", 150, errores);
        validarTextoObligatorio(dto.getModalidad(), "modalidad", "La modalidad es obligatoria.", 60, errores);
        validarTextoObligatorio(dto.getDescripcion(), "descripcion", "La descripción es obligatoria.", 10000, errores);
        validarTextoObligatorio(dto.getFunciones(), "funciones", "Las funciones principales son obligatorias.", 10000, errores);
        validarTextoObligatorio(dto.getRequisitos(), "requisitos", "Los requisitos son obligatorios.", 10000, errores);
        validarTextoObligatorio(dto.getBeneficios(), "beneficios", "Los beneficios son obligatorios.", 10000, errores);
        validarTextoObligatorio(dto.getRangoSalarial(), "rangoSalarial", "El sueldo o rango salarial es obligatorio.", 120, errores);

        if (dto.getCupos() == null) {
            errores.put("cupos", "La cantidad de cupos es obligatoria.");
        } else if (dto.getCupos() < 1 || dto.getCupos() > 999) {
            errores.put("cupos", "La cantidad de cupos debe ser un número entero entre 1 y 999.");
        }

        LocalDateTime fechaParseada = null;
        if (dto.getFechaPublicacion() == null || dto.getFechaPublicacion().isBlank()) {
            errores.put("fechaPublicacion", "La fecha de publicación es obligatoria.");
        } else {
            fechaParseada = parsearFechaPublicacion(dto.getFechaPublicacion().trim());
            if (fechaParseada == null) {
                errores.put("fechaPublicacion", "El formato de la fecha de publicación no es válido.");
            }
        }

        if (dto.getEstadoPublicacion() != null && !dto.getEstadoPublicacion().isBlank()) {
            String estadoNormalizado = dto.getEstadoPublicacion().trim().toUpperCase(Locale.ROOT);
            if (!ESTADOS_VALIDOS.contains(estadoNormalizado)) {
                errores.put("estadoPublicacion", "Estado de publicación inválido. Valores permitidos: PUBLICADA, DESPUBLICADA.");
            }
        }

        if (!errores.isEmpty()) {
            throw new ValidacionOfertaException("Hay errores de validación en los datos de la oferta laboral.", errores);
        }

        return fechaParseada;
    }

    private void aplicarCampos(
            OfertaLaboral entidad,
            OfertaLaboralRequestDTO dto,
            LocalDateTime fechaPublicacion,
            boolean esCreacion) {
        entidad.setCargo(dto.getCargo().trim());
        entidad.setCategoria(dto.getCategoria().trim());
        entidad.setUbicacion(dto.getUbicacion().trim());
        entidad.setModalidad(normalizarModalidad(dto.getModalidad().trim()));
        entidad.setFechaPublicacion(fechaPublicacion);
        entidad.setCupos(dto.getCupos());
        entidad.setDescripcion(dto.getDescripcion().trim());
        entidad.setFunciones(dto.getFunciones().trim());
        entidad.setRequisitos(dto.getRequisitos().trim());
        entidad.setBeneficios(dto.getBeneficios().trim());
        entidad.setRangoSalarial(dto.getRangoSalarial().trim());

        if (dto.getEstadoPublicacion() != null && !dto.getEstadoPublicacion().isBlank()) {
            entidad.setEstadoPublicacion(dto.getEstadoPublicacion().trim().toUpperCase(Locale.ROOT));
        } else if (esCreacion) {
            entidad.setEstadoPublicacion(OfertaLaboral.ESTADO_PUBLICADA);
        }
    }

    private void validarTextoObligatorio(
            String valor,
            String campo,
            String mensajeVacio,
            int maxLongitud,
            Map<String, String> errores) {
        if (valor == null || valor.isBlank()) {
            errores.put(campo, mensajeVacio);
        } else if (valor.trim().length() > maxLongitud) {
            errores.put(campo, "El campo excede el máximo de " + maxLongitud + " caracteres.");
        }
    }

    private String normalizarModalidad(String valor) {
        String lower = valor.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "presencial" -> "Presencial";
            case "hibrida", "híbrida" -> "Híbrida";
            case "remota" -> "Remota";
            default -> valor;
        };
    }

    private LocalDateTime parsearFechaPublicacion(String texto) {
        try {
            return LocalDateTime.parse(texto);
        } catch (DateTimeParseException ignored) {}

        try {
            return OffsetDateTime.parse(texto).toLocalDateTime();
        } catch (DateTimeParseException ignored) {}

        try {
            return LocalDate.parse(texto).atStartOfDay();
        } catch (DateTimeParseException ignored) {}

        return null;
    }
}