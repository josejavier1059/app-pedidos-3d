package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.EnvioDemoService;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Route(value = "mis-trabajos", layout = MainLayout.class)
@PageTitle("Mis pedidos asignados")
@RolesAllowed({"EMPLEADO","ADMINISTRADOR"})
public class MisPedidosAsignadosView extends VerticalLayout {

    private final PedidoService pedidoService;
    private final EnvioDemoService envioDemoService;

    private final DateTimeFormatter fmt=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public MisPedidosAsignadosView(PedidoService pedidoService, EnvioDemoService envioDemoService) {

        this.pedidoService =pedidoService;
        this.envioDemoService = envioDemoService;

        setPadding(true);


        setSpacing(true);

        add(new H2("Mis pedidos asignados"));

        Span ayuda = new Span("Estos son los pedidos que te has asignado. Entra en uno para ver los modelos");
        ayuda.getStyle().set("opacity","0.8");

        Grid<Pedido> grid =new Grid<>(Pedido.class, false);

        grid.addColumn(Pedido::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);

        grid.addColumn(p -> p.getFechaCreacion() !=null ? p.getFechaCreacion().format(fmt) : "-")
                .setHeader("Fecha").setAutoWidth(true);

        grid.addColumn(p -> p.getEstado() !=null ? p.getEstado().name() : "-")
                .setHeader("Estado").setAutoWidth(true);

        grid.addColumn(p -> p.getCliente() != null ? p.getCliente().getEmail() : "-")
                .setHeader("Cliente").setAutoWidth(true);

        grid.addColumn(p -> p.getPrecioTotal() != null ? (p.getPrecioTotal().setScale(2) + " €") : "-")
                .setHeader("Total").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(p -> {
            Button ver= new Button("Abrir", e -> UI.getCurrent().navigate("pedido/" + p.getId()));

            Button envio = new Button("Envío", e -> UI.getCurrent().navigate("empleado/envio/" + p.getId()));

            Button localizar = new Button("Seguimiento", e -> UI.getCurrent().navigate("pedido/" + p.getId() + "/localizar"));
            localizar.setEnabled(envioDemoService.etiquetaDePedidoSiPermite(usuarioActual(), p.getId()) != null);

            return new HorizontalLayout(ver, envio, localizar);
        })).setHeader("").setAutoWidth(true).setFlexGrow(0);

        add(ayuda,grid);

        refrescar(grid);
    }

    private void refrescar(Grid<Pedido> grid) {
        Usuario u=usuarioActual();
        
        List<Pedido> pedidos= pedidoService.listarAsignadosA(u);
        grid.setItems(pedidos);
    }

    private Usuario usuarioActual() {
        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}