package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Dto.AnalisisCvResponseDTO;
import com.example.proyectoAquachile.Dto.PreguntasApoyoDTO;
import com.example.proyectoAquachile.Dto.ValidacionAnalisisRequestDTO;
import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Model.DocumentoCandidato;
import com.example.proyectoAquachile.Model.Postulacion;
import com.example.proyectoAquachile.Repository.CandidatoRepository;
import com.example.proyectoAquachile.Repository.DocumentoCandidatoRepository;
import com.example.proyectoAquachile.Service.FichaPdfService;
import com.example.proyectoAquachile.Service.GestionAnalisisCvService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Gestión de documentos de postulantes y flujo asistido por IA con revisión humana.
 * El análisis de IA no mantiene transacciones abiertas durante llamadas externas y
 * invalida automáticamente versiones previas al reemplazar o eliminar el CV.
 */
@RestController
@RequestMapping("/api/documentos")
@Tag(name = "5. Documentos y CV", description = "Carga, consulta, descarga y eliminación de currículums asociados a candidatos.")
public class DocumentoCandidatoController {

    private static final Logger log = LoggerFactory.getLogger(DocumentoCandidatoController.class);
    private static final long MAX_BYTES = 5L * 1024L * 1024L;
    private static final Path DIRECTORIO_BASE_STORAGE = Paths.get("storage-cv").toAbsolutePath().normalize();

    private final DocumentoCandidatoRepository documentos;
    private final CandidatoRepository candidatos;
    private final GestionAnalisisCvService gestionAnalisisService;
    private final FichaPdfService fichaPdfService;

    public DocumentoCandidatoController(
            DocumentoCandidatoRepository documentos,
            CandidatoRepository candidatos,
            GestionAnalisisCvService gestionAnalisisService,
            FichaPdfService fichaPdfService) {
        this.documentos = documentos;
        this.candidatos = candidatos;
        this.gestionAnalisisService = gestionAnalisisService;
        this.fichaPdfService = fichaPdfService;
    }

    @Schema(name = "DocumentoInfo", description = "Metadatos del currículum adjunto a un candidato y su compatibilidad con el motor de análisis IA.")
    public record DocumentoInfo(
            @Schema(description = "ID interno del documento.", example = "4")
            Long id,
            @Schema(description = "ID del candidato propietario.", example = "1")
            Long candidatoId,
            @Schema(description = "Nombre seguro del archivo cargado.", example = "CV_Matias_Paredes.pdf")
            String nombreArchivo,
            @Schema(description = "Tipo MIME validado mediante firma binaria.", example = "application/pdf")
            String tipoContenido,
            @Schema(description = "Tamaño del archivo en bytes.", example = "248910")
            long tamanoBytes,
            @Schema(description = "Fecha y hora de carga.", example = "2026-11-29T10:05:00")
            LocalDateTime fechaCarga,
            @Schema(description = "Indica si el documento es un PDF apto para extracción y análisis con IA.", example = "true")
            boolean analizableIa,
            @Schema(description = "Explicación cuando el archivo no es analizable por IA (por ejemplo DOC/DOCX).", nullable = true)
            String motivoNoAnalizable
    ) {}

    private DocumentoInfo aInfo(DocumentoCandidato doc) {
        boolean esPdf = "application/pdf".equalsIgnoreCase(doc.getTipoContenido());
        String motivo = esPdf ? null
                : "El análisis con IA admite únicamente documentos PDF auténticos. Los archivos Word (DOC/DOCX) deben revisarse manualmente o subirse en PDF.";
        return new DocumentoInfo(
                doc.getId(),
                doc.getCandidato().getId(),
                doc.getNombreArchivo(),
                doc.getTipoContenido(),
                doc.getTamanoBytes(),
                doc.getFechaCarga(),
                esPdf,
                motivo
        );
    }

