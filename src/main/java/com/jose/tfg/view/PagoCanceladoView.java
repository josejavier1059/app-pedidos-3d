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
import com.vaadin.flow.router.*;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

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

        add(new H2("Pago cancelado"));


        add(new Span("No pasa nada. Tu carrito sigue ahí y puedes intentarlo de nuevo."));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        Map<String, java.util.List<String>> params = event.getLocation().getQueryParameters().getParameters();

        String sessionId =null;


        if (params.containsKey("session_id") && !params.get("session_id").isEmpty()) {
            sessionId =params.get("session_id").get(0);
        }



        try {
            checkoutService.marcarCancelado(usuarioActual(), sessionId);
        } catch (Exception ignored) { }


        Button volver =new Button("Volver al carrito", e -> UI.getCurrent().navigate("carrito"));

        add(volver);
    }

    private Usuario usuarioActual() {

        Object p=SecurityContextHolder.getContext().getAuthentication().getPrincipal();


        if (p instanceof SecurityUserDetails) {

            return ((SecurityUserDetails) p).getUsuario();

        }

        throw new RuntimeException("No hay usuario autenticado");
    }
}
