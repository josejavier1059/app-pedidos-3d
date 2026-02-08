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
import com.vaadin.flow.component.html.Span;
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


        add(new H2("Finalizar compra"));

        Usuario u = usuarioActual();

        List<CarritoItem> items =carritoService.listarItems(u);

        if (items ==null || items.isEmpty()) {

            Span s= new Span("Tu carrito esta vacío");

            s.getStyle().set("opacity","0.8");


            Button volver = new Button("Volver al carrito", e -> UI.getCurrent().navigate("carrito"));

            add(s, volver);


            return;
        }

        BigDecimal total=BigDecimal.ZERO;


        for (CarritoItem it : items) {
            String nombre = it.getModelo() != null ? it.getModelo().getNombre() : "Modelo";
            String linea= "- " + nombre + " x" + it.getCantidad();

            if (it.getPrecioLinea() !=null) {
                linea += "  (" + it.getPrecioLinea().setScale(2) + " €)";
                total =total.add(it.getPrecioLinea());
            }


            add(new Span(linea));
        }

        Span totalTxt = new Span("Total: " + total.setScale(2) + " €");

        totalTxt.getStyle().set("font-weight","700");


        totalTxt.getStyle().set("margin-top","10px");

        add(totalTxt);

        String dir =(u.getDireccion() != null && !u.getDireccion().isBlank())
                ? u.getDireccion()
                : "(No tienes dirección guardada aún)";



        Span dirTxt = new Span("Dirección: " + dir);
        dirTxt.getStyle().set("opacity","0.85");

        add(dirTxt);

        Button pagar =new Button("PAGAR");


        pagar.getStyle().set("margin-top","14px");



        pagar.addClickListener(e -> {

            pagar.setEnabled(false);

            try {


                String urlStripe=checkoutService.iniciarPagoStripe(u);

                UI.getCurrent().getPage().setLocation(urlStripe);

            } catch (Exception ex) {

                pagar.setEnabled(true);

                Span err= new Span("No se pudo iniciar el pago: " + ex.getMessage());

                err.getStyle().set("color","crimson");
                add(err);
            }
        });

        add(pagar);
    }

    private Usuario usuarioActual() {

        Object p=SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) p).getUsuario();
        }


        throw new RuntimeException("No hay usuario autenticado");
    }
}
