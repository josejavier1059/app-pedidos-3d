package com.jose.tfg.view;
import java.time.LocalDateTime;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.ConversacionChat;
import com.jose.tfg.model.Mensaje;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import com.jose.tfg.service.ChatService;
import com.jose.tfg.view.componentes.BloquesVista;
import java.time.format.DateTimeFormatter;
import java.util.List;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
@Route(value ="ayuda", layout= MainLayout.class)
@PageTitle("Ayuda")
@RolesAllowed({"CLIENTE","ADMINISTRADOR"})
public class ChatAdminView extends VerticalLayout {

    private final ChatService chatService;
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private Usuario usuarioChatActual;
    private ConversacionChat conversacionChatActual;
    private Div listaChatAyuda;
    private LocalDateTime ultimaActividadVistaAyuda;



    public ChatAdminView(ChatService chatService) {


        this.chatService= chatService;


        setPadding(false);
        setSpacing(false);
        setWidthFull();
        
        addClassName("isla-pagina");


        Usuario yo=usuarioActual();

        if (yo.getRol() ==Rol.CLIENTE) {
            pintarCliente(yo);

        } else {
            pintarAdmin(yo);
        }
    }



    private void pintarCliente(Usuario yo) {

        removeAll();

        Div cabecera = new Div();
        cabecera.addClassName("incidencias-cabecera");
        cabecera.add(
                BloquesVista.titulo("Centro de ayuda"),
                BloquesVista.subtitulo("Habla con administración si tienes dudas sobre pedidos, pagos, envíos o incidencias.")
        );

        ConversacionChat conv = chatService.obtenerOcrearConversacionAyuda(yo);
        chatService.marcarLeidos(conv.getId(), yo);



        VerticalLayout chat=pintarChat(conv, yo);

        Div layout = new Div();
        layout.addClassName("ayuda-cliente-layout");
        layout.add(chat, cajaConsejosCliente());

        add(cabecera,layout);
    }


    private void pintarAdmin(Usuario yo) {

        removeAll();

        Div cabecera = new Div();

        cabecera.addClassName("incidencias-cabecera");
        cabecera.add(
                BloquesVista.titulo("Ayuda / Chat"),
                BloquesVista.subtitulo("Responde las conversaciones de ayuda abiertas por los clientes.")
        );

        Grid<ConversacionChat> grid = new Grid<>(ConversacionChat.class, false);
        grid.addColumn(ConversacionChat::getId).setHeader("#").setAutoWidth(true);
        grid.addColumn(c -> c.getCliente() != null ? c.getCliente().getNombre() : "-").setHeader("Cliente").setAutoWidth(true);
        grid.addColumn(c -> c.getEstado() != null ? c.getEstado().name() : "-").setHeader("Estado").setAutoWidth(true);
        grid.addColumn(c -> c.getUltimaActividad() != null ? c.getUltimaActividad().format(fmt) : "-").setHeader("Última actividad").setAutoWidth(true);
        grid.addClassName("tabla-incidencias");



        List<ConversacionChat> conversaciones= chatService.listarConversacionesAyudaAdmin();
        grid.setItems(conversaciones);

        VerticalLayout panelDerecho=new VerticalLayout();
        panelDerecho.setWidthFull();
        panelDerecho.setPadding(false);
        panelDerecho.setSpacing(true);
        panelDerecho.addClassName("ayuda-panel-chat");
        panelDerecho.add(avisoSeleccionChat());

        grid.addSelectionListener(e -> {

            panelDerecho.removeAll();
            ConversacionChat conv = e.getFirstSelectedItem().orElse(null);
            if (conv != null) {
                chatService.marcarLeidos(conv.getId(), yo);
                panelDerecho.add(pintarChat(conv, yo));
            } else {

                panelDerecho.add(avisoSeleccionChat());

            }

        });


        HorizontalLayout fila = new HorizontalLayout(grid, panelDerecho);
        fila.setWidthFull();
        fila.addClassName("ayuda-admin-layout");

        grid.setWidth("460px");

        if (conversaciones.isEmpty()) {
            Div vacio =new Div();
            vacio.addClassName("incidencias-vacio");
            vacio.add(new Span("No hay conversaciones de ayuda abiertas ahora mismo."));
            add(cabecera,vacio);
            return;
        }

        add(cabecera, fila);
    }


