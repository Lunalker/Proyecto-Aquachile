package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Repository.SolicitudEvaluacionRepository;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/solicitudes")
@Tag(name = "6. Solicitudes de evaluación", description = "Asignación administrativa de evaluadores y responsables de solicitudes.")
public class AsignacionSolicitudController {

    private final SolicitudEvaluacionRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;

    public AsignacionSolicitudController(
            SolicitudEvaluacionRepository solicitudRepository,
            UsuarioRepository usuarioRepository) {
        this.solicitudRepository = solicitudRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public record AsignacionRequest(String evaluadorAsignado, String profesionalResponsable) {}
    public record AsignacionResponse(Long id, String evaluadorAsignado, String profesionalResponsable) {}

    @PutMapping("/{id}/asignacion")
    @Transactional
    @Operation(
            summary = "Asignar evaluador y responsable a una solicitud",
            description = "Solo ANALISTA puede actualizar asignación. El evaluador debe ser una cuenta EVALUADOR activa; puede enviarse null para retirar la asignación.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Asignación actualizada"),
            @ApiResponse(responseCode = "400", description = "Evaluador inactivo/inexistente o responsable demasiado largo"),
            @ApiResponse(responseCode = "403", description = "Solo ANALISTA puede modificar asignaciones"),
            @ApiResponse(responseCode = "404", description = "Solicitud no encontrada")
    })
    public AsignacionResponse actualizarAsignacion(@PathVariable Long id, @RequestBody AsignacionRequest request) {
        SolicitudEvaluacion solicitud = solicitudRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada."));
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes indicar los datos de asignación.");
        }
        String responsable = request.profesionalResponsable() == null ? "" : request.profesionalResponsable().trim();
        if (responsable.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El responsable no puede superar 255 caracteres.");
        }
        String username = request.evaluadorAsignado() == null ? "" : request.evaluadorAsignado().trim();
        if (!username.isEmpty()) {
            var evaluador = usuarioRepository.findByUsername(username)
                    .filter(usuario -> usuario.isActivo() && "EVALUADOR".equals(usuario.getRol()))
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "El evaluador debe corresponder a una cuenta EVALUADOR activa."));
            solicitud.setEvaluadorAsignado(evaluador.getUsername());
        } else {
            solicitud.setEvaluadorAsignado(null);
        }
        solicitud.setProfesionalResponsable(responsable.isEmpty() ? null : responsable);
        SolicitudEvaluacion guardada = solicitudRepository.save(solicitud);
        return new AsignacionResponse(guardada.getId(), guardada.getEvaluadorAsignado(), guardada.getProfesionalResponsable());
    }
}
