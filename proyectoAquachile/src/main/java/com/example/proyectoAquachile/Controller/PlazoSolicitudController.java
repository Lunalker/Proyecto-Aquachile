package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Repository.SolicitudEvaluacionRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/solicitudes")
@Tag(name = "6. Solicitudes de evaluación", description = "Administración del plazo de las solicitudes.")
public class PlazoSolicitudController {

    private final SolicitudEvaluacionRepository repository;

    public PlazoSolicitudController(SolicitudEvaluacionRepository repository) {
        this.repository = repository;
    }

    public record PlazoRequest(LocalDate fechaLimite) {}
    public record PlazoResponse(Long id, LocalDate fechaLimite) {}

    @PutMapping("/{id}/plazo")
    @Transactional
    @Operation(
            summary = "Definir o actualizar la fecha límite de una solicitud",
            description = "Solo ANALISTA puede modificar el plazo. Enviar fechaLimite null para dejar la solicitud sin fecha límite.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Fecha límite actualizada"),
            @ApiResponse(responseCode = "403", description = "Solo ANALISTA puede definir el plazo"),
            @ApiResponse(responseCode = "404", description = "Solicitud no encontrada")
    })
    public PlazoResponse actualizarPlazo(@PathVariable Long id, @RequestBody(required = false) PlazoRequest request) {
        SolicitudEvaluacion solicitud = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada."));
        solicitud.setFechaLimite(request == null ? null : request.fechaLimite());
        SolicitudEvaluacion guardada = repository.save(solicitud);
        return new PlazoResponse(guardada.getId(), guardada.getFechaLimite());
    }
}
