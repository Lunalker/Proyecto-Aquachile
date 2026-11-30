package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Dto.AnalisisCvResponseDTO;
import com.example.proyectoAquachile.Dto.ValidacionAnalisisRequestDTO;
import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Model.DocumentoPostulacion;
import com.example.proyectoAquachile.Service.EmailService;
import com.example.proyectoAquachile.Service.GestionAnalisisCvService;
import com.example.proyectoAquachile.Service.PostulacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/postulaciones")
@Tag(name = "4. Postulaciones", description = "Recepción pública de postulaciones con CV y gestión interna por oferta o candidato.")
public class PostulacionController {

    private final PostulacionService postulacionService;
    private final GestionAnalisisCvService gestionAnalisisService;
    private final EmailService emailService;

    public PostulacionController(
            PostulacionService postulacionService,
            GestionAnalisisCvService gestionAnalisisService,
            EmailService emailService) {
        this.postulacionService = postulacionService;
        this.gestionAnalisisService = gestionAnalisisService;
        this.emailService = emailService;
    }

    @Operation(
            summary = "Enviar postulación pública con CV adjunto (Portal Público)",
            description = "Endpoint público transaccional (`multipart/form-data`) que registra al postulante, crea su postulación asociada a una oferta `PUBLICADA` y almacena su CV (PDF, DOC o DOCX, máx. 5 MB) validando su firma binaria real y asignando un contenedor UUID único."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Postulación y CV registrados correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o archivo CV corrupto/no permitido"),
            @ApiResponse(responseCode = "404", description = "La oferta laboral no existe o no está publicada"),
            @ApiResponse(responseCode = "409", description = "El candidato ya postuló previamente a esta misma oferta"),
            @ApiResponse(responseCode = "413", description = "El archivo supera el límite máximo de 5 MB")
    })
    @PostMapping(path = "/publicas", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PostulacionService.PostulacionResumenDTO> crearPostulacionPublica(
            @Parameter(description = "ID de la oferta laboral publicada", example = "1", required = true)
            @RequestParam("ofertaId") Long ofertaId,
            @Parameter(description = "Nombre completo del postulante", example = "Sofía Valenzuela Soto", required = true)
            @RequestParam("nombre") String nombre,
            @Parameter(description = "Correo electrónico del postulante", example = "sofia.valenzuela@ejemplo.cl", required = true)
            @RequestParam("correo") String correo,
            @Parameter(description = "Teléfono de contacto", example = "+56912345678", required = true)
            @RequestParam("telefono") String telefono,
            @Parameter(description = "Ciudad o comuna de residencia (opcional)", example = "Puerto Montt")
            @RequestParam(value = "ubicacion", required = false) String ubicacion,
            @Parameter(description = "Área o unidad de interés (opcional)", example = "Operaciones")
            @RequestParam(value = "unidad", required = false) String unidad,
            @Parameter(description = "Fecha de entrevista agendada (opcional)", example = "2026-12-01")
            @RequestParam(value = "fechaCita", required = false) String fechaCita,
            @Parameter(description = "Hora de inicio del bloque de entrevista (opcional)", example = "10:00")
            @RequestParam(value = "horaCita", required = false) String horaCita,
            @Parameter(
                    description = "Archivo Currículum Vitae en formato PDF, DOC o DOCX (máximo 5 MB)",
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                            schema = @Schema(type = "string", format = "binary"))
            )
            @RequestPart("archivo") MultipartFile archivo) {

        PostulacionService.DatosPostulantePublico datos = new PostulacionService.DatosPostulantePublico(
                ofertaId, nombre, correo, telefono, ubicacion, unidad, fechaCita, horaCita
        );
        PostulacionService.PostulacionResumenDTO creada = postulacionService.registrarPostulacionPublica(datos, archivo);

        // Notificar por correo al postulante externo que su registro fue exitoso
        Candidato candidatoNotificar = new Candidato();
        candidatoNotificar.setId(creada.candidatoId());
        candidatoNotificar.setNombre(creada.candidatoNombre() != null ? creada.candidatoNombre() : nombre);
        candidatoNotificar.setCorreo(creada.candidatoCorreo() != null ? creada.candidatoCorreo() : correo);
        candidatoNotificar.setCargoPostula(creada.ofertaCargo());
        emailService.notificarRegistroCandidato(candidatoNotificar, creada.ofertaCargo(), true);

        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @Operation(
            summary = "Listar todas las postulaciones registradas",
            description = "Retorna el listado general de postulaciones con información del candidato, oferta y contenedor de CV.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de postulaciones"),
            @ApiResponse(responseCode = "401", description = "No autenticado")
    })
    @GetMapping
    public List<PostulacionService.PostulacionResumenDTO> listarTodas() {
        return postulacionService.listarTodas();
    }

    @Operation(
            summary = "Listar postulaciones de un candidato específico",
            description = "Obtiene todas las postulaciones realizadas por un candidato determinado.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Postulaciones del candidato"),
            @ApiResponse(responseCode = "401", description = "No autenticado")
    })
    @GetMapping("/candidato/{candidatoId}")
    public List<PostulacionService.PostulacionResumenDTO> listarPorCandidato(
            @Parameter(description = "ID del candidato", example = "1") @PathVariable Long candidatoId) {
        return postulacionService.listarPorCandidato(candidatoId);
    }

    @Operation(
            summary = "Obtener resumen de una postulación por ID",
            description = "Consulta el detalle de una postulación específica y los metadatos básicos de su documento.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle de la postulación"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "404", description = "Postulación no encontrada")
    })
    @GetMapping("/{id}")
    public PostulacionService.PostulacionResumenDTO obtenerPorId(
            @Parameter(description = "ID de la postulación", example = "1") @PathVariable Long id) {
        return postulacionService.obtenerResumen(id);
    }

    @Tag(name = "5. Documentos y CV")
    @Operation(
            summary = "Obtener metadatos del CV asociado a una postulación",
            description = "Retorna nombre original, tipo MIME, tamaño en bytes, hash SHA-256 y UUID del contenedor aislado del CV.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Metadatos del CV"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "404", description = "Postulación o CV no encontrado")
    })
    @GetMapping("/{id}/cv")
    public PostulacionService.DocumentoPostulacionMetaDTO obtenerMetadatosCv(
            @Parameter(description = "ID de la postulación", example = "1") @PathVariable Long id) {
        return postulacionService.obtenerMetadatosCv(id);
    }

    @Tag(name = "5. Documentos y CV")
    @Operation(
            summary = "Descargar archivo binario del CV de una postulación",
            description = "Descarga el archivo original del CV (PDF, DOC o DOCX) con cabeceras de seguridad `Content-Disposition: attachment` y `X-Content-Type-Options: nosniff`.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Archivo binario del CV",
                    content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE)),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "404", description = "CV no encontrado")
    })
    @GetMapping("/{id}/cv/descargar")
    public ResponseEntity<byte[]> descargarCv(
            @Parameter(description = "ID de la postulación", example = "1") @PathVariable Long id) {
        DocumentoPostulacion documento = postulacionService.obtenerDocumentoBinario(id);
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(documento.getNombreOriginal(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0")
                .contentType(MediaType.parseMediaType(documento.getTipoMime()))
                .contentLength(documento.getTamanoBytes())
                .body(documento.getContenido());
    }

    // --- Integración IA vinculada específicamente a postulacionId ---

    @Tag(name = "8. Análisis de CV mediante IA")
    @Operation(
            summary = "Consultar resultado de análisis IA de una postulación",
            description = "Obtiene el análisis de CV asociado a la postulación. Si el usuario tiene rol `EVALUADOR`, solo retorna análisis previamente validados por un analista.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Análisis encontrado"),
            @ApiResponse(responseCode = "204", description = "Aún no existe análisis disponible para esta postulación"),
            @ApiResponse(responseCode = "401", description = "No autenticado")
    })
    @GetMapping("/{id}/analisis")
    public ResponseEntity<AnalisisCvResponseDTO> obtenerAnalisisPostulacion(
            @Parameter(description = "ID de la postulación", example = "1") @PathVariable Long id,
            Authentication auth) {
        boolean esAnalista = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ANALISTA".equals(a.getAuthority()));
        return gestionAnalisisService.obtenerAnalisisActivoPorPostulacion(id, !esAnalista)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @Tag(name = "8. Análisis de CV mediante IA")
    @Operation(
            summary = "Ejecutar análisis automático de CV mediante IA (Solo ANALISTA)",
            description = "Extrae texto del PDF, anonimiza datos personales (PII), evalúa cumplimiento contra los requisitos del cargo y almacena el resultado preliminar para revisión humana.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Análisis generado o recuperado correctamente"),
            @ApiResponse(responseCode = "400", description = "Documento no compatible para extracción de texto"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Postulación no encontrada")
    })
    @PostMapping("/{id}/analizar-ia")
    public ResponseEntity<AnalisisCvResponseDTO> analizarCvDePostulacion(
            @Parameter(description = "ID de la postulación", example = "1") @PathVariable Long id,
            @Parameter(description = "Forzar regeneración aunque exista análisis previo", example = "false")
            @RequestParam(name = "forzar", defaultValue = "false") boolean forzar) {
        return ResponseEntity.ok(gestionAnalisisService.generarORecuperarAnalisisPorPostulacion(id, forzar));
    }

    @Tag(name = "8. Análisis de CV mediante IA")
    @Operation(
            summary = "Guardar revisión o validar análisis de CV (Solo ANALISTA)",
            description = "Registra la validación humana del analista sobre el puntaje, observaciones y decisión final del análisis generado por IA.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Revisión humana guardada"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Postulación o análisis no encontrado")
    })
    @PutMapping("/{id}/validar")
    public ResponseEntity<AnalisisCvResponseDTO> validarAnalisisPostulacion(
            @Parameter(description = "ID de la postulación", example = "1") @PathVariable Long id,
            @RequestBody ValidacionAnalisisRequestDTO request,
            Authentication auth) {
        String usuario = auth != null ? auth.getName() : "analista";
        return ResponseEntity.ok(gestionAnalisisService.guardarRevisionOValidarPorPostulacion(id, request, usuario));
    }
}