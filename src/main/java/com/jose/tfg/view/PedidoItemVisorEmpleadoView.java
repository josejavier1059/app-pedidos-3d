package com.jose.tfg.view;



import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.PedidoItem;
import com.jose.tfg.repository.PedidoItemRepository;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.Notification.Position;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;



@Route(value = "empleado/item/:id", layout = MainLayout.class)
@PageTitle("Modelo (empleado)")
@RolesAllowed({"EMPLEADO","ADMINISTRADOR"})
@JsModule("./editor3d.js")
public class PedidoItemVisorEmpleadoView extends VerticalLayout implements BeforeEnterObserver {

    private final PedidoItemRepository itemRepo;



    private final H2 titulo =new H2("Modelo");
    private final Image preview= new Image("", "preview");

    private final Div visor3d =new Div();
    private final Button btnVer3d = new Button("Ver 3D");

    private final Button volver =new Button("Volver");

    private PedidoItem itemActual = null;



    public PedidoItemVisorEmpleadoView(PedidoItemRepository itemRepo) {

        this.itemRepo =itemRepo;

        setPadding(true);


        setSpacing(true);

        setWidthFull();

        preview.setWidth("320px");
        preview.getStyle().set("border-radius","12px");

        preview.getStyle().set("box-shadow", "0 6px 18px rgba(0,0,0,.08)");
        preview.getStyle().set("background","var(--lumo-contrast-5pct)");



        visor3d.setWidthFull();

        visor3d.setHeight("420px");

        visor3d.getStyle().set("border-radius","14px")
                .set("overflow","hidden").set("border","1px solid var(--lumo-contrast-10pct)").set("box-shadow","0 6px 18px rgba(0,0,0,.06)");



        visor3d.setVisible(false);


        btnVer3d.getStyle().set("margin-top","8px");
        btnVer3d.addClickListener(e -> toggle3d());



        volver.addClickListener(e -> {
            try {
                UI.getCurrent().getPage().executeJs("history.back()");
            } catch (Exception ex) {
                UI.getCurrent().navigate("mis-trabajos");
            }
        });


        add(titulo,preview, btnVer3d, visor3d,volver);
    }





    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        Long id =null;



        try {
            String s = event.getRouteParameters().get("id").orElse(null);
            if (s != null) id =Long.parseLong(s);
        } catch (Exception ignored) {
            id = null;
        }



        if (id == null || id <= 0) {
            Notification.show("ID de item inválido", 2000,Position.MIDDLE);
            event.rerouteTo("mis-trabajos");
            return;
        }


        itemActual =itemRepo.findByIdCompleto(id).orElse(null);


        if (itemActual == null || itemActual.getModelo() == null) {
            Notification.show("Ese item no existe", 2200, Position.MIDDLE);
            event.rerouteTo("mis-trabajos");
            return;
        }



        Long mid =itemActual.getModelo().getId();

        titulo.setText(itemActual.getModelo().getNombre() != null
                ? itemActual.getModelo().getNombre()
                : ("Modelo #" + mid));

        preview.setSrc("/files/preview/" + mid);



        if (visor3d.isVisible()) {
            init3dReadOnly();
        }

    }



    private void toggle3d() {

        boolean nuevo =!visor3d.isVisible();


        visor3d.setVisible(nuevo);

        if (nuevo) {
            btnVer3d.setText("Ocultar 3D");
            init3dReadOnly();

        } else {
            btnVer3d.setText("Ver 3D");
            dispose3d();
        }
    }



    private void init3dReadOnly() {

        if (itemActual ==null || itemActual.getModelo() == null) return;

        String stlUrl= "/files/modelo/" + itemActual.getModelo().getId();


        String st =itemActual.getConfiguracionJson();


        if (st ==null || st.isBlank()) {
            st= "{\"transform\":{\"scale\":1.0,\"rotX\":0,\"rotY\":0,\"rotZ\":0,\"pos\":[0,0,0]},\"cuts\":[]}";
        }


        visor3d.getElement().executeJs(
                "try { window.tfgEditor3d.init($0,$1,$2,false,true); } catch(e){ console.warn(e); }",
                visor3d.getElement(),
                stlUrl,
                st
        );
    }



    private void dispose3d() {
        try {
            visor3d.getElement().executeJs(
                    "window.tfgEditor3d && window.tfgEditor3d.dispose && window.tfgEditor3d.dispose($0);",
                    visor3d.getElement()
            );
        } catch (Exception ignored) { }
    }



    @Override
    protected void onDetach(DetachEvent detachEvent) {
        super.onDetach(detachEvent);
        dispose3d();
    }
}
