package com.jose.tfg.repository;

import com.jose.tfg.model.EstadoIncidencia;
import com.jose.tfg.model.Incidencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface IncidenciaRepository extends JpaRepository<Incidencia, Long> {

    List<Incidencia> findAllByOrderByCreadoEnDesc();
    List<Incidencia> findByPedido_Cliente_IdOrderByCreadoEnDesc(Long clienteId);

    List<Incidencia> findByPedido_IdOrderByCreadoEnDesc(Long pedidoId);


    boolean existsByPedido_IdAndEstadoIn(Long pedidoId, Collection<EstadoIncidencia> estados);
}