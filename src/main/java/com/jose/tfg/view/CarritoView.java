package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.CarritoItem;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CarritoService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;



import java.math.BigDecimal;
import java.util.List;

@Route(value ="carrito",layout= MainLayout.class)
@PageTitle("Carrito")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class CarritoView extends VerticalLayout {

    private final CarritoService carritoService;



    private final Span total =new Span("Total: -");
    private final Button btnCheckout = new Button("Finalizar compra");
    private final Grid<CarritoItem> grid= new Grid<>(CarritoItem.class, false);

    public CarritoView(CarritoService carritoService) {
        this.carritoService=carritoService;


        setPadding(true);

        setSpacing(true);



        H2 titulo = new H2("Carrito");
        Span ayuda = new Span("Revisa cantidades y precio antes de pasar al pago.");
        ayuda.getStyle().set("opacity", "0.80");

        add(titulo,ayuda);

        configurarGrid();

        btnCheckout.addClickListener(e -> UI.getCurrent().navigate("checkout"));

        HorizontalLayout acciones= new HorizontalLayout(btnCheckout);
        acciones.setPadding(false);
        acciones.setSpacing(true);

        total.getStyle().set("font-weight", "600");

        add(grid,total, acciones);

        refrescar();
    }

    private void configurarGrid() {

        grid.addColumn(new ComponentRenderer<Component, CarritoItem>(it -> {
            Image img = new Image("/files/preview/" + it.getModelo().getId(), "mini");
            img.setWidth("70px");
            img.setHeight("70px");
            img.getStyle().set("object-fit", "cover");
            img.getStyle().set("border-radius", "8px");
            return img;
        })).setHeader("Mini").setAutoWidth(true).setFlexGrow(0);

        grid.addColumn(it -> it.getModelo().getNombre())
                .setHeader("Modelo")
                .setAutoWidth(true)
                .setFlexGrow(1);

        grid.addColumn(it -> {
            if (it.getMaterial() == null) return "-";
            return it.getMaterial().getTipo() + " / " + it.getMaterial().getColor();
        }).setHeader("Material").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<Component, CarritoItem>(it -> {
            IntegerField cantidad = new IntegerField();
            cantidad.setValue(Math.max(1, it.getCantidad()));
            cantidad.setMin(1);
            cantidad.setStepButtonsVisible(true);
            cantidad.setWidth("90px");

            Button guardar = new Button("Actualizar", e -> {
                Integer nueva = cantidad.getValue();

                if (nueva == null || nueva < 1) {
                    Notification.show("La cantidad minima es 1", 2500, Notification.Position.MIDDLE);
                    return;
                }

                carritoService.actualizarCantidad(usuarioActual(), it.getId(), nueva);
                Notification.show("Cantidad actualizada", 2500, Notification.Position.BOTTOM_START);
                refrescar();
            });

            HorizontalLayout fila = new HorizontalLayout(cantidad, guardar);
            fila.setPadding(false);
            fila.setSpacing(true);
            fila.setAlignItems(Alignment.END);
            return fila;
        })).setHeader("Cantidad").setAutoWidth(true);

        grid.addColumn(it -> it.getPrecioLinea() != null ? (it.getPrecioLinea().setScale(2) + " €") : "-")
                .setHeader("Precio")
                .setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<Component, CarritoItem>(it -> {
            Button b = new Button("Quitar", e -> abrirConfirmacionBorrado(it));
            return b;
        })).setHeader("").setAutoWidth(true).setFlexGrow(0);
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

    private void refrescar() {

        List<CarritoItem> items=carritoService.recalcularItems(usuarioActual());
        
        grid.setItems(items);


        BigDecimal suma= BigDecimal.ZERO;
        for (CarritoItem it : items) {
            if (it.getPrecioLinea() != null) {
                suma = suma.add(it.getPrecioLinea());
            }
        }


        total.setText("Total: " + suma.setScale(2) + " €");
        btnCheckout.setEnabled(items != null && !items.isEmpty());
    }

    private Usuario usuarioActual() {

        Object p=SecurityContextHolder.getContext().getAuthentication().getPrincipal();


        if (p instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) p).getUsuario();
        }


        throw new RuntimeException("No hay usuario autenticado");
    }
}