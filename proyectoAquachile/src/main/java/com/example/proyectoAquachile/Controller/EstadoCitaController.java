package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Repository.CandidatoRepository;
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
@RequestMapping("/api/candidatos")
@Tag(name = "2. Candidatos", description = "Administración del estado de las citas de entrevista.")
public class EstadoCitaController {

    private final CandidatoRepository repository;

    public EstadoCitaController(CandidatoRepository repository) {
        this.repository = repository;
    }

    public record EstadoCitaRequest(String estado) {}
    public record EstadoCitaResponse(Long candidatoId, String fechaCita, String horaCita, String estadoCita) {}

    @PutMapping("/{id}/cita/estado")
    @Transactional
    @Operation(
            summary = "Actualizar estado de una cita de entrevista",
            description = "Solo ANALISTA puede marcar una cita como AGENDADA o CANCELADA. La cancelación se excluye del KPI de entrevistas futuras.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado de cita actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado no válido o cita sin fecha/hora"),
            @ApiResponse(responseCode = "403", description = "Solo ANALISTA puede modificar citas"),
            @ApiResponse(responseCode = "404", description = "Candidato no encontrado")
    })
    public EstadoCitaResponse actualizarEstado(@PathVariable Long id, @RequestBody EstadoCitaRequest request) {
        Candidato candidato = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidato no encontrado."));
        String estado = request == null || request.estado() == null ? "" : request.estado().trim().toUpperCase(java.util.Locale.ROOT);
        if (!"AGENDADA".equals(estado) && !"CANCELADA".equals(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado debe ser AGENDADA o CANCELADA.");
        }
        if ("AGENDADA".equals(estado)) {
            try {
                java.time.LocalDate.parse(candidato.getFechaCita().substring(0, 10));
                java.time.LocalTime.parse(candidato.getHoraCita().trim().substring(0, 5));
            } catch (RuntimeException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Para agendar una entrevista debes registrar una fecha y hora válidas en formato ISO.");
            }
        }
        candidato.setEstadoCita(estado);
        Candidato guardado = repository.save(candidato);
        return new EstadoCitaResponse(guardado.getId(), guardado.getFechaCita(), guardado.getHoraCita(), guardado.getEstadoCita());
    }
}
