package com.jose.tfg.service;

import com.jose.tfg.model.ConversacionChat;
import com.jose.tfg.model.EstadoConversacionChat;
import com.jose.tfg.model.Mensaje;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.TipoConversacionChat;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.ConversacionChatRepository;
import com.jose.tfg.repository.MensajeRepository;
import com.jose.tfg.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.LocalDateTime;
import java.util.List;
@Service
public class ChatService {

    private final ConversacionChatRepository conversacionRepo;
    private final MensajeRepository mensajeRepo;
    private final UsuarioRepository usuarioRepo;
    private final EmailService emailService;

    public ChatService(ConversacionChatRepository conversacionRepo,MensajeRepository mensajeRepo,
                       UsuarioRepository usuarioRepo,EmailService emailService) {
        this.conversacionRepo =conversacionRepo;
        this.mensajeRepo = mensajeRepo;
        this.usuarioRepo= usuarioRepo;
        this.emailService=emailService;

    }

    @Transactional
    public ConversacionChat obtenerOcrearConversacionPedido(Pedido pedido) {


        if (pedido == null || pedido.getId() == null) throw new RuntimeException("Falta pedido");

        return conversacionRepo.findByTipoAndPedido_Id(TipoConversacionChat.PEDIDO, pedido.getId())
                .orElseGet(() -> {
                    ConversacionChat c =new ConversacionChat();
                    c.setTipo(TipoConversacionChat.PEDIDO);
                    c.setPedido(pedido);
                    c.setCliente(pedido.getCliente());
                    c.setEmpleado(pedido.getEmpleadoAsignado());
                    c.setUltimaActividad(LocalDateTime.now());
                    return conversacionRepo.save(c);
                });

    }




    @Transactional
    public ConversacionChat obtenerOcrearConversacionAyuda(Usuario cliente) {

        if (cliente == null || cliente.getId() == null) throw new RuntimeException("Falta cliente");

        return conversacionRepo.findByTipoAndCliente_IdAndPedidoIsNull(TipoConversacionChat.AYUDA,cliente.getId())
                .orElseGet(() -> {
                    ConversacionChat c= new ConversacionChat();
                    c.setTipo(TipoConversacionChat.AYUDA);
                    c.setCliente(cliente);
                    c.setAdmin(usuarioRepo.findFirstByRol(Rol.ADMINISTRADOR).orElse(null));
                    c.setUltimaActividad(LocalDateTime.now());
                    return conversacionRepo.save(c);
                });

    }



    @Transactional(readOnly= true)
    public List<Mensaje> listarMensajes(Long conversacionId) {
        return mensajeRepo.findByConversacion_IdOrderByTimestampAsc(conversacionId);
    }


    @Transactional(readOnly = true)
    public List<ConversacionChat> listarConversacionesAyudaAdmin() {
        return conversacionRepo.findByTipoOrderByUltimaActividadDesc(TipoConversacionChat.AYUDA);
    }



    @Transactional(readOnly = true)
    public List<ConversacionChat> listarConversacionesAyudaCliente(Long clienteId) {

        return conversacionRepo.findByTipoAndCliente_IdOrderByUltimaActividadDesc(TipoConversacionChat.AYUDA, clienteId);
    }




