package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.VisibilidadModelo;
import com.jose.tfg.repository.Modelo3dRepository;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.jose.tfg.service.StorageService;
import java.nio.file.Files;
import java.nio.file.Path;


@Route(value="catalogo", layout= MainLayout.class)
@PageTitle("Catálogo público")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class CatalogoPublicoView extends VerticalLayout {

    private final Modelo3dRepository repo;


    private final StorageService storage;

    private List<Modelo3d> modelosBase= new ArrayList<>();

    private TextField campoBuscar =new TextField();
    private Checkbox soloConMiniatura= new Checkbox("Solo con miniatura");

    private ComboBox<String> comboTipo=new ComboBox<>();

    private ComboBox<String> comboOrden= new ComboBox<>();

    private Span textoResultados = new Span("");

    private Div gridModelos=new Div();

    public CatalogoPublicoView(Modelo3dRepository repo, StorageService storage) {
        this.repo =repo;
        this.storage = storage;
        setPadding(true);
        setSpacing(true);
        add(new H2("Catálogo público"));
        construirFiltros();
        construirContenedor();
        // Cargo la base una vez------no recarga en vivo----quizas en futuras versiones
        modelosBase = repo.findByVisibilidad(VisibilidadModelo.PUBLICO);
        refrescar();
    }




    private void construirFiltros() {

        campoBuscar.setPlaceholder("Buscar por nombre o archivo...");
        campoBuscar.setClearButtonVisible(true);
        campoBuscar.setWidth("320px");


        soloConMiniatura.setValue(false);

        comboTipo.setItems("Todos", "Prediseñados","Subidos por usuarios");
        comboTipo.setValue("Todos");
        comboTipo.setWidth("200px");


        comboOrden.setItems("Más nuevos","Más antiguos","A-Z", "Z-A");
        comboOrden.setValue("Más nuevos");
        comboOrden.setWidth("150px");


        Button botonLimpiar = new Button("Limpiar",e -> {
            campoBuscar.clear();
            soloConMiniatura.setValue(false);
            comboTipo.setValue("Todos");
            comboOrden.setValue("Más nuevos");
            refrescar();
        });



        //de momento refresco al momento,si el catalogo se me hace muy grande deberia de meter boton buscar
        campoBuscar.addValueChangeListener(e -> refrescar());
        soloConMiniatura.addValueChangeListener(e -> refrescar());
        comboTipo.addValueChangeListener(e -> refrescar());
        comboOrden.addValueChangeListener(e -> refrescar());


        HorizontalLayout filtros=new HorizontalLayout(campoBuscar,comboTipo, soloConMiniatura,comboOrden, botonLimpiar);
        filtros.setDefaultVerticalComponentAlignment(Alignment.CENTER);
        filtros.setSpacing(true);
        textoResultados.getStyle().set("opacity","0.7");
        textoResultados.getStyle().set("margin-top","4px");



        add(filtros,textoResultados);
    }

    private void construirContenedor() {

        gridModelos.getStyle().set("display","grid");

        gridModelos.getStyle().set("grid-template-columns","repeat(auto-fill,minmax(180px,1fr))");
        gridModelos.getStyle().set("gap","14px");
        gridModelos.getStyle().set("margin-top","12px");

        gridModelos.setWidthFull();


        add(gridModelos);
        setSizeFull();
    }

    private void refrescar() {



        gridModelos.removeAll();

        String q =(campoBuscar.getValue() != null ? campoBuscar.getValue().trim().toLowerCase() : "");
        boolean pedirSoloMini =soloConMiniatura.getValue() != null && soloConMiniatura.getValue();
        String tipo= comboTipo.getValue();
        String orden=comboOrden.getValue();

        List<Modelo3d> filtrados=new ArrayList<>();


        for (Modelo3d m : modelosBase){

            if (m ==null) continue;

            boolean tieneMiniReal = false;

            if (m.getPreviewRuta() != null && !m.getPreviewRuta().trim().isEmpty()) {
                try {
                    Path png= storage.resolverRutaRelativa(m.getPreviewRuta());
                    tieneMiniReal=Files.exists(png);
                } catch (Exception ignored) {
                    tieneMiniReal =false;
                }
            }

            if (pedirSoloMini && !tieneMiniReal) continue;



            if (tipo != null && !tipo.equals("Todos")) {
                if (tipo.equals("Prediseñados") && !m.isEsPredisenado()) continue;
                if (tipo.equals("Subidos por usuarios") && m.isEsPredisenado()) continue;
            }


            if (q != null && !q.isEmpty()) {
                String nombre = (m.getNombre() != null ? m.getNombre().toLowerCase() : "");
                String arch = (m.getNombreArchivoOriginal() != null ? m.getNombreArchivoOriginal().toLowerCase() : "");
                if (!nombre.contains(q) && !arch.contains(q)) continue;
            }


            filtrados.add(m);
        }


        ordenar(filtrados,orden);


        textoResultados.setText(filtrados.size() +" resultado(s)");


        for (Modelo3d m : filtrados) {
            gridModelos.add(crearCard(m));
        }

    }

    private void ordenar(List<Modelo3d> lista,String orden) {

        if (orden == null) orden ="Más nuevos";


        if (orden.equals("Más nuevos")) {
            lista.sort((a,b) -> {
                if (a.getFechaSubida() == null || b.getFechaSubida() == null){
                    return 0;
                }
                return b.getFechaSubida().compareTo(a.getFechaSubida());
            });

            return;
        }

        if (orden.equals("Más antiguos")) {
            lista.sort((a,b) -> {
                if (a.getFechaSubida() == null || b.getFechaSubida() == null){
                    return 0;
                }

                return a.getFechaSubida().compareTo(b.getFechaSubida());
            });
            return;
        }

        if (orden.equals("A-Z")) {
            lista.sort(Comparator.comparing(m -> (m.getNombre() != null ? m.getNombre().toLowerCase() : "")));
            return;
        }

        if (orden.equals("Z-A")) {
            lista.sort((a,b) -> {
                String na=(a.getNombre() != null ? a.getNombre().toLowerCase() : "");
                String nb=(b.getNombre() != null ? b.getNombre().toLowerCase() : "");
                return nb.compareTo(na);
            });
        }
    }

    private Div crearCard(Modelo3d m) {

        Div card=new Div();
        card.getStyle().set("border","1px solid rgba(0,0,0,0.10)");
        card.getStyle().set("border-radius","12px");
        card.getStyle().set("padding","10px");
        card.getStyle().set("cursor","pointer");
        card.getStyle().set("background","#fff");
        card.getStyle().set("box-shadow","0 1px 6px rgba(0,0,0,0.06)");

        Div zonaImg=new Div();
        zonaImg.getStyle().set("height","150px");
        zonaImg.getStyle().set("border-radius","10px");
        zonaImg.getStyle().set("overflow","hidden");
        zonaImg.getStyle().set("background","#f3f4f6");
        zonaImg.getStyle().set("display","flex");
        zonaImg.getStyle().set("align-items","center");
        zonaImg.getStyle().set("justify-content","center");

        boolean tieneMiniReal = false;

        if (m.getPreviewRuta() != null && !m.getPreviewRuta().trim().isEmpty()) {
            try {
                Path png = storage.resolverRutaRelativa(m.getPreviewRuta());
                tieneMiniReal = Files.exists(png);
            } catch (Exception ignored) {
                tieneMiniReal = false;
            }
        }

        if (tieneMiniReal) {
            //de momento preview usa files/preview/id para no exponer rutas físicas del servidor
            Image img =new Image("/files/preview/" +m.getId(),"preview");
            img.setWidth("100%");
            img.setHeight("150px");
            img.getStyle().set("object-fit","cover");
            zonaImg.add(img);
        } else {
            Span s=new Span("sin mini");
            s.getStyle().set("opacity","0.6");
            zonaImg.add(s);
        }

            Span nombre=new Span(m.getNombre() != null ? m.getNombre() : ("Modelo #" + m.getId()));
        nombre.getStyle().set("font-weight","600");
        nombre.getStyle().set("display","block");
        nombre.getStyle().set("margin-top","10px");

        Span archivo =new Span(m.getNombreArchivoOriginal() != null ? m.getNombreArchivoOriginal() : "");
        archivo.getStyle().set("display","block");
        archivo.getStyle().set("opacity","0.65");
        archivo.getStyle().set("font-size","0.85em");

        card.add(zonaImg, nombre, archivo);

        //por ahora click en la carta para entrar pero quizas sea poco intuitivo para gente que usa poco internet
        card.getElement().addEventListener("click", e -> {
            UI ui=UI.getCurrent();
            if (ui != null) ui.navigate("modelo/" + m.getId());
        });

        card.getElement().addEventListener("mouseover", e -> {
            card.getStyle().set("box-shadow","0 3px 14px rgba(0,0,0,0.12)");

        });
        card.getElement().addEventListener("mouseout", e -> {
            card.getStyle().set("box-shadow","0 1px 6px rgba(0,0,0,0.06)");
        });


        return card;
    }
}