    private VerticalLayout pintarChat(ConversacionChat conv, Usuario yo) {

        this.usuarioChatActual= yo;

        this.conversacionChatActual =conv;
        this.ultimaActividadVistaAyuda = null;

        VerticalLayout bloque = new VerticalLayout();
        bloque.setSpacing(true);
        bloque.setPadding(false);
        bloque.setWidthFull();
        bloque.addClassName("ayuda-chat-card");

        Div tituloChat = new Div();
        tituloChat.addClassName("ayuda-chat-titulo");
        tituloChat.setText("Conversación #" + conv.getId());

        listaChatAyuda =new Div();

        listaChatAyuda.setWidthFull();
        listaChatAyuda.addClassName("ayuda-lista-mensajes");

        refrescarMensajesAyuda(listaChatAyuda, conv, yo);

        TextArea texto = new TextArea("Mensaje");
        texto.setWidthFull();
        texto.setMinHeight("120px");
        texto.setPlaceholder("Escribe aquí la respuesta...");



        Button enviar = BloquesVista.botonPrincipal("Enviar");
        enviar.addClickListener(e -> {
            try {
                chatService.enviarMensajeAyuda(conv, yo, texto.getValue());
                chatService.marcarLeidos(conv.getId(), yo);
                texto.clear();
                refrescarMensajesAyuda(listaChatAyuda, conv, yo);
                Notification.show("Mensaje enviado.", 2500, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("No pude enviar el mensaje: " + ex.getMessage(), 3500, Notification.Position.TOP_CENTER);
            }
        });

        bloque.add(tituloChat, listaChatAyuda, texto, enviar);
        return bloque;
    }


    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);

        UI ui = attachEvent.getUI();
        ui.setPollInterval(5000);

        ui.addPollListener(e -> {
            if (listaChatAyuda != null && conversacionChatActual != null && usuarioChatActual != null) {
                boolean hayCambios = chatService.hayCambiosDesde(
                        conversacionChatActual.getId(),
                        ultimaActividadVistaAyuda
                );

                if (hayCambios) {

                    refrescarMensajesAyuda(listaChatAyuda, conversacionChatActual, usuarioChatActual);

                }
            }
        });
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {

        UI ui= detachEvent.getUI();
        ui.setPollInterval(-1);
        super.onDetach(detachEvent);

    }


    private void refrescarMensajesAyuda(Div lista, ConversacionChat conv, Usuario yo) {
        lista.removeAll();

        List<Mensaje> mensajes= chatService.listarMensajes(conv.getId());

        if (mensajes.isEmpty()) {
            Span vacio =new Span("No hay mensajes todavía");
            vacio.addClassName("ayuda-mensaje-vacio");
            lista.add(vacio);
        } else {
            for (Mensaje m : mensajes) {
                Div caja = new Div();
                String nombre = m.getRemitente() != null ? m.getRemitente().getNombre() : "Usuario";
                String fecha = m.getTimestamp() != null ? m.getTimestamp().format(fmt) : "-";

                Span meta =new Span(nombre + " · " + fecha);
                meta.addClassName("ayuda-mensaje-meta");

                Span contenido = new Span(m.getContenido());
                contenido.addClassName("ayuda-mensaje-texto");

                caja.add(meta,contenido);
                caja.addClassName("ayuda-mensaje");
                caja.addClassName(m.getRemitente() != null && m.getRemitente().getId().equals(yo.getId())
                        ? "ayuda-mensaje-propio"
                        : "ayuda-mensaje-otro");
                lista.add(caja);
            }
        }
        ultimaActividadVistaAyuda =chatService.obtenerUltimaActividadConversacion(conv.getId());

        lista.getElement().executeJs("this.scrollTop = this.scrollHeight;");
    }


    private Div cajaConsejosCliente() {
        Div caja =new Div();
        caja.addClassName("incidencia-ayuda-card");
        caja.add(
                tituloConsejo("Consejos"),
                punto("Si el problema pertenece a un pedido concreto, indica el número del pedido."),
                punto("Para roturas, retrasos o reimpresiones, también puedes abrir una incidencia desde el pedido."),
                punto("El chat se actualiza automáticamente cada pocos segundos.")
        );
        return caja;
    }

    private Div avisoSeleccionChat() {
        Div aviso =new Div();
        aviso.addClassName("incidencia-seleccion-vacia");
        aviso.add(new Span("Selecciona una conversación para leerla y responder."));
        return aviso;
    }



    private Div tituloConsejo(String texto) {
        Div t =new Div();
        t.setText(texto);
        t.addClassName("perfil-panel-titulo");
        return t;
    }


    private Div punto(String texto) {
        Div p = new Div();
        p.addClassName("incidencia-punto-ayuda");
        p.setText(texto);
        return p;
    }




    private Usuario usuarioActual() {
        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}
