package com.jose.tfg.repository;

import com.jose.tfg.model.PedidoItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.List;
import java.util.Optional;

public interface PedidoItemRepository extends JpaRepository<PedidoItem, Long> {
    
    //traigo el modelo y demas para evitar lazy
    @Query("""
            select it
            from PedidoItem it
            left join fetch it.modelo
            left join fetch it.material
            left join fetch it.pedido p
            left join fetch p.cliente
            left join fetch p.empleadoAsignado
            where it.id = :id
           """)
    Optional<PedidoItem> findByIdCompleto(@Param("id") Long id);

    List<PedidoItem> findByPedido_Id(Long pedidoId);
}