package com.jose.tfg.repository;

import com.jose.tfg.model.PedidoEstadoHistorial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;



public interface PedidoEstadoHistorialRepository extends JpaRepository<PedidoEstadoHistorial, Long> {

    List<PedidoEstadoHistorial> findByPedido_IdOrderByFechaDesc(Long pedidoId);



    @Query("""
    select h
    from PedidoEstadoHistorial h
    left join fetch h.usuario
    where h.pedido.id = :pedidoId
    order by h.fecha desc
""")
    List<PedidoEstadoHistorial> findByPedidoIdConUsuario(@Param("pedidoId") Long pedidoId);
}