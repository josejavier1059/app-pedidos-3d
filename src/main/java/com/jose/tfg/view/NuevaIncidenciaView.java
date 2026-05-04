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
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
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

        setPadding(true);
        setSpacing(true);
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
            add(new Span("ID de pedido inválido."));
            return;
        }

        Pedido pedido =pedidoService.verPedidoSiPermite(usuarioActual(), pedidoId);
        if (pedido == null) {
            add(new Span("No puedes abrir incidencias para este pedido."));
            return;
        }

        if (!pedidoService.puedeClienteAbrirIncidencia(pedido, usuarioActual())) {
            add(new Span("No se puede abrir una incidencia para este pedido."));
            Button volver = new Button("Volver al pedido", e -> getUI().ifPresent(ui -> ui.navigate("pedido/" + pedidoId)));
            add(volver);
            return;
        }

        H2 titulo= new H2("Abrir incidencia del pedido #" + pedidoId);

        ComboBox<TipoIncidencia> tipo =new ComboBox<>("Tipo");
        tipo.setItems(TipoIncidencia.values());
        tipo.setWidth("320px");

        TextArea motivo = new TextArea("Cuéntanos qué ha pasado");
        motivo.setWidthFull();
        motivo.setMinHeight("180px");


        Button crear = new Button("Crear incidencia", e -> {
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

        Button volver =new Button("Volver al pedido", e -> getUI().ifPresent(ui -> ui.navigate("pedido/" + pedidoId)));

        add(titulo,tipo, motivo, crear, volver);
    }


    private Usuario usuarioActual() {
        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails sud) return sud.getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}