package com.jose.tfg.repository;

import com.jose.tfg.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    Optional<Pago> findByReferencia(String referencia);

    Optional<Pago> findTopByPedido_IdOrderByFechaCreacionDesc(Long pedidoId);
}