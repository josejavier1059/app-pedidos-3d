package com.jose.tfg.repository;
import com.jose.tfg.model.TrackingCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;


public interface TrackingCheckpointRepository extends JpaRepository<TrackingCheckpoint, Long> {
    List<TrackingCheckpoint> findByEtiqueta_IdOrderByFechaAsc(Long etiquetaId);
}