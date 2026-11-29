package com.example.proyectoAquachile.Config;

import com.example.proyectoAquachile.Security.JwtService;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    public static final String SCHEME_COOKIE_JWT = "cookieAuth";
    public static final String SCHEME_CSRF_HEADER = "csrfToken";

    @Bean
    public OpenAPI aquachileOpenAPI() {
        String descripcionGeneral = """
                API REST del sistema de reclutamiento, selección y evaluación psicolaboral de AquaChile.
                
                ### 1. Arquitectura de acceso (Público vs. Administrativo)
                * **Endpoints públicos (sin sesión):** Permiten consultar vacantes publicadas (`GET /api/ofertas/publicas/**`), \
                enviar postulaciones con CV adjunto (`POST /api/postulaciones/publicas`), obtener token CSRF (`GET /api/auth/csrf`) \
                y gestionar el flujo de acceso/registro (`POST /api/auth/login`, `/registro`, `/verificar-codigo`, `/reenviar-codigo`).
                * **Endpoints protegidos:** Requieren sesión autenticada mediante cookie JWT y autorización basada en roles internos:
                  * **`ROLE_ANALISTA`:** Administración completa de ofertas laborales, candidatos, carga de documentos, \
                creación de solicitudes de evaluación, ejecución/validación de análisis de CV con IA y gestión de cuentas internas.
                  * **`ROLE_EVALUADOR`:** Consulta de solicitudes asignadas, registro de evaluaciones psicolaborales, \
                actualización de estado de solicitudes y consulta de análisis de CV validados.
                
                ### 2. Autenticación JWT mediante Cookie HttpOnly
                * Al autenticarse en `POST /api/auth/login`, el servidor emite un JWT firmado con **HS256** dentro de la cookie \
                **`%s`** (`HttpOnly`, `SameSite=Lax`, `Path=/api`).
                * El token incluye el control de revocación `tokenVersion`; al ejecutar `POST /api/auth/logout` o cambiar un rol, \
                las sesiones previas quedan invalidadas inmediatamente.
                * **Uso en Swagger UI:** Ejecuta primero `POST /api/auth/login` desde esta misma interfaz; el navegador almacenará \
                automáticamente la cookie `HttpOnly` para las peticiones posteriores hacia `/api/**`.
                
                ### 3. Protección CSRF (Double Submit Cookie)
                * Las operaciones de escritura (`POST`, `PUT`, `PATCH`, `DELETE`) protegidas requieren el encabezado **`X-CSRF-TOKEN`** \
                con el valor entregado por `GET /api/auth/csrf` (cookie `XSRF-TOKEN`).
                * Están exentos de CSRF únicamente los endpoints públicos de entrada: `/api/auth/login`, `/api/auth/registro`, \
                `/api/auth/verificar-codigo`, `/api/auth/reenviar-codigo` y `/api/postulaciones/publicas`.
                """.formatted(JwtService.NOMBRE_COOKIE_ACCESO);

        return new OpenAPI()
                .info(new Info()
                        .title("AquaChile - API de Gestión de Reclutamiento y Evaluaciones Psicolaborales")
                        .version("1.0.0")
                        .description(descripcionGeneral)
                        .contact(new Contact()
                                .name("Equipo de Desarrollo AquaChile · Entorno Académico")
                                .email("reclutamiento.academico@aquachile.cl")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Servidor local de desarrollo Spring Boot")
                ))
                .tags(List.of(
                        new Tag().name("1. Autenticación").description("Inicio de sesión JWT por cookie HttpOnly, cierre de sesión, sesión activa, CSRF y verificación de correo."),
                        new Tag().name("2. Candidatos").description("Registro, consulta, edición y eliminación de postulantes en el panel administrativo."),
                        new Tag().name("3. Ofertas laborales").description("Administración de vacantes laborales (CRUD, publicación/despublicación) y consulta pública para postulantes."),
                        new Tag().name("4. Postulaciones").description("Recepción pública de postulaciones con CV y seguimiento interno por oferta o candidato."),
                        new Tag().name("5. Documentos y CV").description("Gestión y descarga segura de currículums y documentos asociados a postulaciones o candidatos."),
                        new Tag().name("6. Solicitudes de evaluación").description("Creación y seguimiento de solicitudes de evaluación psicolaboral asignadas a evaluadores."),
                        new Tag().name("7. Evaluaciones psicolaborales").description("Registro y consulta de informes y resultados de evaluación psicolaboral."),
                        new Tag().name("8. Análisis de CV mediante IA").description("Extracción textual, anonimización PII, evaluación con IA, revisión humana y preguntas de apoyo."),
                        new Tag().name("9. Usuarios y administración").description("Gestión de cuentas internas, asignación de roles y consulta de evaluadores disponibles.")
                ))
                .components(new Components()
                        .addSecuritySchemes(SCHEME_COOKIE_JWT, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name(JwtService.NOMBRE_COOKIE_ACCESO)
                                .description("Cookie HttpOnly con el token JWT HS256 emitido por POST /api/auth/login (Path=/api)."))
                        .addSecuritySchemes(SCHEME_CSRF_HEADER, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-CSRF-TOKEN")
                                .description("Token anti-CSRF obtenido desde GET /api/auth/csrf (cookie XSRF-TOKEN). Requerido en POST, PUT, PATCH y DELETE autenticados.")));
    }
}