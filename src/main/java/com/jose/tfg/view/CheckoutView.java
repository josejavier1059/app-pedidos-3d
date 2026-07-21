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
import com.jose.tfg.service.DireccionService;
import com.vaadin.flow.component.textfield.TextField;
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
    private final DireccionService direccionService;

    private final TextField nombreEnvio=new TextField("Nombre del destinatario");

    private final TextField calleEnvio= new TextField("Calle");
    private final TextField numeroEnvio= new TextField("Número");

    private final TextField pisoEnvio=new TextField("Piso / puerta");

    private final TextField cpEnvio=new TextField("Código postal");

    private final TextField ciudadEnvio=new TextField("Ciudad");
    private final TextField provinciaEnvio=new TextField("Provincia");
    public CheckoutView(CarritoService carritoService,CheckoutService checkoutService,DireccionService direccionService){
        this.carritoService =carritoService;
        this.checkoutService=checkoutService;
        this.direccionService=direccionService;
        addClassName("isla-pagina");
        setPadding(false);


        setSpacing(false);
        setWidthFull();

        add(
                BloquesVista.titulo("Finalizar compra"),
                BloquesVista.subtitulo("Revisa el resumen del pedido, confirma la dirección y continúa con el pago.")
        );

        Usuario u = usuarioActual();
        prepararCamposDireccion(u);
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
                crearPanelDireccion(),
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

    private Div crearPanelDireccion() {

        Div panel=
                new Div();

        panel.addClassName(
                "checkout-panel"
        );

        Div titulo=new Div();

        titulo.setText("Dirección de envío");


        titulo.addClassName("checkout-panel-titulo");

        Span nota=new Span("Se ha rellenado con la dirección del perfil. " +
                                "Puedes cambiarla para este pedido sin modificar tu perfil.");



        nota.addClassName("checkout-direccion-nota");

        Div campos=new Div();


        campos.addClassName(
                "checkout-direccion-grid"
        );

        campos.add(
                nombreEnvio,calleEnvio,numeroEnvio,pisoEnvio,
                cpEnvio,ciudadEnvio,provinciaEnvio
        );

        panel.add(
                titulo,nota,campos);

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
                crearPaso("2","El pedido quedará pendiente y se confirmará cuando Stripe valide el pago."),
                crearPaso("3", "Después podrás seguir el estado del pedido desde Mis pedidos.")
        );

        panel.add(titulo,pasos);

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
        pagar.setEnabled(true);

        pagar.addClickListener(e -> {
            pagar.setEnabled(false);

            try {direccionService.construirDireccionPerfil(
                        calleEnvio.getValue(),numeroEnvio.getValue(),
                        pisoEnvio.getValue(),cpEnvio.getValue(),ciudadEnvio.getValue()
                );

                String direccionEntrega=direccionService.construirLineaEntrega(calleEnvio.getValue(),
                                numeroEnvio.getValue(),pisoEnvio.getValue()
                        );


                if (nombreEnvio.getValue() == null || nombreEnvio
                        .getValue().trim().isBlank()) {
                    throw new IllegalArgumentException("Introduce el nombre del destinatario");
                }



                if (provinciaEnvio.getValue()== null || provinciaEnvio.getValue()
                        .trim().isBlank()) {
                    throw new IllegalArgumentException("Introduce la provincia");
                }

                String urlStripe=checkoutService.iniciarPagoStripe(
                                u,nombreEnvio.getValue(),
                                direccionEntrega,cpEnvio.getValue(),
                                ciudadEnvio.getValue(),provinciaEnvio.getValue()
                        );
                UI.getCurrent().getPage().setLocation(urlStripe);

            } catch (Exception ex) {
                pagar.setEnabled(true);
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

    private void prepararCamposDireccion(Usuario u){


        DireccionService.DatosDireccion datos=direccionService.separarDireccionPerfil(u.getDireccion());

        nombreEnvio.setValue(u.getNombre() != null ? u.getNombre() : "");

        calleEnvio.setValue(datos.getCalle());



        numeroEnvio.setValue(datos.getNumero()
        );



        pisoEnvio.setValue(datos.getPiso());

        cpEnvio.setValue(datos.getCodigoPostal());
        ciudadEnvio.setValue(datos.getCiudad());


        provinciaEnvio.setValue("");

        nombreEnvio.setWidthFull();
        calleEnvio.setWidthFull();
        numeroEnvio.setWidthFull();
        pisoEnvio.setWidthFull();
        cpEnvio.setWidthFull();
        ciudadEnvio.setWidthFull();
        provinciaEnvio.setWidthFull();

        nombreEnvio.setMaxLength(100);
        calleEnvio.setMaxLength(80);
        numeroEnvio.setMaxLength(15);
        pisoEnvio.setMaxLength(20);
        cpEnvio.setMaxLength(5);
        ciudadEnvio.setMaxLength(50);
        provinciaEnvio.setMaxLength(80);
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