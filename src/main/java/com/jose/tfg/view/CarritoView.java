package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.CarritoItem;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CarritoService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;



import java.math.BigDecimal;
import java.util.List;
import com.vaadin.flow.component.UI;





@Route(value="carrito",layout= MainLayout.class)
@PageTitle("Carrito")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class CarritoView extends VerticalLayout {

    private final CarritoService carritoService;



    private Span total =new Span("Total: -");
    private Button btnCheckout = new Button("Finalizar compra");


    public CarritoView(CarritoService carritoService) {
        this.carritoService=carritoService;


        setPadding(true);

        setSpacing(true);



        add(new H2("Carrito"));

        Grid<CarritoItem> grid =new Grid<>(CarritoItem.class, false);



        grid.addColumn(new ComponentRenderer<Component, CarritoItem>(it -> {
            Image img=new Image("/files/preview/" + it.getModelo().getId(), "mini");

            img.setWidth("70px");

            img.setHeight("70px");

            img.getStyle().set("object-fit","cover");

            img.getStyle().set("border-radius","8px");
            return img;

        })).setHeader("Mini").setAutoWidth(true).setFlexGrow(0);


        grid.addColumn(it -> it.getModelo().getNombre()).setHeader("Modelo").setAutoWidth(true).setFlexGrow(1);


        grid.addColumn(it -> {
            if (it.getMaterial() == null) return "-";
            return it.getMaterial().getTipo() + " / " + it.getMaterial().getColor();
        }).setHeader("Material").setAutoWidth(true);

        grid.addColumn(CarritoItem::getCantidad).setHeader("Cant.").setAutoWidth(true);


        //para el futuro: el precio deberia de calcularse de nuevo aqui por si acaso
        grid.addColumn(it -> it.getPrecioLinea() != null ? (it.getPrecioLinea() + " €") : "-")
                .setHeader("Precio").setAutoWidth(true);



        //para el futuro tambien--> quitar deberia de pedir confirmacion
        grid.addColumn(new ComponentRenderer<Component, CarritoItem>(it -> {
            Button b=new Button("Quitar", e -> {

                carritoService.borrarItem(usuarioActual(), it.getId());
                refrescar(grid);

            });
            return b;

        })).setHeader("").setAutoWidth(true).setFlexGrow(0);

        btnCheckout.addClickListener(e -> {
            UI.getCurrent().navigate("checkout");
        });

        HorizontalLayout acciones = new HorizontalLayout(btnCheckout);
        acciones.setPadding(false);
        acciones.setSpacing(true);


        add(grid, total, acciones);


        refrescar(grid);
    }

    private void refrescar(Grid<CarritoItem> grid) {

        List<CarritoItem> items=carritoService.listarItems(usuarioActual());

        grid.setItems(items);


        BigDecimal suma= BigDecimal.ZERO;
        for (CarritoItem it : items) {

            if (it.getPrecioLinea() != null) suma =suma.add(it.getPrecioLinea());
        }


        total.setText("Total: " + suma.setScale(2) + " €");
        total.getStyle().set("font-weight","600");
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
