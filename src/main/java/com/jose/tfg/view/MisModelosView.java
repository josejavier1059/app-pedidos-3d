package com.jose.tfg.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.renderer.ComponentRenderer;


import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.Modelo3dRepository;
import com.jose.tfg.security.SecurityUserDetails;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;



import java.util.List;

@Route(value="mis-modelos", layout= MainLayout.class)
@PageTitle("Mis modelos")
//lo mismo de antes, empleado y admin deberian de ver esto?
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class MisModelosView extends VerticalLayout {

    public MisModelosView(Modelo3dRepository repo) {

        setPadding(true);
        setSpacing(true);

        add(new H2("Mis modelos"));


        Usuario actual = usuarioActual();

        List<Modelo3d> modelos= repo.findByPropietarioId(actual.getId());

        Grid<Modelo3d> grid=new Grid<>(Modelo3d.class,false);

        grid.addColumn(new ComponentRenderer<Component, Modelo3d>(m -> {

            if (m.getPreviewRuta() == null || m.getPreviewRuta().trim().isEmpty()) {
                Span s=new Span("sin mini");
                s.getStyle().set("opacity","0.6");
                return s;
            }

            Image img=new Image("/files/preview/" + m.getId(), "preview");
            img.setWidth("70px");
            img.setHeight("70px");
            img.getStyle().set("object-fit", "cover");
            img.getStyle().set("border-radius","8px");

            return img;


        })).setHeader("Mini").setAutoWidth(true).setFlexGrow(0);

        //grid.addColumn(Modelo3d::getId).setHeader("ID").setAutoWidth(true); realmente el id es irrelevante para
        //el usuario, pero para el admin/empleado?

        grid.addColumn(Modelo3d::getNombre).setHeader("Nombre").setAutoWidth(true).setFlexGrow(1);

        grid.addColumn(m -> m.getVisibilidad().name()).setHeader("Visibilidad").setAutoWidth(true);
        grid.addColumn(Modelo3d::getNombreArchivoOriginal).setHeader("Archivo").setAutoWidth(true).setFlexGrow(1);

        grid.setItems(modelos);

        grid.addItemClickListener(ev -> {
            Modelo3d m=ev.getItem();

            if (m !=null && m.getId() !=null) {
                getUI().ifPresent(ui -> ui.navigate("modelo/"+m.getId()));

            }
        });


        grid.setHeight("85vh");


        add(grid);


    }

    private Usuario usuarioActual() {


        Object p= SecurityContextHolder.getContext().getAuthentication().getPrincipal();


        if (p instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) p).getUsuario();
        }


        throw new RuntimeException("No hay usuario autenticado");
    }
}
