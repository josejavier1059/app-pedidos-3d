package com.jose.tfg.repository;

import com.jose.tfg.model.Pedido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;


public interface PedidoRepository extends JpaRepository<Pedido, Long> {



    @EntityGraph(attributePaths = {"items"})
    List<Pedido> findByCliente_IdOrderByFechaCreacionDesc(Long clienteId);


    @Query("""
            select distinct p
            from Pedido p
            left join fetch p.items
            where p.cliente.id = :clienteId
            order by p.fechaCreacion desc
           """)
    List<Pedido> findByCliente_IdOrderByFechaCreacionDescConItems(@Param("clienteId") Long clienteId);


    List<Pedido> findAllByOrderByFechaCreacionAsc();


    List<Pedido> findByEmpleadoAsignadoIsNullOrderByFechaCreacionAsc();



    List<Pedido> findByEmpleadoAsignado_IdOrderByFechaCreacionAsc(Long empleadoId);

     //Para la vista de detalle /pedido/:id
    @Query("""
            select distinct p
            from Pedido p
            left join fetch p.items
            where p.id = :pedidoId
           """)
    Optional<Pedido> findByIdConItems(@Param("pedidoId") Long pedidoId);
}
