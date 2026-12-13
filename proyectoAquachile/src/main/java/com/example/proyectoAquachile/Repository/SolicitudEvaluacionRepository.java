package com.example.proyectoAquachile.Repository; // Ajusta a tu paquete real

import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

@Repository
public interface SolicitudEvaluacionRepository extends JpaRepository<SolicitudEvaluacion, Long> {
    @Query("select s from SolicitudEvaluacion s join fetch s.candidato")
    List<SolicitudEvaluacion> findAllWithCandidato();
}