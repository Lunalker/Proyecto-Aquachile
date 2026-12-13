package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Dto.OfertaLaboralRequestDTO;
import com.example.proyectoAquachile.Dto.OfertaLaboralResponseDTO;
import com.example.proyectoAquachile.Model.*;
import com.example.proyectoAquachile.Repository.*;
import com.example.proyectoAquachile.Security.JwtService;
import com.example.proyectoAquachile.Service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ControllersUnitTest {

    @Mock private UsuarioRepository usuarioRepo;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EmailService emailService;
    @Mock private AuthenticationManager authManager;
    @Mock private JwtService jwtService;
    @Mock private CandidatoRepository candidatoRepo;
    @Mock private DocumentoCandidatoRepository docCandidatoRepo;
    @Mock private GestionAnalisisCvService gestionAnalisisService;
    @Mock private FichaPdfService fichaPdfService;
    @Mock private EvaluacionRepository evaluacionRepo;
    @Mock private SolicitudEvaluacionRepository solicitudRepo;
    @Mock private PostulacionRepository postulacionRepo;
    @Mock private OfertaLaboralService ofertaService;
    @Mock private PostulacionService postulacionService;
    @Mock private RequisitoCargoRepository requisitoRepo;

    private AutenticacionController authController;
    private CandidatoController candidatoController;
    private DocumentoCandidatoController docController;
    private EvaluacionController evaluacionController;
    private OfertaLaboralController ofertaController;
    private PostulacionController postulacionController;
    private RequisitoCargoController requisitoController;
    private SolicitudEvaluacionController solicitudController;
    private UsuarioController usuarioController;

    @BeforeEach
    void init() {
        authController = new AutenticacionController(usuarioRepo, passwordEncoder, emailService, authManager, jwtService, "INVITE2026");

        candidatoController = new CandidatoController();
        ReflectionTestUtils.setField(candidatoController, "candidatoRepository", candidatoRepo);
        ReflectionTestUtils.setField(candidatoController, "emailService", emailService);

        docController = new DocumentoCandidatoController(docCandidatoRepo, candidatoRepo, gestionAnalisisService, fichaPdfService);

        evaluacionController = new EvaluacionController();
        ReflectionTestUtils.setField(evaluacionController, "repository", evaluacionRepo);
        ReflectionTestUtils.setField(evaluacionController, "solicitudRepository", solicitudRepo);
        ReflectionTestUtils.setField(evaluacionController, "emailService", emailService);

        ofertaController = new OfertaLaboralController(ofertaService);
        postulacionController = new PostulacionController(postulacionService, gestionAnalisisService, emailService);
        requisitoController = new RequisitoCargoController(requisitoRepo);
        solicitudController = new SolicitudEvaluacionController(solicitudRepo, postulacionRepo, candidatoRepo, emailService, usuarioRepo);
        usuarioController = new UsuarioController(usuarioRepo);
    }

    @Test
    void autenticacionController_loginRegistroYVerificacion() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        Usuario u = new Usuario();
        u.setId(1L);
        u.setUsername("analista");
        u.setCorreo("analista@aquachile.cl");
        u.setRol("ANALISTA");
        u.setActivo(true);

        Authentication auth = new UsernamePasswordAuthenticationToken("analista", "123456", List.of(new SimpleGrantedAuthority("ROLE_ANALISTA")));
        when(authManager.authenticate(any())).thenReturn(auth);
        when(usuarioRepo.findByUsername("analista")).thenReturn(Optional.of(u));
        when(jwtService.generarToken(u)).thenReturn("jwt-token");
        when(jwtService.crearCookieAcceso("jwt-token")).thenReturn(ResponseCookie.from("AQUACHILE_ACCESS", "jwt-token").build());

        var resLogin = authController.iniciarSesion(Map.of("usuario", "analista", "clave", "123456"), null, null, response);
        assertEquals(HttpStatus.OK, resLogin.getStatusCode());
        assertEquals(Map.of("usuario", "analista", "rol", "ANALISTA"), authController.sesionActual(auth));

        when(authManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad"));
        assertEquals(HttpStatus.UNAUTHORIZED, authController.iniciarSesion(Map.of("usuario", "x", "clave", "y"), null, null, response).getStatusCode());

        // Registro y verificación OTP
        when(usuarioRepo.findByCorreo("nuevo@test.cl")).thenReturn(Optional.empty());
        when(usuarioRepo.findByUsername("nuevo")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("clave123")).thenReturn("encoded");

        var resReg = authController.registrarUsuario(Map.of(
                "nombreCompleto", "Nuevo User",
                "correo", "nuevo@test.cl",
                "username", "nuevo",
                "password", "clave123"
        ));
        assertEquals(HttpStatus.CREATED, resReg.getStatusCode());
    }

    @Test
    void candidatoYEvaluacionYSolicitudControllers_flujosPrincipales() {
        Candidato c = new Candidato();
        c.setId(1L);
        c.setNombre("Carlos Soto");
        c.setCorreo("carlos@test.cl");
        c.setCargoPostula("Jefe Planta");

        when(candidatoRepo.save(any())).thenReturn(c);
        when(candidatoRepo.findById(1L)).thenReturn(Optional.of(c));

        assertEquals("Carlos Soto", candidatoController.guardarCandidato(c).getNombre());
        assertEquals("Carlos Soto", candidatoController.actualizarCandidato(1L, c).getNombre());

        SolicitudEvaluacion sol = new SolicitudEvaluacion();
        sol.setId(10L);
        sol.setCandidato(c);
        when(solicitudRepo.save(any())).thenReturn(sol);
        when(solicitudRepo.findById(10L)).thenReturn(Optional.of(sol));

        assertEquals(10L, solicitudController.crearSolicitud(sol).getId());
        assertEquals("COMPLETADA", solicitudController.actualizarEstado(10L, "COMPLETADA").getEstado());

        Evaluacion ev = new Evaluacion();
        ev.setSolicitud(sol);
        ev.setResultado("RECOMENDADO");
        when(evaluacionRepo.save(any())).thenReturn(ev);
        assertEquals("RECOMENDADO", evaluacionController.guardarEvaluacion(ev).getResultado());
    }

    @Test
    void documentoYOfertaYRequisitoYUsuarioControllers() throws Exception {
        Candidato c = new Candidato();
        c.setId(2L);
        c.setNombre("Laura Diaz");
        when(candidatoRepo.findById(2L)).thenReturn(Optional.of(c));
        when(docCandidatoRepo.findByCandidato_Id(2L)).thenReturn(Optional.empty());
        when(docCandidatoRepo.save(any())).thenAnswer(inv -> {
            DocumentoCandidato d = inv.getArgument(0);
            ReflectionTestUtils.setField(d, "id", 7L);
            return d;
        });

        MockMultipartFile pdf = new MockMultipartFile("archivo", "cv.pdf", "application/pdf", "%PDF-1.7\nContenido".getBytes(StandardCharsets.UTF_8));
        var info = docController.adjuntar(2L, pdf);
        assertTrue(info.analizableIa());

        when(fichaPdfService.generarYGuardarFichaPdf(2L)).thenReturn(new FichaPdfService.FichaPdfGenerada("ficha.pdf", new byte[]{1, 2, 3}));
        assertEquals(HttpStatus.OK, docController.descargarFichaPdf(2L).getStatusCode());

        // Oferta y Requisitos
        when(ofertaService.listarPublicas()).thenReturn(List.of());
        assertTrue(ofertaController.listarPublicas().isEmpty());
        assertEquals(HttpStatus.NOT_FOUND, ofertaController.manejarNoEncontrada(new OfertaLaboralService.OfertaNoEncontradaException("No")).getStatusCode());

        when(requisitoRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var reqCreado = requisitoController.crear(new RequisitoCargoController.CrearRequisitoRequest("Operador", "Planta", "EXPERIENCIA", "Exp 1 año", "Desc", 12, true), null);
        assertEquals("Operador", reqCreado.getCargo());

        // ArchivoExcepciones y UsuarioController
        ArchivoExcepciones advice = new ArchivoExcepciones();
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, advice.archivoDemasiadoGrande(new MaxUploadSizeExceededException(5000)).getStatusCode());

        Usuario evalUser = new Usuario();
        evalUser.setId(3L);
        evalUser.setNombreCompleto("Eval 1");
        evalUser.setUsername("eval1");
        evalUser.setCorreo("eval1@aquachile.cl");
        when(usuarioRepo.findByRolAndActivoTrue("EVALUADOR")).thenReturn(List.of(evalUser));
        assertEquals(1, usuarioController.listarEvaluadores().size());
    }
}