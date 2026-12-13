package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Model.Postulacion;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Repository.CandidatoRepository;
import com.example.proyectoAquachile.Repository.PostulacionRepository;
import com.example.proyectoAquachile.Repository.SolicitudEvaluacionRepository;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import com.example.proyectoAquachile.Service.EmailService;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/solicitudes")
@Tag(name = "6. Solicitudes de evaluación", description = "Creación, asignación de evaluadores y seguimiento de estado de solicitudes de evaluación psicolaboral.")
public class SolicitudEvaluacionController {

    private final SolicitudEvaluacionRepository repository;
    private final PostulacionRepository postulacionRepository;
    private final CandidatoRepository candidatoRepository;
    private final EmailService emailService;
    private final UsuarioRepository usuarioRepository;

    public SolicitudEvaluacionController(
            SolicitudEvaluacionRepository repository,
            PostulacionRepository postulacionRepository,
            CandidatoRepository candidatoRepository,
            EmailService emailService,
            UsuarioRepository usuarioRepository) {
        this.repository = repository;
        this.postulacionRepository = postulacionRepository;
        this.candidatoRepository = candidatoRepository;
        this.emailService = emailService;
        this.usuarioRepository = usuarioRepository;
    }

    @Operation(
            summary = "Listar todas las solicitudes de evaluación",
            description = "Retorna las solicitudes de evaluación psicolaboral registradas junto con su candidato, evaluador asignado y estado.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de solicitudes"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada")
    })
    @GetMapping
    @Transactional(readOnly = true)
    public List<SolicitudEvaluacion> obtenerTodas() {
        return repository.findAll();
    }

    @Operation(
            summary = "Crear solicitud de evaluación psicolaboral (Solo ANALISTA)",
            description = "Crea una solicitud vinculada a un candidato y opcionalmente a una postulación (`postulacionId`), heredando automáticamente cargo y familia funcional si no se especifican.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Solicitud creada correctamente"),
            @ApiResponse(responseCode = "400", description = "Candidato no indicado o postulación no pertenece al candidato"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Postulación indicada no encontrada")
    })
    @PostMapping
    @Transactional
    public SolicitudEvaluacion crearSolicitud(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos de la solicitud de evaluación y responsable asignado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(value = "{\"candidato\": {\"id\": 1}, \"postulacionId\": 1, \"evaluador\": \"diego.eval\", \"tipoEvaluacion\": \"Psicolaboral Integral\", \"estado\": \"PENDIENTE\", \"observaciones\": \"Prioridad alta para cierre de terna\"}")))
            @RequestBody SolicitudEvaluacion solicitud) {
        if (solicitud.getCandidato() == null || solicitud.getCandidato().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes indicar el candidato de la solicitud.");
        }

        Candidato candidatoCompleto = candidatoRepository.findById(solicitud.getCandidato().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El candidato indicado no existe."));
        solicitud.setCandidato(candidatoCompleto);

        String usernameEvaluador = solicitud.getEvaluadorAsignado();
        if (usernameEvaluador != null && !usernameEvaluador.isBlank()) {
            var evaluador = usuarioRepository.findByUsername(usernameEvaluador.trim())
                    .filter(usuario -> usuario.isActivo() && "EVALUADOR".equals(usuario.getRol()))
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "El evaluador asignado debe corresponder a una cuenta EVALUADOR activa."));
            solicitud.setEvaluadorAsignado(evaluador.getUsername());
        }

        Long postulacionId = solicitud.getPostulacionId();
        if (postulacionId != null) {
            Postulacion postulacion = postulacionRepository.findById(postulacionId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "La postulación indicada no existe."));

            if (!postulacion.getCandidato().getId().equals(candidatoCompleto.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "La postulación no pertenece al candidato seleccionado.");
            }

            solicitud.setPostulacion(postulacion);
            if (solicitud.getCargo() == null || solicitud.getCargo().isBlank()) {
                solicitud.setCargo(postulacion.getOfertaLaboral().getCargo());
            }
            if (solicitud.getFamiliaCargo() == null || solicitud.getFamiliaCargo().isBlank()) {
                solicitud.setFamiliaCargo(postulacion.getOfertaLaboral().getCategoria());
            }
        }

        SolicitudEvaluacion guardada = repository.save(solicitud);
        emailService.notificarSolicitudCreadaPorAnalista(guardada);
        return guardada;
    }

    @Operation(
            summary = "Actualizar estado de una solicitud de evaluación (EVALUADOR / ANALISTA)",
            description = "Actualiza el flujo de estado de la solicitud (por ejemplo: `PENDIENTE`, `EN_PROCESO`, `COMPLETADA`). Requiere encabezado `X-CSRF-TOKEN`.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Token CSRF inválido o rol sin permisos"),
            @ApiResponse(responseCode = "404", description = "Solicitud no encontrada")
    })
    @PutMapping("/{id}/estado")
    @Transactional
    public SolicitudEvaluacion actualizarEstado(
            @Parameter(description = "ID de la solicitud de evaluación", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Nuevo estado textual de la solicitud",
                    content = @Content(mediaType = MediaType.TEXT_PLAIN_VALUE,
                            examples = @ExampleObject(value = "COMPLETADA")))
            @RequestBody String nuevoEstado) {
        SolicitudEvaluacion solicitud = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada."));
        solicitud.setEstado(nuevoEstado);
        return repository.save(solicitud);
    }
}