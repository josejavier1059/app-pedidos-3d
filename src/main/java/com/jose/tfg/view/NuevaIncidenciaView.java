package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.TipoIncidencia;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.IncidenciaService;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

@Route(value ="pedido/:id/incidencia/nueva", layout = MainLayout.class)
@PageTitle("Nueva incidencia")
@RolesAllowed({"CLIENTE"})
public class NuevaIncidenciaView extends VerticalLayout implements BeforeEnterObserver {


    private final IncidenciaService incidenciaService;
    private final PedidoService pedidoService;
    private Long pedidoId;



    public NuevaIncidenciaView(IncidenciaService incidenciaService,PedidoService pedidoService) {
        this.incidenciaService = incidenciaService;
        this.pedidoService = pedidoService;

        setPadding(false);
        setSpacing(false);
        setWidthFull();
        
        addClassName("isla-pagina");
    }



    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        removeAll();

        try {
            pedidoId = Long.valueOf(event.getRouteParameters().get("id").orElse("0"));
        } catch (Exception ex) {
            pedidoId = 0L;
        }


        if (pedidoId == null || pedidoId <= 0) {
            add(avisoBloque("ID de pedido inválido.", null));
            return;
        }

        Usuario yo = usuarioActual();
        Pedido pedido =pedidoService.verPedidoSiPermite(yo, pedidoId);
        if (pedido == null) {
            add(avisoBloque("No puedes abrir incidencias para este pedido.", null));
            return;
        }

        if (!pedidoService.puedeClienteAbrirIncidencia(pedido, yo)) {
            Button volver = BloquesVista.botonSecundario("Volver al pedido");
            volver.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate("pedido/" + pedidoId)));

            add(avisoBloque("No se puede abrir una incidencia para este pedido.", volver));
            return;
        }

        Div cabecera = new Div();
        cabecera.addClassName("incidencias-cabecera");
        cabecera.add(
                BloquesVista.titulo("Abrir incidencia"),
                BloquesVista.subtitulo("Describe qué ha pasado con el pedido #" + pedidoId + ". Quedará asociada al pedido para poder revisarla después.")
        );

        ComboBox<TipoIncidencia> tipo =new ComboBox<>("Tipo");
        tipo.setItems(TipoIncidencia.values());
        tipo.setWidthFull();
        tipo.setPlaceholder("Selecciona un tipo");

        TextArea motivo = new TextArea("Cuéntanos qué ha pasado");
        motivo.setWidthFull();
        motivo.setMinHeight("180px");
        motivo.setPlaceholder("Ejemplo: el modelo llegó roto, quiero revisar el pedido, hay un retraso, etc.");


        Button crear = BloquesVista.botonPrincipal("Crear incidencia");
        crear.addClickListener(e -> {
            try {
                incidenciaService.crearIncidenciaCliente(
                        pedidoId,
                        usuarioActual(),
                        tipo.getValue(),
                        motivo.getValue()
                );
                Notification.show("Incidencia creada correctamente.", 2500,Notification.Position.TOP_CENTER);
                getUI().ifPresent(ui -> ui.navigate("incidencias"));
            } catch (Exception exx) {
                Notification.show("No pude crear la incidencia: " + exx.getMessage(),4000, Notification.Position.TOP_CENTER);
            }
        });

        Button volver =BloquesVista.botonSecundario("Volver al pedido");
        volver.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate("pedido/" + pedidoId)));

        HorizontalLayout acciones = new HorizontalLayout(crear,volver);
        acciones.setPadding(false);
        acciones.setSpacing(true);

        acciones.setAlignItems(FlexComponent.Alignment.CENTER);
        acciones.addClassName("incidencia-acciones");

        Div formulario = new Div();
        formulario.addClassName("incidencia-formulario-card");
        formulario.add(
                tituloPanel("Datos de la incidencia"),
                textoPanel("Estos datos ayudan al empleado o administrador a revisar el problema sin perder el contexto del pedido."),
                tipo,
                motivo,
                acciones
        );

        Div lateral = new Div();
        lateral.addClassName("incidencia-ayuda-card");
        lateral.add(
                tituloPanel("Antes de enviarla"),
                punto("Comprueba que el motivo explica bien el problema."),
                punto("Después podrás seguir la conversación desde el chat del pedido."),
                punto("Si se acepta una reimpresión o devolución, se gestionará desde el pedido.")
        );

        Div layout =new Div();
        layout.addClassName("nueva-incidencia-layout");
        layout.add(formulario,lateral);

        add(cabecera, layout);
    }




    private Div avisoBloque(String texto, Button boton) {
        Div caja =new Div();
        caja.addClassName("incidencias-vacio");
        caja.add(BloquesVista.titulo("Nueva incidencia"), new Span(texto));
        if (boton != null) {
            caja.add(boton);
        }
        return caja;
    }



    private Div tituloPanel(String texto) {
        Div t =new Div();
        t.setText(texto);
        t.addClassName("perfil-panel-titulo");
        return t;
    }

    private Span textoPanel(String texto) {
        Span s = new Span(texto);
        s.addClassName("incidencia-nota");
        return s;
    }

    private Div punto(String texto) {
        Div p =new Div();
        
        p.addClassName("incidencia-punto-ayuda");
        p.setText(texto);
        return p;
    }



    private Usuario usuarioActual() {
        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails sud) return sud.getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}
