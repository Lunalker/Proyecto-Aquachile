package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Model.Usuario;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorialEspecialistasControllerTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private TutorialEspecialistasController controller;

    @Test
    void consultaElEstadoDelUsuarioAutenticado() {
        Authentication autenticacion = autenticacionComo("analista.demo");
        Usuario usuario = new Usuario();
        usuario.setTutorialEspecialistasCompletado(true);
        when(usuarioRepository.findByUsername("analista.demo")).thenReturn(Optional.of(usuario));

        Map<String, Boolean> respuesta = controller.consultarEstado(autenticacion);

        assertEquals(Boolean.TRUE, respuesta.get("completado"));
        verify(usuarioRepository).findByUsername("analista.demo");
    }

    @Test
    void actualizaLaPreferenciaDeLaCuentaAutenticada() {
        Authentication autenticacion = autenticacionComo("evaluador.demo");
        Usuario usuario = new Usuario();
        when(usuarioRepository.findByUsername("evaluador.demo")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(usuario)).thenReturn(usuario);

        Map<String, Boolean> respuesta = controller.actualizarEstado(
                autenticacion,
                Map.of("completado", true)
        );

        assertEquals(Boolean.TRUE, respuesta.get("completado"));
        assertEquals(true, usuario.isTutorialEspecialistasCompletado());
        verify(usuarioRepository).save(usuario);
    }

    private Authentication autenticacionComo(String username) {
        Authentication autenticacion = mock(Authentication.class);
        when(autenticacion.isAuthenticated()).thenReturn(true);
        when(autenticacion.getName()).thenReturn(username);
        return autenticacion;
    }
}
