package com.jose.tfg.view;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.PagoEstado;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CheckoutService;
import com.jose.tfg.service.EnvioDemoService;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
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
    private final EnvioDemoService envioDemoService;
    private final CheckoutService checkoutService;
    private final DateTimeFormatter fmt =DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Grid<Pedido> grid = new Grid<>(Pedido.class, false);

    public MisPedidosView(PedidoService pedidoService,EnvioDemoService envioDemoService,
                          CheckoutService checkoutService) {
        this.pedidoService= pedidoService;
        this.envioDemoService = envioDemoService;
        this.checkoutService = checkoutService;


        setPadding(true);


        setSpacing(true);

        add(new H2("Mis pedidos"));

        grid.addColumn(Pedido::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);

        grid.addColumn(p -> p.getFechaCreacion() !=null ? p.getFechaCreacion().format(fmt) : "-")
                .setHeader("Fecha").setAutoWidth(true);

        grid.addColumn(p -> pedidoService.getEstadoTextoCliente(p))
                .setHeader("Estado").setAutoWidth(true);

        grid.addColumn(p -> {
            PagoEstado ep = pedidoService.getEstadoPagoPedido(p.getId());
            return ep != null ? ep.name() : "-";
        }).setHeader("Pago").setAutoWidth(true);

        grid.addColumn(p -> p.getPrecioTotal() != null
                        ? p.getPrecioTotal().setScale(2, RoundingMode.HALF_UP) + " €"
                        : "-")
                .setHeader("Total").setAutoWidth(true);

        grid.addColumn(p -> p.getItems() !=null ? String.valueOf(p.getItems().size()) : "0")
                .setHeader("Items").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(p -> {
            Button ver =new Button("Ver", e -> UI.getCurrent().navigate("pedido/" + p.getId()));

            Button localizar = new Button("Localizar", e -> UI.getCurrent().navigate("pedido/" + p.getId() + "/localizar"));
            localizar.setEnabled(envioDemoService.etiquetaDePedidoSiPermite(usuarioActual(), p.getId()) != null);

            HorizontalLayout fila = new HorizontalLayout(ver);

            if (pedidoService.puedeClientePagarPedido(p, usuarioActual())) {
                Button pagar=new Button("Pagar con Stripe", e -> {
                    try {
                        String url = checkoutService.reintentarPagoStripe(usuarioActual(), p.getId());
                        UI.getCurrent().getPage().setLocation(url);
                    } catch (Exception ex) {
                        Notification.show("No pude iniciar el pago: " + ex.getMessage(),
                                4000,Notification.Position.TOP_CENTER);
                    }
                });
                fila.add(pagar);
            }

            if (pedidoService.puedeClienteCancelarPedido(p, usuarioActual())) {
                Button cancelar =new Button("Cancelar", e -> {
                    try {
                        pedidoService.cancelarPedidoCliente(p.getId(), usuarioActual());
                        Notification.show("Pedido cancelado.", 3000, Notification.Position.TOP_CENTER);
                        refrescar();
                    } catch (Exception ex) {
                        Notification.show("No pude cancelar el pedido: " + ex.getMessage(),
                                4000, Notification.Position.TOP_CENTER);
                    }
                });
                fila.add(cancelar);

            }

            fila.add(localizar);
            return fila;
            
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