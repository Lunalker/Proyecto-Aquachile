package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Dto.JefaturaDashboardDTO;
import com.example.proyectoAquachile.Service.JefaturaDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/jefatura")
@Tag(name = "10. Dashboard de Jefatura", description = "Indicadores agregados y seguimiento de solicitudes con acceso exclusivo de consulta para JEFATURA.")
public class JefaturaDashboardController {

    private final JefaturaDashboardService service;

    public JefaturaDashboardController(JefaturaDashboardService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    @Operation(
            summary = "Consultar dashboard ejecutivo de Jefatura",
            description = "Devuelve indicadores agregados, distribución por estado, carga por evaluador/responsable y situación de plazos. No expone CV, informes ni observaciones privadas.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Indicadores consultados"),
            @ApiResponse(responseCode = "400", description = "Rango de fechas inválido"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "403", description = "Se requiere rol JEFATURA")
    })
    public JefaturaDashboardDTO dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String evaluador,
            @RequestParam(required = false) String responsable,
            @RequestParam(required = false) String estado) {
        return service.obtenerDashboard(desde, hasta, evaluador, responsable, estado);
    }
}
