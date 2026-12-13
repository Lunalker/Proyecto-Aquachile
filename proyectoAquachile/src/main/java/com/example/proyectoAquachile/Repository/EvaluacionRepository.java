package com.example.proyectoAquachile.Repository; // Ajusta a tu paquete real

import com.example.proyectoAquachile.Model.Evaluacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

@Repository
public interface EvaluacionRepository extends JpaRepository<Evaluacion, Long> {
    @Query("select e from Evaluacion e join fetch e.solicitud")
    List<Evaluacion> findAllWithSolicitud();
}