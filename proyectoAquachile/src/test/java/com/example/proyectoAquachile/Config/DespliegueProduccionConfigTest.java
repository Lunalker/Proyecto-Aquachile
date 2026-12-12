package com.example.proyectoAquachile.Config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DespliegueProduccionConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void actuatorHealthRespondeUpSinExponerDetallesDeBaseDeDatos() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(content().string(not(containsString("components"))))
                .andExpect(content().string(not(containsString("mysql"))));
    }

    @Test
    void validadorProduccionRechazaSecretosPorDefectoOIncompletos() {
        ValidadorConfiguracionProduccion validador = new ValidadorConfiguracionProduccion();
        ReflectionTestUtils.setField(validador, "jwtSecret", "aquachile-clave-desarrollo-local-minimo-32-bytes-2026");
        ReflectionTestUtils.setField(validador, "analistaPassword", "admin123");
        ReflectionTestUtils.setField(validador, "evaluadorPassword", "user123");
        ReflectionTestUtils.setField(validador, "datasourceUrl", "jdbc:mysql://localhost:3306/aquachile_db");
        ReflectionTestUtils.setField(validador, "datasourcePassword", "");
        ReflectionTestUtils.setField(validador, "corsAllowedOrigins", "*");
        ReflectionTestUtils.setField(validador, "mailProvider", "brevo");
        ReflectionTestUtils.setField(validador, "brevoApiKey", "");
        ReflectionTestUtils.setField(validador, "mailFromEmail", "");

        assertThatThrownBy(validador::validarSecretosObligatorios)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET")
                .hasMessageContaining("AQUACHILE_ANALISTA_PASSWORD")
                .hasMessageContaining("AQUACHILE_EVALUADOR_PASSWORD")
                .hasMessageContaining("CORS_ALLOWED_ORIGINS")
                .hasMessageContaining("BREVO_API_KEY");
    }

    @Test
    void validadorProduccionAceptaConfiguracionSegura() {
        ValidadorConfiguracionProduccion validador = new ValidadorConfiguracionProduccion();
        ReflectionTestUtils.setField(validador, "jwtSecret", "clave_super_segura_produccion_aquachile_2026_64_bytes_ok");
        ReflectionTestUtils.setField(validador, "analistaPassword", "AnalistaProd#2026!");
        ReflectionTestUtils.setField(validador, "evaluadorPassword", "EvaluadorProd#2026!");
        ReflectionTestUtils.setField(validador, "datasourceUrl", "jdbc:mysql://mysql.railway.internal:3306/railway");
        ReflectionTestUtils.setField(validador, "datasourcePassword", "clave_db_privada_segura");
        ReflectionTestUtils.setField(validador, "corsAllowedOrigins", "https://admin-aquachile.vercel.app,https://portal-aquachile.vercel.app");
        ReflectionTestUtils.setField(validador, "mailProvider", "brevo");
        ReflectionTestUtils.setField(validador, "brevoApiKey", "xkeysib-ejemplo-no-real");
        ReflectionTestUtils.setField(validador, "mailFromEmail", "seleccion@tudominio-verificado.cl");

        assertThatCode(validador::validarSecretosObligatorios).doesNotThrowAnyException();
    }
}