    private DocumentoCandidato obtener(Long candidatoId) {
        return documentos.findByCandidato_Id(candidatoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay CV adjunto a este candidato"));
    }

    @Operation(
            summary = "Consultar metadatos del CV de un candidato",
            description = "Obtiene el nombre, tipo MIME, tamaño, fecha de carga e indicador de compatibilidad con IA del CV asociado al candidato.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Metadatos del CV encontrados"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "404", description = "El candidato no tiene CV adjunto")
    })
    @GetMapping("/candidatos/{candidatoId}")
    @Transactional(readOnly = true)
    public DocumentoInfo consultar(
            @Parameter(description = "ID del candidato", example = "1") @PathVariable Long candidatoId) {
        return aInfo(obtener(candidatoId));
    }

    @Operation(
            summary = "Descargar CV binario de un candidato",
            description = "Descarga el archivo original (PDF, DOC o DOCX) con cabeceras `Content-Disposition: attachment` y `X-Content-Type-Options: nosniff`.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Archivo binario del CV",
                    content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE)),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "404", description = "No existe CV adjunto para el candidato")
    })
    @GetMapping("/candidatos/{candidatoId}/descargar")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> descargar(
            @Parameter(description = "ID del candidato", example = "1") @PathVariable Long candidatoId) {
        DocumentoCandidato documento = obtener(candidatoId);
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(documento.getNombreArchivo(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(documento.getTipoContenido()))
                .contentLength(documento.getTamanoBytes())
                .body(documento.getContenido());
    }


    @Operation(
            summary = "Generar, guardar y descargar Ficha PDF integral del candidato",
            description = "Genera un PDF con los datos del candidato, solicitud, evaluación psicolaboral e informe de IA, lo almacena en su carpeta privada en storage-cv y lo descarga.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @GetMapping("/candidatos/{candidatoId}/ficha-pdf")
    public ResponseEntity<byte[]> descargarFichaPdf(
            @Parameter(description = "ID del candidato", example = "1") @PathVariable Long candidatoId) {
        FichaPdfService.FichaPdfGenerada ficha = fichaPdfService.generarYGuardarFichaPdf(candidatoId);
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(ficha.nombreArchivo(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(ficha.contenido().length)
                .body(ficha.contenido());
    }

    @Operation(
            summary = "Adjuntar o reemplazar CV de un candidato (Solo ANALISTA)",
            description = "Carga un archivo PDF, DOC o DOCX (máx. 5 MB) verificando su firma binaria real (magic bytes). Si ya existía un CV o análisis IA previo, lo invalida automáticamente.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "CV almacenado correctamente"),
            @ApiResponse(responseCode = "400", description = "Archivo vacío, mayor a 5 MB o con firma binaria inválida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Candidato inexistente")
    })
    @PostMapping(path = "/candidatos/{candidatoId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public DocumentoInfo adjuntar(
            @Parameter(description = "ID del candidato", example = "1") @PathVariable Long candidatoId,
            @Parameter(
                    description = "Archivo CV en formato PDF, DOC o DOCX (máximo 5 MB)",
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                            schema = @Schema(type = "string", format = "binary"))
            )
            @RequestParam("archivo") MultipartFile archivo)
            throws IOException {
        Candidato candidato = candidatos.findById(candidatoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidato inexistente"));
        if (archivo.isEmpty() || archivo.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El CV debe ocupar entre 1 byte y 5 MB");
        }
        String nombre = nombreSeguro(archivo.getOriginalFilename());
        String extension = nombre.substring(nombre.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        byte[] contenido = archivo.getBytes();
        String tipo = detectarTipo(extension, contenido);

        // Invalida cualquier análisis previo antes de reemplazar el archivo
        gestionAnalisisService.invalidarAnalisisPrevios(candidatoId);

        DocumentoCandidato documento = documentos.findByCandidato_Id(candidatoId)
                .orElseGet(DocumentoCandidato::new);
        documento.setCandidato(candidato);
        documento.setNombreArchivo(nombre);
        documento.setTipoContenido(tipo);
        documento.setTamanoBytes(contenido.length);
        documento.setContenido(contenido);
        documento.setFechaCarga(LocalDateTime.now());
        documento.setAnalisisIa(null);

        DocumentoCandidato guardado = documentos.save(documento);
        persistirCvEnCarpetaPrivada(candidato.getNombre(), nombre, contenido);
        return aInfo(guardado);
    }

    private void persistirCvEnCarpetaPrivada(String nombreCandidato, String nombreArchivo, byte[] contenido) {
        try {
            Files.createDirectories(DIRECTORIO_BASE_STORAGE);
            String ejemploConUuid = Postulacion.generarNombreContenedorSeguro(nombreCandidato, UUID.randomUUID().toString());
            String prefijoNombre = ejemploConUuid.substring(0, ejemploConUuid.lastIndexOf('_') + 1);

            Path carpetaDestino = null;
            try (Stream<Path> carpetas = Files.list(DIRECTORIO_BASE_STORAGE)) {
                Optional<Path> existente = carpetas
                        .filter(Files::isDirectory)
                        .filter(p -> p.getFileName().toString().startsWith(prefijoNombre))
                        .findFirst();
                if (existente.isPresent()) {
                    carpetaDestino = existente.get().normalize();
                }
            }

            if (carpetaDestino == null) {
                carpetaDestino = DIRECTORIO_BASE_STORAGE.resolve(ejemploConUuid).normalize();
                Files.createDirectories(carpetaDestino);
            }

            if (!carpetaDestino.startsWith(DIRECTORIO_BASE_STORAGE)) {
                throw new SecurityException("Ruta de contenedor fuera del directorio privado permitido.");
            }

            Path archivoDestino = carpetaDestino.resolve(nombreArchivo).normalize();
            if (!archivoDestino.startsWith(carpetaDestino)) {
                throw new SecurityException("Nombre de archivo inválido fuera de su carpeta asignada.");
            }

            Files.write(archivoDestino, contenido, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("[STORAGE-CV] CV interno almacenado en carpeta privada: {}", archivoDestino);
        } catch (IOException ex) {
            log.warn("[STORAGE-CV] No se pudo guardar respaldo físico del CV interno: {}", ex.getMessage());
        }
    }

    @Operation(
            summary = "Eliminar CV de un candidato (Solo ANALISTA)",
            description = "Elimina el currículum almacenado e invalida cualquier análisis IA asociado.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "CV eliminado correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "No hay CV adjunto para eliminar")
    })
    @DeleteMapping("/candidatos/{candidatoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void eliminar(
            @Parameter(description = "ID del candidato", example = "1") @PathVariable Long candidatoId) {
        gestionAnalisisService.invalidarAnalisisPrevios(candidatoId);
        documentos.delete(obtener(candidatoId));
    }

    // --- Endpoints de Análisis Documental con IA y Revisión Humana ---

    @Tag(name = "8. Análisis de CV mediante IA")
    @Operation(
            summary = "Consultar análisis de CV de un candidato",
            description = "Retorna el análisis activo del CV del candidato. Si el solicitante tiene rol `EVALUADOR`, solo devuelve análisis con estado `VALIDADO`.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Análisis disponible"),
            @ApiResponse(responseCode = "204", description = "Sin análisis generado o pendiente de validación humana"),
            @ApiResponse(responseCode = "401", description = "No autenticado")
    })
    @GetMapping("/candidatos/{candidatoId}/analisis")
    public ResponseEntity<AnalisisCvResponseDTO> obtenerAnalisis(
            @Parameter(description = "ID del candidato", example = "1") @PathVariable Long candidatoId,
            Authentication auth) {
        boolean esAnalista = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ANALISTA".equals(a.getAuthority()));
        return gestionAnalisisService.obtenerAnalisisActivo(candidatoId, !esAnalista)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @Tag(name = "8. Análisis de CV mediante IA")
    @Operation(
            summary = "Ejecutar análisis automático de CV mediante IA (Solo ANALISTA)",
            description = "Extrae texto del PDF, anonimiza datos personales (PII), contrasta contra requisitos del cargo y genera evidencias verificables. Si `forzar=false`, reutiliza el análisis vigente para el mismo hash SHA-256.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Análisis generado o recuperado"),
            @ApiResponse(responseCode = "400", description = "Archivo no es PDF o no contiene texto extraíble"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Candidato o CV no encontrado")
    })
    @PostMapping("/candidatos/{candidatoId}/analizar-ia")
    public ResponseEntity<AnalisisCvResponseDTO> analizarDocumentoConIa(
            @Parameter(description = "ID del candidato", example = "1") @PathVariable Long candidatoId,
            @Parameter(description = "Si es true, fuerza una nueva ejecución con IA ignorando caché por hash", example = "false")
            @RequestParam(name = "forzar", defaultValue = "false") boolean forzar) {
        AnalisisCvResponseDTO resultado = gestionAnalisisService.generarORecuperarAnalisis(candidatoId, forzar);
        return ResponseEntity.ok(resultado);
    }

    @Tag(name = "8. Análisis de CV mediante IA")
    @Operation(
            summary = "Guardar revisión o validar análisis de CV (Solo ANALISTA)",
            description = "Permite al analista aprobar, observar o descartar antecedentes extraídos y confirmar la validación humana (`confirmarValidacion=true`) para habilitar su vista al evaluador.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Revisión humana guardada"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Análisis no encontrado")
    })
    @PutMapping("/candidatos/{candidatoId}/validar")
    public ResponseEntity<AnalisisCvResponseDTO> revisarOValidarAnalisis(
            @Parameter(description = "ID del candidato", example = "1") @PathVariable Long candidatoId,
            @RequestBody ValidacionAnalisisRequestDTO request,
            Authentication auth) {
        String usuario = auth != null ? auth.getName() : "analista";
        AnalisisCvResponseDTO actualizado = gestionAnalisisService.guardarRevisionOValidar(
                candidatoId, request, usuario);
        return ResponseEntity.ok(actualizado);
    }

    @Tag(name = "8. Análisis de CV mediante IA")
    @Operation(
            summary = "Consultar análisis validado asociado a una solicitud (EVALUADOR / ANALISTA)",
            description = "Entrega al evaluador el informe de análisis de CV previamente validado por un analista para la solicitud indicada.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Análisis validado disponible"),
            @ApiResponse(responseCode = "204", description = "La solicitud aún no cuenta con un análisis validado"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "404", description = "Solicitud no encontrada")
    })
    @GetMapping("/solicitudes/{solicitudId}/analisis-validado")
    public ResponseEntity<AnalisisCvResponseDTO> obtenerAnalisisValidadoParaEvaluador(
            @Parameter(description = "ID de la solicitud de evaluación", example = "1") @PathVariable Long solicitudId) {
        return gestionAnalisisService.obtenerAnalisisValidadoPorSolicitud(solicitudId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @Tag(name = "8. Análisis de CV mediante IA")
    @Operation(
            summary = "Generar preguntas de apoyo para entrevista (EVALUADOR / ANALISTA)",
            description = "Genera preguntas estructuradas basadas en brechas, datos faltantes o requisitos parcialmente cumplidos del análisis validado de la solicitud.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Preguntas de apoyo generadas"),
            @ApiResponse(responseCode = "400", description = "No existe análisis validado previo para generar preguntas"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Token CSRF inválido o rol sin permisos"),
            @ApiResponse(responseCode = "404", description = "Solicitud no encontrada")
    })
    @PostMapping("/solicitudes/{solicitudId}/preguntas-apoyo")
    public ResponseEntity<PreguntasApoyoDTO> generarPreguntasApoyo(
            @Parameter(description = "ID de la solicitud de evaluación", example = "1") @PathVariable Long solicitudId) {
        return ResponseEntity.ok(gestionAnalisisService.generarPreguntasApoyoParaSolicitud(solicitudId));
    }

    private static String nombreSeguro(String original) {
        if (original == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta el nombre del archivo");
        }
        String normalizado = original.replace('\\', '/');
        String nombre = normalizado.substring(normalizado.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}]", "_").trim();
        if (nombre.isBlank() || nombre.length() > 255 || !nombre.contains(".")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre del archivo inválido");
        }
        return nombre;
    }

    /** Verifica la firma binaria real del archivo: la extensión sola no es suficiente. */
    private static String detectarTipo(String extension, byte[] bytes) {
        if (extension.equals("pdf") && bytes.length >= 5
                && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D'
                && bytes[3] == 'F' && bytes[4] == '-') {
            return "application/pdf";
        }
        if (extension.equals("docx") && esDocx(bytes)) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }
        if (extension.equals("doc") && bytes.length >= 8
                && (bytes[0] & 0xff) == 0xd0 && (bytes[1] & 0xff) == 0xcf
                && (bytes[2] & 0xff) == 0x11 && (bytes[3] & 0xff) == 0xe0
                && (bytes[4] & 0xff) == 0xa1 && (bytes[5] & 0xff) == 0xb1
                && (bytes[6] & 0xff) == 0x1a && (bytes[7] & 0xff) == 0xe1) {
            return "application/msword";
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Formato no válido: se aceptan archivos PDF, DOC o DOCX auténticos");
    }

    private static boolean esDocx(byte[] bytes) {
        if (bytes.length < 4 || bytes[0] != 'P' || bytes[1] != 'K') return false;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entrada;
            int cantidad = 0;
            boolean tieneDocumento = false;
            while ((entrada = zip.getNextEntry()) != null && ++cantidad <= 300) {
                if ("word/document.xml".equals(entrada.getName())) tieneDocumento = true;
                if (tieneDocumento) return true;
            }
        } catch (IOException e) {
            return false;
        }
        return false;
    }
}

