package com.jose.tfg.repository;

import com.jose.tfg.model.EtiquetaEnvio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface EtiquetaEnvioRepository extends JpaRepository<EtiquetaEnvio, Long> {
    Optional<EtiquetaEnvio> findByPedido_Id(Long pedidoId);
}