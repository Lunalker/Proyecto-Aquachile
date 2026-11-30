package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Model.Usuario;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import com.example.proyectoAquachile.Security.JwtService;
import com.example.proyectoAquachile.Service.EmailService;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutenticacionControllerUnitTest {

    @Mock private UsuarioRepository usuarioRepo;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EmailService emailService;
    @Mock private AuthenticationManager authManager;
    @Mock private JwtService jwtService;
    @Mock private HttpServletResponse response;

    private AutenticacionController controller;

    @BeforeEach
    void setUp() {
        controller = new AutenticacionController(
                usuarioRepo, passwordEncoder, emailService, authManager, jwtService, "INVITE2026");
    }

    @Test
    void registroVerificacionYReenvioDeCodigo() {
        when(usuarioRepo.findByCorreo("nuevo@aquachile.cl")).thenReturn(Optional.empty());
        when(usuarioRepo.findByUsername("nuevo.user")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Clave123")).thenReturn("hash");

        var resRegistro = controller.registrarUsuario(Map.of(
                "nombreCompleto", "Nuevo Usuario",
                "correo", "nuevo@aquachile.cl",
                "username", "nuevo.user",
                "password", "Clave123",
                "rol", "EVALUADOR",
                "codigoInvitacion", "INVITE2026"
        ));
        assertEquals(HttpStatus.CREATED, resRegistro.getStatusCode());
        verify(emailService).enviarCodigoVerificacion(eq("nuevo@aquachile.cl"), eq("Nuevo Usuario"), any());

        // Validación de campos vacíos y rol inválido
        assertEquals(HttpStatus.BAD_REQUEST, controller.registrarUsuario(Map.of()).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, controller.registrarUsuario(Map.of(
                "nombreCompleto", "A", "correo", "a@b.cl", "username", "ab", "password", "123456", "rol", "SUPERADMIN"
        )).getStatusCode());

        // Reenvío y verificación de código OTP
        Usuario pendiente = new Usuario();
        pendiente.setCorreo("nuevo@aquachile.cl");
        pendiente.setNombreCompleto("Nuevo Usuario");
        pendiente.setUsername("nuevo.user");
        pendiente.setActivo(false);
        pendiente.setCodigoVerificacion("123456");
        pendiente.setCodigoExpiracion(LocalDateTime.now().plusMinutes(5));

        when(usuarioRepo.findByCorreo("nuevo@aquachile.cl")).thenReturn(Optional.of(pendiente));

        assertEquals(HttpStatus.BAD_REQUEST, controller.verificarCodigo(
                Map.of("correo", "nuevo@aquachile.cl", "codigo", "000000")).getStatusCode());

        assertEquals(HttpStatus.OK, controller.verificarCodigo(
                Map.of("correo", "nuevo@aquachile.cl", "codigo", "123456")).getStatusCode());
        assertTrue(pendiente.isActivo());

        // Reenviar código a cuenta ya verificada retorna 400
        assertEquals(HttpStatus.BAD_REQUEST, controller.reenviarCodigo(
                Map.of("correo", "nuevo@aquachile.cl")).getStatusCode());

        // Reenviar código a cuenta pendiente retorna 200
        pendiente.setActivo(false);
        assertEquals(HttpStatus.OK, controller.reenviarCodigo(
                Map.of("correo", "nuevo@aquachile.cl")).getStatusCode());
    }

    @Test
    void cuentasInternasYCambioDeRolYLoginEdgeCases() {
        when(usuarioRepo.findByCorreo("interno@aquachile.cl")).thenReturn(Optional.empty());
        when(usuarioRepo.findByUsername("interno1")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Clave123")).thenReturn("hash");
        when(usuarioRepo.save(any())).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 15L);
            return u;
        });

        var resCreada = controller.crearCuentaInterna(Map.of(
                "nombreCompleto", "Interno Uno",
                "correo", "interno@aquachile.cl",
                "username", "interno1",
                "password", "Clave123",
                "rol", "ANALISTA"
        ));
        assertEquals(HttpStatus.CREATED, resCreada.getStatusCode());

        assertEquals(HttpStatus.BAD_REQUEST, controller.crearCuentaInterna(Map.of()).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, controller.crearCuentaInterna(Map.of(
                "nombreCompleto", "X", "correo", "x@a.cl", "username", "x1", "password", "123456", "rol", "INVALIDO"
        )).getStatusCode());

        Usuario existente = new Usuario();
        ReflectionTestUtils.setField(existente, "id", 15L);
        existente.setUsername("interno1");
        existente.setRol("ANALISTA");
        when(usuarioRepo.findById(15L)).thenReturn(Optional.of(existente));

        var resRol = controller.asignarRolUsuario(15L, Map.of("rol", "EVALUADOR"));
        assertEquals(HttpStatus.OK, resRol.getStatusCode());
        assertEquals("EVALUADOR", existente.getRol());

        assertEquals(HttpStatus.NOT_FOUND, controller.asignarRolUsuario(999L, Map.of("rol", "ANALISTA")).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, controller.asignarRolUsuario(15L, Map.of("rol", "OTRO")).getStatusCode());

        // Login con campos vacíos y cuenta deshabilitada
        assertEquals(HttpStatus.UNAUTHORIZED, controller.iniciarSesion(Map.of(), null, null, response).getStatusCode());
        when(authManager.authenticate(any())).thenThrow(new DisabledException("Inactiva"));
        assertEquals(HttpStatus.UNAUTHORIZED, controller.iniciarSesion(
                Map.of("usuario", "interno1", "clave", "Clave123"), null, null, response).getStatusCode());
    }
}