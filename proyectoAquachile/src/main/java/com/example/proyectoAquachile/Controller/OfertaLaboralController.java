package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Dto.OfertaLaboralRequestDTO;
import com.example.proyectoAquachile.Dto.OfertaLaboralResponseDTO;
import com.example.proyectoAquachile.Service.OfertaLaboralService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ofertas")
@Tag(name = "3. Ofertas laborales", description = "Administración interna de vacantes laborales y consulta pública para el portal de postulantes.")
public class OfertaLaboralController {

    private final OfertaLaboralService ofertaService;

    public OfertaLaboralController(OfertaLaboralService ofertaService) {
        this.ofertaService = ofertaService;
    }

    // --- Endpoints públicos ---

    @Operation(
            summary = "Listar ofertas laborales publicadas (Portal Público)",
            description = "Retorna todas las ofertas cuyo estado es `PUBLICADA`, ordenadas por fecha de publicación descendente. Acceso público sin autenticación."
    )
    @ApiResponse(responseCode = "200", description = "Listado de ofertas publicadas")
    @GetMapping("/publicas")
    public List<OfertaLaboralResponseDTO> listarPublicas() {
        return ofertaService.listarPublicas();
    }

    @Operation(
            summary = "Consultar detalle de una oferta publicada (Portal Público)",
            description = "Obtiene el detalle de una oferta específica únicamente si su estado es `PUBLICADA`. Si está despublicada o no existe, retorna `404 Not Found`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle de la oferta publicada"),
            @ApiResponse(responseCode = "404", description = "La oferta no existe o no está publicada")
    })
    @GetMapping("/publicas/{id}")
    public OfertaLaboralResponseDTO obtenerPublica(
            @Parameter(description = "ID de la oferta laboral publicada", example = "1") @PathVariable Long id) {
        return ofertaService.obtenerPublicaPorId(id);
    }

    // --- Endpoints administrativos ---

    @Operation(
            summary = "Listar todas las ofertas laborales (Administración)",
            description = "Lista todas las ofertas registradas (publicadas y despublicadas) junto al conteo de postulaciones asociadas. Requiere sesión de ANALISTA o EVALUADOR.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado administrativo de ofertas"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "403", description = "Rol sin permisos")
    })
    @GetMapping
    public List<OfertaLaboralResponseDTO> listarTodas() {
        return ofertaService.listarTodas();
    }

    @Operation(
            summary = "Consultar oferta laboral por ID (Administración)",
            description = "Retorna los antecedentes completos de una oferta laboral independientemente de su estado de publicación.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Oferta encontrada"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "404", description = "Oferta laboral no encontrada")
    })
    @GetMapping("/{id}")
    public OfertaLaboralResponseDTO obtenerPorId(
            @Parameter(description = "ID de la oferta laboral", example = "1") @PathVariable Long id) {
        return ofertaService.obtenerPorId(id);
    }

    @Operation(
            summary = "Crear nueva oferta laboral (Solo ANALISTA)",
            description = "Registra una nueva oferta laboral validando los 11 campos obligatorios. Requiere rol `ANALISTA` y encabezado `X-CSRF-TOKEN`.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Oferta laboral creada exitosamente"),
            @ApiResponse(responseCode = "400", description = "Errores de validación en los campos enviados",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(value = "{\"mensaje\": \"Hay errores de validación en los datos de la oferta laboral.\", \"errores\": {\"cargo\": \"El cargo es obligatorio.\"}}"))),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido")
    })
    @PostMapping
    public ResponseEntity<OfertaLaboralResponseDTO> crear(@RequestBody OfertaLaboralRequestDTO request) {
        OfertaLaboralResponseDTO creada = ofertaService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @Operation(
            summary = "Actualizar oferta laboral existente (Solo ANALISTA)",
            description = "Modifica los antecedentes de una oferta laboral en MySQL. Si la oferta está publicada, los cambios se reflejan inmediatamente en el portal público.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Oferta laboral actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Oferta laboral no encontrada")
    })
    @PutMapping("/{id}")
    public ResponseEntity<OfertaLaboralResponseDTO> actualizar(
            @Parameter(description = "ID de la oferta a actualizar", example = "1") @PathVariable Long id,
            @RequestBody OfertaLaboralRequestDTO request) {
        return ResponseEntity.ok(ofertaService.actualizar(id, request));
    }

    @Operation(
            summary = "Publicar oferta laboral (Solo ANALISTA)",
            description = "Cambia el estado de la oferta a `PUBLICADA`, haciéndola visible de inmediato en el portal público de postulantes.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Oferta publicada correctamente"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Oferta laboral no encontrada")
    })
    @PatchMapping("/{id}/publicar")
    public ResponseEntity<OfertaLaboralResponseDTO> publicar(
            @Parameter(description = "ID de la oferta a publicar", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(ofertaService.publicar(id));
    }

    @Operation(
            summary = "Despublicar oferta laboral (Solo ANALISTA)",
            description = "Cambia el estado de la oferta a `DESPUBLICADA`, retirándola del portal público sin eliminarla de la base de datos ni afectar sus postulaciones asociadas.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Oferta despublicada correctamente"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Oferta laboral no encontrada")
    })
    @PatchMapping("/{id}/despublicar")
    public ResponseEntity<OfertaLaboralResponseDTO> despublicar(
            @Parameter(description = "ID de la oferta a despublicar", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(ofertaService.despublicar(id));
    }

    @ExceptionHandler(OfertaLaboralService.OfertaNoEncontradaException.class)
    public ResponseEntity<Object> manejarNoEncontrada(OfertaLaboralService.OfertaNoEncontradaException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("mensaje", ex.getMessage()));
    }

    @ExceptionHandler(OfertaLaboralService.ValidacionOfertaException.class)
    public ResponseEntity<Object> manejarValidacion(OfertaLaboralService.ValidacionOfertaException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "mensaje", ex.getMessage(),
                "errores", ex.getErrores()
        ));
    }
}