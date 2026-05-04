package com.jose.tfg.view;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Material;
import com.jose.tfg.service.MaterialService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.math.RoundingMode;



@Route(value = "materiales",layout =MainLayout.class)
@PageTitle("Materiales")
@RolesAllowed({"EMPLEADO","ADMINISTRADOR"})
public class GestionMaterialesView extends VerticalLayout {

    private final MaterialService materialService;
    private final Grid<Material> grid = new Grid<>(Material.class, false);

    public GestionMaterialesView(MaterialService materialService) {
        this.materialService =materialService;

        setPadding(true);

        setSpacing(true);
        setWidthFull();


        H2 titulo =new H2("Gestión de materiales");
        Span ayuda = new Span("Aquí puedes ajustar manualmente el stock y el precio de cada material.");
        ayuda.getStyle().set("opacity","0.8");


        grid.addColumn(Material::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(m -> m.getTipo() != null ? m.getTipo() : "-").setHeader("Tipo").setAutoWidth(true);
        grid.addColumn(m -> m.getColor() != null ? m.getColor() : "-").setHeader("Color").setAutoWidth(true);
        grid.addColumn(m -> m.getStockGramos() != null ? m.getStockGramos() : 0f).setHeader("Stock actual (g)").setAutoWidth(true);
        grid.addColumn(m -> m.getPrecioPorCm3() != null ? m.getPrecioPorCm3().setScale(2, RoundingMode.HALF_UP) + " €/cm3" : "-")
                .setHeader("Precio")
                .setAutoWidth(true);

        grid.addComponentColumn(m -> {
            NumberField gramos = new NumberField("Stock (g)");
            gramos.setWidth("140px");
            gramos.setStep(1);
            gramos.setMin(0);
            gramos.setValue(m.getStockGramos() != null ? Double.valueOf(m.getStockGramos()) : 0d);


            BigDecimalField precio =new BigDecimalField("Precio €/cm3");
            precio.setWidth("150px");
            precio.setValue(m.getPrecioPorCm3() != null ? m.getPrecioPorCm3().setScale(2, RoundingMode.HALF_UP) : null);



            Button sumar100= new Button("+100 g", e -> {
                double actual = gramos.getValue() != null ? gramos.getValue() : 0d;
                gramos.setValue(actual + 100d);
            });



            Button restar100 =new Button("-100 g", e -> {
                double actual =gramos.getValue() != null ? gramos.getValue() : 0d;
                gramos.setValue(Math.max(0d, actual - 100d));
            });



            Button guardar= new Button("Guardar", e -> {
                try {
                    materialService.actualizarMaterial(m.getId(), gramos.getValue(), precio.getValue());
                    Notification.show("Material actualizado.", 2500, Notification.Position.TOP_CENTER);
                    refrescar();
                } catch (Exception ex) {
                    Notification.show("No pude guardar el material: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            });




            VerticalLayout campos= new VerticalLayout(gramos, precio);
            campos.setSpacing(false);
            campos.setPadding(false);

            HorizontalLayout botones=new HorizontalLayout(sumar100, restar100,guardar);
            botones.setSpacing(true);
            botones.setPadding(false);

            VerticalLayout caja = new VerticalLayout(campos, botones);
            caja.setSpacing(false);
            caja.setPadding(false);
            return caja;
        }).setHeader("Ajuste manual").setFlexGrow(1);



        add(titulo, ayuda,grid);

        refrescar();
    }



    private void refrescar() {
        grid.setItems(materialService.listarOrdenados());
    }
}