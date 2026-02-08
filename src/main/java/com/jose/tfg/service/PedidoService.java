package com.jose.tfg.service;

import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.PedidoEstado;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepo;


    public PedidoService(PedidoRepository pedidoRepo) {
        this.pedidoRepo =pedidoRepo;
    }


    @Transactional(readOnly =true)
    public List<Pedido> listarPedidosUsuario(Usuario u) {
        if (u ==null) throw new RuntimeException("Falta usuario");
        if (u.getId() == null) return List.of();
        //hay quye traer los items en la consulta pq el grid puede acceder a p.getItems() fuera de una sesión JPA
        return pedidoRepo.findByCliente_IdOrderByFechaCreacionDescConItems(u.getId());
    }



    @Transactional(readOnly = true)
    public List<Pedido> listarTodosOrdenFecha() {
        return pedidoRepo.findAllByOrderByFechaCreacionAsc();
    }



    @Transactional(readOnly = true)
    public List<Pedido> listarSinAsignar() {
        return pedidoRepo.findByEmpleadoAsignadoIsNullOrderByFechaCreacionAsc();
    }


    @Transactional(readOnly = true)
    public List<Pedido> listarAsignadosA(Usuario empleado) {
        if (empleado ==null) throw new RuntimeException("Falta empleado");
        return pedidoRepo.findByEmpleadoAsignado_IdOrderByFechaCreacionAsc(empleado.getId());
    }


    @Transactional(readOnly = true)
    public Pedido verPedidoSiPermite(Usuario quien,Long pedidoId) {


        Pedido p = pedidoRepo.findByIdConItems(pedidoId).orElse(null);
        if (p == null) return null;

        if (quien == null) return null;

        if (quien.getRol() ==Rol.ADMINISTRADOR) return p;


        if (quien.getRol() == Rol.EMPLEADO) return p;


        if (quien.getRol()== Rol.CLIENTE) {
            if (p.getCliente() == null) return null;
            if (!p.getCliente().getId().equals(quien.getId())) return null;
            return p;
        }


        return null;
    }



    @Transactional
    public Pedido asignarmePedido(Long pedidoId, Usuario empleado) {
        if (empleado ==null) throw new RuntimeException("Falta empleado");
        if (empleado.getRol() != Rol.EMPLEADO && empleado.getRol() != Rol.ADMINISTRADOR) {
            throw new RuntimeException("Solo empleados/admin pueden asignarse pedidos");
        }


        Pedido p=pedidoRepo.findById(pedidoId).orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        if (p.getEmpleadoAsignado() != null) {
            return p;
        }


        p.setEmpleadoAsignado(empleado);
        p.setFechaAsignacion(LocalDateTime.now());



        if (p.getEstado() == PedidoEstado.PENDIENTE) {
            p.setEstado(PedidoEstado.EN_PRODUCCION);
        }

        return pedidoRepo.save(p);
    }



    @Transactional
    public Pedido cambiarEstado(Long pedidoId, Usuario quien, PedidoEstado nuevo) {

        if (quien ==null) throw new RuntimeException("Falta usuario");

        Pedido p=pedidoRepo.findById(pedidoId).orElseThrow(() -> new RuntimeException("Pedido no encontrado"));


        boolean esAdmin = quien.getRol() == Rol.ADMINISTRADOR;
        boolean esEmpleadoAsignado= quien.getRol() == Rol.EMPLEADO
                && p.getEmpleadoAsignado() !=null
                && p.getEmpleadoAsignado().getId().equals(quien.getId());


        if (!esAdmin && !esEmpleadoAsignado) {
            throw new RuntimeException("No puedes cambiar el estado de este pedido");
        }

        p.setEstado(nuevo);

        return pedidoRepo.save(p);
    }
}
