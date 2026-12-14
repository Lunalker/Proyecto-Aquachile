package com.example.proyectoAquachile.Service.ia;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class GroqApiClientGeminiNativoTest {

    private GroqApiClientService crearCliente(String apiUrl, String apiKey, String apiModel, int maxReintentos) {
        GroqApiClientService service = new GroqApiClientService(new ObjectMapper());
        ReflectionTestUtils.setField(service, "apiUrl", apiUrl);
        ReflectionTestUtils.setField(service, "apiKey", apiKey);
        ReflectionTestUtils.setField(service, "apiModel", apiModel);
        ReflectionTestUtils.setField(service, "fallbackApiUrl", "");
        ReflectionTestUtils.setField(service, "fallbackApiKey", "");
        ReflectionTestUtils.setField(service, "fallbackApiModel", "");
        ReflectionTestUtils.setField(service, "maxCompletionTokens", 8192);
        ReflectionTestUtils.setField(service, "maxReintentosPorProveedor", maxReintentos);
        return service;
    }

    @Test
    void autodescubreModelosGeminiYEjecutaAnalisisYPreguntasNativas() throws Exception {
        AtomicReference<String> claveDetectada = new AtomicReference<>("");
        AtomicInteger llamadasGenerate = new AtomicInteger(0);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String headerKey = exchange.getRequestHeaders().getFirst("x-goog-api-key");
            String query = exchange.getRequestURI().getQuery();
            if (headerKey != null && !headerKey.isBlank()) {
                claveDetectada.set(headerKey);
            } else if (query != null && query.contains("key=")) {
                claveDetectada.set(query.substring(query.indexOf("key=") + 4).split("&")[0]);
            }

            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                String modelsJson = """
                        {
                          "models": [
                            {
                              "name": "models/gemini-2.5-pro",
                              "supportedGenerationMethods": ["generateContent"]
                            },
                            {
                              "name": "models/gemini-3.1-flash-lite-preview",
                              "supportedGenerationMethods": ["generateContent"]
                            },
                            {
                              "name": "models/gemini-2.5-flash",
                              "supportedGenerationMethods": ["generateContent"]
                            },
                            {
                              "name": "models/veo-2.0-generate-001",
                              "supportedGenerationMethods": ["generateContent"]
                            },
                            {
                              "name": "models/text-embedding-004",
                              "supportedGenerationMethods": ["embedContent"]
                            }
                          ]
                        }
                        """;
                byte[] bytes = modelsJson.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
                return;
            }

            int n = llamadasGenerate.incrementAndGet();
            String contenidoJson = (n == 1)
                    ? "{\\\"nombreDetectado\\\":\\\"Camila Soto\\\",\\\"matrizRequisitos\\\":[]}"
                    : "{\\\"preguntas\\\":[{\\\"pregunta\\\":\\\"¿Experiencia en planta?\\\",\\\"objetivoVerificacion\\\":\\\"Validar rubro\\\",\\\"antecedenteRelacionado\\\":\\\"Experiencia\\\"}]}";

            String geminiResp = """
                    {
                      "candidates": [
                        {
                          "finishReason": "STOP",
                          "content": {
                            "parts": [
                              { "thought": true, "text": "Razonamiento interno" },
                              { "text": "```json\\n%s\\n```" }
                            ]
                          }
                        }
                      ]
                    }
                    """.formatted(contenidoJson);

            byte[] bytes = geminiResp.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();

        try {
            int port = server.getAddress().getPort();
            String baseUrl = "http://127.0.0.1:" + port + "/generativelanguage.googleapis.com/v1beta/models";
            GroqApiClientService service = crearCliente(baseUrl, " \"Bearer AIzaClaveGeminiTest123\" ", "gemini-2.5-flash", 1);

            service.registrarProveedoresActivos();
            assertNotNull(service.getModeloConfigurado());
            assertTrue(service.getModeloConfigurado().startsWith("gemini-"));
            assertEquals("AIzaClaveGeminiTest123", claveDetectada.get());

            String jsonCv = service.ejecutarAnalisisEstructurado("Sistema CV", "Texto CV candidato");
            assertTrue(jsonCv.contains("Camila Soto"));

            String jsonPreguntas = service.ejecutarPreguntasEstructuradas("Sistema Preguntas", "Vacíos detectados");
            assertTrue(jsonPreguntas.contains("preguntas"));
            assertEquals(2, llamadasGenerate.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void manejaFinishReasonsBloqueadosRetryAfterYError400EnGeminiNativo() throws Exception {
        AtomicInteger modoRespuesta = new AtomicInteger(1);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                byte[] empty = "{\"models\":[]}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, empty.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(empty);
                }
                return;
            }

            int modo = modoRespuesta.get();
            if (modo == 1) {
                byte[] body = "{\"candidates\":[{\"finishReason\":\"MAX_TOKENS\",\"content\":{\"parts\":[]}}]}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(body);
                }
            } else if (modo == 2) {
                byte[] body = "{\"candidates\":[{\"finishReason\":\"SAFETY\",\"content\":{\"parts\":[]}}]}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(body);
                }
            } else if (modo == 3) {
                modoRespuesta.set(4);
                byte[] body = "{\"error\":{\"message\":\"Quota exceeded\"}}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Retry-After", "1");
                exchange.sendResponseHeaders(429, body.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(body);
                }
            } else if (modo == 4) {
                byte[] body = "{\"candidates\":[{\"finishReason\":\"STOP\",\"content\":{\"parts\":[{\"text\":\"{\\\"ok\\\":true}\"}]}}]}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(body);
                }
            } else {
                byte[] body = "{\"error\":{\"message\":\"Invalid JSON schema field\"}}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(400, body.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(body);
                }
            }
        });
        server.start();

        try {
            int port = server.getAddress().getPort();
            String baseUrl = "http://127.0.0.1:" + port + "/generativelanguage.googleapis.com/v1beta/models";
            GroqApiClientService service = crearCliente(baseUrl, "AIzaTestKey", "gemini-2.5-flash", 1);

            ResponseStatusException exMax = assertThrows(ResponseStatusException.class,
                    () -> service.ejecutarPreguntasEstructuradas("sys", "usr"));
            assertEquals(HttpStatus.BAD_GATEWAY, exMax.getStatusCode());

            modoRespuesta.set(2);
            ResponseStatusException exSafety = assertThrows(ResponseStatusException.class,
                    () -> service.ejecutarPreguntasEstructuradas("sys", "usr"));
            assertEquals(HttpStatus.BAD_GATEWAY, exSafety.getStatusCode());

            modoRespuesta.set(3);
            String recuperado = service.ejecutarPreguntasEstructuradas("sys", "usr");
            assertEquals("{\"ok\":true}", recuperado);

            modoRespuesta.set(5);
            ResponseStatusException ex400 = assertThrows(ResponseStatusException.class,
                    () -> service.ejecutarPreguntasEstructuradas("sys", "usr"));
            assertEquals(HttpStatus.BAD_GATEWAY, ex400.getStatusCode());
        } finally {
            server.stop(0);
        }
    }
}