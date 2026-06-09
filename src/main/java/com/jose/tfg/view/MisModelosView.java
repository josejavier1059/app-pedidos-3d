package com.jose.tfg.view;


import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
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
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.jose.tfg.service.ModeloService;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.Notification.Position;
import com.jose.tfg.view.componentes.PiePagina;
import java.util.Comparator;


@Route(value="mis-modelos", layout= MainLayout.class)
@PageTitle("Mis modelos")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class MisModelosView extends VerticalLayout {

    private final Modelo3dRepository repo;
    private final ModeloService modeloService;
    private List<Modelo3d> modelosBase = new ArrayList<>();

    private TextField buscar =new TextField();
    private ComboBox<VisibilidadModelo> filtroVisibilidad = new ComboBox<>();
    private ComboBox<String> filtroOrden = new ComboBox<>();

    private Span textoResultados = new Span("");
    private Div gridModelos = new Div();

    public MisModelosView(Modelo3dRepository repo,ModeloService modeloService) {
        this.repo = repo;
        this.modeloService = modeloService;
        addClassName("isla-pagina");
        setPadding(false);
        setSpacing(false);
        setWidthFull();

        add(
                BloquesVista.titulo("Mis modelos"),
                BloquesVista.subtitulo("Consulta los modelos STL que has subido a Isla3dLab.")
        );

        Usuario actual = usuarioActual();

        modelosBase = repo.findByPropietarioIdAndEliminadoFalse(actual.getId());

        construirFiltros();
        construirGrid();

        refrescar();
        add(new PiePagina());
    }

    private void construirFiltros() {

        buscar.setPlaceholder("Buscar por nombre o archivo...");
        buscar.setClearButtonVisible(true);
        buscar.setWidth("320px");

        filtroVisibilidad.setItems(VisibilidadModelo.values());
        filtroVisibilidad.setPlaceholder("Visibilidad");
        filtroVisibilidad.setClearButtonVisible(true);
        filtroVisibilidad.setWidth("170px");

        filtroOrden.setItems("Más nuevos", "Más antiguos", "A-Z", "Z-A");
        filtroOrden.setValue("Más nuevos");
        filtroOrden.setWidth("160px");

        Button limpiar = BloquesVista.botonSecundario("Limpiar");
        limpiar.addClickListener(e -> {
            buscar.clear();
            filtroVisibilidad.clear();
            filtroOrden.setValue("Más nuevos");
            refrescar();
        });

        buscar.addValueChangeListener(e -> refrescar());
        filtroVisibilidad.addValueChangeListener(e -> refrescar());
        filtroOrden.addValueChangeListener(e -> refrescar());

        HorizontalLayout barra = new HorizontalLayout(
                buscar,
                filtroVisibilidad,
                filtroOrden,
                limpiar
        );

        barra.addClassName("barra-modelos-usuario");
        barra.setWidthFull();
        barra.setSpacing(true);
        barra.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        barra.getStyle().set("flex-wrap", "wrap");

        textoResultados.addClassName("texto-modelos-usuario");

        add(barra, textoResultados);
    }

    private void construirGrid() {
        gridModelos.addClassName("grid-modelos-usuario");
        add(gridModelos);
    }

    private void refrescar() {

        gridModelos.removeAll();

        String texto = "";

        if (buscar.getValue() != null) {
            texto = buscar.getValue().trim().toLowerCase();
        }

        VisibilidadModelo visibilidad = filtroVisibilidad.getValue();

        List<Modelo3d> filtrados = new ArrayList<>();

        for (Modelo3d m : modelosBase) {

            if (m == null) {
                continue;
            }

            if (visibilidad != null && m.getVisibilidad() != visibilidad) {
                continue;
            }

            if (!texto.isEmpty()) {

                String nombre = "";

                if (m.getNombre() != null) {
                    nombre = m.getNombre().toLowerCase();
                }

                String archivo = "";

                if (m.getNombreArchivoOriginal() != null) {
                    archivo = m.getNombreArchivoOriginal().toLowerCase();
                }

                if (!nombre.contains(texto) && !archivo.contains(texto)) {
                    continue;
                }
            }

            filtrados.add(m);
        }

        ordenar(filtrados);

        textoResultados.setText(filtrados.size() + " modelo(s) encontrado(s)");

        if (filtrados.isEmpty()) {
            gridModelos.add(crearVacio());
            return;
        }

        for (Modelo3d m : filtrados) {
            gridModelos.add(crearCard(m));
        }
    }

    private void ordenar(List<Modelo3d> lista) {

        String orden = filtroOrden.getValue();

        if (orden == null) {
            orden = "Más nuevos";
        }

        if (orden.equals("Más nuevos")) {
            lista.sort((a,b) -> {
                if (a.getFechaSubida() == null || b.getFechaSubida() == null) {
                    return 0;
                }

                return b.getFechaSubida().compareTo(a.getFechaSubida());
            });

            return;
        }

        if (orden.equals("Más antiguos")) {
            lista.sort((a,b) -> {
                if (a.getFechaSubida() == null || b.getFechaSubida() == null) {
                    return 0;
                }

                return a.getFechaSubida().compareTo(b.getFechaSubida());
            });

            return;
        }

        if (orden.equals("A-Z")) {
            lista.sort(Comparator.comparing(m -> {
                if (m.getNombre() == null) {
                    return "";
                }

                return m.getNombre().toLowerCase();
            }));

            return;
        }

        if (orden.equals("Z-A")) {
            lista.sort((a,b) -> {
                String na = "";

                if (a.getNombre() != null) {
                    na = a.getNombre().toLowerCase();
                }

                String nb = "";

                if (b.getNombre() != null) {
                    nb = b.getNombre().toLowerCase();
                }

                return nb.compareTo(na);
            });
        }
    }

    private Div crearCard(Modelo3d m) {

        Div card = new Div();
        card.addClassName("card-modelo-usuario");

        Div zonaPreview = new Div();
        zonaPreview.addClassName("preview-modelo-usuario");

        if (m.getPreviewRuta() != null && !m.getPreviewRuta().trim().isEmpty()) {
            Image img = new Image("/files/preview/" + m.getId(), "preview");
            zonaPreview.add(img);
        } else {
            Span sinPreview = new Span("Sin miniatura");
            sinPreview.addClassName("sin-preview-modelo");
            zonaPreview.add(sinPreview);
        }

        Span nombre = new Span(nombreModelo(m));
        nombre.addClassName("nombre-modelo-usuario");

        Span archivo = new Span(nombreArchivo(m));
        archivo.addClassName("archivo-modelo-usuario");

        Div datos = new Div();
        datos.addClassName("datos-modelo-usuario");

        datos.add(etiquetaVisibilidad(m.getVisibilidad()));

        if (m.isEsPredisenado()) {
            datos.add(etiquetaDato("Prediseñado"));
        } else {
            datos.add(etiquetaDato("Subido por mí"));
        }

        if (m.getVolumenCm3() != null) {
            datos.add(etiquetaDato(formatearNumero(m.getVolumenCm3()) + " cm³"));
        }

        if (m.getAlturaMax() != null) {
            datos.add(etiquetaDato("Alt. " + formatearNumero(m.getAlturaMax()) + " mm"));
        }

        Button ver = BloquesVista.botonPrincipal("Ver modelo");

        ver.addClickListener(e -> {
            UI.getCurrent().navigate("modelo/" + m.getId());
        });

        ver.getStyle().set("width", "100%");



        Button eliminar = BloquesVista.botonSecundario("Eliminar");
        eliminar.addClassName("boton-eliminar-modelo");

        eliminar.addClickListener(e -> confirmarEliminarModelo(m));

        eliminar.getStyle().set("width", "100%");



        card.add(zonaPreview, nombre, archivo, datos, ver, eliminar);

        return card;
    }



    private void confirmarEliminarModelo(Modelo3d modelo) {
        if (modelo== null || modelo.getId()== null) return;
        ConfirmDialog dialogo = new ConfirmDialog();
        dialogo.setHeader("Eliminar modelo");
        dialogo.setText("El modelo dejará de aparecer en tus modelos y en el catálogo, pero se conservará si ya forma parte de algún pedido.");

        dialogo.setCancelable(true);
        dialogo.setCancelText("Cancelar");
        dialogo.setConfirmText("Eliminar");
        dialogo.setConfirmButtonTheme("error primary");
        dialogo.addConfirmListener(e -> eliminarModeloVista(modelo));


        dialogo.open();
    }


    private void eliminarModeloVista(Modelo3d modelo) {

        try {

            modeloService.eliminarModelo(modelo.getId(), usuarioActual());

            modelosBase.removeIf(m -> m != null &&
                            m.getId() != null && m.getId().equals(modelo.getId())
            );

            refrescar();
            Notification.show("Modelo eliminado",2200, Position.BOTTOM_START);

        } catch (Exception ex) {
            Notification.show(ex.getMessage(), 3000,Position.MIDDLE);
        }
    }



    private Span etiquetaVisibilidad(VisibilidadModelo visibilidad) {

        Span span;

        if (visibilidad == VisibilidadModelo.PUBLICO) {
            span = etiquetaDato("Público");
            span.addClassName("dato-modelo-publico");
            return span;
        }

        span = etiquetaDato("Privado");
        span.addClassName("dato-modelo-privado");

        return span;
    }

    private Span etiquetaDato(String texto) {
        Span span = new Span(texto);
        span.addClassName("dato-modelo-usuario");
        return span;
    }

    private Div crearVacio() {
        Div caja = new Div();
        caja.addClassName("modelos-vacio");

        caja.add(new Span("No hay modelos que coincidan con los filtros actuales."));

        return caja;
    }

    private Usuario usuarioActual() {

        Object p = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) p).getUsuario();
        }

        throw new RuntimeException("No hay usuario autenticado");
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