    @Transactional
    public Mensaje enviarMensajePedido(ConversacionChat conversacion, Usuario remitente,String texto) {

        if (conversacion == null) throw new RuntimeException("Falta conversación");
        if (remitente == null) throw new RuntimeException("Falta remitente");
        if (texto == null || texto.isBlank()) throw new RuntimeException("Escribe un mensaje");


        Usuario destinatario;

        if (remitente.getRol() == Rol.CLIENTE) {
            destinatario = conversacion.getEmpleado() != null
                    ? conversacion.getEmpleado()
                    : usuarioRepo.findFirstByRol(Rol.ADMINISTRADOR).orElse(null);
        } else {
            destinatario= conversacion.getCliente();
        }

        if (destinatario == null) throw new RuntimeException("No hay destinatario disponible");

        Mensaje m=new Mensaje();
        m.setConversacion(conversacion);
        m.setPedido(conversacion.getPedido());
        m.setRemitente(remitente);
        m.setDestinatario(destinatario);
        m.setContenido(texto.trim());
        m.setLeido(false);

        Mensaje guardado = mensajeRepo.save(m);

        conversacion.setUltimaActividad(LocalDateTime.now());

        if (remitente.getRol() == Rol.CLIENTE) {
            conversacion.setEstado(EstadoConversacionChat.PENDIENTE_STAFF);
        } else {
            conversacion.setEstado(EstadoConversacionChat.PENDIENTE_CLIENTE);
        }

        if (conversacion.getPedido() !=null && conversacion.getPedido().getEmpleadoAsignado() != null) {

            conversacion.setEmpleado(conversacion.getPedido().getEmpleadoAsignado());

        }


        conversacionRepo.save(conversacion);

        if (destinatario.getEmail() != null && !destinatario.getEmail().isBlank()) {
            try {
                emailService.enviarNuevoMensajeChat(
                        destinatario.getEmail(),
                        "Nuevo mensaje sobre tu pedido #" + conversacion.getPedido().getId(),
                        "Tienes un nuevo mensaje en el chat del pedido #" + conversacion.getPedido().getId() + "."
                );
            } catch (Exception ex) {
                System.out.println("No se pudo enviar el correo del chat de pedido: " + ex.getMessage());
            }
        }


        return guardado;
    }

    @Transactional
    public Mensaje enviarMensajeAyuda(ConversacionChat conversacion, Usuario remitente,String texto) {

        if (conversacion == null) throw new RuntimeException("Falta conversación");
        if (remitente == null) throw new RuntimeException("Falta remitente");
        if (texto == null || texto.isBlank()) throw new RuntimeException("Escribe un mensaje");

        Usuario destinatario;

        if (remitente.getRol() == Rol.CLIENTE) {
            destinatario = conversacion.getAdmin() != null
                    ? conversacion.getAdmin()
                    : usuarioRepo.findFirstByRol(Rol.ADMINISTRADOR).orElse(null);
        } else {
            destinatario = conversacion.getCliente();
        }


        if (destinatario == null) throw new RuntimeException("No hay destinatario disponible");

        Mensaje m= new Mensaje();
        m.setConversacion(conversacion);
        m.setPedido(null);
        m.setRemitente(remitente);
        m.setDestinatario(destinatario);
        m.setContenido(texto.trim());
        m.setLeido(false);

        Mensaje guardado = mensajeRepo.save(m);

        conversacion.setUltimaActividad(LocalDateTime.now());

        if (remitente.getRol() == Rol.CLIENTE) {
            conversacion.setEstado(EstadoConversacionChat.PENDIENTE_STAFF);
        } else {
            conversacion.setEstado(EstadoConversacionChat.PENDIENTE_CLIENTE);
        }


        conversacionRepo.save(conversacion);

        if (destinatario.getEmail() != null && !destinatario.getEmail().isBlank()) {
            try {
                emailService.enviarNuevoMensajeChat(
                        destinatario.getEmail(),
                        "Nuevo mensaje en tu chat de ayuda",
                        "Tienes un nuevo mensaje en el centro de ayuda."
                );
            } catch (Exception ex) {
                System.out.println("No se pudo enviar el correo del chat de ayuda: " + ex.getMessage());
            }
        }


        return guardado;
    }

    @Transactional(readOnly = true)
    public LocalDateTime obtenerUltimaActividadConversacion(Long conversacionId) {
        return conversacionRepo.findById(conversacionId)
                .map(ConversacionChat::getUltimaActividad)
                .orElse(null);
    }


    @Transactional(readOnly=true)
    public boolean hayCambiosDesde(Long conversacionId, LocalDateTime ultimaFechaVista) {
        LocalDateTime ultimaActividad = obtenerUltimaActividadConversacion(conversacionId);


        if (ultimaActividad == null) {
            return false;
        }


        if (ultimaFechaVista == null) {
            return true;
        }

        return ultimaActividad.isAfter(ultimaFechaVista);
    }




    @Transactional
    public void marcarLeidos(Long conversacionId, Usuario yo) {
        List<Mensaje> mensajes =mensajeRepo.findByConversacion_IdOrderByTimestampAsc(conversacionId);

        for (Mensaje m : mensajes) {
            if (m.getDestinatario() != null && m.getDestinatario().getId().equals(yo.getId()) && !m.isLeido()) {
                m.setLeido(true);
                mensajeRepo.save(m);
            }
        }
    }
}