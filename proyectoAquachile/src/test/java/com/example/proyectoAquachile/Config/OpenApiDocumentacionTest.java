package com.example.proyectoAquachile.Config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentacionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void contratoOpenApiDocumentaTodosLosModulosYSeguridadReal() throws Exception {
        MvcResult res = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());

        assertThat(root.path("openapi").asText()).startsWith("3.");
        assertThat(root.path("info").path("title").asText())
                .isEqualTo("AquaChile - API de Gestión de Reclutamiento y Evaluaciones Psicolaborales");
        assertThat(root.path("info").path("version").asText()).isEqualTo("1.0.0");

        // Verificación de esquemas de seguridad (Cookie HttpOnly + CSRF Header)
        JsonNode schemes = root.path("components").path("securitySchemes");
        assertThat(schemes.path("cookieAuth").path("type").asText()).isEqualTo("apiKey");
        assertThat(schemes.path("cookieAuth").path("in").asText()).isEqualTo("cookie");
        assertThat(schemes.path("cookieAuth").path("name").asText()).isEqualTo("AQUACHILE_ACCESS");
        assertThat(schemes.path("csrfToken").path("in").asText()).isEqualTo("header");
        assertThat(schemes.path("csrfToken").path("name").asText()).isEqualTo("X-CSRF-TOKEN");

        // Verificación de las 9 etiquetas de módulos
        Set<String> tags = new HashSet<>();
        root.path("tags").forEach(t -> tags.add(t.path("name").asText()));
        assertThat(tags).contains(
                "1. Autenticación",
                "2. Candidatos",
                "3. Ofertas laborales",
                "4. Postulaciones",
                "5. Documentos y CV",
                "6. Solicitudes de evaluación",
                "7. Evaluaciones psicolaborales",
                "8. Análisis de CV mediante IA",
                "9. Usuarios y administración"
        );

        // Verificación de rutas reales de todos los controladores
        JsonNode paths = root.path("paths");
        assertThat(paths.has("/api/auth/login")).isTrue();
        assertThat(paths.has("/api/auth/me")).isTrue();
        assertThat(paths.has("/api/auth/logout")).isTrue();
        assertThat(paths.has("/api/candidatos")).isTrue();
        assertThat(paths.has("/api/ofertas/publicas")).isTrue();
        assertThat(paths.has("/api/ofertas")).isTrue();
        assertThat(paths.has("/api/ofertas/{id}/publicar")).isTrue();
        assertThat(paths.has("/api/ofertas/{id}/despublicar")).isTrue();
        assertThat(paths.has("/api/postulaciones/publicas")).isTrue();
        assertThat(paths.has("/api/postulaciones/{id}/cv")).isTrue();
        assertThat(paths.has("/api/documentos/candidatos/{candidatoId}")).isTrue();
        assertThat(paths.has("/api/documentos/candidatos/{candidatoId}/analizar-ia")).isTrue();
        assertThat(paths.has("/api/solicitudes")).isTrue();
        assertThat(paths.has("/api/evaluaciones")).isTrue();
        assertThat(paths.has("/api/requisitos-cargo")).isTrue();
        assertThat(paths.has("/api/usuarios/evaluadores")).isTrue();
    }

    @Test
    void swaggerUiPublicoNoDebilitaSeguridadDeEndpointsProtegidos() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/candidatos")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ofertas")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/postulaciones")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/solicitudes")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/evaluaciones")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/usuarios/evaluadores")).andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/ofertas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }
}