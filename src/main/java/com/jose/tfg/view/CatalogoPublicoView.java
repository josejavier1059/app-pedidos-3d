package com.jose.tfg.view;

import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.VisibilidadModelo;
import com.jose.tfg.repository.Modelo3dRepository;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.jose.tfg.service.StorageService;
import com.jose.tfg.view.componentes.BloquesVista;
import com.jose.tfg.view.componentes.PiePagina;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.jose.tfg.security.SecurityUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


@Route("catalogo")
@PageTitle("Catálogo | Isla3dLab")
@AnonymousAllowed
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

        addClassName("catalogo-pagina");
        setPadding(false);
        setSpacing(false);
        setWidthFull();

        add(crearBarraPublica(),crearHeroCatalogo());
        construirFiltros();
        construirContenedor();

        modelosBase = repo.findByVisibilidadAndEliminadoFalse(VisibilidadModelo.PUBLICO);
        refrescar();

        add(new PiePagina());
    }



    private Div crearBarraPublica() {
        Div barra=new Div();
        barra.addClassName("catalogo-topbar");

        
        Div marca =new Div();
        marca.setText("Isla3dLab");
        marca.addClassName("landing-logo");


        HorizontalLayout acciones = new HorizontalLayout();
        acciones.setPadding(false);
        acciones.setSpacing(true);

        Button inicio = new Button("Página principal", e -> UI.getCurrent().navigate(""));
        inicio.getElement().getThemeList().add("tertiary");



        Button subir =new Button("Subir modelo", e -> UI.getCurrent().navigate(estaLogueado() ? "subir-modelo" : "registro"));
        subir.getElement().getThemeList().add("primary");


        Button login = new Button(estaLogueado() ? "Volver a mi panel" : "Iniciar sesión", e -> UI.getCurrent().navigate(estaLogueado() ? "inicio" : "login"));
        login.getElement().getThemeList().add("secondary");

        acciones.add(inicio, subir,login);

        barra.add(marca,acciones);
        return barra;
    }



    private Div crearHeroCatalogo() {
        Div hero =new Div();
        hero.addClassName("catalogo-hero");

        Div texto=new Div();
        texto.addClassName("catalogo-hero-texto");

        Span badge =new Span("Catálogo público");
        badge.addClassName("landing-badge");

        H1 titulo =new H1("Explora modelos antes de preparar tu pedido");
        titulo.addClassName("catalogo-titulo");
        Span subtitulo =new Span("Consulta modelos públicos de Isla3dLab. Para configurar una impresión, añadir al carrito o subir tus propios archivos STL, necesitarás una cuenta.");
        subtitulo.addClassName("catalogo-subtitulo");

        texto.add(badge,titulo,subtitulo);

        Div foto =new Div();
        foto.addClassNames("landing-img-box", "catalogo-hero-foto");
        foto.getStyle().set("background-image","linear-gradient(135deg, rgba(15,23,42,0.20), rgba(37,99,235,0.12)), url('/themes/isla3dlab/img/landing/landing-catalogo.jpg')");
        Span nombre =new Span("landing-catalogo.jpg");
        nombre.addClassName("landing-img-nombre");
        foto.add(nombre);


        hero.add(texto,foto);
        return hero;
    }



    private void construirFiltros() {

        campoBuscar.setPlaceholder("Buscar por nombre o archivo...");
        campoBuscar.setClearButtonVisible(true);
        campoBuscar.setWidth("320px");


        soloConMiniatura.setValue(false);

        comboTipo.setItems("Todos", "Prediseñados","Subidos por usuarios");
        comboTipo.setValue("Todos");
        comboTipo.setWidth("210px");


        comboOrden.setItems("Más nuevos","Más antiguos", "A-Z", "Z-A");
        comboOrden.setValue("Más nuevos");
        comboOrden.setWidth("160px");


        Button botonLimpiar = BloquesVista.botonSecundario("Limpiar");
        botonLimpiar.addClickListener(e -> {
            campoBuscar.clear();
            soloConMiniatura.setValue(false);
            comboTipo.setValue("Todos");
            comboOrden.setValue("Más nuevos");
            refrescar();
        });



        campoBuscar.addValueChangeListener(e -> refrescar());
        soloConMiniatura.addValueChangeListener(e -> refrescar());
        comboTipo.addValueChangeListener(e -> refrescar());
        comboOrden.addValueChangeListener(e -> refrescar());


        HorizontalLayout filtros=new HorizontalLayout(campoBuscar,comboTipo, soloConMiniatura,comboOrden, botonLimpiar);
        filtros.addClassName("catalogo-filtros");
        filtros.setWidthFull();
        filtros.setSpacing(true);
        filtros.setDefaultVerticalComponentAlignment(Alignment.CENTER);
        filtros.getStyle().set("flex-wrap", "wrap");
        textoResultados.addClassName("catalogo-resultados");

        Div bloque =new Div();
        bloque.addClassName("catalogo-filtros-card");

        H2 titulo =new H2("Buscar modelos");
        titulo.addClassName("catalogo-filtros-titulo");

        Span ayuda =new Span("Filtra los modelos públicos disponibles. Las acciones de pedido se activan al iniciar sesión.");
        ayuda.addClassName("catalogo-filtros-ayuda");

        bloque.add(titulo,ayuda,filtros,textoResultados);
        add(bloque);
    }



    private void construirContenedor() {
        gridModelos.addClassName("catalogo-grid-modelos");
        add(gridModelos);
    }

    private void refrescar() {



        gridModelos.removeAll();

        String q ="";
        if (campoBuscar.getValue() != null) {
            q = campoBuscar.getValue().trim().toLowerCase();
        }

        boolean pedirSoloMini = soloConMiniatura.getValue() != null && soloConMiniatura.getValue();
        String tipo = comboTipo.getValue();
        String orden = comboOrden.getValue();

        List<Modelo3d> filtrados = new ArrayList<>();

        for (Modelo3d m : modelosBase){

            if (m ==null) continue;

            boolean tieneMini = tienePreview(m);

            if (pedirSoloMini && !tieneMini) continue;

            if (tipo != null && !tipo.equals("Todos")) {
                if (tipo.equals("Prediseñados") && !m.isEsPredisenado()) {
                    continue;
                }

                if (tipo.equals("Subidos por usuarios") && m.isEsPredisenado()) {
                    continue;
                }
            }

            if (!q.isEmpty()) {
                String nombre = "";
                String archivo = "";

                if (m.getNombre() != null) {
                    nombre = m.getNombre().toLowerCase();
                }

                if (m.getNombreArchivoOriginal() != null) {
                    archivo = m.getNombreArchivoOriginal().toLowerCase();
                }

                if (!nombre.contains(q) && !archivo.contains(q)){
                    continue;
                }
            }

            filtrados.add(m);
        }

        ordenar(filtrados,orden);

        textoResultados.setText(filtrados.size() + " modelo(s) encontrado(s)");

        if (filtrados.isEmpty()) {
            gridModelos.add(crearVacio());
            return;
        }

        for (Modelo3d m : filtrados) {
            gridModelos.add(crearCard(m));
        }
    }

    private void ordenar(List<Modelo3d> lista, String orden) {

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

        Div card = new Div();
        card.addClassName("catalogo-modelo-card");

        Div zonaImg = new Div();
        zonaImg.addClassName("catalogo-preview-modelo");

        if (tienePreview(m)) {
            Image img = new Image("/files/preview/" + m.getId(), "preview modelo");
            zonaImg.add(img);
        } else {
           zonaImg.getStyle().set("background-image","linear-gradient(135deg, rgba(15,23,42,0.12), rgba(37,99,235,0.10)), url('/themes/isla3dlab/img/catalogo/catalogo-placeholder.jpg')");

            Span sinMini = new Span("catalogo-placeholder.jpg");
            sinMini.addClassName("catalogo-sin-preview");
            zonaImg.add(sinMini);
        }

        Div cuerpo =new Div();
        cuerpo.addClassName("catalogo-card-cuerpo");

        Span nombre = new Span(nombreModelo(m));
        nombre.addClassName("catalogo-nombre-modelo");

        Span archivo = new Span(nombreArchivo(m));
        archivo.addClassName("catalogo-archivo-modelo");

        Div datos = new Div();
        datos.addClassName("catalogo-datos-modelo");

        if (m.isEsPredisenado()) {
            datos.add(etiquetaDato("Prediseñado"));
        } else {
            datos.add(etiquetaDato("Usuario"));
        }

        if (m.getVolumenCm3() != null) {
            datos.add(etiquetaDato(formatearNumero(m.getVolumenCm3()) + " cm³"));
        }

        if (m.getAlturaMax() != null) {
            datos.add(etiquetaDato("Alt. " + formatearNumero(m.getAlturaMax()) + " mm"));
        }

        Span aviso =new Span(estaLogueado() ? "Puedes abrir el modelo para configurarlo." : "Inicia sesión o crea una cuenta para configurarlo.");
        aviso.addClassName("catalogo-aviso-card");

        Button botonVer = BloquesVista.botonPrincipal(estaLogueado() ? "Ver modelo" : "Crear cuenta para configurar");
        botonVer.addClickListener(e -> {
            UI ui = UI.getCurrent();

            if (ui != null) {
                if (estaLogueado()) {
                    ui.navigate("modelo/" + m.getId());
                } else {
                    ui.navigate("registro");
                }
            }
        });

        botonVer.addClassName("catalogo-boton-card");

        cuerpo.add(nombre, archivo, datos, aviso, botonVer);
        card.add(zonaImg,cuerpo);

        return card;
    }

    private Span etiquetaDato(String texto) {
        Span span = new Span(texto);
        span.addClassName("catalogo-dato-modelo");
        return span;
    }

    private Div crearVacio() {
        Div caja = new Div();
        caja.addClassName("catalogo-card-vacia");

        caja.add(new Span("No se han encontrado modelos con los filtros actuales."));

        return caja;
    }

    private boolean tienePreview(Modelo3d m) {

        if (m == null) {
            return false;
        }

        if (m.getPreviewRuta() == null || m.getPreviewRuta().trim().isEmpty()) {
            return false;
        }

        try {
            Path png = storage.resolverRutaRelativa(m.getPreviewRuta());
            return Files.exists(png);
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean estaLogueado() {
        Object auth= SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return auth instanceof SecurityUserDetails;
    }

    private String nombreModelo(Modelo3d m) {

        if (m.getNombre() != null && !m.getNombre().trim().isEmpty()) {
            return m.getNombre();
        }

        return "Modelo #" + m.getId();
    }

    private String nombreArchivo(Modelo3d m) {

        if (m.getNombreArchivoOriginal() != null && !m.getNombreArchivoOriginal().trim().isEmpty()) {
            return m.getNombreArchivoOriginal();
        }

        return "Archivo STL";
    }

    private String formatearNumero(Float valor) {

        if (valor == null) {
            return "-";
        }

        return String.format(java.util.Locale.US, "%.1f", valor);
    }
}
