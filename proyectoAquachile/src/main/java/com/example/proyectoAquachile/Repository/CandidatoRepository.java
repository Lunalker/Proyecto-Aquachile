package com.example.proyectoAquachile.Repository;

import com.example.proyectoAquachile.Model.Candidato;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

import java.util.Optional;

@Repository
public interface CandidatoRepository extends JpaRepository<Candidato, Long> {
    interface CitaDashboardRow {
        String getFechaCita();
        String getHoraCita();
        String getEstadoCita();
    }

    @Query("select c.fechaCita as fechaCita, c.horaCita as horaCita, c.estadoCita as estadoCita from Candidato c where c.fechaCita is not null and c.horaCita is not null")
    List<CitaDashboardRow> findCitasParaDashboard();
    Optional<Candidato> findByCorreoIgnoreCase(String correo);
}