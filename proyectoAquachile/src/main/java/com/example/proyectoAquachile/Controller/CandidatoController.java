package com.example.proyectoAquachile.Controller;

import com.example.proyectoAquachile.Config.OpenApiConfig;
import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Model.Postulacion;
import com.example.proyectoAquachile.Repository.CandidatoRepository;
import com.example.proyectoAquachile.Service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/candidatos")
@Tag(name = "2. Candidatos", description = "Gestión administrativa de candidatos registrados en el proceso de selección.")
public class CandidatoController {

    private static final Logger log = LoggerFactory.getLogger(CandidatoController.class);
    private static final Path DIRECTORIO_BASE_STORAGE = Paths.get("storage-cv").toAbsolutePath().normalize();

    @Autowired
    private CandidatoRepository candidatoRepository;

    @Autowired
    private EmailService emailService;

    @Operation(
            summary = "Listar todos los candidatos",
            description = "Retorna el listado completo de candidatos registrados en la base de datos. Requiere sesión activa (`ANALISTA` o `EVALUADOR`).",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de candidatos obtenido correctamente"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada o token JWT inválido")
    })
    @GetMapping
    public List<Candidato> obtenerTodos() {
        return candidatoRepository.findAll();
    }

    @Operation(
            summary = "Consultar candidato por ID",
            description = "Obtiene los datos personales y de postulación de un candidato específico.",
            security = @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT)
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Candidato encontrado"),
            @ApiResponse(responseCode = "401", description = "Sesión no iniciada"),
            @ApiResponse(responseCode = "404", description = "Candidato no encontrado")
    })
    @GetMapping("/{id}")
    public Candidato obtenerPorId(
            @Parameter(description = "ID único del candidato", example = "1") @PathVariable Long id) {
        return candidatoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidato no encontrado"));
    }

    @Operation(
            summary = "Registrar nuevo candidato (Solo ANALISTA)",
            description = "Crea un registro de candidato desde el panel administrativo y genera su carpeta privada en almacenamiento. Requiere rol `ANALISTA` y encabezado `X-CSRF-TOKEN`.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Candidato registrado exitosamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido")
    })
    @PostMapping
    public Candidato guardarCandidato(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos del candidato a registrar",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(value = "{\"nombre\": \"Matías Paredes\", \"correo\": \"matias.paredes@ejemplo.cl\", \"telefono\": \"+56987654321\", \"cargoPostula\": \"Jefe de Centro de Cultivo\", \"familiaCargo\": \"Operaciones Mar\", \"origen\": \"Portal Interno\", \"ubicacion\": \"Calbuco\", \"unidad\": \"Producción Agua Mar\"}")))
            @RequestBody Candidato candidato) {
        Candidato guardado = candidatoRepository.save(candidato);
        crearCarpetaPrivadaCandidato(guardado);
        emailService.notificarRegistroCandidato(guardado, guardado.getCargoPostula(), false);
        return guardado;
    }

    @Operation(
            summary = "Actualizar candidato existente (Solo ANALISTA)",
            description = "Actualiza los datos de un candidato existente validando nombre, formato de correo y cargo al que postula. Nunca crea un registro nuevo.",
            security = {
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_COOKIE_JWT),
                    @SecurityRequirement(name = OpenApiConfig.SCHEME_CSRF_HEADER)
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Candidato actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Nombre, correo o cargo vacíos, o formato de correo inválido"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ANALISTA y token CSRF válido"),
            @ApiResponse(responseCode = "404", description = "Candidato no encontrado")
    })
    @PutMapping("/{id}")
    public Candidato actualizarCandidato(
            @Parameter(description = "ID del candidato a actualizar", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Nuevos datos del candidato",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(value = "{\"nombre\": \"Matías Paredes Muñoz\", \"correo\": \"matias.paredes@ejemplo.cl\", \"telefono\": \"+56987654321\", \"cargoPostula\": \"Jefe de Centro de Cultivo\", \"familiaCargo\": \"Operaciones Mar\", \"origen\": \"Portal Interno\", \"ubicacion\": \"Puerto Montt\", \"unidad\": \"Producción Agua Mar\"}")))
            @RequestBody Candidato nuevosDatos) {
        Candidato existente = candidatoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidato no encontrado"));

        if (estaVacio(nuevosDatos.getNombre()) || estaVacio(nuevosDatos.getCorreo()) || estaVacio(nuevosDatos.getCargoPostula())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre, correo y cargo son obligatorios");
        }
        if (!nuevosDatos.getCorreo().contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato de correo no valido");
        }

        existente.setNombre(nuevosDatos.getNombre().trim());
        existente.setCorreo(nuevosDatos.getCorreo().trim());
        existente.setTelefono(nuevosDatos.getTelefono());
        existente.setCargoPostula(nuevosDatos.getCargoPostula().trim());
        existente.setFamiliaCargo(nuevosDatos.getFamiliaCargo());
        existente.setOrigen(nuevosDatos.getOrigen());
        existente.setUbicacion(nuevosDatos.getUbicacion());
        existente.setUnidad(nuevosDatos.getUnidad());
        existente.setFechaCita(nuevosDatos.getFechaCita());
        existente.setHoraCita(nuevosDatos.getHoraCita());

        return candidatoRepository.save(existente);
    }

    private void crearCarpetaPrivadaCandidato(Candidato candidato) {
        if (candidato == null) return;
        try {
            String uuid = UUID.randomUUID().toString();
            String nombreCarpeta = Postulacion.generarNombreContenedorSeguro(candidato.getNombre(), uuid);
            Path carpeta = DIRECTORIO_BASE_STORAGE.resolve(nombreCarpeta).normalize();
            if (!carpeta.startsWith(DIRECTORIO_BASE_STORAGE)) {
                throw new SecurityException("Ruta de carpeta fuera del directorio privado permitido.");
            }
            Files.createDirectories(carpeta);
            log.info("[STORAGE-CV] Carpeta privada creada para registro interno: {}", carpeta);
        } catch (IOException ex) {
            log.warn("[STORAGE-CV] No se pudo crear la carpeta física del candidato: {}", ex.getMessage());
        }
    }

    private boolean estaVacio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }
}