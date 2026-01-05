package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.repository.Modelo3dRepository;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.RolesAllowed;

@Route(value="modelo/:id", layout= MainLayout.class)
@PageTitle("Detalle modelo")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class ModeloDetalleView extends VerticalLayout implements BeforeEnterObserver {

    private final Modelo3dRepository repo;

    private H2 titulo =new H2("Modelo");
    private Image preview= new Image("", "preview");
    private Paragraph info= new Paragraph("");

    public ModeloDetalleView(Modelo3dRepository repo) {

        this.repo=repo;
        setPadding(true);
        setSpacing(true);
        preview.setWidth("320px");

        preview.getStyle().set("border-radius", "12px");
        add(titulo, preview,info);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {


        String s= event.getRouteParameters().get("id").orElse(null);
        if (s==null) {
            event.rerouteTo("catalogo");
            return;
        }

        Long id;
        try { id =Long.parseLong(s);}
        catch (Exception e) {

            event.rerouteTo("catalogo");
            return;
        }

        Modelo3d m =repo.findById(id).orElse(null);
        if (m ==null) {

            event.rerouteTo("catalogo");
            return;
        }

        titulo.setText(m.getNombre() != null ? m.getNombre() :("Modelo #" + m.getId()));
        preview.setSrc("/files/preview/" + m.getId());

        info.setText("Visibilidad: " + (m.getVisibilidad() != null ? m.getVisibilidad().name() : "-"));


        Anchor stl =new Anchor("/files/modelo/" + m.getId(),"descargar STL");

        stl.getElement().setAttribute("target","_blank");

        Button volver=new Button("Volver",e -> getUI().ifPresent(ui -> ui.navigate("catalogo")));

        //para mas adelante
        Button editar = new Button("Modificar modelo", e ->
                getUI().ifPresent(ui -> ui.navigate("editor/" + m.getId()))
        );

        while (getComponentCount() >3) remove(getComponentAt(3));


        add(stl,editar,volver);
    }
}
