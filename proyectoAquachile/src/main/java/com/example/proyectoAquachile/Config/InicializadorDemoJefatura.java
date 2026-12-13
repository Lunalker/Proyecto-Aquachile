package com.example.proyectoAquachile.Config;

import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Model.Evaluacion;
import com.example.proyectoAquachile.Model.OfertaLaboral;
import com.example.proyectoAquachile.Model.Postulacion;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import com.example.proyectoAquachile.Model.Usuario;
import com.example.proyectoAquachile.Repository.CandidatoRepository;
import com.example.proyectoAquachile.Repository.EvaluacionRepository;
import com.example.proyectoAquachile.Repository.OfertaLaboralRepository;
import com.example.proyectoAquachile.Repository.PostulacionRepository;
import com.example.proyectoAquachile.Repository.SolicitudEvaluacionRepository;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * Dataset ficticio para demostración. Solo se ejecuta con AQUACHILE_DEMO_DATA_ENABLED=true
 * y cuando la base todavía no contiene postulaciones ni solicitudes, para no mezclar
 * registros de demostración con datos existentes.
 */
@Component
@ConditionalOnProperty(name = "aquachile.demo-data.enabled", havingValue = "true")
public class InicializadorDemoJefatura implements CommandLineRunner {

    private final CandidatoRepository candidatoRepository;
    private final OfertaLaboralRepository ofertaRepository;
    private final PostulacionRepository postulacionRepository;
    private final SolicitudEvaluacionRepository solicitudRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String claveSegundoEvaluador;

