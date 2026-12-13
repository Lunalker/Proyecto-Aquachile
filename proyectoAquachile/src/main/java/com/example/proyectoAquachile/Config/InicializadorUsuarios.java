package com.example.proyectoAquachile.Config;

import com.example.proyectoAquachile.Model.Usuario;
import com.example.proyectoAquachile.Repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class InicializadorUsuarios implements CommandLineRunner {

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final String claveAnalista;
    private final String claveEvaluador;
    private final String jefaturaUsername;
    private final String jefaturaNombre;
    private final String jefaturaCorreo;
    private final String jefaturaPassword;

    public InicializadorUsuarios(
        UsuarioRepository repo,
        PasswordEncoder encoder,
            @Value("${aquachile.analista.password:admin123}") String claveAnalista,
            @Value("${aquachile.evaluador.password:user123}") String claveEvaluador,
            @Value("${aquachile.jefatura.username:}") String jefaturaUsername,
            @Value("${aquachile.jefatura.nombre:}") String jefaturaNombre,
            @Value("${aquachile.jefatura.correo:}") String jefaturaCorreo,
            @Value("${aquachile.jefatura.password:}") String jefaturaPassword) {
        this.repo = repo;
        this.encoder = encoder;
        this.claveAnalista = claveAnalista;
        this.claveEvaluador = claveEvaluador;
        this.jefaturaUsername = jefaturaUsername == null ? "" : jefaturaUsername.trim();
        this.jefaturaNombre = jefaturaNombre == null ? "" : jefaturaNombre.trim();
        this.jefaturaCorreo = jefaturaCorreo == null ? "" : jefaturaCorreo.trim().toLowerCase(java.util.Locale.ROOT);
        this.jefaturaPassword = jefaturaPassword == null ? "" : jefaturaPassword;
    }

    @Override
    public void run(String... args) {
        if (!repo.existsByUsername("analista")) {
            Usuario a = new Usuario();
            a.setNombreCompleto("Analista Principal");
            a.setCorreo("analista@aquachile.cl");
            a.setUsername("analista");
            a.setPassword(encoder.encode(claveAnalista));
            a.setRol("ANALISTA");
            a.setActivo(true);
            repo.save(a);
        }
        if (!repo.existsByUsername("evaluador")) {
            Usuario e = new Usuario();
            e.setNombreCompleto("Evaluador Psicolaboral");
            e.setCorreo("evaluador@aquachile.cl");
            e.setUsername("evaluador");
            e.setPassword(encoder.encode(claveEvaluador));
            e.setRol("EVALUADOR");
            e.setActivo(true);
            repo.save(e);
        }

        boolean configuracionJefaturaCompleta = !jefaturaUsername.isBlank()
                && !jefaturaNombre.isBlank()
                && !jefaturaCorreo.isBlank()
                && !jefaturaPassword.isBlank();
        boolean configuracionJefaturaParcial = !jefaturaUsername.isBlank()
                || !jefaturaNombre.isBlank()
                || !jefaturaCorreo.isBlank()
                || !jefaturaPassword.isBlank();

        if (configuracionJefaturaParcial && !configuracionJefaturaCompleta) {
            throw new IllegalStateException("Configura las cuatro variables AQUACHILE_JEFATURA_* o déjalas todas vacías.");
        }

        if (configuracionJefaturaCompleta) {
            if (!jefaturaCorreo.endsWith("@aquachile.cl")) {
                throw new IllegalStateException("La cuenta JEFATURA debe usar el dominio @aquachile.cl.");
            }
            var existente = repo.findByUsername(jefaturaUsername);
            if (existente.isPresent()) {
                if (!"JEFATURA".equals(existente.get().getRol())) {
                    throw new IllegalStateException("El username configurado para JEFATURA ya pertenece a otro rol.");
                }
            } else {
                if (repo.existsByCorreo(jefaturaCorreo)) {
                    throw new IllegalStateException("El correo configurado para JEFATURA ya está asociado a otra cuenta.");
                }
                Usuario j = new Usuario();
                j.setNombreCompleto(jefaturaNombre);
                j.setCorreo(jefaturaCorreo);
                j.setUsername(jefaturaUsername);
                j.setPassword(encoder.encode(jefaturaPassword));
                j.setRol("JEFATURA");
                j.setActivo(true);
                repo.save(j);
            }
        }
    }
}