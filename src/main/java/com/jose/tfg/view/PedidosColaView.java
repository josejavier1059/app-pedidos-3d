package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.PedidoEstado;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import com.jose.tfg.model.PedidoAccion;


@Route(value = "pedidos", layout =MainLayout.class)
@PageTitle("Pedidos")
@RolesAllowed({"EMPLEADO","ADMINISTRADOR"})
public class PedidosColaView extends VerticalLayout {

    private final PedidoService pedidoService;

    private final DateTimeFormatter fmt =DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Grid<Pedido> grid;


    private Checkbox soloSinAsignar;


    private ComboBox<PedidoEstado> filtroEstado;

    public PedidosColaView(PedidoService pedidoService) {
        this.pedidoService =pedidoService;

        setPadding(true);

        setSpacing(true);


        add(new H2("Pedidos (cola)"));

        Span ayuda = new Span("Aquí salen todos los pedidos por fecha. Si un pedido está libre, puedes asignártelo.");


        ayuda.getStyle().set("opacity","0.8");


        soloSinAsignar =new Checkbox("Solo sin asignar");

        soloSinAsignar.setValue(true);

        filtroEstado =new ComboBox<>("Estado");
        filtroEstado.setItems(PedidoEstado.values());
        filtroEstado.setClearButtonVisible(true);
        filtroEstado.setPlaceholder("Todos");

        Button refrescar= new Button("Refrescar", e -> refrescar());

        HorizontalLayout barraFiltros =new HorizontalLayout(soloSinAsignar, filtroEstado, refrescar);

        barraFiltros.setAlignItems(Alignment.END);


        soloSinAsignar.addValueChangeListener(e -> refrescar());
        filtroEstado.addValueChangeListener(e -> refrescar());


        grid =new Grid<>(Pedido.class, false);


        grid.addColumn(Pedido::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);


        grid.addColumn(p -> p.getFechaCreacion() != null ? p.getFechaCreacion().format(fmt) : "-")
                .setHeader("Fecha").setAutoWidth(true);



        grid.addColumn(p -> p.getCliente()!= null ? p.getCliente().getEmail() : "-").setHeader("Cliente").setAutoWidth(true);


        grid.addColumn(p -> p.getEstado() != null ? p.getEstado().name() : "-").setHeader("Estado").setAutoWidth(true);

        grid.addColumn(p -> p.getPrecioTotal() != null ? (p.getPrecioTotal().setScale(2) + " €") : "-").setHeader("Total").setAutoWidth(true);

        grid.addColumn(p -> p.getEmpleadoAsignado() ==null ? "—" : p.getEmpleadoAsignado().getNombre())
                .setHeader("Asignado a").setAutoWidth(true);




        grid.addColumn(new ComponentRenderer<>(p -> {

            Button ver= new Button("Ver", e -> UI.getCurrent().navigate("pedido/" + p.getId()));



            Button asignar = new Button("Asignarmelo", e -> {
                try {

                    Pedido actualizado =pedidoService.asignarmePedido(p.getId(), usuarioActual());


                    if (actualizado.getEmpleadoAsignado() !=null
                            && actualizado.getEmpleadoAsignado().getId().equals(usuarioActual().getId())) {
                        Notification.show("Pedido #" + p.getId() + " asignado.", 2500, Notification.Position.TOP_CENTER);
                    } else {
                        Notification.show("Ese pedido ya estaba asignado.", 2500, Notification.Position.TOP_CENTER);
                    }


                    refrescar();

                } catch (Exception ex) {
                    Notification.show("No pude asignar: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            });


            boolean puedeAsignar = p.getEmpleadoAsignado() == null
                    && pedidoService.accionesDisponibles(p.getId(), usuarioActual()).contains(PedidoAccion.ASIGNARME);
            asignar.setVisible(p.getEmpleadoAsignado() == null);
            asignar.setEnabled(puedeAsignar);

            if (!puedeAsignar && p.getEmpleadoAsignado() == null) {
                asignar.setText("Pago pendiente");
            }

            HorizontalLayout fila =new HorizontalLayout(ver, asignar);
            fila.setSpacing(true);
            fila.setPadding(false);

            return fila;
        })).setHeader("").setAutoWidth(true).setFlexGrow(0);


        add(ayuda,barraFiltros, grid);



        refrescar();
    }







    private void refrescar() {


        List<Pedido> base;

        if (soloSinAsignar.getValue() !=null && soloSinAsignar.getValue()) {
            base =pedidoService.listarSinAsignar();
        } else {
            base=pedidoService.listarTodosOrdenFecha();
        }






        PedidoEstado est =filtroEstado.getValue();
        if (est != null) {
            List<Pedido> filtrada =new ArrayList<>();
            for (Pedido p : base) {
                if (p.getEstado()== est) filtrada.add(p);
            }
            base=filtrada;

        }


        grid.setItems(base);
    }

    private Usuario usuarioActual() {

        Object p = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");

    }
}
