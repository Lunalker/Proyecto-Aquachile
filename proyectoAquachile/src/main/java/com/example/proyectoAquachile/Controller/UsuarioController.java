package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "9. Usuarios y administración", description = "Consulta de evaluadores activos y administración de cuentas internas.")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;

    public UsuarioController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Operation(
            summary = "Listar evaluadores activos disponibles",
            description = "Retorna las cuentas activas con rol `EVALUADOR` (sin exponer contraseñas ni tokens) para asignar responsables a solicitudes de evaluación.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de evaluadores activos",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(value = "[{\"id\": 2, \"nombreCompleto\": \"Evaluador Demo\", \"username\": \"evaluador\", \"correo\": \"evaluador@aquachile.cl\"}]"))),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada")
    })
    @GetMapping("/evaluadores")
    public List<?> listarEvaluadores() {
        return usuarioRepository.findByRolAndActivoTrue("EVALUADOR").stream()
                .map(u -> Map.<String, Object>of(
                        "id", u.getId(),
                        "nombreCompleto", u.getNombreCompleto(),
                        "username", u.getUsername(),
                        "correo", u.getCorreo()
                ))
                .toList();
    }
}