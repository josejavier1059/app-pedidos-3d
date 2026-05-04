package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.CarritoItem;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CarritoService;
import com.jose.tfg.service.CheckoutService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;

@Route(value="checkout", layout= MainLayout.class)
@PageTitle("Finalizar compra")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class CheckoutView extends VerticalLayout {

    private final CarritoService carritoService;
    private final CheckoutService checkoutService;

    public CheckoutView(CarritoService carritoService,CheckoutService checkoutService) {

        this.carritoService =carritoService;
        this.checkoutService=checkoutService;

        setPadding(true);


        setSpacing(true);

        Button volverCarritoArriba = new Button("Volver al carrito", e -> UI.getCurrent().navigate("carrito"));

        add(new H2("Finalizar compra"), volverCarritoArriba);

        Usuario u = usuarioActual();

        List<CarritoItem> items =carritoService.recalcularItems(u);

        if (items ==null || items.isEmpty()) {

            Span s = new Span("Tu carrito está vacío");

            s.getStyle().set("opacity", "0.8");

            add(s);
            return;
        }


        add(new H4("Resumen del pedido"));

        BigDecimal total=BigDecimal.ZERO;

        for (CarritoItem it : items) {
            String nombre = it.getModelo() != null ? it.getModelo().getNombre() : "Modelo";
            String linea= "- " + nombre + " x" + Math.max(1, it.getCantidad());

            if (it.getPrecioLinea() != null) {
                linea += "  (" + it.getPrecioLinea().setScale(2) + " €)";
                total =total.add(it.getPrecioLinea());
            }


            add(new Span(linea));
        }

        Span totalTxt = new Span("Total: " + total.setScale(2) + " €");

        totalTxt.getStyle().set("font-weight", "700");


        totalTxt.getStyle().set("margin-top", "10px");

        add(totalTxt);

        add(new H4("Dirección de envío"));


        boolean tieneDireccion = u.getDireccion() != null && !u.getDireccion().isBlank();

        if (tieneDireccion) {
            Span dirTxt = new Span("Dirección: " + u.getDireccion());
            dirTxt.getStyle().set("opacity","0.85");

            Button cambiarDireccion = new Button("Cambiar dirección", e -> UI.getCurrent().navigate("editar-perfil"));
            add(dirTxt,cambiarDireccion);
        } else {

            Span avisoDireccion = new Span("No tienes dirección guardada. Necesitas añadir una antes de pagar.");
            avisoDireccion.getStyle().set("color", "crimson");
            avisoDireccion.getStyle().set("font-weight","600");

            Button anadirDireccion = new Button("Añadir dirección", e -> UI.getCurrent().navigate("editar-perfil"));
            add(avisoDireccion, anadirDireccion);
        }


        add(new H4("Qué ocurrirá ahora"));

        Span paso1 = new Span("1. Al pulsar pagar se abrirá la pasarela segura de Stripe.");
        Span paso2 = new Span("2. Cuando el pago se confirme, se creará el pedido con el precio actualizado.");
        Span paso3 = new Span("3. Después podrás seguir su estado desde Mis pedidos.");

        paso1.getStyle().set("opacity","0.85");

        paso2.getStyle().set("opacity", "0.85");
        paso3.getStyle().set("opacity", "0.85");

        add(paso1,paso2, paso3);

        Button pagar= new Button("PAGAR");
        pagar.getStyle().set("margin-top", "14px");
        pagar.setEnabled(tieneDireccion);



        if (!tieneDireccion) {
            Span bloqueo = new Span("El pago está bloqueado hasta que añadas una dirección.");
            bloqueo.getStyle().set("color","crimson");
            add(bloqueo);
        }

        pagar.addClickListener(e -> {

            pagar.setEnabled(false);

            try {
                String urlStripe = checkoutService.iniciarPagoStripe(u);
                UI.getCurrent().getPage().setLocation(urlStripe);

            } catch (Exception ex) {

                pagar.setEnabled(tieneDireccion);

                Notification.show("No se pudo iniciar el pago: " + ex.getMessage(), 4000, Notification.Position.MIDDLE);
            }
        });

        add(pagar);
    }

    private Usuario usuarioActual() {

        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) p).getUsuario();
        }

        throw new RuntimeException("No hay usuario autenticado");
    }
}