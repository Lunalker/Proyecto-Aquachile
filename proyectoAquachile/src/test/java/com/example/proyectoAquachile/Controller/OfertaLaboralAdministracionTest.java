package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Model.OfertaLaboral;
import com.example.proyectoAquachile.Model.Usuario;
import com.example.proyectoAquachile.Repository.OfertaLaboralRepository;
import com.example.proyectoAquachile.Repository.PostulacionRepository;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import com.example.proyectoAquachile.Security.JwtService;
import jakarta.servlet.http.Cookie;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OfertaLaboralAdministracionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private OfertaLaboralRepository ofertaLaboralRepository;

    @Autowired
    private PostulacionRepository postulacionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private Usuario analistaTest;
    private Usuario evaluadorTest;

    @BeforeEach
    void prepararUsuariosDePrueba() {
        analistaTest = usuarioRepository.findByUsername("analista.test.ofertas")
                .orElseGet(() -> {
                    Usuario u = new Usuario();
                    u.setNombreCompleto("Analista Pruebas Ofertas");
                    u.setCorreo("analista.test.ofertas@aquachile.cl");
                    u.setUsername("analista.test.ofertas");
                    u.setPassword(passwordEncoder.encode("ClaveTest123"));
                    u.setRol("ANALISTA");
                    u.setActivo(true);
                    return usuarioRepository.save(u);
                });

        evaluadorTest = usuarioRepository.findByUsername("evaluador.test.ofertas")
                .orElseGet(() -> {
                    Usuario u = new Usuario();
                    u.setNombreCompleto("Evaluador Pruebas Ofertas");
                    u.setCorreo("evaluador.test.ofertas@aquachile.cl");
                    u.setUsername("evaluador.test.ofertas");
                    u.setPassword(passwordEncoder.encode("ClaveTest123"));
                    u.setRol("EVALUADOR");
                    u.setActivo(true);
                    return usuarioRepository.save(u);
                });
    }

    @Test
    void analistaPuedeCrearEditarPublicarYDespublicarOferta() throws Exception {
        CsrfSesion csrf = obtenerCsrf();
        Cookie jwtAnalista = crearCookieJwt(analistaTest);
        String cargoUnico = "Jefe de Centro QA " + UUID.randomUUID().toString().substring(0, 8);

        String payloadCrear = """
                {
                  "cargo": "%s",
                  "categoria": "Operaciones Mar",
                  "ubicacion": "Calbuco, Región de Los Lagos",
                  "modalidad": "Presencial",
                  "fechaPublicacion": "2026-11-29",
                  "cupos": 2,
                  "descripcion": "Liderar la gestión operativa y sanitaria del centro de cultivo.",
                  "funciones": "Supervisar alimentación, biomasa y cumplimiento ambiental.",
                  "requisitos": "Ingeniería en Acuicultura o carrera afín con experiencia.",
                  "beneficios": "Seguro complementario, alimentación y traslado.",
                  "rangoSalarial": "$2.300.000 - $2.700.000 CLP"
                }
                """.formatted(cargoUnico);

        MvcResult resCrear = mockMvc.perform(post("/api/ofertas")
                        .cookie(jwtAnalista, csrf.cookie())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadCrear))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.cargo").value(cargoUnico))
                .andExpect(jsonPath("$.estadoPublicacion").value("PUBLICADA"))
                .andReturn();

        Long ofertaId = extraerIdJson(resCrear.getResponse().getContentAsString());

        // Visible inmediatamente en el portal público
        mockMvc.perform(get("/api/ofertas/publicas/{id}", ofertaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cargo").value(cargoUnico));

        // Edición administrativa (PUT)
        String payloadEditar = """
                {
                  "cargo": "%s Actualizado",
                  "categoria": "Operaciones Mar",
                  "ubicacion": "Puerto Montt, Región de Los Lagos",
                  "modalidad": "Híbrida",
                  "fechaPublicacion": "2026-11-29",
                  "cupos": 4,
                  "descripcion": "Descripción actualizada del cargo.",
                  "funciones": "Funciones actualizadas del cargo.",
                  "requisitos": "Requisitos actualizados.",
                  "beneficios": "Beneficios actualizados.",
                  "rangoSalarial": "$2.500.000 - $2.900.000 CLP",
                  "estadoPublicacion": "PUBLICADA"
                }
                """.formatted(cargoUnico);

        mockMvc.perform(put("/api/ofertas/{id}", ofertaId)
                        .cookie(jwtAnalista, csrf.cookie())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadEditar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cargo").value(cargoUnico + " Actualizado"))
                .andExpect(jsonPath("$.cupos").value(4));

        // Despublicar oferta -> desaparece del portal público (404), pero sigue en administración
        mockMvc.perform(patch("/api/ofertas/{id}/despublicar", ofertaId)
                        .cookie(jwtAnalista, csrf.cookie())
                        .header("X-CSRF-TOKEN", csrf.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoPublicacion").value("DESPUBLICADA"));

        mockMvc.perform(get("/api/ofertas/publicas/{id}", ofertaId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/ofertas/{id}", ofertaId)
                        .cookie(jwtAnalista))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoPublicacion").value("DESPUBLICADA"));

        // Volver a publicar oferta
        mockMvc.perform(patch("/api/ofertas/{id}/publicar", ofertaId)
                        .cookie(jwtAnalista, csrf.cookie())
                        .header("X-CSRF-TOKEN", csrf.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoPublicacion").value("PUBLICADA"));

        mockMvc.perform(get("/api/ofertas/publicas/{id}", ofertaId))
                .andExpect(status().isOk());
    }

    @Test
    void crearOfertaConCamposInvalidosRetorna400ConDetalleDeErrores() throws Exception {
        CsrfSesion csrf = obtenerCsrf();
        Cookie jwtAnalista = crearCookieJwt(analistaTest);

        String payloadInvalido = """
                {
                  "cargo": "",
                  "categoria": "",
                  "ubicacion": "",
                  "modalidad": "Presencial",
                  "fechaPublicacion": "",
                  "cupos": 0,
                  "descripcion": "",
                  "funciones": "",
                  "requisitos": "",
                  "beneficios": "",
                  "rangoSalarial": ""
                }
                """;

        mockMvc.perform(post("/api/ofertas")
                        .cookie(jwtAnalista, csrf.cookie())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.errores.cargo").exists());
    }

    @Test
    void evaluadorYUsuarioAnonimoNoPuedenCrearNiModificarOfertas() throws Exception {
        CsrfSesion csrf = obtenerCsrf();
        Cookie jwtEvaluador = crearCookieJwt(evaluadorTest);

        // Usuario sin sesión ni CSRF
        mockMvc.perform(post("/api/ofertas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // Evaluador autenticado con CSRF válido sigue sin permisos de escritura
        mockMvc.perform(post("/api/ofertas")
                        .cookie(jwtEvaluador, csrf.cookie())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/ofertas/1/publicar")
                        .cookie(jwtEvaluador, csrf.cookie())
                        .header("X-CSRF-TOKEN", csrf.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    void despublicarOfertaNoEliminaNiRompePostulacionesAsociadas() throws Exception {
        CsrfSesion csrf = obtenerCsrf();
        Cookie jwtAnalista = crearCookieJwt(analistaTest);
        String cargoUnico = "Analista Laboratorio " + UUID.randomUUID().toString().substring(0, 8);

        String payloadOferta = """
                {
                  "cargo": "%s",
                  "categoria": "Calidad y Laboratorio",
                  "ubicacion": "Puerto Montt",
                  "modalidad": "Presencial",
                  "fechaPublicacion": "2026-11-29",
                  "cupos": 1,
                  "descripcion": "Análisis microbiológico y físico-químico.",
                  "funciones": "Ejecutar ensayos de laboratorio y registrar resultados.",
                  "requisitos": "Técnico o Ingeniero en Alimentos o Biotecnología.",
                  "beneficios": "Seguro de salud y casino.",
                  "rangoSalarial": "$1.300.000 - $1.600.000 CLP"
                }
                """.formatted(cargoUnico);

        MvcResult resOferta = mockMvc.perform(post("/api/ofertas")
                        .cookie(jwtAnalista, csrf.cookie())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadOferta))
                .andExpect(status().isCreated())
                .andReturn();

        Long ofertaId = extraerIdJson(resOferta.getResponse().getContentAsString());
        long conteoInicial = postulacionRepository.count();

        MockMultipartFile cvPdf = new MockMultipartFile(
                "archivo",
                "cv_postulante_test.pdf",
                "application/pdf",
                crearPdfValido()
        );

        String correoUnico = "postulante." + UUID.randomUUID().toString().substring(0, 8) + "@ejemplo.cl";

        mockMvc.perform(multipart("/api/postulaciones/publicas")
                        .file(cvPdf)
                        .param("ofertaId", String.valueOf(ofertaId))
                        .param("nombre", "Valentina Rojas Muñoz")
                        .param("correo", correoUnico)
                        .param("telefono", "+56912345678")
                        .param("ubicacion", "Puerto Montt")
                        .param("unidad", "Calidad"))
                .andExpect(status().isCreated());

        assertThat(postulacionRepository.count()).isEqualTo(conteoInicial + 1);

        // Despublicar la oferta no debe eliminar ni alterar las postulaciones ya recibidas
        mockMvc.perform(patch("/api/ofertas/{id}/despublicar", ofertaId)
                        .cookie(jwtAnalista, csrf.cookie())
                        .header("X-CSRF-TOKEN", csrf.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoPublicacion").value("DESPUBLICADA"));

        OfertaLaboral ofertaEnBd = ofertaLaboralRepository.findById(ofertaId).orElseThrow();
        assertThat(ofertaEnBd.getEstadoPublicacion()).isEqualTo("DESPUBLICADA");
        assertThat(postulacionRepository.count()).isEqualTo(conteoInicial + 1);

        mockMvc.perform(get("/api/postulaciones")
                        .cookie(jwtAnalista))
                .andExpect(status().isOk());
    }

    private CsrfSesion obtenerCsrf() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
        String json = result.getResponse().getContentAsString();
        String token = json.replaceAll(".*\"token\"\\s*:\\s*\"([^\"]+)\".*", "$1");
        return new CsrfSesion(cookie, token);
    }

    private Cookie crearCookieJwt(Usuario usuario) {
        return new Cookie(JwtService.NOMBRE_COOKIE_ACCESO, jwtService.generarToken(usuario));
    }

    private Long extraerIdJson(String json) {
        String idTexto = json.replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");
        return Long.parseLong(idTexto);
    }

    private byte[] crearPdfValido() throws Exception {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            doc.save(out);
            return out.toByteArray();
        }
    }

    private record CsrfSesion(Cookie cookie, String token) {}
}