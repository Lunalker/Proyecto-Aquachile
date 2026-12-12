package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Model.Usuario;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/** Endpoints de preferencia del recorrido interno, aislados por usuario autenticado. */
@RestController
@RequestMapping("/api/auth/tutorial")
public class TutorialEspecialistasController {

    private final UsuarioRepository usuarioRepository;

    public TutorialEspecialistasController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public Map<String, Boolean> consultarEstado(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        return Map.of("completado", usuario.isTutorialEspecialistasCompletado());
    }

    @PutMapping
    public Map<String, Boolean> actualizarEstado(
            Authentication authentication,
            @RequestBody Map<String, Boolean> body) {
        if (body == null || !body.containsKey("completado")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes indicar el estado de finalización.");
        }

        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        usuario.setTutorialEspecialistasCompletado(Boolean.TRUE.equals(body.get("completado")));
        usuarioRepository.save(usuario);
        return Map.of("completado", usuario.isTutorialEspecialistasCompletado());
    }

    private Usuario obtenerUsuarioAutenticado(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión.");
        }
        return usuarioRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario autenticado no encontrado."));
    }
}
