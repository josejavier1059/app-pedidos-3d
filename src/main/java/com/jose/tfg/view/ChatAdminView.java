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
import com.vaadin.flow.component.html.H2;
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


        setPadding(true);
        setSpacing(true);


        Usuario yo=usuarioActual();

        if (yo.getRol() ==Rol.CLIENTE) {
            pintarCliente(yo);

        } else {
            pintarAdmin(yo);
        }
    }



    private void pintarCliente(Usuario yo) {

        removeAll();

        H2 titulo= new H2("Centro de ayuda");

        Span ayuda = new Span("Aquí puedes hablar con administración si tienes dudas o problemas.");

        ConversacionChat conv = chatService.obtenerOcrearConversacionAyuda(yo);
        chatService.marcarLeidos(conv.getId(), yo);



        VerticalLayout chat=pintarChat(conv, yo);

        add(titulo, ayuda,chat);
    }


    private void pintarAdmin(Usuario yo) {

        removeAll();

        H2 titulo = new H2("Ayuda / Chat");
        Span ayuda =new Span("Bienvenido Al centro de ayuda, recuerda responder a los clientes con respeto");

        Grid<ConversacionChat> grid = new Grid<>(ConversacionChat.class, false);
        grid.addColumn(ConversacionChat::getId).setHeader("#").setAutoWidth(true);
        grid.addColumn(c -> c.getCliente() != null ? c.getCliente().getNombre() : "-").setHeader("Cliente").setAutoWidth(true);
        grid.addColumn(c -> c.getEstado() != null ? c.getEstado().name() : "-").setHeader("Estado").setAutoWidth(true);
        grid.addColumn(c -> c.getUltimaActividad() != null ? c.getUltimaActividad().format(fmt) : "-").setHeader("Última actividad").setAutoWidth(true);



        List<ConversacionChat> conversaciones= chatService.listarConversacionesAyudaAdmin();
        grid.setItems(conversaciones);

        VerticalLayout panelDerecho=new VerticalLayout();
        panelDerecho.setWidthFull();

        grid.addSelectionListener(e -> {

            panelDerecho.removeAll();
            ConversacionChat conv = e.getFirstSelectedItem().orElse(null);
            if (conv != null) {
                chatService.marcarLeidos(conv.getId(), yo);
                panelDerecho.add(pintarChat(conv, yo));
            }

        });


        HorizontalLayout fila = new HorizontalLayout(grid, panelDerecho);
        fila.setWidthFull();

        grid.setWidth("420px");

        add(titulo,ayuda, fila);
    }


    private VerticalLayout pintarChat(ConversacionChat conv, Usuario yo) {

        this.usuarioChatActual= yo;

        this.conversacionChatActual =conv;
        this.ultimaActividadVistaAyuda = null;

        VerticalLayout bloque = new VerticalLayout();
        bloque.setSpacing(true);
        bloque.setPadding(false);
        bloque.setWidthFull();

        listaChatAyuda =new Div();

        listaChatAyuda.setWidthFull();
        listaChatAyuda.getStyle().set("border","1px solid var(--lumo-contrast-10pct)");
        listaChatAyuda.getStyle().set("border-radius","10px");
        listaChatAyuda.getStyle().set("padding","12px");
        listaChatAyuda.getStyle().set("max-height","420px");
        listaChatAyuda.getStyle().set("overflow","auto");

        refrescarMensajesAyuda(listaChatAyuda, conv, yo);

        TextArea texto = new TextArea("Mensaje");
        texto.setWidthFull();
        texto.setMinHeight("120px");



        Button enviar = new Button("Enviar", e -> {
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

        bloque.add(listaChatAyuda, texto, enviar);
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
            lista.add(new Span("No hay mensajes todavía"));
        } else {
            for (Mensaje m : mensajes) {
                Div caja = new Div();
                String nombre = m.getRemitente() != null ? m.getRemitente().getNombre() : "Usuario";
                String fecha = m.getTimestamp() != null ? m.getTimestamp().format(fmt) : "-";

                caja.setText("[" + fecha + "] " + nombre + ": " + m.getContenido());
                caja.getStyle().set("padding","8px 10px");
                caja.getStyle().set("margin-bottom","8px");
                caja.getStyle().set("border-radius","8px");
                caja.getStyle().set("background",
                        m.getRemitente() != null && m.getRemitente().getId().equals(yo.getId())
                                ? "var(--lumo-primary-color-10pct)"
                                : "var(--lumo-contrast-5pct)");
                lista.add(caja);
            }
        }
        ultimaActividadVistaAyuda =chatService.obtenerUltimaActividadConversacion(conv.getId());

        lista.getElement().executeJs("this.scrollTop = this.scrollHeight;");
    }




    private Usuario usuarioActual() {
        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}