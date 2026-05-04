package com.jose.tfg.service;

import com.jose.tfg.model.ConversacionChat;
import com.jose.tfg.model.EstadoIncidencia;
import com.jose.tfg.model.Incidencia;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.TipoIncidencia;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.IncidenciaRepository;
import com.jose.tfg.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;




@Service
public class IncidenciaService {

    private final IncidenciaRepository incidenciaRepository;
    private final PedidoRepository pedidoRepository;
    private final ChatService chatService;
    private final PedidoService pedidoService;

    public IncidenciaService(IncidenciaRepository incidenciaRepository,PedidoRepository pedidoRepository,
                             ChatService chatService,PedidoService pedidoService) {
        this.incidenciaRepository = incidenciaRepository;
        this.pedidoRepository =pedidoRepository;
        this.chatService= chatService;
        this.pedidoService= pedidoService;

    }




    @Transactional(readOnly= true)
    public List<Incidencia> listarParaUsuario(Usuario yo) {
        if (yo.getRol() ==Rol.CLIENTE) {
            return incidenciaRepository.findByPedido_Cliente_IdOrderByCreadoEnDesc(yo.getId());
        }


        return incidenciaRepository.findAllByOrderByCreadoEnDesc();
    }



    @Transactional(readOnly= true)
    public List<Incidencia> listarPorPedidoSiPermite(Long pedidoId, Usuario yo) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));


        if (yo.getRol() == Rol.CLIENTE && !pedido.getCliente().getId().equals(yo.getId())) {
            throw new RuntimeException("No puedes ver las incidencias de este pedido");
        }


        if (yo.getRol() == Rol.EMPLEADO) {
            if (pedido.getEmpleadoAsignado() == null || !pedido.getEmpleadoAsignado().getId().equals(yo.getId())) {
                throw new RuntimeException("No puedes ver las incidencias de este pedido");
            }
        }

        return incidenciaRepository.findByPedido_IdOrderByCreadoEnDesc(pedidoId);

    }



    @Transactional(readOnly = true)
    public Incidencia verSiPermite(Long incidenciaId, Usuario yo) {
        Incidencia inc = incidenciaRepository.findById(incidenciaId)
                .orElseThrow(() -> new RuntimeException("Incidencia no encontrada"));


        if (yo.getRol() == Rol.CLIENTE && !inc.getPedido().getCliente().getId().equals(yo.getId())) {
            throw new RuntimeException("No puedes ver esta incidencia");
        }


        if (yo.getRol()== Rol.EMPLEADO) {
            if (inc.getPedido().getEmpleadoAsignado() == null ||
                    !inc.getPedido().getEmpleadoAsignado().getId().equals(yo.getId())) {
                throw new RuntimeException("No puedes ver esta incidencia");
            }
        }


        return inc;
    }





    @Transactional
    public Incidencia crearIncidenciaCliente(Long pedidoId, Usuario cliente,TipoIncidencia tipo,String motivo) {
        if (tipo== null) throw new RuntimeException("Selecciona un tipo de incidencia");
        if (motivo == null || motivo.isBlank()) throw new RuntimeException("Escribe el motivo");

        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        if (!pedido.getCliente().getId().equals(cliente.getId())) {
            throw new RuntimeException("Ese pedido no te pertenece");
        }

        if (!pedidoService.puedeClienteAbrirIncidencia(pedido, cliente)) {
            throw new RuntimeException("No puedes abrir una incidencia para este pedido");
        }

        Incidencia inc= new Incidencia();
        inc.setPedido(pedido);
        inc.setTipo(tipo);
        inc.setEstado(EstadoIncidencia.ABIERTA);
        inc.setMotivo(motivo.trim());
        inc.setCreadoEn(LocalDateTime.now());


        Incidencia guardada=incidenciaRepository.save(inc);

        pedidoService.refrescarWorkflowDesdeReglasExternas(
                pedido.getId(),
                cliente,
                "Incidencia abierta por cliente"
        );



        try {
            ConversacionChat conv= chatService.obtenerOcrearConversacionPedido(pedido);
            chatService.enviarMensajePedido(
                    conv,
                    cliente,
                    "He abierto una incidencia #" + guardada.getId()
                            + " | Tipo: " + tipo.name()
                            + " | Motivo: " + motivo.trim()
            );
        } catch (Exception ex) {
            System.out.println("No se pudo dejar mensaje automático de incidencia: " + ex.getMessage());
        }


        return guardada;

    }

    @Transactional
    public void cambiarEstado(Long incidenciaId, EstadoIncidencia nuevoEstado, Usuario operador) {
        if (operador.getRol() ==Rol.CLIENTE) {
            throw new RuntimeException("El cliente no puede cambiar el estado");
        }


        Incidencia inc=incidenciaRepository.findById(incidenciaId)
                .orElseThrow(() -> new RuntimeException("Incidencia no encontrada"));


        if (operador.getRol() == Rol.EMPLEADO) {
            if (inc.getPedido().getEmpleadoAsignado() == null ||
                    !inc.getPedido().getEmpleadoAsignado().getId().equals(operador.getId())) {
                throw new RuntimeException("No puedes gestionar esta incidencia");
            }

        }



        inc.setEstado(nuevoEstado);
        incidenciaRepository.save(inc);


        pedidoService.refrescarWorkflowDesdeReglasExternas(
                inc.getPedido().getId(),
                operador,
                "Cambio de estado de incidencia a " + nuevoEstado.name()
        );


        try {
            ConversacionChat conv=chatService.obtenerOcrearConversacionPedido(inc.getPedido());
            chatService.enviarMensajePedido(
                    conv,
                    operador,
                    "La incidenca #" + inc.getId() + " ha cambiado a estado: " + nuevoEstado.name()
            );
        } catch (Exception ex) {
            System.out.println("No se pudo avisar por chat  del cambio de incidencia: " + ex.getMessage());
        }
    }
}