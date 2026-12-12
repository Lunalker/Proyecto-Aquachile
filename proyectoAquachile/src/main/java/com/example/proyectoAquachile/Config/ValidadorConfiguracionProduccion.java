package com.example.proyectoAquachile.Config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
@Profile("prod")
public class ValidadorConfiguracionProduccion {

    private static final String JWT_SECRET_DEV = "aquachile-clave-desarrollo-local-minimo-32-bytes-2026";

    @Value("${jwt.secret:}")
    private String jwtSecret;

    @Value("${aquachile.analista.password:}")
    private String analistaPassword;

    @Value("${aquachile.evaluador.password:}")
    private String evaluadorPassword;

    @Value("${spring.datasource.url:}")
    private String datasourceUrl;

    @Value("${spring.datasource.password:}")
    private String datasourcePassword;

    @Value("${aquachile.cors.allowed-origins:}")
    private String corsAllowedOrigins;

    @Value("${aquachile.mail.provider:brevo}")
    private String mailProvider;

    @Value("${aquachile.mail.brevo.api-key:}")
    private String brevoApiKey;

    @Value("${aquachile.mail.from-email:}")
    private String mailFromEmail;

    @PostConstruct
    public void validarSecretosObligatorios() {
        List<String> errores = new ArrayList<>();

        if (jwtSecret == null || jwtSecret.isBlank()
                || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32
                || JWT_SECRET_DEV.equals(jwtSecret.trim())) {
            errores.add("JWT_SECRET debe definirse con al menos 32 bytes y ser distinto al secreto de desarrollo.");
        }

        if (analistaPassword == null || analistaPassword.isBlank() || "admin123".equals(analistaPassword.trim())) {
            errores.add("AQUACHILE_ANALISTA_PASSWORD debe definirse y no usar la clave por defecto.");
        }

        if (evaluadorPassword == null || evaluadorPassword.isBlank() || "user123".equals(evaluadorPassword.trim())) {
            errores.add("AQUACHILE_EVALUADOR_PASSWORD debe definirse y no usar la clave por defecto.");
        }

        if (datasourceUrl == null || datasourceUrl.isBlank() || datasourceUrl.contains("localhost")) {
            errores.add("DB_HOST / MYSQLHOST y DB_NAME / MYSQLDATABASE deben apuntar a la instancia MySQL privada.");
        }

        if (datasourcePassword == null || datasourcePassword.isBlank()) {
            errores.add("DB_PASSWORD / MYSQLPASSWORD es obligatorio en producción.");
        }

        if (corsAllowedOrigins == null || corsAllowedOrigins.isBlank() || corsAllowedOrigins.contains("*")) {
            errores.add("CORS_ALLOWED_ORIGINS debe listar explícitamente los dominios HTTPS de Vercel (sin comodín *).");
        }

        if ("brevo".equalsIgnoreCase(mailProvider)) {
            if (brevoApiKey == null || brevoApiKey.isBlank()) {
                errores.add("BREVO_API_KEY es obligatorio cuando MAIL_PROVIDER=brevo.");
            }
            if (mailFromEmail == null || mailFromEmail.isBlank()) {
                errores.add("MAIL_FROM_EMAIL es obligatorio para el envío de correos transaccionales.");
            }
        }

        if (!errores.isEmpty()) {
            throw new IllegalStateException("Arranque abortado por configuración insegura o incompleta en producción:\n - "
                    + String.join("\n - ", errores));
        }
    }
}