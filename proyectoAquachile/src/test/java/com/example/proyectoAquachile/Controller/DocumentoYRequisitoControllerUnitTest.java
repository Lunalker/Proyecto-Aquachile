package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Controller.RequisitoCargoController.CrearRequisitoRequest;
import com.example.proyectoAquachile.Controller.RequisitoCargoController.PlantillaCargoRequest;
import com.example.proyectoAquachile.Dto.AnalisisCvDTO;
import com.example.proyectoAquachile.Dto.AnalisisCvDTO.*;
import com.example.proyectoAquachile.Dto.AnalisisCvResponseDTO;
import com.example.proyectoAquachile.Dto.PreguntasApoyoDTO;
import com.example.proyectoAquachile.Dto.ValidacionAnalisisRequestDTO;
import com.example.proyectoAquachile.Model.*;
import com.example.proyectoAquachile.Repository.*;
import com.example.proyectoAquachile.Service.AnonimizadorCvUtil;
import com.example.proyectoAquachile.Service.CvAnalisisService;
import com.example.proyectoAquachile.Service.FichaPdfService;
import com.example.proyectoAquachile.Service.GestionAnalisisCvService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentoYRequisitoControllerUnitTest {

    @Mock private RequisitoCargoRepository requisitoRepo;
    @Mock private DocumentoCandidatoRepository docCandidatoRepo;
    @Mock private CandidatoRepository candidatoRepo;
    @Mock private GestionAnalisisCvService gestionAnalisisMock;
    @Mock private FichaPdfService fichaPdfMock;

    // Dependencias reales de GestionAnalisisCvService para cubrir ramas extra
    @Mock private AnalisisCvRepository analisisRepo;
    @Mock private SolicitudEvaluacionRepository solicitudRepo;
    @Mock private PostulacionRepository postulacionRepo;
    @Mock private DocumentoPostulacionRepository docPostulacionRepo;
    @Mock private CvAnalisisService cvAnalisisService;

    private RequisitoCargoController requisitoController;
    private DocumentoCandidatoController documentoController;

    @BeforeEach
    void setUp() {
        requisitoController = new RequisitoCargoController(requisitoRepo);
        documentoController = new DocumentoCandidatoController(
                docCandidatoRepo, candidatoRepo, gestionAnalisisMock, fichaPdfMock);
    }

    @Test
    void requisitoCargoController_cubreListarCrearPlantillaYDesactivar() {
        var auth = new UsernamePasswordAuthenticationToken("analista1", "N/A");

        // Listar con filtro y sin filtro
        when(requisitoRepo.findByCargoIgnoreCaseAndActivoTrueOrderByIdAsc("Operador")).thenReturn(List.of());
        when(requisitoRepo.findByActivoTrueOrderByCargoAscIdAsc()).thenReturn(List.of());
        assertTrue(requisitoController.listar(" Operador ").isEmpty());
        assertTrue(requisitoController.listar(null).isEmpty());
        assertTrue(requisitoController.listar("   ").isEmpty());

        // Crear válido con categoría desconocida -> normaliza a EXPERIENCIA
        when(requisitoRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        RequisitoCargo creado = requisitoController.crear(
                new CrearRequisitoRequest("Jefe Planta", "Procesos", "OTRA", "Liderazgo", "Desc", 0, false), auth);
        assertEquals("EXPERIENCIA", creado.getCategoria());
        assertNull(creado.getExperienciaMinimaMeses());
        assertFalse(creado.isObligatorio());
        assertEquals("analista1", creado.getCreadoPor());

        // Crear inválido -> 400
        assertThrows(ResponseStatusException.class, () -> requisitoController.crear(null, auth));
        assertThrows(ResponseStatusException.class, () -> requisitoController.crear(
                new CrearRequisitoRequest("", "F", "FORMACION", "Req", "D", 12, true), auth));

        // Plantilla para cargo con palabra "operador" y para cargo genérico
        when(requisitoRepo.findByCargoIgnoreCaseAndActivoTrueOrderByIdAsc("Operador de Sala")).thenReturn(List.of());
        requisitoController.cargarPlantillaBase(new PlantillaCargoRequest("Operador de Sala", "Planta"), auth);

        RequisitoCargo yaExiste = new RequisitoCargo();
        yaExiste.setNombreRequisito("Experiencia laboral previa en funciones equivalentes al cargo");
        when(requisitoRepo.findByCargoIgnoreCaseAndActivoTrueOrderByIdAsc("Analista RRHH"))
                .thenReturn(List.of(yaExiste));
        requisitoController.cargarPlantillaBase(new PlantillaCargoRequest("Analista RRHH", "Personas"), null);

        // Plantilla sin cargo -> 400
        assertThrows(ResponseStatusException.class,
                () -> requisitoController.cargarPlantillaBase(new PlantillaCargoRequest(" ", null), auth));

        // Desactivar existente y no existente -> 404
        RequisitoCargo r = new RequisitoCargo();
        r.setActivo(true);
        when(requisitoRepo.findById(5L)).thenReturn(Optional.of(r));
        requisitoController.desactivar(5L);
        assertFalse(r.isActivo());

        when(requisitoRepo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> requisitoController.desactivar(99L));
    }

    @Test
    void documentoCandidatoController_cubreTodosLosEndpointsYFormatos() throws Exception {
        Candidato c = new Candidato();
        c.setId(1L);
        c.setNombre("Ana Pérez");

        byte[] pdfBytes = "%PDF-1.7\nContenido PDF".getBytes();
        DocumentoCandidato docPdf = new DocumentoCandidato();
        ReflectionTestUtils.setField(docPdf, "id", 10L);
        docPdf.setCandidato(c);
        docPdf.setNombreArchivo("cv_ana.pdf");
        docPdf.setTipoContenido("application/pdf");
        docPdf.setTamanoBytes(pdfBytes.length);
        docPdf.setContenido(pdfBytes);
        docPdf.setFechaCarga(LocalDateTime.now());

        when(docCandidatoRepo.findByCandidato_Id(1L)).thenReturn(Optional.of(docPdf));

        // Consultar y descargar PDF
        var infoPdf = documentoController.consultar(1L);
        assertTrue(infoPdf.analizableIa());
        assertNull(infoPdf.motivoNoAnalizable());

        var descarga = documentoController.descargar(1L);
        assertEquals(HttpStatus.OK, descarga.getStatusCode());

        // Descargar Ficha PDF
        when(fichaPdfMock.generarYGuardarFichaPdf(1L))
                .thenReturn(new FichaPdfService.FichaPdfGenerada("Ficha_1.pdf", pdfBytes));
        assertEquals(HttpStatus.OK, documentoController.descargarFichaPdf(1L).getStatusCode());

        // Adjuntar PDF, DOCX y DOC auténticos
        when(candidatoRepo.findById(1L)).thenReturn(Optional.of(c));
        when(docCandidatoRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var subidoPdf = documentoController.adjuntar(1L,
                new MockMultipartFile("archivo", "nuevo.pdf", "application/pdf", pdfBytes));
        assertEquals("application/pdf", subidoPdf.tipoContenido());

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("word/document.xml"));
            zos.write("<w:document/>".getBytes());
            zos.closeEntry();
        }
        var subidoDocx = documentoController.adjuntar(1L,
                new MockMultipartFile("archivo", "cv.docx", "application/octet-stream", baos.toByteArray()));
        assertFalse(subidoDocx.analizableIa());
        assertNotNull(subidoDocx.motivoNoAnalizable());

        byte[] docMagic = new byte[]{(byte) 0xd0, (byte) 0xcf, 0x11, (byte) 0xe0, (byte) 0xa1, (byte) 0xb1, 0x1a, (byte) 0xe1, 0x00};
        var subidoDoc = documentoController.adjuntar(1L,
                new MockMultipartFile("archivo", "cv.doc", "application/msword", docMagic));
        assertEquals("application/msword", subidoDoc.tipoContenido());

        // Rechazos de archivos inválidos
        assertThrows(ResponseStatusException.class, () -> documentoController.adjuntar(1L,
                new MockMultipartFile("archivo", "vacio.pdf", "application/pdf", new byte[0])));
        assertThrows(ResponseStatusException.class, () -> documentoController.adjuntar(1L,
                new MockMultipartFile("archivo", "sinext", "application/pdf", pdfBytes)));
        assertThrows(ResponseStatusException.class, () -> documentoController.adjuntar(1L,
                new MockMultipartFile("archivo", "falso.pdf", "application/pdf", "NO_PDF_MAGIC".getBytes())));

        // Endpoints IA: obtenerAnalisis (EVALUADOR vs ANALISTA), analizar, validar, solicitud, preguntas
        var authEval = new UsernamePasswordAuthenticationToken("eval1", "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR")));
        var authAnalista = new UsernamePasswordAuthenticationToken("ana1", "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_ANALISTA")));

        when(gestionAnalisisMock.obtenerAnalisisActivo(1L, true)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NO_CONTENT, documentoController.obtenerAnalisis(1L, authEval).getStatusCode());

        AnalisisCvResponseDTO respDto = mock(AnalisisCvResponseDTO.class);
        when(gestionAnalisisMock.obtenerAnalisisActivo(1L, false)).thenReturn(Optional.of(respDto));
        assertEquals(HttpStatus.OK, documentoController.obtenerAnalisis(1L, authAnalista).getStatusCode());

        when(gestionAnalisisMock.generarORecuperarAnalisis(1L, true)).thenReturn(respDto);
        assertEquals(HttpStatus.OK, documentoController.analizarDocumentoConIa(1L, true).getStatusCode());

        when(gestionAnalisisMock.guardarRevisionOValidar(eq(1L), any(), eq("ana1"))).thenReturn(respDto);
        assertEquals(HttpStatus.OK, documentoController.revisarOValidarAnalisis(
                1L, mock(ValidacionAnalisisRequestDTO.class), authAnalista).getStatusCode());

        when(gestionAnalisisMock.obtenerAnalisisValidadoPorSolicitud(7L)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NO_CONTENT, documentoController.obtenerAnalisisValidadoParaEvaluador(7L).getStatusCode());

        when(gestionAnalisisMock.generarPreguntasApoyoParaSolicitud(7L)).thenReturn(mock(PreguntasApoyoDTO.class));
        assertEquals(HttpStatus.OK, documentoController.generarPreguntasApoyo(7L).getStatusCode());

        // Eliminar CV
        documentoController.eliminar(1L);
        verify(docCandidatoRepo).delete(docPdf);
    }

    @Test
    void gestionAnalisis_ramasAmbiguedadConflictosYSanitizacion() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        GestionAnalisisCvService service = new GestionAnalisisCvService(
                docCandidatoRepo, analisisRepo, requisitoRepo, solicitudRepo,
                cvAnalisisService, mapper, postulacionRepo, docPostulacionRepo);

        Candidato c = new Candidato();
        c.setId(5L);
        c.setNombre("Luis Díaz");
        c.setCargoPostula("Buzo");

        OfertaLaboral of1 = new OfertaLaboral();
        ReflectionTestUtils.setField(of1, "id", 1L);
        of1.setCargo("Buzo");
        of1.setCategoria("Mar");

        Postulacion p1 = new Postulacion();
        ReflectionTestUtils.setField(p1, "id", 11L);
        p1.setCandidato(c);
        p1.setOfertaLaboral(of1);

        Postulacion p2 = new Postulacion();
        ReflectionTestUtils.setField(p2, "id", 12L);
        p2.setCandidato(c);
        p2.setOfertaLaboral(of1);

        // Solicitud sin postulacionId y candidato con 2 postulaciones al mismo cargo -> 409 CONFLICT
        SolicitudEvaluacion solAmbigua = new SolicitudEvaluacion();
        solAmbigua.setId(80L);
        solAmbigua.setCandidato(c);
        solAmbigua.setCargo("Buzo");

        when(solicitudRepo.findById(80L)).thenReturn(Optional.of(solAmbigua));
        when(postulacionRepo.findByCandidato_IdOrderByFechaPostulacionDesc(5L)).thenReturn(List.of(p1, p2));
        assertThrows(ResponseStatusException.class, () -> service.obtenerAnalisisValidadoPorSolicitud(80L));

        // Solicitud con 1 sola coincidencia por cargo -> resuelve correctamente
        byte[] pdf = "%PDF-1.7\nBuzo".getBytes();
        String hash = AnonimizadorCvUtil.calcularSha256(pdf);
        DocumentoPostulacion docP1 = new DocumentoPostulacion();
        ReflectionTestUtils.setField(docP1, "id", 31L);
        docP1.setPostulacion(p1);
        docP1.setHashSha256(hash);

        EvidenciaDTO evNoVer = new EvidenciaDTO(1, "Texto", "EXP", "NO_VERIFICADA");
        AnalisisCvDTO dtoBase = new AnalisisCvDTO(
                "Luis Díaz", "Buzo", "Resumen",
                List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(new RequisitoMatrizItemDTO(9L, "Licencia", true, "ENCONTRADO", "Obs", evNoVer, "PENDIENTE")),
                List.of()
        );
        AnalisisCv analisisVal = new AnalisisCv();
        ReflectionTestUtils.setField(analisisVal, "id", 500L);
        analisisVal.setPostulacionId(11L);
        analisisVal.setCandidatoId(5L);
        analisisVal.setDocumentoPostulacion(docP1);
        analisisVal.setHashDocumento(hash);
        analisisVal.setEstadoAnalisis(AnalisisCv.ANALISIS_GENERADO);
        analisisVal.setEstadoRevision(AnalisisCv.REVISION_VALIDADO);
        analisisVal.setResultadoIaJson(mapper.writeValueAsString(dtoBase));

        when(postulacionRepo.findByCandidato_IdOrderByFechaPostulacionDesc(5L)).thenReturn(List.of(p1));
        when(docPostulacionRepo.findByPostulacion_Id(11L)).thenReturn(Optional.of(docP1));
        when(analisisRepo.findFirstByPostulacionIdAndEstadoAnalisisOrderByFechaGeneracionDesc(11L, AnalisisCv.ANALISIS_GENERADO))
                .thenReturn(Optional.of(analisisVal));

        assertTrue(service.obtenerAnalisisValidadoPorSolicitud(80L).isPresent());

        // Intentar validar con requisitoId inexistente en matriz oficial -> 400 BAD_REQUEST
        when(postulacionRepo.findById(11L)).thenReturn(Optional.of(p1));
        AnalisisCvDTO dtoInyectado = new AnalisisCvDTO(
                "Luis Díaz", "Buzo", "Resumen",
                List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(new RequisitoMatrizItemDTO(9999L, "Falso", true, "ENCONTRADO", "Obs", evNoVer, "VALIDADO")),
                List.of()
        );
        assertThrows(ResponseStatusException.class, () -> service.guardarRevisionOValidarPorPostulacion(
                11L, new ValidacionAnalisisRequestDTO(dtoInyectado, "Obs", true), "analista1"));
    }
}