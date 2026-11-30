package com.example.proyectoAquachile.Service;

import com.example.proyectoAquachile.Dto.AnalisisCvDTO;
import com.example.proyectoAquachile.Dto.AnalisisCvDTO.*;
import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Service.ia.AnonimizadorPiiService;
import com.example.proyectoAquachile.Service.ia.GroqApiClientService;
import com.sun.net.httpserver.HttpServer;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PiiEmailYGroqResilienciaTest {

    @Mock private JavaMailSender mailSender;
    @Mock private FichaPdfService fichaPdfService;

    @Test
    void anonimizadorPiiService_anonimizaDtoCompletoYTextos() {
        AnonimizadorPiiService service = new AnonimizadorPiiService();

        assertNull(service.anonimizarAnalisisDto(null));
        assertTrue(service.anonimizarTextoCv("RUT 12.345.678-9 Juan Pérez", "Juan Pérez").contains("[RUT_OMITIDO]"));
        assertTrue(service.anonimizarObservaciones("Llamar al +569 8765 4321").contains("[TELEFONO_OMITIDO]"));

        EvidenciaDTO ev = new EvidenciaDTO(1, "Correo juan@test.cl en CV", "EXP", "VERIFICADA_TEXTUAL");
        AnalisisCvDTO dto = new AnalisisCvDTO(
                "Juan Pérez",
                "Ingeniero juan@test.cl",
                "RUT 11.222.333-4 profesional",
                List.of(new FormacionItemDTO("Título 12.345.678-9", "UACH", "2020", "TITULADO", ev, "PENDIENTE")),
                List.of(new ExperienciaItemDTO("Jefe", "Empresa", "2021-2024", "3 años",
                        List.of("Contacto +56911112222"), ev, "PENDIENTE")),
                List.of(new HabilidadItemDTO("SQL", "Uso en planta", ev, "PENDIENTE")),
                List.of(new CompetenciaItemDTO("Liderazgo", ev, "PENDIENTE")),
                List.of(new CertificacionItemDTO("ISO", "INN", "2026", ev, "PENDIENTE")),
                List.of(new RequisitoMatrizItemDTO(1L, "Req", true, "ENCONTRADO", "Obs test@a.cl", ev, "PENDIENTE")),
                List.of(new DatoFaltanteItemDTO("Tel +56922223333", "Falta fecha", true))
        );

        AnalisisCvDTO limpio = service.anonimizarAnalisisDto(dto);
        assertEquals("[CANDIDATO]", limpio.nombreDetectado());
        assertTrue(limpio.tituloProfesional().contains("[EMAIL_OMITIDO]"));
        assertTrue(limpio.resumenProfesionalObjetivo().contains("[RUT_OMITIDO]"));
        assertTrue(limpio.experienciasLaborales().get(0).funciones().get(0).contains("[TELEFONO_OMITIDO]"));
        assertTrue(limpio.datosFaltantesOAmbiguos().get(0).antecedente().contains("[TELEFONO_OMITIDO]"));
        assertTrue(limpio.formacionAcademica().get(0).evidencia().fragmento().contains("[EMAIL_OMITIDO]"));
    }

    @Test
    void emailService_cubreTodosLosFlujosDeNotificacionYAdjuntos() {
        EmailService emailService = new EmailService(mailSender, "rrhh@aquachile.cl", fichaPdfService);
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));

        // 1. Código de verificación
        emailService.enviarCodigoVerificacion("postulante@test.cl", "Ana Pérez", "654321");

        // 2. Notificación registro candidato (externo e interno y nulo)
        emailService.notificarRegistroCandidato(null, "Cargo", true);
        Candidato c = new Candidato();
        c.setId(7L);
        c.setNombre("Ana <Pérez> & Cía");
        c.setCorreo("ana@test.cl");
        c.setCargoPostula("Analista");
        emailService.notificarRegistroCandidato(c, "", true);
        emailService.notificarRegistroCandidato(c, "Jefe Planta", false);

        // 3. Solicitud creada por analista con Ficha PDF adjunta
        SolicitudEvaluacion sol = new SolicitudEvaluacion();
        sol.setId(33L);
        sol.setCandidato(c);
        sol.setCargo("Jefe Planta");

        when(fichaPdfService.generarYGuardarFichaPdf(7L))
                .thenReturn(new FichaPdfService.FichaPdfGenerada("Ficha_7.pdf", "%PDF-1.7\nOK".getBytes()));

        emailService.notificarSolicitudCreadaPorAnalista(sol);

        // 4. Evaluación finalizada (incluso si falla la generación de PDF continúa enviando el correo)
        when(fichaPdfService.generarYGuardarFichaPdf(7L)).thenThrow(new RuntimeException("Error disco"));
        emailService.notificarEvaluacionFinalizada(sol);

        verify(mailSender, times(5)).send(any(MimeMessage.class));
    }

    @Test
    void groqApiClientService_descubrimientoModelosFallbackYValidaciones() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        // Validar excepción cuando no hay claves configuradas
        GroqApiClientService sinClaves = new GroqApiClientService(mapper);
        ReflectionTestUtils.setField(sinClaves, "apiKey", "");
        ReflectionTestUtils.setField(sinClaves, "fallbackApiKey", "");
        sinClaves.registrarProveedoresActivos();
        assertThrows(ResponseStatusException.class, sinClaves::validarConfiguracion);

        // Servidor HTTP local simulando /models, fallo 404 en modelo 1 y éxito en modelo 2
        AtomicInteger llamadasChat = new AtomicInteger(0);
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/models", exchange -> {
            String modelsJson = """
                    {"data":[
                      {"id":"models/gemini-2.5-flash-lite"},
                      {"id":"models/embedding-001"},
                      {"id":"llama-3.3-70b-versatile"}
                    ]}
                    """;
            byte[] bytes = modelsJson.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.createContext("/v1/chat/completions", exchange -> {
            int n = llamadasChat.incrementAndGet();
            if (n == 1) {
                byte[] err = "{\"error\":{\"message\":\"Modelo no encontrado\"}}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(404, err.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(err);
                }
            } else {
                String ok = """
                        {"choices":[{"finish_reason":"stop","message":{"content":"```json\\n{\\"preguntas\\":[]}\\n```"}}]}
                        """;
                byte[] bytes = ok.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            }
        });
        server.start();

        try {
            int port = server.getAddress().getPort();
            GroqApiClientService cliente = new GroqApiClientService(mapper, 3000, 12000);
            ReflectionTestUtils.setField(cliente, "apiKey", "\"Bearer test-key-123\"");
            ReflectionTestUtils.setField(cliente, "apiUrl", "http://127.0.0.1:" + port + "/v1/chat/completions");
            ReflectionTestUtils.setField(cliente, "apiModel", "modelo-inexistente,llama-3.3-70b-versatile");
            ReflectionTestUtils.setField(cliente, "fallbackApiKey", "fallback-key");
            ReflectionTestUtils.setField(cliente, "fallbackApiUrl", "http://127.0.0.1:" + port + "/v1/chat/completions");
            ReflectionTestUtils.setField(cliente, "fallbackApiModel", "modelo-respaldo");
            ReflectionTestUtils.setField(cliente, "maxReintentosPorProveedor", 1);

            cliente.registrarProveedoresActivos();
            assertDoesNotThrow(cliente::validarConfiguracion);

            String respuesta = cliente.ejecutarPreguntasEstructuradas("sys", "user");
            assertEquals("{\"preguntas\":[]}", respuesta);
            assertTrue(llamadasChat.get() >= 2);
            assertNotNull(cliente.getModeloConfigurado());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void groqApiClientService_analisisEstructuradoYErroresHttp() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        AtomicInteger modo = new AtomicInteger(0);

        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            int m = modo.get();
            if (m == 0) {
                String ok = "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"{\\\"nombreDetectado\\\":\\\"OK\\\"}\"}}]}";
                byte[] bytes = ok.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
            } else if (m == 1) {
                exchange.getResponseHeaders().add("Retry-After", "1");
                byte[] err = "{\"error\":{\"message\":\"Rate limit\"}}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(429, err.length);
                try (OutputStream os = exchange.getResponseBody()) { os.write(err); }
            } else if (m == 2) {
                byte[] err = "{\"error\":{\"message\":\"Invalid key\"}}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(401, err.length);
                try (OutputStream os = exchange.getResponseBody()) { os.write(err); }
            } else {
                byte[] err = "Internal Error".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(500, err.length);
                try (OutputStream os = exchange.getResponseBody()) { os.write(err); }
            }
        });
        server.start();

        try {
            int port = server.getAddress().getPort();
            GroqApiClientService cliente = new GroqApiClientService(mapper, 3000, 12000);
            ReflectionTestUtils.setField(cliente, "apiKey", "test-key");
            ReflectionTestUtils.setField(cliente, "apiUrl", "http://127.0.0.1:" + port + "/v1/chat/completions");
            ReflectionTestUtils.setField(cliente, "apiModel", "llama-3.3-70b-versatile");
            ReflectionTestUtils.setField(cliente, "maxCompletionTokens", 4096);
            ReflectionTestUtils.setField(cliente, "maxReintentosPorProveedor", 0);

            // 1. Análisis estructurado (cubre construirSchemaAnalisisCv completo)
            String jsonAnalisis = cliente.ejecutarAnalisisEstructurado("sys", "user");
            assertEquals("{\"nombreDetectado\":\"OK\"}", jsonAnalisis);

            // 2. Errores HTTP 429, 401 y 500
            modo.set(1);
            assertThrows(ResponseStatusException.class, () -> cliente.ejecutarPreguntasEstructuradas("sys", "user"));

            modo.set(2);
            assertThrows(ResponseStatusException.class, () -> cliente.ejecutarPreguntasEstructuradas("sys", "user"));

            modo.set(3);
            assertThrows(ResponseStatusException.class, () -> cliente.ejecutarPreguntasEstructuradas("sys", "user"));
        } finally {
            server.stop(0);
        }
    }


    @Test
    void anonimizadorCvUtilYConstructorDelegado_cubrenBordesFinales() {
        String cvConDatosSensibles = """
                Nombre completo: Juan Carlos Pérez Soto
                RUT: 12.345.678-K
                Teléfono: +56 9 8765 4321
                Dirección: Av. Los Alerces N° 1234, Puerto Montt
                Fecha de nacimiento: 15/03/1990
                Estado civil: Soltero
                Correo: juan.perez@ejemplo.cl
                Experiencia en AquaChile Planta Calbuco.
                """;
        String anonimizado = AnonimizadorCvUtil.anonimizarTexto(cvConDatosSensibles, "Juan Carlos Pérez Soto");
        assertTrue(anonimizado.contains("[RUT_OMITIDO]"));
        assertTrue(anonimizado.contains("[TELEFONO_OMITIDO]"));
        assertTrue(anonimizado.contains("[DIRECCION_OMITIDA]"));
        assertTrue(anonimizado.contains("[DATO_PERSONAL_OMITIDO]"));
        assertTrue(anonimizado.contains("[EMAIL_OMITIDO]"));
        assertTrue(anonimizado.contains("AquaChile"));

        assertEquals("", AnonimizadorCvUtil.anonimizarTexto(null, "Juan"));
        assertEquals("", AnonimizadorCvUtil.anonimizarTexto("   ", "Juan"));
        assertTrue(AnonimizadorCvUtil.anonimizarObservaciones("RUT 9.876.543-2 contacto@mail.cl").contains("[RUT_OMITIDO]"));
    }
}