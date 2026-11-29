package com.example.proyectoAquachile.Service;

import com.example.proyectoAquachile.Dto.AnalisisCvResponseDTO;
import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Model.DocumentoCandidato;
import com.example.proyectoAquachile.Model.Evaluacion;
import com.example.proyectoAquachile.Model.Postulacion;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Repository.CandidatoRepository;
import com.example.proyectoAquachile.Repository.DocumentoCandidatoRepository;
import com.example.proyectoAquachile.Repository.EvaluacionRepository;
import com.example.proyectoAquachile.Repository.PostulacionRepository;
import com.example.proyectoAquachile.Repository.SolicitudEvaluacionRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class FichaPdfService {

    private static final Logger log = LoggerFactory.getLogger(FichaPdfService.class);
    private static final Path DIRECTORIO_BASE_STORAGE = Paths.get("storage-cv").toAbsolutePath().normalize();

    private final CandidatoRepository candidatos;
    private final DocumentoCandidatoRepository documentosCandidato;
    private final PostulacionRepository postulaciones;
    private final SolicitudEvaluacionRepository solicitudes;
    private final EvaluacionRepository evaluaciones;
    private final GestionAnalisisCvService gestionAnalisisService;

    public FichaPdfService(
            CandidatoRepository candidatos,
            DocumentoCandidatoRepository documentosCandidato,
            PostulacionRepository postulaciones,
            SolicitudEvaluacionRepository solicitudes,
            EvaluacionRepository evaluaciones,
            GestionAnalisisCvService gestionAnalisisService) {
        this.candidatos = candidatos;
        this.documentosCandidato = documentosCandidato;
        this.postulaciones = postulaciones;
        this.solicitudes = solicitudes;
        this.evaluaciones = evaluaciones;
        this.gestionAnalisisService = gestionAnalisisService;
    }

    public record FichaPdfGenerada(String nombreArchivo, byte[] contenido) {}

    @Transactional(readOnly = true)
    public FichaPdfGenerada generarYGuardarFichaPdf(Long candidatoId) {
        try {
            Candidato candidato = candidatos.findById(candidatoId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidato no encontrado"));

            List<SolicitudEvaluacion> solicitudesCandidato = solicitudes.findAll().stream()
                    .filter(s -> s.getCandidato() != null && candidatoId.equals(s.getCandidato().getId()))
                    .sorted(Comparator.comparing(SolicitudEvaluacion::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();

            SolicitudEvaluacion ultimaSolicitud = solicitudesCandidato.isEmpty() ? null : solicitudesCandidato.get(0);
            Evaluacion evaluacionAsociada = null;
            if (ultimaSolicitud != null && ultimaSolicitud.getId() != null) {
                Long solId = ultimaSolicitud.getId();
                evaluacionAsociada = evaluaciones.findAll().stream()
                        .filter(ev -> ev.getSolicitud() != null && solId.equals(ev.getSolicitud().getId()))
                        .findFirst()
                        .orElse(null);
            }

            AnalisisCvResponseDTO analisis = null;
            try {
                analisis = gestionAnalisisService
                        .obtenerAnalisisActivo(candidatoId, false)
                        .orElseGet(() -> ultimaSolicitud != null
                                ? gestionAnalisisService.obtenerAnalisisValidadoPorSolicitud(ultimaSolicitud.getId()).orElse(null)
                                : null);
            } catch (Exception ex) {
                log.warn("[FICHA-PDF] No se pudo adjuntar el analisis IA para candidato {}: {}", candidatoId, ex.getMessage());
            }

            String slugNombre = sanitizarAscii(candidato.getNombre())
                    .toLowerCase()
                    .replaceAll("[^a-z0-9]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (slugNombre.isEmpty()) {
                slugNombre = "candidato_" + candidatoId;
            }
            String nombreArchivo = "Ficha_Candidato_" + candidato.getId() + "_" + slugNombre + ".pdf";

            byte[] pdfBytes = construirPdf(candidato, ultimaSolicitud, evaluacionAsociada, analisis);
            guardarEnMismaCarpetaDelCv(candidato, nombreArchivo, pdfBytes);

            return new FichaPdfGenerada(nombreArchivo, pdfBytes);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("[FICHA-PDF] Fallo interno al generar PDF del candidato {}: {}", candidatoId, e.getMessage(), e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error generando Ficha PDF: " + e.getMessage());
        }
    }

    private void guardarEnMismaCarpetaDelCv(Candidato candidato, String nombreArchivo, byte[] contenido) {
        try {
            Files.createDirectories(DIRECTORIO_BASE_STORAGE);
            Path carpetaDestino = resolverCarpetaExistenteDelCv(candidato);

            if (carpetaDestino == null) {
                String nuevoContenedor = Postulacion.generarNombreContenedorSeguro(candidato.getNombre(), UUID.randomUUID().toString());
                carpetaDestino = DIRECTORIO_BASE_STORAGE.resolve(nuevoContenedor).normalize();
            }

            Files.createDirectories(carpetaDestino);
            if (!carpetaDestino.startsWith(DIRECTORIO_BASE_STORAGE)) {
                throw new SecurityException("Ruta fuera del almacenamiento permitido.");
            }

            Path archivoDestino = carpetaDestino.resolve(nombreArchivo).normalize();
            if (!archivoDestino.startsWith(carpetaDestino)) {
                throw new SecurityException("Nombre de archivo invalido.");
            }

            Files.write(archivoDestino, contenido, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("[STORAGE-CV] Ficha PDF guardada dentro de la carpeta del CV: {}", archivoDestino);
        } catch (Exception ex) {
            log.warn("[STORAGE-CV] No se pudo guardar la ficha PDF en disco: {}", ex.getMessage());
        }
    }

    /** Busca la carpeta exacta asociada al CV (Postulacion.nombreContenedor o carpeta existente en storage-cv) */
    private Path resolverCarpetaExistenteDelCv(Candidato candidato) {
        Long candidatoId = candidato.getId();

        // 1. Si el candidato entró por postulación, usar directamente su nombreContenedor registrado en BD
        Optional<Postulacion> postulacionConContenedor = postulaciones.findAll().stream()
                .filter(p -> p.getCandidato() != null && candidatoId.equals(p.getCandidato().getId()))
                .sorted(Comparator.comparing(Postulacion::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .filter(p -> p.getNombreContenedor() != null && !p.getNombreContenedor().isBlank())
                .findFirst();

        if (postulacionConContenedor.isPresent()) {
            Path dir = DIRECTORIO_BASE_STORAGE.resolve(postulacionConContenedor.get().getNombreContenedor()).normalize();
            if (dir.startsWith(DIRECTORIO_BASE_STORAGE)) {
                return dir;
            }
        }

        // 2. Si es un candidato interno sin postulación, buscar en storage-cv la carpeta ya creada con prefijo "cv-<nombre>-"
        String ejemploConUuid = Postulacion.generarNombreContenedorSeguro(candidato.getNombre(), UUID.randomUUID().toString());
        int idxUltimoGuion = ejemploConUuid.lastIndexOf('-');
        // El UUID tiene 5 bloques separados por '-', extraemos el prefijo "cv-<nombre>-"
        String slugSeguro = sanitizarAscii(candidato.getNombre())
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        String prefijoCarpeta = slugSeguro.isEmpty() ? "cv-candidato-" : "cv-" + slugSeguro + "-";

        try (var carpetas = Files.list(DIRECTORIO_BASE_STORAGE)) {
            Optional<Path> existente = carpetas
                    .filter(Files::isDirectory)
                    .filter(p -> p.getFileName().toString().startsWith(prefijoCarpeta))
                    .findFirst();
            if (existente.isPresent()) {
                Path dir = existente.get().normalize();
                if (dir.startsWith(DIRECTORIO_BASE_STORAGE)) {
                    return dir;
                }
            }
        } catch (IOException ignored) {
        }

        return null;
    }

    private byte[] construirPdf(
            Candidato c,
            SolicitudEvaluacion sol,
            Evaluacion ev,
            AnalisisCvResponseDTO analisis) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfCursor cursor = new PdfCursor(doc);

            cursor.dibujarBannerSuperior(
                    "AQUACHILE - GESTION PSICOLABORAL",
                    "Ficha Integral del Candidato #" + c.getId(),
                    "Generado el " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))
            );

            cursor.seccion("1. ANTECEDENTES DEL POSTULANTE");
            cursor.campo("Nombre completo", valor(c.getNombre()));
            cursor.campo("Correo electronico", valor(c.getCorreo()));
            cursor.campo("Telefono", valor(c.getTelefono()));
            cursor.campo("Cargo al que postula", valor(c.getCargoPostula()));
            cursor.campo("Familia de cargo", valor(c.getFamiliaCargo()));
            cursor.campo("Ubicacion", valor(c.getUbicacion()));
            cursor.campo("Unidad", valor(c.getUnidad()));
            cursor.campo("Origen", valor(c.getOrigen()));
            cursor.campo("Fecha entrevista agendada", c.getFechaCita() != null ? c.getFechaCita().toString() : "Sin agendar");
            cursor.campo("Hora entrevista agendada", c.getHoraCita() != null ? c.getHoraCita().toString() : "Sin agendar");

            cursor.seccion("2. SOLICITUD Y EVALUACION PSICOLABORAL");
            if (sol == null) {
                cursor.parrafo("El candidato aun no registra una solicitud de evaluacion asociada.");
            } else {
                cursor.campo("Solicitud asociada", "#" + sol.getId() + " - " + valor(sol.getCargo()));
                cursor.campo("Estado del proceso", valor(sol.getEstado()));
                cursor.campo("Profesional responsable", valor(sol.getProfesionalResponsable()));
                cursor.campo("Fecha de solicitud", sol.getFechaSolicitud() != null ? sol.getFechaSolicitud().toString() : "No registrada");
                if (sol.getObservaciones() != null && !sol.getObservaciones().isBlank()) {
                    cursor.campo("Observaciones del analista", sol.getObservaciones());
                }
                if (ev != null) {
                    cursor.campo("Dictamen del evaluador", valor(ev.getEstadoEvaluacion()));
                    cursor.campo("Fecha de evaluacion", ev.getFechaEvaluacion() != null ? ev.getFechaEvaluacion().toString() : "Sin fecha");
                    cursor.campo("Informe psicolaboral", valor(ev.getResultado()));
                } else {
                    cursor.campo("Dictamen del evaluador", "Pendiente de evaluacion");
                }
            }

            cursor.seccion("3. INFORME DOCUMENTAL ASISTIDO POR IA");
            if (analisis == null || analisis.datosActuales() == null) {
                cursor.parrafo("No existe un analisis documental de CV registrado para este candidato.");
            } else {
                var datos = analisis.datosActuales();
                cursor.campo("Estado de revision", valor(analisis.estadoRevision()));
                if (analisis.usuarioValidador() != null) {
                    cursor.campo("Validado por", analisis.usuarioValidador());
                }
                cursor.campo("Titulo / Formacion principal", valor(datos.tituloProfesional()));
                cursor.campo("Resumen profesional objetivo", valor(datos.resumenProfesionalObjetivo()));

                if (analisis.observacionesAnalista() != null && !analisis.observacionesAnalista().isBlank()) {
                    cursor.campo("Notas de verificacion del analista", analisis.observacionesAnalista());
                }

                if (datos.matrizRequisitos() != null && !datos.matrizRequisitos().isEmpty()) {
                    cursor.subtitulo("Contraste contra criterios del cargo:");
                    for (var req : datos.matrizRequisitos()) {
                        String estadoReq = switch (String.valueOf(req.resultadoAnalisis())) {
                            case "ENCONTRADO" -> "[CUMPLE]";
                            case "NO_IDENTIFICADO_EN_CV" -> "[NO IDENTIFICADO]";
                            default -> "[POR VERIFICAR]";
                        };
                        String linea = estadoReq + " " + valor(req.requisito())
                                + (req.obligatorio() ? " (Obligatorio)" : " (Deseable)")
                                + ": " + valor(req.observacionEvidencia());
                        cursor.parrafo("- " + linea);
                    }
                }

                if (datos.experienciasLaborales() != null && !datos.experienciasLaborales().isEmpty()) {
                    cursor.subtitulo("Experiencias laborales documentadas:");
                    for (var exp : datos.experienciasLaborales()) {
                        cursor.parrafo("- " + valor(exp.cargo()) + " en " + valor(exp.empresa())
                                + " (" + valor(exp.periodo()) + " | " + valor(exp.duracionCalculada()) + ")");
                    }
                }

                if (datos.formacionAcademica() != null && !datos.formacionAcademica().isEmpty()) {
                    cursor.subtitulo("Formacion academica:");
                    for (var form : datos.formacionAcademica()) {
                        cursor.parrafo("- " + valor(form.titulo()) + " - " + valor(form.institucion())
                                + " (" + valor(form.periodo()) + ")");
                    }
                }
            }

            cursor.cerrar();
            doc.save(out);
            return out.toByteArray();
        }
    }

    private static String valor(String texto) {
        return (texto == null || texto.isBlank()) ? "No registrado" : texto;
    }

    private static String sanitizarAscii(String texto) {
        if (texto == null) return "";
        String reemplazado = texto
                .replace('\n', ' ')
                .replace('\r', ' ')
                .replace('\t', ' ')
                .replace("✓", "[OK]")
                .replace("⚠", "[!]")
                .replace("✕", "[X]")
                .replace("•", "-")
                .replace("·", "-");
        String sinAcentos = Normalizer.normalize(reemplazado, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        StringBuilder sb = new StringBuilder(sinAcentos.length());
        for (int i = 0; i < sinAcentos.length(); i++) {
            char ch = sinAcentos.charAt(i);
            if (ch >= 32 && ch <= 126) {
                sb.append(ch);
            } else {
                sb.append(' ');
            }
        }
        return sb.toString().replaceAll("\\s{2,}", " ").trim();
    }

    private static final class PdfCursor {
        private static final float MARGEN = 48f;
        private static final float ANCHO_UTIL = PDRectangle.A4.getWidth() - (MARGEN * 2);
        private final PDDocument doc;
        private final PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        private final PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        private PDPageContentStream cs;
        private float y;

        PdfCursor(PDDocument doc) throws IOException {
            this.doc = doc;
            nuevaPagina();
        }

        private void nuevaPagina() throws IOException {
            if (cs != null) cs.close();
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            cs = new PDPageContentStream(doc, page);
            y = PDRectangle.A4.getHeight() - MARGEN;
        }

        private void asegurarEspacio(float requerido) throws IOException {
            if (y - requerido < MARGEN) {
                nuevaPagina();
            }
        }

        void dibujarBannerSuperior(String eyebrow, String titulo, String subtitulo) throws IOException {
            float alto = 68f;
            asegurarEspacio(alto + 14f);
            cs.setNonStrokingColor(new Color(15, 76, 117));
            cs.addRect(MARGEN, y - alto, ANCHO_UTIL, alto);
            cs.fill();

            cs.setNonStrokingColor(new Color(186, 230, 253));
            escribirLinea(fontBold, 8.5f, MARGEN + 14f, y - 18f, eyebrow);

            cs.setNonStrokingColor(Color.WHITE);
            escribirLinea(fontBold, 16f, MARGEN + 14f, y - 38f, titulo);

            cs.setNonStrokingColor(new Color(224, 242, 254));
            escribirLinea(fontRegular, 9f, MARGEN + 14f, y - 55f, subtitulo);

            cs.setNonStrokingColor(Color.BLACK);
            y -= (alto + 16f);
        }

        void seccion(String titulo) throws IOException {
            asegurarEspacio(28f);
            y -= 6f;
            cs.setNonStrokingColor(new Color(241, 245, 249));
            cs.addRect(MARGEN, y - 18f, ANCHO_UTIL, 20f);
            cs.fill();

            cs.setNonStrokingColor(new Color(15, 76, 117));
            escribirLinea(fontBold, 10.5f, MARGEN + 8f, y - 12f, titulo);
            cs.setNonStrokingColor(Color.BLACK);
            y -= 26f;
        }

        void subtitulo(String texto) throws IOException {
            asegurarEspacio(18f);
            y -= 3f;
            cs.setNonStrokingColor(new Color(30, 41, 59));
            escribirLinea(fontBold, 9.5f, MARGEN, y, texto);
            cs.setNonStrokingColor(Color.BLACK);
            y -= 14f;
        }

        void campo(String etiqueta, String valor) throws IOException {
            String prefijo = sanitizarAscii(etiqueta) + ": ";
            String cuerpo = sanitizarAscii(valor);
            List<String> lineas = envolverTexto(prefijo + cuerpo, fontRegular, 9.5f, ANCHO_UTIL - 6f);
            for (int i = 0; i < lineas.size(); i++) {
                asegurarEspacio(14f);
                String linea = lineas.get(i);
                if (i == 0 && linea.startsWith(prefijo)) {
                    float anchoPrefijo = (fontBold.getStringWidth(prefijo) / 1000f) * 9.5f;
                    cs.setNonStrokingColor(new Color(51, 65, 85));
                    escribirLinea(fontBold, 9.5f, MARGEN + 4f, y, prefijo);
                    cs.setNonStrokingColor(Color.BLACK);
                    escribirLinea(fontRegular, 9.5f, MARGEN + 4f + anchoPrefijo, y, linea.substring(prefijo.length()));
                } else {
                    escribirLinea(fontRegular, 9.5f, MARGEN + 4f, y, linea);
                }
                y -= 13.5f;
            }
        }

        void parrafo(String texto) throws IOException {
            List<String> lineas = envolverTexto(sanitizarAscii(texto), fontRegular, 9.2f, ANCHO_UTIL - 8f);
            for (String linea : lineas) {
                asegurarEspacio(13f);
                escribirLinea(fontRegular, 9.2f, MARGEN + 6f, y, linea);
                y -= 13f;
            }
        }

        private void escribirLinea(PDType1Font font, float size, float x, float posY, String texto) throws IOException {
            cs.beginText();
            cs.setFont(font, size);
            cs.newLineAtOffset(x, posY);
            cs.showText(sanitizarAscii(texto));
            cs.endText();
        }

        private List<String> envolverTexto(String textoSeguro, PDType1Font font, float size, float maxAncho) throws IOException {
            List<String> resultado = new ArrayList<>();
            if (textoSeguro == null || textoSeguro.isBlank()) {
                resultado.add("");
                return resultado;
            }
            String[] palabras = textoSeguro.split(" ");
            StringBuilder actual = new StringBuilder();
            for (String palabra : palabras) {
                if (palabra.isEmpty()) continue;
                String candidato = actual.isEmpty() ? palabra : actual + " " + palabra;
                float ancho = (font.getStringWidth(candidato) / 1000f) * size;
                if (ancho <= maxAncho) {
                    actual = new StringBuilder(candidato);
                } else {
                    if (!actual.isEmpty()) resultado.add(actual.toString());
                    actual = new StringBuilder(palabra);
                }
            }
            if (!actual.isEmpty()) resultado.add(actual.toString());
            return resultado;
        }

        void cerrar() throws IOException {
            if (cs != null) cs.close();
        }
    }
}