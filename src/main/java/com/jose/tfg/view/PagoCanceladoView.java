package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CheckoutService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

@Route(value="pago/cancelado", layout = MainLayout.class)
@PageTitle("Pago cancelado")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class PagoCanceladoView extends VerticalLayout implements BeforeEnterObserver {

    private final CheckoutService checkoutService;

    public PagoCanceladoView(CheckoutService checkoutService) {

        this.checkoutService =checkoutService;
        
        setPadding(true);

    
        setSpacing(true);
    }


    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        removeAll();

        add(new H2("Pago cancelado"));

        Map<String, List<String>> params = event.getLocation().getQueryParameters().getParameters();

        String sessionId =null;
        Long pedidoId = null;
        boolean reintento = false;

        if (params.containsKey("session_id") && !params.get("session_id").isEmpty()) {
            sessionId =params.get("session_id").get(0);
        }


        if (params.containsKey("pedido_id") && !params.get("pedido_id").isEmpty()) {
            try {
                pedidoId = Long.valueOf(params.get("pedido_id").get(0));
            } catch (Exception ignored) { }
        }

        if (params.containsKey("reintento") && !params.get("reintento").isEmpty()) {
            reintento = "1".equals(params.get("reintento").get(0));
        }


        try {
            if (!reintento && pedidoId != null) {
                checkoutService.marcarCheckoutCancelado(usuarioActual(), pedidoId, sessionId);
                add(new Span("El pago no se completó. Tu pedido sigue pendiente para que puedas pagarlo más tarde desde Mis pedidos."));
            } else {
                checkoutService.marcarCancelado(usuarioActual(), sessionId);
                add(new Span("El pago no se completó.Tu pedido sigue pendiente para que puedas intentarlo más tarde."));
            }
        } catch (Exception ignored) {
            if (!reintento && pedidoId != null) {
                add(new Span("El pago no se completó. Tu pedido sigue pendiente."));
            } else {
                add(new Span("El pago no se completó."));
            }
        }

        Button volver;

        if (!reintento && pedidoId != null) {
            volver = new Button("Ir a mis pedidos", e -> UI.getCurrent().navigate("mis-pedidos"));
        } else if (pedidoId != null) {
            Long finalPedidoId = pedidoId;
            volver = new Button("Volver al pedido", e -> UI.getCurrent().navigate("pedido/" + finalPedidoId));
        } else {
            volver = new Button("Ir a mis pedidos", e -> UI.getCurrent().navigate("mis-pedidos"));
        }

        add(volver);
    }

    private Usuario usuarioActual() {

        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {

            return ((SecurityUserDetails) p).getUsuario();
            
        }

        throw new RuntimeException("No hay usuario autenticado");
    }
}