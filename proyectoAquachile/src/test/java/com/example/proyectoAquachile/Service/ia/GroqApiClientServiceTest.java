package com.example.proyectoAquachile.Service.ia;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class GroqApiClientServiceTest {

    private HttpServer server;
    private int port;
    private GroqApiClientService client;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        port = server.getAddress().getPort();
        server.start();

        client = new GroqApiClientService(new ObjectMapper(), 2000, 10000);
        ReflectionTestUtils.setField(client, "apiKey", "test-key");
        ReflectionTestUtils.setField(client, "apiUrl", "http://localhost:" + port + "/v1/chat/completions");
        ReflectionTestUtils.setField(client, "apiModel", "modelo-test");
        ReflectionTestUtils.setField(client, "maxCompletionTokens", 4096);
        ReflectionTestUtils.setField(client, "maxReintentosPorProveedor", 0);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void ejecutarAnalisisEstructurado_respuesta200_extraeJson() {
        server.createContext("/v1/models", ex -> {
            byte[] resp = "{\"data\":[]}".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, resp.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(resp); }
        });
        server.createContext("/v1/chat/completions", ex -> {
            String json = """
                    {"choices":[{"finish_reason":"stop","message":{"content":"```json\\n{\\"tituloProfesional\\":\\"Ingeniero\\"}\\n```"}}]}
                    """;
            byte[] resp = json.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, resp.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(resp); }
        });

        String res = client.ejecutarAnalisisEstructurado("sys", "user");
        assertEquals("{\"tituloProfesional\":\"Ingeniero\"}", res);
        assertEquals("modelo-test", client.getModeloConfigurado());
    }

    @Test
    void validarConfiguracion_sinApiKey_lanza503() {
        ReflectionTestUtils.setField(client, "apiKey", "");
        assertThrows(ResponseStatusException.class, () -> client.validarConfiguracion());
    }
}