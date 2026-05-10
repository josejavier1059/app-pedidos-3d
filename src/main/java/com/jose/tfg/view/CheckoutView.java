package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.CarritoItem;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CarritoService;
import com.jose.tfg.service.CheckoutService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.html.Div;
import java.math.RoundingMode;


@Route(value="checkout", layout= MainLayout.class)
@PageTitle("Finalizar compra")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class CheckoutView extends VerticalLayout {

    private final CarritoService carritoService;
    private final CheckoutService checkoutService;

    public CheckoutView(CarritoService carritoService,CheckoutService checkoutService) {

        this.carritoService =carritoService;
        this.checkoutService=checkoutService;

        addClassName("isla-pagina");
        setPadding(false);


        setSpacing(false);
        setWidthFull();

        add(
                BloquesVista.titulo("Finalizar compra"),
                BloquesVista.subtitulo("Revisa el resumen del pedido, confirma la dirección y continúa con el pago.")
        );

        Usuario u = usuarioActual();

        List<CarritoItem> items =carritoService.recalcularItems(u);

        if (items ==null || items.isEmpty()) {
            add(crearCheckoutVacio());
            return;
        }

        BigDecimal total= calcularTotal(items);
        int unidades = contarUnidades(items);

        Div izquierda = new Div();
        izquierda.add(
                crearPanelProductos(items),
                crearPanelDireccion(u),
                crearPanelPasos()
        );


        Div resumen =crearResumen(items.size(), unidades, total, u);

        Div layout = new Div();
        layout.addClassName("checkout-layout");
        layout.add(izquierda, resumen);

        add(layout);
    }

    private Div crearPanelProductos(List<CarritoItem> items) {


        Div panel= new Div();

        panel.addClassName("checkout-panel");

        Div titulo=new Div();

        titulo.setText("Resumen del pedido");
        titulo.addClassName("checkout-panel-titulo");


        panel.add(titulo);

        for (CarritoItem it : items) {
            panel.add(crearLineaProducto(it));
        }

        return panel;
    }

    private Div crearLineaProducto(CarritoItem it) {

        Div linea = new Div();


        linea.addClassName("checkout-linea");

        Div producto = new Div();
        producto.addClassName("checkout-producto");

        String nombre= nombreModelo(it);
        String detalle = "Cantidad " + Math.max(1, it.getCantidad());

        if (it.getMaterial() !=null) {

            detalle += " · " + materialTexto(it);

        }

        if (it.getResolucion() !=null) {
            detalle += " · " + it.getResolucion().name();
        }

        Span nombreSpan = new Span(nombre);

        nombreSpan.getElement().setProperty("innerHTML", "<strong>" + escapar(nombre) + "</strong>");

        Span detalleSpan = new Span(detalle);

        producto.add(nombreSpan, detalleSpan);

        Span precio = new Span(dinero(it.getPrecioLinea()));
        precio.addClassName("checkout-precio");

        linea.add(producto, precio);

        return linea;
    }

    private Div crearPanelDireccion(Usuario u) {


        Div panel= new Div();

        panel.addClassName("checkout-panel");

        Div titulo=new Div();
        titulo.setText("Dirección de envío");
        titulo.addClassName("checkout-panel-titulo");


        panel.add(titulo);

        boolean tieneDireccion= tieneDireccion(u);

        if (tieneDireccion) {
            Div direccion =new Div();
            direccion.addClassName("checkout-direccion");
            direccion.setText(u.getDireccion());


            Button cambiar = BloquesVista.botonSecundario("Cambiar dirección");
            cambiar.addClickListener(e -> UI.getCurrent().navigate("editar-perfil"));

            panel.add(direccion,cambiar);

        } else {

            Div aviso= new Div();
            aviso.addClassName("checkout-error");
            aviso.setText("No tienes dirección guardada. Necesitas añadir una antes de pagar.");

            Button anadir = BloquesVista.botonPrincipal("Añadir dirección");
            anadir.addClickListener(e -> UI.getCurrent().navigate("editar-perfil"));

            panel.add(aviso, anadir);
        }

        return panel;

    }


    private Div crearPanelPasos() {

        Div panel= new Div();

        panel.addClassName("checkout-panel");


        Div titulo =new Div();
        titulo.setText("Qué ocurrirá ahora");
        titulo.addClassName("checkout-panel-titulo");

        Div pasos = new Div();
        pasos.addClassName("checkout-pasos");


        pasos.add(
                crearPaso("1", "Se abrirá la pasarela segura de Stripe para realizar el pago."),
                crearPaso("2", "Cuando el pago se confirme, se creará el pedido con el precio actualizado."),
                crearPaso("3", "Después podrás seguir el estado del pedido desde Mis pedidos.")
        );

        panel.add(titulo, pasos);

        return panel;
    }

    private Div crearPaso(String numero, String texto) {

        Div paso =new Div();


        paso.addClassName("checkout-paso");

        Span num = new Span(numero);
        num.addClassName("checkout-numero");

        Span txt = new Span(texto);

        paso.add(num,txt);

        return paso;

    }

    private Div crearResumen(int productos,int unidades, BigDecimal total,Usuario u) {

        Div panel = new Div();
        panel.addClassName("checkout-resumen");

        Div titulo =new Div();
        titulo.setText("Pago");

        titulo.addClassName("checkout-resumen-titulo");

        panel.add(titulo);

        panel.add(lineaResumen("Productos", String.valueOf(productos)));
        panel.add(lineaResumen("Unidades",String.valueOf(unidades)));
        panel.add(lineaResumen("Subtotal", dinero(total)));

        panel.add(lineaResumen("Envío", "Se gestiona después"));

        Div totalDiv = new Div();
        totalDiv.addClassName("checkout-total");

        Span totalTexto= new Span("Total");

        Span totalNumero=new Span(dinero(total));

        totalDiv.add(totalTexto, totalNumero);

        panel.add(totalDiv);

        Button pagar =BloquesVista.botonPrincipal("Pagar con Stripe");
        pagar.setWidthFull();

        pagar.getStyle().set("margin-top", "18px");
        pagar.setEnabled(tieneDireccion(u));

        pagar.addClickListener(e -> {
            pagar.setEnabled(false);

            try {
                String urlStripe = checkoutService.iniciarPagoStripe(u);
                UI.getCurrent().getPage().setLocation(urlStripe);

            } catch (Exception ex) {
                pagar.setEnabled(tieneDireccion(u));
                Notification.show("No se pudo iniciar el pago: " + ex.getMessage(), 4000, Notification.Position.MIDDLE);
            }

        });

        Button volver = BloquesVista.botonSecundario("Volver al carrito");
        volver.setWidthFull();

        volver.getStyle().set("margin-top", "8px");
        volver.addClickListener(e -> UI.getCurrent().navigate("carrito"));

        Button catalogo = BloquesVista.botonSecundario("Seguir comprando");
        catalogo.setWidthFull();
        catalogo.getStyle().set("margin-top", "8px");
        catalogo.addClickListener(e -> UI.getCurrent().navigate("catalogo"));

        if (!tieneDireccion(u)) {

            Div bloqueo= new Div();
            bloqueo.addClassName("checkout-aviso");
            bloqueo.setText("El pago está bloqueado hasta que añadas una dirección.");
            bloqueo.getStyle().set("margin-top", "14px");

            panel.add(bloqueo);

        }

        panel.add(pagar,volver, catalogo);

        return panel;

    }

    private Div lineaResumen(String izquierda,String derecha) {

        Div linea= new Div();

        linea.addClassName("checkout-resumen-linea");

        Span a = new Span(izquierda);

        Span b = new Span(derecha);

        linea.add(a,b);

        return linea;
    }

    private Div crearCheckoutVacio() {

        Div caja= new Div();
        caja.addClassName("checkout-vacio");

        Span texto = new Span("Tu carrito está vacío. Añade algún modelo antes de finalizar la compra.");
        texto.getStyle().set("display", "block");

        texto.getStyle().set("margin-bottom", "16px");

        Button volver=BloquesVista.botonPrincipal("Ir al catálogo");
        volver.addClickListener(e -> UI.getCurrent().navigate("catalogo"));

        caja.add(texto, volver);


        return caja;
    }

    private BigDecimal calcularTotal(List<CarritoItem> items) {

        BigDecimal total =BigDecimal.ZERO;

        for (CarritoItem it : items) {

            if (it.getPrecioLinea() != null) {
                total= total.add(it.getPrecioLinea());
            }

        }

        return total;

    }

    private int contarUnidades(List<CarritoItem> items) {

        int unidades= 0;

        for (CarritoItem it : items) {
            unidades += Math.max(1, it.getCantidad());
        }


        return unidades;
    }

    private boolean tieneDireccion(Usuario u) {

        return u.getDireccion() != null && !u.getDireccion().isBlank();
    }

    private String nombreModelo(CarritoItem it) {

        if (it.getModelo() != null && it.getModelo().getNombre() != null && !it.getModelo().getNombre().trim().isEmpty()) {
            return it.getModelo().getNombre();
        }

        return "Modelo";

    }

    private String materialTexto(CarritoItem it) {

        if (it.getMaterial() == null) {
            return "Sin material";
        }

        String tipo= it.getMaterial().getTipo();

        String color = it.getMaterial().getColor();

        if (tipo == null || tipo.trim().isEmpty()) {
            tipo = "Material";
        }

        if (color == null|| color.trim().isEmpty()) {
            return tipo;
        }

        return tipo + " / " + color;

    }

    private String dinero(BigDecimal valor) {

        if (valor == null) {

            return "-";
        }

        return valor.setScale(2,RoundingMode.HALF_UP) + " €";

    }

    private String escapar(String texto) {

        if (texto== null) {
            return "";
        }

        return texto
                .replace("&", "&amp;")
                .replace("<","&lt;")
                .replace(">", "&gt;");
    }

    private Usuario usuarioActual() {

        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) p).getUsuario();
        }

        throw new RuntimeException("No hay usuario autenticado");
    }
}