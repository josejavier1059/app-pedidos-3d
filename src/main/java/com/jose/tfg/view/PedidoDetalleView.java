package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.PedidoEstado;
import com.jose.tfg.model.PedidoItem;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.format.DateTimeFormatter;



@Route(value = "pedido/:id", layout =MainLayout.class)
@PageTitle("Pedido")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class PedidoDetalleView extends VerticalLayout implements BeforeEnterObserver {

    private final PedidoService pedidoService;

    private final DateTimeFormatter fmt =DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public PedidoDetalleView(PedidoService pedidoService) {
        this.pedidoService =pedidoService;

        setPadding(true);
        setSpacing(true);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        removeAll();


        Long id =null;
        try {

            id =Long.valueOf(event.getRouteParameters().get("id").orElse("0"));

        } catch (Exception ignored) { }

        if (id == null || id <= 0) {
            Span s = new Span("ID de pedido inválido.");
            s.getStyle().set("color","crimson");
            add(s);
            return;
        }


        Usuario yo= usuarioActual();



        Pedido pedido =pedidoService.verPedidoSiPermite(yo, id);

        if (pedido == null) {

            Span s= new Span("No tienes permiso para ver este pedido (o no existe).");
            s.getStyle().set("color","crimson");
            add(s);
            return;

        }

        H2 titulo =new H2("Pedido #" + pedido.getId());

        Span info =new Span(
                "Fecha: " + (pedido.getFechaCreacion() !=null ? pedido.getFechaCreacion().format(fmt) : "-")
                        + " | Estado: " + (pedido.getEstado() != null ? pedido.getEstado().name() : "-") + " | Total: " + (pedido.getPrecioTotal() !=null ? pedido.getPrecioTotal().setScale(2) + " €" : "-")
        );

        Span asignado =new Span("Asignado a: " + (pedido.getEmpleadoAsignado() == null ? "—" : pedido.getEmpleadoAsignado().getNombre()));

        asignado.getStyle().set("opacity","0.85");

        boolean puedeOperarComoEmpleado =
                yo.getRol() ==Rol.ADMINISTRADOR
                        || (yo.getRol()== Rol.EMPLEADO && pedido.getEmpleadoAsignado()!= null
                        && pedido.getEmpleadoAsignado().getId().equals(yo.getId()));


        HorizontalLayout bloqueEstado =new HorizontalLayout();

        bloqueEstado.setSpacing(true);

        bloqueEstado.setAlignItems(Alignment.END);

        if (puedeOperarComoEmpleado) {

            ComboBox<PedidoEstado> comboEstado =new ComboBox<>("Cambiar estado");
            comboEstado.setItems(PedidoEstado.values());

            comboEstado.setValue(pedido.getEstado());


            comboEstado.setWidth("260px");

            Button guardarEstado =new Button("Guardar", e -> {
                try {

                    pedidoService.cambiarEstado(pedido.getId(), yo,comboEstado.getValue());

                    Notification.show("Estado actualizado.",2500, Notification.Position.TOP_CENTER);


                    UI.getCurrent().navigate("pedido/" + pedido.getId());



                } catch (Exception ex) {
                    Notification.show("No pude cambiar el estado: " + ex.getMessage(),
                            4000, Notification.Position.TOP_CENTER);
                }
            });

            bloqueEstado.add(comboEstado,guardarEstado);
        }



        Grid<PedidoItem> grid =new Grid<>(PedidoItem.class,false);

        grid.addColumn(new ComponentRenderer<Component, PedidoItem>(it -> {
            Long mid = it.getModelo() !=null ? it.getModelo().getId() : null;

            Image img = new Image(mid !=null ? ("/files/preview/" + mid) : "", "mini");

            img.setWidth("64px");
            img.setHeight("64px");


            img.getStyle().set("object-fit","cover");
            img.getStyle().set("border-radius","10px");
            return img;
        })).setHeader("Mini").setAutoWidth(true).setFlexGrow(0);

        grid.addColumn(it -> it.getModelo() !=null ? it.getModelo().getNombre() : "-")
                .setHeader("Modelo").setAutoWidth(true).setFlexGrow(1);

        grid.addColumn(it -> {
            if (it.getMaterial() ==null) return "-";
            return it.getMaterial().getTipo() + " / " + it.getMaterial().getColor();
        }).setHeader("Material").setAutoWidth(true);

        grid.addColumn(PedidoItem::getCantidad).setHeader("Cant.").setAutoWidth(true);


        grid.addColumn(it -> it.getPrecioLinea() !=null ? (it.getPrecioLinea().setScale(2) + " €") : "-")
                .setHeader("Precio").setAutoWidth(true);


        grid.addColumn(it -> it.getEstadoGeneracion()!=null ? it.getEstadoGeneracion() : "-").setHeader("Gen. STL").setAutoWidth(true);




        grid.addColumn(new ComponentRenderer<>(it -> {
            Button verModelo = new Button("Ver modelo", e -> {

                if (it ==null) return;




                if (yo.getRol() == Rol.CLIENTE) {
                    if (it.getModelo() != null) UI.getCurrent().navigate("modelo/" + it.getModelo().getId());
                    return;
                }



                if (it.getId() != null) {

                    UI.getCurrent().navigate("empleado/item/" + it.getId());

                } else if (it.getModelo() != null) {
                    UI.getCurrent().navigate("modelo/" + it.getModelo().getId());
                }
            });




            Button generar = new Button("Generar STL final", e -> {
                Notification.show("Esto se programa más adelante", 2500, Notification.Position.TOP_CENTER);
            });



            Button descargar = new Button("Descargar STL", e -> {
                Notification.show("Aún no está listo (pendiente de STL final).", 2500, Notification.Position.TOP_CENTER);
            });


            generar.setVisible(puedeOperarComoEmpleado);
            descargar.setVisible(puedeOperarComoEmpleado);


            HorizontalLayout fila =new HorizontalLayout(verModelo, generar, descargar);
            fila.setSpacing(true);


            fila.setPadding(false);
            return fila;

        })).setHeader("Acciones").setAutoWidth(true).setFlexGrow(0);

        grid.setItems(pedido.getItems());

        Button volver =new Button("Volver", e -> {
            if (yo.getRol()== Rol.CLIENTE) UI.getCurrent().navigate("mis-pedidos");
            else if (yo.getRol()==Rol.EMPLEADO) UI.getCurrent().navigate("mis-trabajos");
            else UI.getCurrent().navigate("pedidos");
        });



        add(titulo,info, asignado,bloqueEstado, grid, volver);
    }



    private Usuario usuarioActual() {

        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");

    }




}
