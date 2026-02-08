package com.jose.tfg.view;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Route(value = "mis-pedidos", layout = MainLayout.class)
@PageTitle("Mis pedidos")
@RolesAllowed({"CLIENTE"})
public class MisPedidosView extends VerticalLayout implements AfterNavigationObserver {

    private final PedidoService pedidoService;
    private final DateTimeFormatter fmt =DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Grid<Pedido> grid = new Grid<>(Pedido.class, false);

    public MisPedidosView(PedidoService pedidoService) {
        this.pedidoService= pedidoService;

        setPadding(true);


        setSpacing(true);

        add(new H2("Mis pedidos"));

        grid.addColumn(Pedido::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);


        grid.addColumn(p -> p.getFechaCreacion() !=null ? p.getFechaCreacion().format(fmt) : "-")
                .setHeader("Fecha").setAutoWidth(true);


        grid.addColumn(p -> p.getEstado() != null ? p.getEstado().name() : "-")
                .setHeader("Estado").setAutoWidth(true);

        grid.addColumn(p -> p.getPrecioTotal() != null
                        ? p.getPrecioTotal().setScale(2, RoundingMode.HALF_UP) + " €"
                        : "-")
                .setHeader("Total").setAutoWidth(true);


        grid.addColumn(p -> p.getItems() !=null ? String.valueOf(p.getItems().size()) : "0")
                .setHeader("Items").setAutoWidth(true);



        grid.addColumn(new ComponentRenderer<>(p -> {
            Button ver =new Button("Ver", e -> UI.getCurrent().navigate("pedido/" + p.getId()));
            return new HorizontalLayout(ver);
        })).setHeader("").setAutoWidth(true).setFlexGrow(0);


        add(grid);
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        refrescar();
    }



    private void refrescar() {
        List<Pedido> pedidos= pedidoService.listarPedidosUsuario(usuarioActual());
        grid.setItems(pedidos);
    }



    private Usuario usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth ==null || auth.getPrincipal() == null) {
            throw new RuntimeException("No hay usuario autenticado");
        }


        Object p =auth.getPrincipal();
        if (p instanceof SecurityUserDetails sud) return sud.getUsuario();

        throw new RuntimeException("Principal inesperado: " + p.getClass().getName());
    }
}
