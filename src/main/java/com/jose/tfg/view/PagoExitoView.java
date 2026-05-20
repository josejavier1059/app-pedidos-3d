package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CheckoutService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import com.jose.tfg.view.componentes.BloquesVista;
import jakarta.annotation.security.RolesAllowed;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

@Route(value="pago/exito", layout = MainLayout.class)
@PageTitle("Pago OK")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class PagoExitoView extends VerticalLayout implements BeforeEnterObserver {

    private final CheckoutService checkoutService;

    public PagoExitoView(CheckoutService checkoutService) {
        this.checkoutService= checkoutService;

        setPadding(false);


        setSpacing(false);
        setWidthFull();
        addClassName("isla-pagina");
    }



    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        removeAll();

        Map<String, java.util.List<String>> params = event.getLocation().getQueryParameters().getParameters();

        String sessionId =null;



        if (params.containsKey("session_id") && !params.get("session_id").isEmpty()) {

            sessionId =params.get("session_id").get(0);

        }

        if (sessionId == null || sessionId.isBlank()) {
            pintarError("Falta session_id, no puedo verificar el pago.", "El pedido no se ha podido comprobar automáticamente. Vuelve al carrito o revisa tus pedidos.");
            return;
        }




        try {

            Pedido p = checkoutService.confirmarPagoStripe(usuarioActual(), sessionId);

            pintarExito(p);

        } catch (Exception ex) {

            pintarError("No pude confirmar el pago", ex.getMessage());
        
        }
    }



    private void pintarExito(Pedido p) {

        Div caja =new Div();

        caja.addClassNames("isla-card", "pago-card", "pago-card-ok");

        Span chip = BloquesVista.estado("Pago confirmado", "bien");
        Span titulo =new Span("Pago completado correctamente");
        titulo.addClassName("pago-titulo");

        Span texto = new Span("Perfecto. El pedido #" + p.getId() + " se ha creado y queda pagado. Ahora podrás seguir su estado desde tus pedidos.");
        texto.addClassName("pago-texto");

        Div resumen =new Div();
        resumen.addClassName("pago-resumen");

        resumen.add(linea("Pedido", "#" + p.getId()), linea("Estado", "Pagado"), linea("Siguiente paso", "Preparación del pedido"));

        Button pedido =BloquesVista.botonPrincipal("Ver pedido");
        pedido.addClickListener(e -> UI.getCurrent().navigate("pedido/" + p.getId()));

        Button misPedidos =BloquesVista.botonSecundario("Mis pedidos");
        misPedidos.addClickListener(e -> UI.getCurrent().navigate("mis-pedidos"));

        Button inicio =BloquesVista.botonSecundario("Inicio");
        inicio.addClickListener(e -> UI.getCurrent().navigate("inicio"));

        HorizontalLayout acciones =new HorizontalLayout(pedido, misPedidos, inicio);
        acciones.setPadding(false);

        acciones.setSpacing(true);
        acciones.addClassName("pago-acciones");

        caja.add(chip,titulo, texto,resumen, acciones);

        add(caja);

    }



    private void pintarError(String tituloError, String detalle) {

        Div caja =new Div();

        caja.addClassNames("isla-card", "pago-card","pago-card-error");

        Span chip = BloquesVista.estado("Revisión necesaria", "error");
        Span titulo =new Span(tituloError);
        titulo.addClassName("pago-titulo");

        Span texto =new Span(detalle != null && !detalle.isBlank() ? detalle : "No se pudo terminar la comprobación del pago.");
        texto.addClassName("pago-texto");


        Span ayuda =new Span("Si el cargo aparece en tu banco, revisa tus pedidos antes de volver a pagar. Puede tardar unos segundos en actualizarse.");
        ayuda.addClassName("pago-ayuda");

        Button volver = BloquesVista.botonPrincipal("Volver al carrito");
        volver.addClickListener(e -> UI.getCurrent().navigate("carrito"));

        Button pedidos =BloquesVista.botonSecundario("Mis pedidos");
        pedidos.addClickListener(e -> UI.getCurrent().navigate("mis-pedidos"));

        HorizontalLayout acciones=new HorizontalLayout(volver, pedidos);
        acciones.setPadding(false);
        acciones.setSpacing(true);
        acciones.addClassName("pago-acciones");

        caja.add(chip, titulo, texto, ayuda,acciones);
        add(caja);
    }



    private Div linea(String etiqueta,String valor) {
        Div fila =new Div();
        fila.addClassName("pago-linea");

        Span e =new Span(etiqueta);
        e.addClassName("pago-linea-etiqueta");

        Span v =new Span(valor);
        v.addClassName("pago-linea-valor");

        fila.add(e, v);
        return fila;
    }



    private Usuario usuarioActual() {

        Object p= SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) p).getUsuario();
        }

        throw new RuntimeException("No hay usuario autenticado");
    }
}