    public InicializadorDemoJefatura(
            CandidatoRepository candidatoRepository,
            OfertaLaboralRepository ofertaRepository,
            PostulacionRepository postulacionRepository,
            SolicitudEvaluacionRepository solicitudRepository,
            EvaluacionRepository evaluacionRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${aquachile.demo.evaluador-2-password:}") String claveSegundoEvaluador) {
        this.candidatoRepository = candidatoRepository;
        this.ofertaRepository = ofertaRepository;
        this.postulacionRepository = postulacionRepository;
        this.solicitudRepository = solicitudRepository;
        this.evaluacionRepository = evaluacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.claveSegundoEvaluador = claveSegundoEvaluador == null ? "" : claveSegundoEvaluador;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (solicitudRepository.count() > 0 || postulacionRepository.count() > 0 || candidatoRepository.count() > 0) {
            System.out.println("[AquaChile demo] Se omitió la carga: ya existen postulaciones o solicitudes.");
            return;
        }

        if (!claveSegundoEvaluador.isBlank() && !usuarioRepository.existsByUsername("evaluador.demo")
                && !usuarioRepository.existsByCorreo("evaluador.demo@aquachile.cl")) {
            Usuario segundo = new Usuario();
            segundo.setNombreCompleto("Evaluadora de Demostración");
            segundo.setCorreo("evaluador.demo@aquachile.cl");
            segundo.setUsername("evaluador.demo");
            segundo.setPassword(passwordEncoder.encode(claveSegundoEvaluador));
            segundo.setRol("EVALUADOR");
            segundo.setActivo(true);
            usuarioRepository.save(segundo);
        }

        List<Usuario> evaluadores = usuarioRepository.findByRolAndActivoTrue("EVALUADOR");
        if (evaluadores.isEmpty()) {
            System.out.println("[AquaChile demo] Se omitió la carga: no existe una cuenta EVALUADOR activa.");
            return;
        }

        OfertaLaboral oferta = crearOfertaDemostracion();
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Santiago"));
        String[] nombres = {
                "Valentina Rojas", "Tomás Alvarado", "Camila Fuentes", "Matías Sepúlveda",
                "Fernanda Cárdenas", "Nicolás Araya", "Catalina Morales", "Benjamín Vidal"
        };
        String[] cargos = {
                "Analista de Personas", "Supervisor de Planta", "Técnico de Mantención", "Asistente de Operaciones",
                "Coordinador Logístico", "Analista de Calidad", "Encargada de Abastecimiento", "Técnico de Cultivo"
        };
        String[] estados = {
                "Pendiente", "Pendiente", "En proceso", "En proceso",
                "Finalizada", "Finalizada", "Pendiente", "En proceso"
        };
        Integer[] diasPlazo = { -3, 2, 8, null, 1, -1, 10, null };
        String[] responsables = {
                "Coordinación de Selección", "Gestión de Personas", "Coordinación de Selección", "Gestión de Personas",
                "Gestión de Personas", "Coordinación de Selección", "Coordinación de Selección", "Gestión de Personas"
        };

        for (int i = 0; i < nombres.length; i++) {
            Candidato candidato = new Candidato();
            candidato.setNombre(nombres[i]);
            candidato.setCorreo("postulante." + (i + 1) + "@demo.invalid");
            candidato.setTelefono("+569000000" + String.format("%02d", i + 1));
            candidato.setCargoPostula(cargos[i]);
            candidato.setFamiliaCargo(i % 2 == 0 ? "Administración y Personas" : "Operaciones");
            candidato.setOrigen("Externo");
            candidato.setUbicacion(i % 2 == 0 ? "Puerto Montt" : "Puerto Aysén");
            candidato.setUnidad(i % 2 == 0 ? "Personas" : "Operaciones");
            if (i < 4) {
                candidato.setFechaCita(hoy.plusDays(i + 1).toString());
                candidato.setHoraCita(i % 2 == 0 ? "10:00" : "15:30");
                candidato.setEstadoCita("AGENDADA");
            }
            if (i == 3) {
                candidato.setEstadoCita("CANCELADA");
            }
            candidato = candidatoRepository.save(candidato);

            Postulacion postulacion = new Postulacion();
            postulacion.setCandidato(candidato);
            postulacion.setOfertaLaboral(oferta);
            postulacion.setFechaPostulacion(LocalDateTime.now(ZoneId.of("America/Santiago")).minusDays(7 - i));
            postulacion.setEstado(Postulacion.ESTADO_RECIBIDA);
            String uuid = UUID.randomUUID().toString();
            postulacion.setContenedorUuid(uuid);
            postulacion.setNombreContenedor(Postulacion.generarNombreContenedorSeguro(candidato.getNombre(), uuid));
            postulacion = postulacionRepository.save(postulacion);

            SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
            solicitud.setCandidato(candidato);
            solicitud.setPostulacion(postulacion);
            solicitud.setCargo(cargos[i]);
            solicitud.setFamiliaCargo(candidato.getFamiliaCargo());
            solicitud.setFechaSolicitud(hoy.minusDays(7 - i));
            solicitud.setEstado(estados[i]);
            solicitud.setProfesionalResponsable(responsables[i]);
            solicitud.setEvaluadorAsignado(i == 6 ? null : evaluadores.get(i % evaluadores.size()).getUsername());
            if (diasPlazo[i] != null) {
                solicitud.setFechaLimite(hoy.plusDays(diasPlazo[i]));
            }
            solicitud = solicitudRepository.save(solicitud);

            if ("Finalizada".equals(estados[i])) {
                Evaluacion evaluacion = new Evaluacion();
                evaluacion.setSolicitud(solicitud);
                evaluacion.setFechaEvaluacion(hoy.minusDays(1));
                evaluacion.setEstadoEvaluacion("REGISTRADA");
                evaluacion.setResultado(i == 4 ? "Recomendable" : "Recomendable con observaciones");
                evaluacionRepository.save(evaluacion);
            }
        }

        System.out.println("[AquaChile demo] Se cargaron 8 candidatos, 8 postulaciones y 8 solicitudes ficticias.");
    }

    private OfertaLaboral crearOfertaDemostracion() {
        OfertaLaboral oferta = new OfertaLaboral();
        oferta.setCargo("Proceso de selección demostrativo");
        oferta.setCategoria("Operaciones y soporte");
        oferta.setUbicacion("Puerto Montt");
        oferta.setModalidad("Presencial");
        oferta.setFechaPublicacion(LocalDateTime.now().minusDays(10));
        oferta.setCupos(8);
        oferta.setDescripcion("Oferta ficticia utilizada exclusivamente para la demostración académica.");
        oferta.setFunciones("Funciones referenciales para visualizar el flujo de postulación.");
        oferta.setRequisitos("Antecedentes ficticios. No corresponde a una vacante real.");
        oferta.setBeneficios("No aplica: registro de demostración.");
        oferta.setEstadoPublicacion(OfertaLaboral.ESTADO_PUBLICADA);
        return ofertaRepository.save(oferta);
    }
}
