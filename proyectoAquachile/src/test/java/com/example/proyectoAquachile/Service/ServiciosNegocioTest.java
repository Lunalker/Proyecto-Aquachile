package com.example.proyectoAquachile.Service;

import com.example.proyectoAquachile.Dto.OfertaLaboralRequestDTO;
import com.example.proyectoAquachile.Model.*;
import com.example.proyectoAquachile.Repository.*;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiciosNegocioTest {

    @Mock private OfertaLaboralRepository ofertaRepo;
    @Mock private CandidatoRepository candidatoRepo;
    @Mock private PostulacionRepository postulacionRepo;
    @Mock private DocumentoPostulacionRepository docPostulacionRepo;
    @Mock private UsuarioRepository usuarioRepo;
    @Mock private JavaMailSender mailSender;
    @Mock private FichaPdfService fichaPdfService;

    @InjectMocks private OfertaLaboralService ofertaService;
    @InjectMocks private PostulacionService postulacionService;
    @InjectMocks private UsuarioDetailsService usuarioDetailsService;

    @Test
    void ofertaService_crudYPublicacion_flujoCompleto() {
        OfertaLaboralRequestDTO req = new OfertaLaboralRequestDTO();
        req.setCargo("Jefe de Centro");
        req.setCategoria("Operaciones");
        req.setUbicacion("Calbuco");
        req.setModalidad("presencial");
        req.setFechaPublicacion("2026-11-29");
        req.setCupos(2);
        req.setDescripcion("Desc");
        req.setFunciones("Func");
        req.setRequisitos("Req");
        req.setBeneficios("Ben");
        req.setRangoSalarial("$2.000.000");

        when(ofertaRepo.save(any())).thenAnswer(inv -> {
            OfertaLaboral o = inv.getArgument(0);
            o.setId(1L);
            return o;
        });
        when(ofertaRepo.contarPostulacionesPorOferta()).thenReturn(List.of());

        var creada = ofertaService.crear(req);
        assertEquals("Jefe de Centro", creada.getCargo());
        assertEquals("Presencial", creada.getModalidad());

        OfertaLaboral entidad = new OfertaLaboral();
        entidad.setId(1L);
        entidad.setEstadoPublicacion(OfertaLaboral.ESTADO_DESPUBLICADA);
        when(ofertaRepo.findById(1L)).thenReturn(Optional.of(entidad));

        assertEquals(OfertaLaboral.ESTADO_PUBLICADA, ofertaService.publicar(1L).getEstadoPublicacion());
        assertEquals(OfertaLaboral.ESTADO_DESPUBLICADA, ofertaService.despublicar(1L).getEstadoPublicacion());
        assertThrows(OfertaLaboralService.ValidacionOfertaException.class, () -> ofertaService.crear(null));
    }

    @Test
    void postulacionService_registrarPublica_creaPostulacionYDetectaDuplicado() {
        OfertaLaboral oferta = new OfertaLaboral();
        oferta.setId(5L);
        oferta.setCargo("Analista QA");
        oferta.setCategoria("Calidad");
        oferta.setUbicacion("Puerto Montt");
        oferta.setEstadoPublicacion(OfertaLaboral.ESTADO_PUBLICADA);

        when(ofertaRepo.findByIdAndEstadoPublicacion(5L, OfertaLaboral.ESTADO_PUBLICADA)).thenReturn(Optional.of(oferta));
        when(candidatoRepo.findByCorreoIgnoreCase("ana@test.cl")).thenReturn(Optional.empty());
        when(candidatoRepo.save(any())).thenAnswer(inv -> {
            Candidato c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });
        when(postulacionRepo.existsByCandidato_IdAndOfertaLaboral_Id(10L, 5L)).thenReturn(false);
        when(postulacionRepo.saveAndFlush(any())).thenAnswer(inv -> {
            Postulacion p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });

        MockMultipartFile pdf = new MockMultipartFile("archivo", "cv.pdf", "application/pdf", "%PDF-1.5\nDatos".getBytes(StandardCharsets.UTF_8));
        var datos = new PostulacionService.DatosPostulantePublico(5L, "Ana Pérez", "ana@test.cl", "+56912345678", null, null, null, null);

        var res = postulacionService.registrarPostulacionPublica(datos, pdf);
        assertEquals(99L, res.id());
        assertTrue(res.analizableIa());

        when(postulacionRepo.existsByCandidato_IdAndOfertaLaboral_Id(10L, 5L)).thenReturn(true);
        assertThrows(ResponseStatusException.class, () -> postulacionService.registrarPostulacionPublica(datos, pdf));
    }

    @Test
    void usuarioDetailsService_y_emailService_funcionan() {
        Usuario u = new Usuario();
        u.setUsername("analista1");
        u.setPassword("hash");
        u.setRol("ANALISTA");
        u.setActivo(true);
        when(usuarioRepo.findByUsername("analista1")).thenReturn(Optional.of(u));

        UserDetails details = usuarioDetailsService.loadUserByUsername("analista1");
        assertEquals("analista1", details.getUsername());
        assertThrows(UsernameNotFoundException.class, () -> usuarioDetailsService.loadUserByUsername("noexiste"));

        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getDefaultInstance(new Properties())));
        EmailService emailService = new EmailService(mailSender, "noreply@aquachile.cl", fichaPdfService);
        emailService.enviarCodigoVerificacion("user@test.cl", "Ana", "123456");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }
}