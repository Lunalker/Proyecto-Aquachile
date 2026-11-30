package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Model.Evaluacion;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Repository.EvaluacionRepository;
import com.example.proyectoAquachile.Repository.SolicitudEvaluacionRepository;
import com.example.proyectoAquachile.Service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evaluaciones")
@Tag(name = "7. Evaluaciones psicolaborales", description = "Registro y consulta de resultados e informes de evaluaciones psicolaborales.")
public class EvaluacionController {

    @Autowired
    private EvaluacionRepository repository;

    @Autowired
    private SolicitudEvaluacionRepository solicitudRepository;

    @Autowired
    private EmailService emailService;

    @Operation(
            summary = "Listar todas las evaluaciones psicolaborales",
            description = "Retorna el historial de evaluaciones psicolaborales emitidas por los evaluadores.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de evaluaciones"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada")
    })
    @GetMapping
    public List<Evaluacion> obtenerTodas() {
        return repository.findAll();
    }

    @Operation(
            summary = "Registrar evaluación psicolaboral (EVALUADOR / ANALISTA)",
            description = "Guarda el resultado de la entrevista/evaluación psicolaboral asociada a una solicitud. Requiere encabezado `X-CSRF-TOKEN`.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Evaluación registrada correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Token CSRF inválido o rol sin permisos")
    })
    @PostMapping
    @Transactional
    public Evaluacion guardarEvaluacion(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Informe y recomendación final de la evaluación psicolaboral",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(value = "{\"solicitud\": {\"id\": 1}, \"resultado\": \"RECOMENDADO\", \"puntaje\": 88, \"comentarios\": \"Sólido liderazgo operativo y dominio de protocolos sanitarios en centros de cultivo.\"}")))
            @RequestBody Evaluacion evaluacion) {
        Evaluacion guardada = repository.save(evaluacion);

        if (evaluacion.getSolicitud() != null && evaluacion.getSolicitud().getId() != null) {
            solicitudRepository.findById(evaluacion.getSolicitud().getId()).ifPresent(solicitudCompleta -> {
                if (solicitudCompleta.getCandidato() != null) {
                    solicitudCompleta.getCandidato().getCorreo();
                }
                emailService.notificarEvaluacionFinalizada(solicitudCompleta);
            });
        }

        return guardada;
    }
}