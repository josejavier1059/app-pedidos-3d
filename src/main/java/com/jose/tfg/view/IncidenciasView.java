package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.EstadoIncidencia;
import com.jose.tfg.model.Incidencia;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.IncidenciaService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;



import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;



@Route(value= "incidencias", layout = MainLayout.class)
@PageTitle("Incidencias")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class IncidenciasView extends VerticalLayout implements BeforeEnterObserver {




    private final IncidenciaService incidenciaService;


    private final DateTimeFormatter fmt= DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public IncidenciasView(IncidenciaService incidenciaService) 
    {
        this.incidenciaService =incidenciaService;
        setPadding(true);
        setSpacing(true);
        setWidthFull();
    }



    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        removeAll();
        Usuario yo= usuarioActual();

        Long pedidoFiltroTmp = null;



        Map<String, List<String>> params =event.getLocation().getQueryParameters().getParameters();
        if (params.containsKey("pedido") && !params.get("pedido").isEmpty()) {
            try {
                pedidoFiltroTmp = Long.valueOf(params.get("pedido").get(0));
            } catch (Exception ignored) { }
        }



        final Long pedidoFiltro = pedidoFiltroTmp;

        String textoTitulo;
        if (pedidoFiltro != null && pedidoFiltro > 0) {
            textoTitulo ="Incidencias del pedido #" + pedidoFiltro;
        } else {
            textoTitulo = yo.getRol() == Rol.CLIENTE ? "Mis incidencias" : "Gestión de incidencias";
        }



        H2 titulo =new H2(textoTitulo);


        Grid<Incidencia> grid= new Grid<>(Incidencia.class, false);
        grid.addColumn(Incidencia::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(i -> i.getPedido() != null ? i.getPedido().getId() : null).setHeader("Pedido").setAutoWidth(true);
        grid.addColumn(i -> i.getTipo() != null ? i.getTipo().name() : "-").setHeader("Tipo").setAutoWidth(true);
        grid.addColumn(i -> i.getEstado() != null ? i.getEstado().name() : "-").setHeader("Estado").setAutoWidth(true);
        grid.addColumn(i -> i.getCreadoEn() != null ? i.getCreadoEn().format(fmt) : "-").setHeader("Creada").setAutoWidth(true);
        grid.addColumn(i -> i.getMotivo() != null ? i.getMotivo() : "-").setHeader("Motivo").setFlexGrow(1);



        VerticalLayout panel =new VerticalLayout();
        panel.setWidthFull();

        panel.setPadding(false);
        panel.setSpacing(true);

        grid.addSelectionListener(ev -> {

            panel.removeAll();
            Incidencia inc =ev.getFirstSelectedItem().orElse(null);
            if (inc != null) {
                panel.add(bloqueDetalle(inc, yo));
            }
        });


        List<Incidencia> lista;
        try {
            if (pedidoFiltro !=null && pedidoFiltro > 0) {
                lista = incidenciaService.listarPorPedidoSiPermite(pedidoFiltro, yo);
            } else {
                lista= incidenciaService.listarParaUsuario(yo);
            }
        } catch (Exception ex) 
        {
            Span s = new Span("No se pudieron cargar las incidencias: " + ex.getMessage());
            s.getStyle().set("color","crimson");
            add(titulo, s);

            return;
        }



        grid.setItems(lista);
        grid.setWidth("760px");

        HorizontalLayout fila= new HorizontalLayout(grid, panel);
        fila.setWidthFull();
        fila.setAlignItems(Alignment.START);
        fila.setSpacing(true);

        if (pedidoFiltro != null && pedidoFiltro > 0) {
            Button volverPedido = new Button("Volver al pedido", e ->
                    UI.getCurrent().navigate("pedido/" + pedidoFiltro));

            if (lista.isEmpty()) {
                add(titulo, new Span("Este pedido no tiene incidencias."), volverPedido);
                return;
            }

            add(titulo, fila,volverPedido);
            return;
        }

        add(titulo,fila);
    }



    private VerticalLayout bloqueDetalle(Incidencia inc, Usuario yo) {
        VerticalLayout box= new VerticalLayout();
        box.setSpacing(true);
        box.setPadding(true);
        box.getStyle()
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "10px");

        box.add(
                new Span("Incidencia #" + inc.getId()),
                new Span("Pedido: #" + (inc.getPedido() != null ? inc.getPedido().getId() : "-")),
                new Span("Tipo: " + (inc.getTipo() != null ? inc.getTipo().name() : "-")),
                new Span("Estado actual: " + (inc.getEstado() != null ? inc.getEstado().name() : "-")),
                new Span("Fecha: " + (inc.getCreadoEn() != null ? inc.getCreadoEn().format(fmt) : "-")),
                new Span("Motivo: " + (inc.getMotivo() != null ? inc.getMotivo() : "-"))
        );



        Span notaChat= new Span("La comunicación de est incidencia se hace en el chat del pedido.");
        notaChat.getStyle()
                .set("font-size", "0.92rem")
                .set("opacity", "0.8");

        Long pedidoIdTmp =inc.getPedido() != null ? inc.getPedido().getId() : null;

        final Long pedidoId = pedidoIdTmp;


        Button verPedido= new Button("Ver pedido", e -> {
            if (pedidoId != null) {
                UI.getCurrent().navigate("pedido/" + pedidoId);
            }
        });



        Button irChatPedido=new Button("Ir al chat del pedido", e -> {
            if (pedidoId != null) {
                UI.getCurrent().navigate("pedido/" + pedidoId);
            }
        });



        HorizontalLayout filaBotones = new HorizontalLayout(verPedido, irChatPedido);
        filaBotones.setSpacing(true);

        filaBotones.setPadding(false);
        filaBotones.setAlignItems(FlexComponent.Alignment.CENTER);

        box.add(notaChat, filaBotones);

        if (yo.getRol() != Rol.CLIENTE) {

            ComboBox<EstadoIncidencia> combo = new ComboBox<>("Cambiar estado");
            combo.setItems(EstadoIncidencia.values());
            combo.setValue(inc.getEstado());
            combo.setWidth("240px");

            Button guardar= new Button("Guardar estado", e -> {
                try {
                    incidenciaService.cambiarEstado(inc.getId(), combo.getValue(), yo);
                    Notification.show("Estado actualizado.", 2500, Notification.Position.TOP_CENTER);
                    UI.getCurrent().getPage().reload();
                } catch (Exception ex) {
                    Notification.show("No pude actualizar la incidencia: " + ex.getMessage(), 4000,Notification.Position.TOP_CENTER);
                }
            });

            box.add(combo, guardar);
        }


        return box;
    }

    private Usuario usuarioActual() {

        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails sud) return sud.getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}