package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Model.Usuario;
import com.example.proyectoAquachile.Repository.SolicitudEvaluacionRepository;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsignacionSolicitudControllerTest {

    @Mock private SolicitudEvaluacionRepository solicitudRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @InjectMocks private AsignacionSolicitudController controller;

    @Test
    void actualizaResponsableYEvaluadorActivo() {
        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setId(12L);
        Usuario evaluador = new Usuario();
        evaluador.setUsername("eval.demo");
        evaluador.setNombreCompleto("Evaluador Demo");
        evaluador.setRol("EVALUADOR");
        evaluador.setActivo(true);

        when(solicitudRepository.findById(12L)).thenReturn(Optional.of(solicitud));
        when(usuarioRepository.findByUsername("eval.demo")).thenReturn(Optional.of(evaluador));
        when(solicitudRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = controller.actualizarAsignacion(12L,
                new AsignacionSolicitudController.AsignacionRequest("eval.demo", "Coordinación de Selección"));

        assertEquals("eval.demo", response.evaluadorAsignado());
        assertEquals("Coordinación de Selección", response.profesionalResponsable());
    }

    @Test
    void rechazaAsignarUnaCuentaQueNoSeaEvaluadorActivo() {
        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        when(solicitudRepository.findById(12L)).thenReturn(Optional.of(solicitud));
        when(usuarioRepository.findByUsername("analista.demo")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> controller.actualizarAsignacion(12L,
                        new AsignacionSolicitudController.AsignacionRequest("analista.demo", "Responsable")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
