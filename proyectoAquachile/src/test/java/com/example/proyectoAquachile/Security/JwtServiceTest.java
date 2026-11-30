package com.example.proyectoAquachile.Security;

import com.example.proyectoAquachile.Model.Usuario;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    private static final String SECRET_32_BYTES = "ClaveSecretaSuperSeguraAquaChile2026!!";

    @Mock
    private UsuarioRepository usuarioRepository;

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET_32_BYTES, "aquachile-api", 20L, false, usuarioRepository);
    }

    @Test
    void constructor_secretoMenor32Bytes_lanzaExcepcion() {
        assertThrows(IllegalStateException.class, () ->
                new JwtService("secreto-corto", "aquachile-api", 20L, false, usuarioRepository));
    }

    @Test
    void generarYDecodificarToken_validoYRevocadoPorVersion() {
        Usuario usuario = new Usuario();
        usuario.setUsername("analista.demo");
        usuario.setRol("ANALISTA");
        usuario.setActivo(true);
        usuario.setTokenVersion(1L);

        when(usuarioRepository.findByUsername("analista.demo")).thenReturn(Optional.of(usuario));

        String token = jwtService.generarToken(usuario);
        assertNotNull(token);

        Jwt jwt = jwtService.getJwtDecoder().decode(token);
        assertEquals("analista.demo", jwt.getSubject());
        assertEquals(1L, ((Number) jwt.getClaim("tokenVersion")).longValue());

        // Verificar conversión de authorities (ROLE_ANALISTA)
        Authentication auth = jwtService.crearJwtAuthenticationConverter().convert(jwt);
        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ANALISTA".equals(a.getAuthority())));

        // Revocar token incrementando tokenVersion en BD
        usuario.incrementarTokenVersion();
        assertThrows(JwtException.class, () -> jwtService.getJwtDecoder().decode(token));
    }

    @Test
    void cookiesYBearerResolver_extraenTokenDesdeCookieHttpOnly() {
        ResponseCookie cookieAcceso = jwtService.crearCookieAcceso("mi.token.jwt");
        assertEquals(JwtService.NOMBRE_COOKIE_ACCESO, cookieAcceso.getName());
        assertTrue(cookieAcceso.isHttpOnly());
        assertEquals("/api", cookieAcceso.getPath());

        ResponseCookie cookieExpirada = jwtService.crearCookieExpirada();
        assertEquals(0, cookieExpirada.getMaxAge().getSeconds());

        var resolver = jwtService.crearCookieBearerTokenResolver();

        MockHttpServletRequest sinCookies = new MockHttpServletRequest();
        assertNull(resolver.resolve(sinCookies));

        MockHttpServletRequest conCookie = new MockHttpServletRequest();
        conCookie.setCookies(new Cookie(JwtService.NOMBRE_COOKIE_ACCESO, "  mi.token.jwt  "));
        assertEquals("mi.token.jwt", resolver.resolve(conCookie));
    }
}