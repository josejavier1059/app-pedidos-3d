package com.jose.tfg.view;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.CarritoItem;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CarritoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import java.math.BigDecimal;
import java.util.List;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.html.Div;
import java.math.RoundingMode;


@Route(value ="carrito",layout= MainLayout.class)
@PageTitle("Carrito")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class CarritoView extends VerticalLayout {

    private final CarritoService carritoService;

    private Div listaItems = new Div();
    private Div resumen = new Div();

    private Button btnCheckout = BloquesVista.botonPrincipal("Finalizar compra");
    private Button btnVaciar =BloquesVista.botonSecundario("Vaciar carrito");
    private Button btnSeguir= BloquesVista.botonSecundario("Seguir comprando");

    public CarritoView(CarritoService carritoService) {
        this.carritoService=carritoService;

        addClassName("isla-pagina");

        setPadding(false);
        setSpacing(false);
        setWidthFull();

        add(
                BloquesVista.titulo("Carrito"),
                BloquesVista.subtitulo("Revisa los modelos, cantidades y precios antes de pasar al pago.")
        );

        listaItems.addClassName("lista-carrito");
        resumen.addClassName("resumen-carrito");

        btnCheckout.addClickListener(e -> UI.getCurrent().navigate("checkout"));
        btnSeguir.addClickListener(e -> UI.getCurrent().navigate("catalogo"));
        btnVaciar.addClickListener(e -> confirmarVaciarCarrito());

        refrescar();
    }

    private void refrescar() {

        removeAll();

        add(
                BloquesVista.titulo("Carrito"),
                BloquesVista.subtitulo("Revisa los modelos, cantidades y precios antes de pasar al pago.")
        );


        listaItems = new Div();
        listaItems.addClassName("lista-carrito");
        resumen= new Div();
        resumen.addClassName("resumen-carrito");

        List<CarritoItem> items = carritoService.recalcularItems(usuarioActual());

        if (items ==null || items.isEmpty()) {
            add(crearCarritoVacio());
            return;
        }

        BigDecimal suma = BigDecimal.ZERO;


        for (CarritoItem it : items) {
            listaItems.add(crearItem(it));

            if (it.getPrecioLinea() != null) {
                suma = suma.add(it.getPrecioLinea());
            }
        }

        crearResumen(items,suma);


        Div layout =new Div();
        layout.addClassName("carrito-layout");
        layout.add(listaItems, resumen);

        add(layout);

    }

    private Div crearItem(CarritoItem it) {

        Div card= new Div();
        card.addClassName("item-carrito");
        Div preview = new Div();
        preview.addClassName("preview-carrito");



        if (it.getModelo() !=null && it.getModelo().getPreviewRuta() != null && !it.getModelo().getPreviewRuta().trim().isEmpty()) {
            Image img =new Image("/files/preview/" + it.getModelo().getId(), "preview");
            preview.add(img);
        } else {

            Span sinPreview = new Span("Sin miniatura");
            sinPreview.addClassName("preview-carrito-vacia");
            preview.add(sinPreview);

        }



        Div info= new Div();
        info.addClassName("info-carrito");
        Span nombre = new Span(nombreModelo(it));
        nombre.addClassName("nombre-carrito");
        Span archivo = new Span(nombreArchivo(it));
        archivo.addClassName("archivo-carrito");
        Div datos =new Div();
        datos.addClassName("datos-carrito");

        datos.add(etiquetaDato(materialTexto(it)));
        datos.add(etiquetaDato("Cantidad " + Math.max(1, it.getCantidad())));

        if (it.getResolucion() != null) {
            datos.add(etiquetaDato("Resolución " + it.getResolucion().name()));
        }

        if (it.isSoportes()) {

            datos.add(etiquetaDato("Con soportes"));
        } else {
            datos.add(etiquetaDato("Sin soportes"));
        }

        if (it.getVolumenCm3() != null) {
            datos.add(etiquetaDato(formatearFloat(it.getVolumenCm3()) + " cm³"));
        }

        HorizontalLayout cantidadLayout= crearControlCantidad(it);
        Div precio = new Div();
        precio.addClassName("precio-carrito");


        Span precioUnit= new Span("Unidad: " + dinero(it.getPrecioUnitario()));
        Span precioTexto =new Span("Total línea");
        Span precioLinea = new Span(dinero(it.getPrecioLinea()));

        precioLinea.getElement().getStyle().set("display", "block");

        precio.add(precioUnit, precioTexto);

        Div precioFuerte = new Div();
        precioFuerte.getElement().setProperty("innerHTML", "<strong>" + dinero(it.getPrecioLinea()) + "</strong>");
        precio.add(precioFuerte);

        Button quitar = BloquesVista.botonSecundario("Quitar");
        quitar.addClickListener(e -> abrirConfirmacionBorrado(it));

        Button verModelo = BloquesVista.botonSecundario("Ver modelo");
        verModelo.addClickListener(e -> {
            if (it.getModelo() != null) {
                UI.getCurrent().navigate("modelo/" + it.getModelo().getId());
            }
        });


        Div botones = new Div();
        botones.addClassName("botones-carrito");
        botones.add(verModelo, quitar);
        Div abajo = new Div();
        abajo.addClassName("fila-carrito-abajo");
        abajo.add(cantidadLayout, precio, botones);


        info.add(nombre, archivo,datos, abajo);
        card.add(preview,info);

        return card;
    }


    private HorizontalLayout crearControlCantidad(CarritoItem it) {

        IntegerField cantidad= new IntegerField();
        cantidad.setValue(Math.max(1,it.getCantidad()));
        cantidad.setMin(1);
        cantidad.setStepButtonsVisible(true);
        cantidad.setWidth("95px");

        Button guardar = BloquesVista.botonSecundario("Actualizar");

        guardar.addClickListener(e -> {
            Integer nueva =cantidad.getValue();

            if (nueva == null || nueva < 1) {
                Notification.show("La cantidad mínima es 1", 2500, Notification.Position.MIDDLE);
                return;
            }

            carritoService.actualizarCantidad(usuarioActual(), it.getId(), nueva);
            Notification.show("Cantidad actualizada", 2500, Notification.Position.BOTTOM_START);
            refrescar();
        });



        HorizontalLayout fila= new HorizontalLayout(cantidad, guardar);
        fila.setPadding(false);
        fila.setSpacing(true);
        fila.setAlignItems(Alignment.END);

        return fila;

    }

    private void crearResumen(List<CarritoItem> items,BigDecimal suma) {

        resumen.removeAll();

        Div titulo =new Div();
        titulo.setText("Resumen");

        titulo.addClassName("resumen-carrito-titulo");

        resumen.add(titulo);

        resumen.add(lineaResumen("Productos", String.valueOf(items.size())));

        int unidades = 0;

        for (CarritoItem it : items) {
            unidades += Math.max(1,it.getCantidad());
        }

        resumen.add(lineaResumen("Unidades", String.valueOf(unidades)));
        resumen.add(lineaResumen("Subtotal",dinero(suma)));
        resumen.add(lineaResumen("Envío", "Se calcula después"));

        Div total = new Div();
        total.addClassName("resumen-total");
        Span totalTexto =new Span("Total");
        Span totalNumero = new Span(dinero(suma));

        total.add(totalTexto, totalNumero);

        resumen.add(total);


        btnCheckout.setWidthFull();
        btnVaciar.setWidthFull();

        btnSeguir.setWidthFull();

        btnCheckout.getStyle().set("margin-top", "18px");
        btnVaciar.getStyle().set("margin-top","8px");
        btnSeguir.getStyle().set("margin-top", "8px");

        resumen.add(btnCheckout,btnVaciar, btnSeguir);
    }

    private Div lineaResumen(String izquierda,String derecha) {

        Div linea = new Div();
        linea.addClassName("resumen-linea");
        Span a= new Span(izquierda);
        Span b = new Span(derecha);
        linea.add(a,b);

        return linea;
    }


    private Div crearCarritoVacio() {

        Div caja = new Div();
        caja.addClassName("carrito-vacio");
        Span texto =new Span("Tu carrito está vacío, Puedes volver al catálogo y añadir un modelo.");
        texto.getStyle().set("display", "block");
        texto.getStyle().set("margin-bottom", "16px");

        Button catalogo= BloquesVista.botonPrincipal("Ir al catálogo");
        catalogo.addClickListener(e -> UI.getCurrent().navigate("catalogo"));

        caja.add(texto,catalogo);
        return caja;
    }

    private void abrirConfirmacionBorrado(CarritoItem it) {


        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Quitar producto");
        dialog.setText("¿Seguro que quieres quitar este producto del carrito?");
        dialog.setCancelable(true);
        dialog.setCancelText("Cancelar");
        dialog.setConfirmText("Quitar");


        dialog.addConfirmListener(e -> {

            carritoService.borrarItem(usuarioActual(), it.getId());
            Notification.show("Producto quitado del carrito", 2500, Notification.Position.BOTTOM_START);
            refrescar();

        });

        dialog.open();
    }

    private void confirmarVaciarCarrito() {

        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Vaciar carrito");
        dialog.setText("¿Seguro que quieres quitar todos los productos del carrito?");
        dialog.setCancelable(true);
        dialog.setCancelText("Cancelar");
        dialog.setConfirmText("Vaciar");

        dialog.addConfirmListener(e -> {
            carritoService.vaciarCarrito(usuarioActual());
            Notification.show("Carrito vaciado", 2500, Notification.Position.BOTTOM_START);
            refrescar();
        });

        dialog.open();
    }

    private Span etiquetaDato(String texto) {
        Span span = new Span(texto);
        span.addClassName("dato-carrito");
        return span;
    }

    private String nombreModelo(CarritoItem it) {

        if (it.getModelo() != null && it.getModelo().getNombre() != null && !it.getModelo().getNombre().trim().isEmpty()) {
            return it.getModelo().getNombre();
        }

        return "Modelo";
    }

    private String nombreArchivo(CarritoItem it) {


        if (it.getModelo() != null && it.getModelo().getNombreArchivoOriginal() != null && !it.getModelo().getNombreArchivoOriginal().trim().isEmpty()) {
            return it.getModelo().getNombreArchivoOriginal();
        }

        return "Archivo STL";
    }

    private String materialTexto(CarritoItem it) {

        if (it.getMaterial() == null) {
            return "Sin material";
        }

        String tipo = it.getMaterial().getTipo();
        String color = it.getMaterial().getColor();

        if (tipo == null) {
            tipo = "Material";
        }

        if (color == null || color.trim().isEmpty()) {
            return tipo;
        }

        return tipo + " / " + color;
    }

    private String dinero(BigDecimal valor) {


        if (valor == null) {
            return "-";
        }

        return valor.setScale(2, RoundingMode.HALF_UP) + " €";

    }

    private String formatearFloat(Float valor) {

        if (valor ==null) {
            return "-";
        }

        return String.format(java.util.Locale.US, "%.1f", valor);
    }

    private Usuario usuarioActual() {

        Object p= SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {

            return ((SecurityUserDetails) p).getUsuario();

        }

        throw new RuntimeException("No hay usuario autenticado");
    }
}