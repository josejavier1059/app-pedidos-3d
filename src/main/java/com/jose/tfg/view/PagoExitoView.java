package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Pedido;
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

@Route(value="pago/exito", layout = MainLayout.class)
@PageTitle("Pago OK")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class PagoExitoView extends VerticalLayout implements BeforeEnterObserver {

    private final CheckoutService checkoutService;

    public PagoExitoView(CheckoutService checkoutService) {
        this.checkoutService= checkoutService;

        setPadding(true);


        setSpacing(true);

        add(new H2("Pago completado"));
    }



    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        Map<String, java.util.List<String>> params = event.getLocation().getQueryParameters().getParameters();

        String sessionId =null;



        if (params.containsKey("session_id") && !params.get("session_id").isEmpty()) {

            sessionId =params.get("session_id").get(0);

        }

        if (sessionId == null || sessionId.isBlank()) {
            Span s=new Span("Falta session_id,no puedo verificar el pago.");
            s.getStyle().set("color","crimson");
            add(s);
            return;
        }




        try {

            Pedido p = checkoutService.confirmarPagoStripe(usuarioActual(), sessionId);

            Span ok = new Span("Perfecto. Pedido #" + p.getId() + " creado y pagado.");


            ok.getStyle().set("font-weight","700");


            Button volver =new Button("Volver al inicio", e -> UI.getCurrent().navigate("inicio"));

            add(ok,volver);

        } catch (Exception ex) {

            Span s = new Span("No pude confirmar el pago: " + ex.getMessage());
            s.getStyle().set("color","crimson");


            Button volver = new Button("Volver al carrito", e -> UI.getCurrent().navigate("carrito"));

            add(s, volver);
        }
    }



    private Usuario usuarioActual() {

        Object p= SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) p).getUsuario();
        }

        throw new RuntimeException("No hay usuario autenticado");
    }
}
