package com.example.proyectoAquachile.Service;

import com.example.proyectoAquachile.Dto.AnalisisCvDTO;
import com.example.proyectoAquachile.Dto.AnalisisCvDTO.*;
import com.example.proyectoAquachile.Dto.AnalisisCvResponseDTO;
import com.example.proyectoAquachile.Dto.PreguntasApoyoDTO;
import com.example.proyectoAquachile.Dto.ValidacionAnalisisRequestDTO;
import com.example.proyectoAquachile.Model.*;
import com.example.proyectoAquachile.Repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FichaYGestionAnalisisServiceTest {

    @Mock private CandidatoRepository candidatoRepo;
    @Mock private DocumentoCandidatoRepository docCandidatoRepo;
    @Mock private AnalisisCvRepository analisisRepo;
    @Mock private RequisitoCargoRepository requisitoRepo;
    @Mock private SolicitudEvaluacionRepository solicitudRepo;
    @Mock private EvaluacionRepository evaluacionRepo;
    @Mock private PostulacionRepository postulacionRepo;
    @Mock private DocumentoPostulacionRepository docPostulacionRepo;
    @Mock private CvAnalisisService cvAnalisisService;
    @Mock private GestionAnalisisCvService gestionAnalisisMock;

    private ObjectMapper mapper;
    private GestionAnalisisCvService gestionAnalisisService;
    private FichaPdfService fichaPdfService;

    @BeforeEach
    void setUp() {
        mapper = new ObjectMapper();
        gestionAnalisisService = new GestionAnalisisCvService(
                docCandidatoRepo, analisisRepo, requisitoRepo, solicitudRepo,
                cvAnalisisService, mapper, postulacionRepo, docPostulacionRepo);
        fichaPdfService = new FichaPdfService(
                candidatoRepo, docCandidatoRepo, postulacionRepo, solicitudRepo,
                evaluacionRepo, gestionAnalisisMock);
    }

    private AnalisisCvDTO crearDtoEjemplo() {
        EvidenciaDTO ev = new EvidenciaDTO(1, "Fragmento literal del CV", "FORMACION", "VERIFICADA_TEXTUAL");
        return new AnalisisCvDTO(
                "Camila Soto",
                "Ingeniera en Alimentos",
                "Profesional con experiencia en plantas de proceso.",
                List.of(new FormacionItemDTO("Ingeniería en Alimentos", "UACH", "2018", "TITULADO", ev, "VALIDADO")),
                List.of(new ExperienciaItemDTO("Jefa de Turno", "AquaChile", "2020 - 2025", "5 años", List.of("Gestión"), ev, "VALIDADO")),
                List.of(new HabilidadItemDTO("HACCP", "Control sanitario", ev, "VALIDADO")),
                List.of(new CompetenciaItemDTO("Liderazgo", ev, "VALIDADO")),
                List.of(new CertificacionItemDTO("Auditor Interno", "INN", "Vigente", ev, "VALIDADO")),
                List.of(new RequisitoMatrizItemDTO(1L, "Título afín", true, "ENCONTRADO", "Cumple requisito", ev, "VALIDADO")),
                List.of()
        );
    }

    @Test
    void gestionAnalisis_flujoPostulacionYValidacionYSolicitud() throws Exception {
        Candidato c = new Candidato();
        c.setId(1L);
        c.setNombre("Camila Soto");
        c.setCargoPostula("Jefa de Planta");
        c.setFamiliaCargo("Procesos");

        OfertaLaboral oferta = new OfertaLaboral();
        ReflectionTestUtils.setField(oferta, "id", 10L);
        oferta.setCargo("Jefa de Planta");
        oferta.setCategoria("Procesos");

        Postulacion postulacion = new Postulacion();
        ReflectionTestUtils.setField(postulacion, "id", 20L);
        postulacion.setCandidato(c);
        postulacion.setOfertaLaboral(oferta);

        byte[] pdfBytes = "%PDF-1.7\nContenido".getBytes();
        String hash = AnonimizadorCvUtil.calcularSha256(pdfBytes);

        DocumentoPostulacion docPost = new DocumentoPostulacion();
        ReflectionTestUtils.setField(docPost, "id", 30L);
        docPost.setPostulacion(postulacion);
        docPost.setNombreOriginal("cv_camila.pdf");
        docPost.setTipoMime("application/pdf");
        docPost.setContenido(pdfBytes);
        docPost.setHashSha256(hash);

        AnalisisCvDTO dto = crearDtoEjemplo();
        String jsonDto = mapper.writeValueAsString(dto);

        when(postulacionRepo.findById(20L)).thenReturn(Optional.of(postulacion));
        when(docPostulacionRepo.findByPostulacion_Id(20L)).thenReturn(Optional.of(docPost));
        when(docPostulacionRepo.findById(30L)).thenReturn(Optional.of(docPost));
        when(analisisRepo.findFirstByPostulacionIdAndEstadoAnalisisOrderByFechaGeneracionDesc(20L, AnalisisCv.ANALISIS_GENERADO))
                .thenReturn(Optional.empty());
        when(requisitoRepo.findByCargoIgnoreCaseAndActivoTrueOrderByIdAsc("Jefa de Planta")).thenReturn(List.of());
        when(cvAnalisisService.analizarPdf(any(), any(), any(), any(), any())).thenReturn(dto);
        when(cvAnalisisService.getModeloConfigurado()).thenReturn("gemini-test");
        when(analisisRepo.findByPostulacionIdAndEstadoAnalisis(20L, AnalisisCv.ANALISIS_GENERADO)).thenReturn(List.of());
        when(analisisRepo.save(any())).thenAnswer(inv -> {
            AnalisisCv a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 100L);
            return a;
        });

        AnalisisCvResponseDTO generado = gestionAnalisisService.generarORecuperarAnalisisPorPostulacion(20L, false);
        assertNotNull(generado);
        assertEquals(AnalisisCv.REVISION_PENDIENTE, generado.estadoRevision());

        // Simular análisis ya persistido para revisión y validación humana
        AnalisisCv entidad = new AnalisisCv();
        ReflectionTestUtils.setField(entidad, "id", 100L);
        entidad.setPostulacionId(20L);
        entidad.setDocumentoPostulacion(docPost);
        entidad.setCandidatoId(1L);
        entidad.setHashDocumento(hash);
        entidad.setEstadoAnalisis(AnalisisCv.ANALISIS_GENERADO);
        entidad.setEstadoRevision(AnalisisCv.REVISION_PENDIENTE);
        entidad.setResultadoIaJson(jsonDto);

        when(analisisRepo.findFirstByPostulacionIdAndEstadoAnalisisOrderByFechaGeneracionDesc(20L, AnalisisCv.ANALISIS_GENERADO))
                .thenReturn(Optional.of(entidad));

        AnalisisCvDTO revisado = new AnalisisCvDTO(
                "Camila Soto", "Ingeniera Civil en Alimentos", "Resumen editado",
                dto.formacionAcademica(), dto.experienciasLaborales(), dto.habilidadesTecnicas(),
                dto.competenciasDeclaradas(), dto.certificacionesYLicencias(), dto.matrizRequisitos(), List.of()
        );
        AnalisisCvResponseDTO validado = gestionAnalisisService.guardarRevisionOValidarPorPostulacion(
                20L, new ValidacionAnalisisRequestDTO(revisado, "Verificado OK", true), "analista1");
        assertEquals(AnalisisCv.REVISION_VALIDADO, validado.estadoRevision());
        assertEquals("analista1", validado.usuarioValidador());

        // Resolución por solicitud explícita y generación de preguntas de apoyo
        SolicitudEvaluacion sol = new SolicitudEvaluacion();
        sol.setId(50L);
        sol.setCandidato(c);
        sol.setPostulacionId(20L);
        sol.setCargo("Jefa de Planta");
        when(solicitudRepo.findById(50L)).thenReturn(Optional.of(sol));
        when(analisisRepo.findById(100L)).thenReturn(Optional.of(entidad));

        PreguntasApoyoDTO preguntasMock = mock(PreguntasApoyoDTO.class);
        when(cvAnalisisService.generarPreguntasApoyo(any(), any(), any())).thenReturn(preguntasMock);

        assertTrue(gestionAnalisisService.obtenerAnalisisValidadoPorSolicitud(50L).isPresent());
        assertNotNull(gestionAnalisisService.generarPreguntasApoyoParaSolicitud(50L));
    }

    @Test
    void gestionAnalisis_flujoLegacyCandidatoYExcepciones() throws Exception {
        Candidato c = new Candidato();
        c.setId(2L);
        c.setNombre("Pedro Muñoz");
        c.setCargoPostula("Operador");
        c.setFamiliaCargo("Planta");

        byte[] pdfBytes = "%PDF-1.7\nTexto CV".getBytes();
        String hash = AnonimizadorCvUtil.calcularSha256(pdfBytes);

        DocumentoCandidato doc = new DocumentoCandidato();
        ReflectionTestUtils.setField(doc, "id", 40L);
        doc.setCandidato(c);
        doc.setNombreArchivo("cv.pdf");
        doc.setTipoContenido("application/pdf");
        doc.setContenido(pdfBytes);

        AnalisisCvDTO dto = crearDtoEjemplo();
        String jsonDto = mapper.writeValueAsString(dto);

        when(docCandidatoRepo.findByCandidato_Id(2L)).thenReturn(Optional.of(doc));
        when(docCandidatoRepo.findById(40L)).thenReturn(Optional.of(doc));
        when(analisisRepo.findFirstByCandidatoIdAndEstadoAnalisisOrderByFechaGeneracionDesc(2L, AnalisisCv.ANALISIS_GENERADO))
                .thenReturn(Optional.empty());
        when(requisitoRepo.findByCargoIgnoreCaseAndActivoTrueOrderByIdAsc("Operador")).thenReturn(List.of());
        when(cvAnalisisService.analizarPdf(any(), any(), any(), any(), any())).thenReturn(dto);
        when(cvAnalisisService.getModeloConfigurado()).thenReturn("gemini-test");
        when(analisisRepo.findByCandidatoIdAndEstadoAnalisis(2L, AnalisisCv.ANALISIS_GENERADO)).thenReturn(List.of());
        when(analisisRepo.save(any())).thenAnswer(inv -> {
            AnalisisCv a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 200L);
            return a;
        });

        AnalisisCvResponseDTO resLegacy = gestionAnalisisService.generarORecuperarAnalisis(2L, false);
        assertNotNull(resLegacy);

        AnalisisCv entidadLegacy = new AnalisisCv();
        ReflectionTestUtils.setField(entidadLegacy, "id", 200L);
        entidadLegacy.setCandidatoId(2L);
        entidadLegacy.setHashDocumento(hash);
        entidadLegacy.setEstadoAnalisis(AnalisisCv.ANALISIS_GENERADO);
        entidadLegacy.setResultadoIaJson(jsonDto);

        when(analisisRepo.findFirstByCandidatoIdAndEstadoAnalisisOrderByFechaGeneracionDesc(2L, AnalisisCv.ANALISIS_GENERADO))
                .thenReturn(Optional.of(entidadLegacy));

        AnalisisCvResponseDTO revGuardada = gestionAnalisisService.guardarRevisionOValidar(
                2L, new ValidacionAnalisisRequestDTO(dto, "En revisión", false), "analista1");
        assertEquals(AnalisisCv.REVISION_EN_CURSO, revGuardada.estadoRevision());

        // Validar rechazo por request nulo
        assertThrows(ResponseStatusException.class,
                () -> gestionAnalisisService.guardarRevisionOValidar(2L, null, "analista1"));
    }

    @Test
    void fichaPdfService_generaYGuardaPdfConEvaluacionYAnalisis() {
        Candidato c = new Candidato();
        c.setId(1L);
        c.setNombre("Camila Soto");
        c.setCorreo("camila@test.cl");
        c.setTelefono("+56911112222");
        c.setCargoPostula("Jefa de Planta");
        c.setFamiliaCargo("Procesos");
        c.setUbicacion("Puerto Montt");
        c.setUnidad("Planta");
        c.setOrigen("PORTAL_PUBLICO");
        c.setFechaCita("2026-11-30");

        SolicitudEvaluacion sol = new SolicitudEvaluacion();
        sol.setId(50L);
        sol.setCandidato(c);
        sol.setCargo("Jefa de Planta");
        sol.setEstado("COMPLETADA");
        sol.setProfesionalResponsable("Psicóloga Ana");
        sol.setObservaciones("Observación de prueba");

        Evaluacion ev = new Evaluacion();
        ev.setSolicitud(sol);
        ev.setEstadoEvaluacion("APROBADO");
        ev.setFechaEvaluacion(LocalDate.now());
        ev.setResultado("Recomendada para el cargo");

        AnalisisCvDTO dto = crearDtoEjemplo();
        AnalisisCvResponseDTO analisisResp = new AnalisisCvResponseDTO(
                100L, 20L, 1L, "Camila Soto", "Jefa de Planta", "Procesos",
                "cv.pdf", "hash", "gemini", LocalDateTime.now(),
                "GENERADO", "VALIDADO", "analista1", LocalDateTime.now(),
                "Notas del analista", dto, dto, null
        );

        when(candidatoRepo.findById(1L)).thenReturn(Optional.of(c));
        when(solicitudRepo.findAll()).thenReturn(List.of(sol));
        when(evaluacionRepo.findAll()).thenReturn(List.of(ev));
        when(postulacionRepo.findAll()).thenReturn(List.of());
        when(gestionAnalisisMock.obtenerAnalisisActivo(1L, false)).thenReturn(Optional.of(analisisResp));

        var pdf = fichaPdfService.generarYGuardarFichaPdf(1L);
        assertTrue(pdf.nombreArchivo().startsWith("Ficha_Candidato_1_"));
        assertTrue(pdf.contenido().length > 500);
        assertEquals("%PDF-", new String(pdf.contenido(), 0, 5));

        when(candidatoRepo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> fichaPdfService.generarYGuardarFichaPdf(99L));
    }


    @Test
    void gestionAnalisis_cubreRamasSecundariasConflictosYSanitizacion() throws Exception {
        // 1. Constructor delegado y verificación de repositorios nulos
        GestionAnalisisCvService delegado = new GestionAnalisisCvService(
                docCandidatoRepo, analisisRepo, requisitoRepo, solicitudRepo, cvAnalisisService, mapper);
        assertThrows(ResponseStatusException.class, () -> delegado.obtenerAnalisisActivoPorPostulacion(1L, false));

        // 2. Resolución de solicitud por flujo legado (postulacionId == null y sin postulaciones)
        Candidato c = new Candidato();
        c.setId(8L);
        c.setNombre("Elena Rojas");
        c.setCargoPostula("Jefa Calidad");
        c.setFamiliaCargo("Calidad");

        byte[] pdfBytes = "%PDF-1.7\nElena".getBytes();
        String hash = AnonimizadorCvUtil.calcularSha256(pdfBytes);

        DocumentoCandidato doc = new DocumentoCandidato();
        ReflectionTestUtils.setField(doc, "id", 88L);
        doc.setCandidato(c);
        doc.setNombreArchivo("elena.pdf");
        doc.setTipoContenido("application/pdf");
        doc.setContenido(pdfBytes);

        AnalisisCvDTO dto = crearDtoEjemplo();
        String jsonDto = mapper.writeValueAsString(dto);

        AnalisisCv analisisVal = new AnalisisCv();
        ReflectionTestUtils.setField(analisisVal, "id", 300L);
        analisisVal.setCandidatoId(8L);
        analisisVal.setHashDocumento(hash);
        analisisVal.setEstadoAnalisis(AnalisisCv.ANALISIS_GENERADO);
        analisisVal.setEstadoRevision(AnalisisCv.REVISION_VALIDADO);
        analisisVal.setResultadoIaJson(jsonDto);

        SolicitudEvaluacion sol = new SolicitudEvaluacion();
        sol.setId(90L);
        sol.setCandidato(c);
        sol.setCargo("Jefa Calidad");

        when(solicitudRepo.findById(90L)).thenReturn(Optional.of(sol));
        when(postulacionRepo.findByCandidato_IdOrderByFechaPostulacionDesc(8L)).thenReturn(List.of());
        when(docCandidatoRepo.findByCandidato_Id(8L)).thenReturn(Optional.of(doc));
        when(analisisRepo.findFirstByCandidatoIdAndEstadoAnalisisOrderByFechaGeneracionDesc(8L, AnalisisCv.ANALISIS_GENERADO))
                .thenReturn(Optional.of(analisisVal));

        assertTrue(gestionAnalisisService.obtenerAnalisisValidadoPorSolicitud(90L).isPresent());
        assertTrue(gestionAnalisisService.obtenerAnalisisActivo(8L, true).isPresent());

        // 3. Invalidar análisis previos legados y conflicto por hash modificado
        when(analisisRepo.findByCandidatoIdAndEstadoAnalisis(8L, AnalisisCv.ANALISIS_GENERADO))
                .thenReturn(List.of(analisisVal));
        gestionAnalisisService.invalidarAnalisisPrevios(8L);
        assertEquals(AnalisisCv.ANALISIS_INVALIDADO, analisisVal.getEstadoAnalisis());

        analisisVal.setEstadoAnalisis(AnalisisCv.ANALISIS_GENERADO);
        analisisVal.setHashDocumento("hash_distinto");
        assertThrows(ResponseStatusException.class, () -> gestionAnalisisService.guardarRevisionOValidar(
                8L, new ValidacionAnalisisRequestDTO(dto, "Obs", true), "analista1"));
    }
}