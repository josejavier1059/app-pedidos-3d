package com.jose.tfg.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.renderer.ComponentRenderer;

import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.combobox.ComboBox;
import com.jose.tfg.model.VisibilidadModelo;
import java.util.ArrayList;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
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



        List<Modelo3d> modelosBase=modelos;

        TextField buscar =new TextField();

        buscar.setPlaceholder("Buscar por nombre o archivo...");
        buscar.setClearButtonVisible(true);

        buscar.setWidth("320px");

        ComboBox<VisibilidadModelo> filtroVis=new ComboBox<>();
        filtroVis.setItems(VisibilidadModelo.values());

        filtroVis.setPlaceholder("Visibilidad");

        filtroVis.setWidth("160px");

        HorizontalLayout filtros = new HorizontalLayout(buscar,filtroVis);
        filtros.setSpacing(true);
        add(filtros);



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

        grid.addColumn(m -> m.getVisibilidad() != null ? m.getVisibilidad().name() : "-")
                .setHeader("Visibilidad").setAutoWidth(true);

        grid.addColumn(Modelo3d::getNombreArchivoOriginal).setHeader("Archivo").setAutoWidth(true).setFlexGrow(1);



        grid.setItems(modelosBase);

        buscar.addValueChangeListener(e -> {
            refrescar(grid, modelosBase,buscar.getValue(),filtroVis.getValue());
        });



        filtroVis.addValueChangeListener(e -> {
            refrescar(grid,modelosBase, buscar.getValue(),filtroVis.getValue());
        });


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

    private void refrescar(Grid<Modelo3d> grid,List<Modelo3d> base,String texto, VisibilidadModelo vis) {

        List<Modelo3d> out =new ArrayList<>();



        String t = (texto != null ? texto.trim().toLowerCase() : "");

        for (Modelo3d m : base) {


            if (vis != null && m.getVisibilidad() != vis) continue;

            if (!t.isEmpty()) {

                String n =(m.getNombre() != null ? m.getNombre().toLowerCase() : "");
                String a=(m.getNombreArchivoOriginal() != null ? m.getNombreArchivoOriginal().toLowerCase() : "");


                if (!n.contains(t) && !a.contains(t)) continue;

            }


            out.add(m);
        }



        grid.setItems(out);
    }




}
