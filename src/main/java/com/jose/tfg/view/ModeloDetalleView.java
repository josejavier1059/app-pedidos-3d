package com.jose.tfg.view;
import com.jose.tfg.repository.Modelo3dRepository;
import com.vaadin.flow.component.button.Button;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.*;
import com.jose.tfg.repository.MaterialRepository;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.BorradorService;
import com.jose.tfg.service.CarritoService;
import com.jose.tfg.service.CosteService;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.Notification.Position;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.dom.DomEventListener;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import com.jose.tfg.view.componentes.BloquesVista;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

@Route(value="modelo/:id", layout= MainLayout.class)
@PageTitle("Detalle modelo")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
@JsModule("./editor3d.js")
public class ModeloDetalleView extends VerticalLayout implements BeforeEnterObserver {


    private final Modelo3dRepository repo;

    private final MaterialRepository materialRepo;

    private final BorradorService borradorService;

    private final CosteService costeService;
    private final CarritoService carritoService;

    private final H2 titulo =new H2("Modelo");
    private final Span badgeVis=new Span("-");



    private final Image preview =new Image("","preview");
    private final Div visor3d=new Div();

    private final Button btnVer3d = BloquesVista.botonSecundario("Ver 3D");

    private final ComboBox<Material> comboMaterial =new ComboBox<Material>("Material");
    private final ComboBox<ResolucionImpresion> comboResolucion =new ComboBox<ResolucionImpresion>("Resolución");
    private final Checkbox checkSoportes=new Checkbox("Soportes");

    private final IntegerField campoCantidad= new IntegerField("Cantidad");

    private final Span costeUnit=new Span("-");
    private final Span costeLinea=new Span("-");
    private final Span volReal = new Span("-");
    private final Span volFicha = new Span("-");

    private final VerticalLayout acciones =new VerticalLayout();

    private Modelo3d modeloActual = null;


    private String jsonActual= null;

    private final NumberFormat nf=NumberFormat.getNumberInstance(new Locale("es","ES"));

    public ModeloDetalleView(Modelo3dRepository repo,MaterialRepository materialRepo, BorradorService borradorService,
                             CosteService costeService,CarritoService carritoService) {

        this.repo =repo;
        this.materialRepo= materialRepo;
        this.borradorService=borradorService;
        this.costeService =costeService;
        this.carritoService =carritoService;



        nf.setMinimumFractionDigits(2);

        nf.setMaximumFractionDigits(2);

        addClassName("isla-pagina");
        setPadding(false);
        setSpacing(false);
        setWidthFull();



        titulo.addClassName("modelo-detalle-titulo");

        badgeVis.addClassName("modelo-badge");

        preview.addClassName("modelo-preview-grande");

        //  el placeholder por si acaso falla
        preview.getElement().addEventListener("error", new PreviewErrorListener());

        visor3d.addClassName("modelo-visor-3d");
        visor3d.setVisible(false);

        btnVer3d.getStyle().set("margin-top","12px");



        btnVer3d.addClickListener(new Ver3dClick());


        comboMaterial.setWidthFull();


        comboMaterial.setItemLabelGenerator(new MaterialLabel());


        comboResolucion.setItems(ResolucionImpresion.values());
        comboResolucion.setWidthFull();
        comboResolucion.setValue(ResolucionImpresion.MEDIA);


        campoCantidad.setMin(1);
        campoCantidad.setStepButtonsVisible(true);
        campoCantidad.setValue(1);
        campoCantidad.setWidthFull();


        comboMaterial.addValueChangeListener(e -> recalcularCoste());
        comboResolucion.addValueChangeListener(e -> recalcularCoste());
        checkSoportes.addValueChangeListener(e -> recalcularCoste());
        campoCantidad.addValueChangeListener(e -> recalcularCoste());

        acciones.setPadding(false);
        acciones.setSpacing(true);
        acciones.addClassName("modelo-acciones");

    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        Long id =null;

        try {
            String s= event.getRouteParameters().get("id").orElse(null);
            if (s != null) id =Long.parseLong(s);
        } catch (Exception e)
        {
            id =null;
        }

        if (id == null) {
            event.rerouteTo("catalogo");
            return;
        }

        Modelo3d m=repo.findByIdConPropietario(id).orElse(null);

        if (m == null) {
            event.rerouteTo("catalogo");
            return;
        }

        if (!puedeVerModelo(m)) {

            if (m.isEliminado()) {
                Notification.show("Este modelo ya no está disponible", 2500,Position.MIDDLE);
            } else {
                Notification.show("No tienes permisos para ver este modelo", 2500,Position.MIDDLE);
            }

            event.rerouteTo("catalogo");
            return;
        }

        modeloActual =m;

        titulo.setText(m.getNombre() != null ? m.getNombre() : ("Modelo #" + m.getId()));





        preview.setSrc("/files/preview/" + m.getId());




        List<Material> mats= materialRepo.findAll();

        comboMaterial.setItems(mats);

        if (comboMaterial.getValue() == null && mats != null && !mats.isEmpty()) {
            comboMaterial.setValue(mats.get(0));
        }

        jsonActual =null;
        try {
            Usuario u=usuarioActual();
            jsonActual =borradorService.cargarJson(u,modeloActual);
        } catch (Exception ex) {

            jsonActual= null;

        }

        acciones.removeAll();





        Anchor stl =new Anchor("/files/modelo/" + m.getId(), "Descargar STL");
        stl.getElement().setAttribute("target","_blank");
        stl.getElement().getThemeList().add("button");
        stl.getElement().getThemeList().add("secondary");
        stl.getStyle().set("text-align", "center");
        stl.getStyle().set("width", "100%");
        stl.getStyle().set("box-sizing", "border-box");


        Button editar = BloquesVista.botonSecundario("Modificar modelo");
        editar.addClickListener(new EditarClick(m.getId()));

        Button anadir = BloquesVista.botonPrincipal("Añadir al carrito");
        anadir.addClickListener(new AnadirClick());

        Button volver = BloquesVista.botonSecundario("Volver al catálogo");
        volver.addClickListener(new VolverClick());




        editar.setWidthFull();
        anadir.setWidthFull();
        volver.setWidthFull();

        acciones.add(anadir, editar, stl, volver);

        removeAll();

        Div izquierda =crearPanelModelo(m);

        Div derecha = crearPanelConfiguracion();

        Div layout= new Div();

        layout.addClassName("modelo-detalle-layout");
        layout.add(izquierda,derecha);

        add(layout);

        recalcularCoste();

        if (visor3d.isVisible()) {
            init3dReadOnly();
        }


    }


    private Div crearPanelModelo(Modelo3d m) {
        Div panel =new Div();
        panel.addClassName("modelo-detalle-panel");
        Div cabecera = new Div();
        cabecera.addClassName("modelo-detalle-cabecera");


        Div textos =new Div();

        Span subtitulo= new Span(nombreArchivoModelo(m));
        subtitulo.addClassName("modelo-detalle-subtitulo");

        prepararBadgeVisibilidad(m);

        textos.add(titulo, subtitulo);
        cabecera.add(textos, badgeVis);

        panel.add(cabecera, preview, btnVer3d,visor3d, crearDatosTecnicosModelo(m));

        return panel;

    }

    private Div crearPanelConfiguracion() {

        Div panel= new Div();

        panel.addClassName("modelo-detalle-panel");

        Div tituloPanel = new Div();
        tituloPanel.setText("Configurar impresión");

        tituloPanel.addClassName("modelo-panel-titulo");

        Div formulario = new Div();
        formulario.addClassName("modelo-formulario");
        formulario.add(comboMaterial, comboResolucion,campoCantidad, checkSoportes);

        panel.add(tituloPanel,formulario, crearBloqueCosteModelo(), acciones, crearAyudaModelo());

        return panel;

    }

    private Div crearDatosTecnicosModelo(Modelo3d m) {


        Div datos= new Div();
        datos.addClassName("modelo-fila-datos");

        datos.add(
                datoModeloSpan("Volumen", volFicha),
                datoModelo("Altura del modelo base", formatearFloatModelo(m.getAlturaMax(), " mm")),
                datoModelo("Ancho del modelo base",formatearFloatModelo(m.getAnchoMax(), " mm")),
                datoModelo("Largo del modelo base", formatearFloatModelo(m.getLargoMax(), " mm"))
        );


        return datos;
    }

    private Div crearBloqueCosteModelo() {


        Div caja = new Div();
        caja.addClassName("modelo-coste");

        caja.add(
                lineaCosteModelo("Precio unitario",costeUnit),
                lineaCosteModelo("Volumen estimado", volReal),
                lineaCosteModelo("Total", costeLinea)
        );

        return caja;

    }

    private Div lineaCosteModelo(String texto,Span valor) {

        Div linea = new Div();
        linea.addClassName("modelo-coste-linea");

        Span izq= new Span(texto);

        linea.add(izq, valor);

        return linea;

    }


    private Div datoModeloSpan(String nombre,Span valor) {

        Div caja =new Div();
        caja.addClassName("modelo-dato");
        Span n = new Span(nombre);
        valor.getStyle().set("font-weight","700");

        caja.add(n, valor);

        return caja;
    }

    private Div datoModelo(String nombre,String valor) {

        Div caja =new Div();
        caja.addClassName("modelo-dato");
        Span n = new Span(nombre);
        Span v = new Span();
        v.getElement().setProperty("innerHTML","<strong>" + escaparHtmlModelo(valor) + "</strong>");

        caja.add(n, v);


        return caja;
    }

    private Div crearAyudaModelo() {
        Div aviso = new Div();
        aviso.addClassName("modelo-ayuda");
        aviso.setText("El precio se recalcula automáticamente según el material, la resolución, los soportes, la cantidad y los cambios guardados en el editor.");
        return aviso;
    }

    private void prepararBadgeVisibilidad(Modelo3d m) {
        VisibilidadModelo vis= m.getVisibilidad();

        badgeVis.setText(vis !=null ? vis.name() : "-");


        badgeVis.removeClassName("modelo-badge-publico");
        badgeVis.removeClassName("modelo-badge-privado");
        if (vis== VisibilidadModelo.PUBLICO) {
            badgeVis.addClassName("modelo-badge-publico");
        } else {
            badgeVis.addClassName("modelo-badge-privado");
        }
    }




    private String nombreArchivoModelo(Modelo3d m) {

        if (m.getNombreArchivoOriginal() != null && !m.getNombreArchivoOriginal().trim().isEmpty()) {
            return m.getNombreArchivoOriginal();
        }

        return "Archivo STL";
    }

    private String formatearFloatModelo(Float valor,String sufijo) {

        if (valor== null) {
            return "-";
        }

        return nf.format(valor) + sufijo;
    }

    private String escaparHtmlModelo(String texto) {


        if (texto == null) {
            return "";
        }

        return texto
                .replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;");
    }



    // ya esto es del 3d

    private class Ver3dClick implements com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>> {
        @Override
        public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> event) {
            toggle3d();
        }
    }

    private void toggle3d() {

        boolean nuevo= !visor3d.isVisible();

        visor3d.setVisible(nuevo);

        if (nuevo) {
            btnVer3d.setText("Ocultar 3D");
            init3dReadOnly();
        } else {

            btnVer3d.setText("Ver 3D");
            visor3d.getElement().executeJs(
                    "window.tfgEditor3d && window.tfgEditor3d.dispose && window.tfgEditor3d.dispose($0);",
                    visor3d.getElement()
            );

        }
    }

    private void init3dReadOnly() {

        if (modeloActual == null) return;

        String stlUrl = "/files/modelo/" + modeloActual.getId();

        String st= jsonActual;
        if (st == null || st.isBlank()) {
            st= "{\"transform\":{\"scale\":1.0,\"rotX\":0,\"rotY\":0,\"rotZ\":0,\"pos\":[0,0,0]},\"cuts\":[]}";
        }

        // readOnly=true => NO gizmo, solo solo camara
        visor3d.getElement().executeJs(
                "try { window.tfgEditor3d.init($0,$1, $2, false,true); } catch(e){ console.warn(e); }",
                visor3d.getElement(),
                stlUrl,
                st
        );
    }

    // coste y carrito

    private void recalcularCoste() {

        if (modeloActual == null) return;

        Material mat =comboMaterial.getValue();
        ResolucionImpresion res = comboResolucion.getValue();

        boolean sop= checkSoportes.getValue() != null && checkSoportes.getValue();

        int cant= 1;
        if (campoCantidad.getValue() != null) cant =campoCantidad.getValue();
        if (cant < 1) cant = 1;

        BigDecimal unit;
        BigDecimal lin;
        BigDecimal volEf;

        try {

            costeUnit.setText("Calculando...");
            costeLinea.setText("Calculando...");
            volReal.setText("Calculando...");

            volEf = costeService.calcularVolumenEfectivoCm3(modeloActual, jsonActual);

            if (volEf != null) {
                unit =costeService.calcularUnitarioDesdeVolumen(volEf.floatValue(),mat,res,sop);
            } else {
                unit =null;
            }

            lin =costeService.calcularLinea(unit,cant);

        } catch (Exception e) {

            e.printStackTrace();
            Notification.show("No se pudo calcular el volumen real. Revisa el log de Blender.",3000, Position.MIDDLE);

            unit=null;
            lin = null;
            volEf = null;
        }


        if (unit == null || lin == null || volEf == null) {

            costeUnit.setText("-");
            costeLinea.setText("-");
            volReal.setText("-");
            volFicha.setText("-");
            return;
        }


        costeUnit.setText(nf.format(unit) + " €");
        costeLinea.setText(nf.format(lin) + " €");
        volReal.setText(nf.format(volEf) + " cm³");
        volFicha.setText(nf.format(volEf) + " cm³");

    }

    private class AnadirClick implements com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>> {
        @Override
        public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> event) {
            anadirCarrito();
        }
    }

    private void anadirCarrito() {

        if (modeloActual == null) return;

        if (modeloActual.isEliminado()) {
            Notification.show("Este modelo está eliminado y no se puede añadir al carrito", 2500, Position.MIDDLE);
            return;
        }

        Material mat= comboMaterial.getValue();

        if (mat == null) {
            Notification.show("Selecciona un material", 2000, Position.MIDDLE);
            return;
        }

        ResolucionImpresion res =comboResolucion.getValue();


        if (res == null) res = ResolucionImpresion.MEDIA;

        boolean sop =checkSoportes.getValue() != null && checkSoportes.getValue();

        int cant= 1;

        if (campoCantidad.getValue() != null) cant =campoCantidad.getValue();

        if (cant < 1) cant= 1;

        BigDecimal volEfBd;

        try {
            volEfBd =costeService.calcularVolumenEfectivoCm3(modeloActual,jsonActual);
        } catch (Exception e) {
            e.printStackTrace();
            Notification.show("No se pudo calcular el volumen real de la pieza",3000, Position.MIDDLE);
            return;
        }

        if (volEfBd == null) {
            Notification.show("No se pudo calcular el volumen de la pieza",2500, Position.MIDDLE);
            return;
        }

        Float volEf =volEfBd.floatValue();
        BigDecimal unit= costeService.calcularUnitarioDesdeVolumen(volEf,mat,res, sop);
        BigDecimal lin=costeService.calcularLinea(unit, cant);

        if (unit == null || lin == null) {
            Notification.show("No se pudo calcular el precio de la pieza",2500, Position.MIDDLE);
            return;
        }

        try {
            carritoService.anadirItem(usuarioActual(), modeloActual, mat, cant, sop, res,
                    volEf, jsonActual, unit,lin);

            Notification.show("Añadido al carrito",2000, Position.BOTTOM_START);
        } catch (Exception e) {
            Notification.show("No se pudo añadir al carrito",2500, Position.MIDDLE);
        }
    }

    // alguna que otra accion

    private class EditarClick implements com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>> {
        private final Long id;
        public EditarClick(Long id) { this.id= id; }

        @Override
        public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> event) {
            if (getUI().isPresent() && id != null) {
                getUI().get().navigate("editor/" + id);
            }
        }
    }

    private class VolverClick implements com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>> {
        @Override
        public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> event) {
            if (getUI().isPresent()) {
                getUI().get().navigate("catalogo");
            }
        }
    }

    //  auth y permisos

    private Usuario usuarioActual() {

        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();


        if (p instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) p).getUsuario();
        }


        throw new RuntimeException("No hay usuario autenticado");
    }

    private boolean puedeVerModelo(Modelo3d m) {


        if (m == null) return false;


        Usuario u;

        try { u = usuarioActual(); }
        catch (Exception e) { return false; }


        if (m.isEliminado()) {
            return u.getRol() == Rol.EMPLEADO || u.getRol() == Rol.ADMINISTRADOR;
        }


        if (m.getVisibilidad() == VisibilidadModelo.PUBLICO) {
            return true;
        }

        if (u.getRol() == Rol.EMPLEADO || u.getRol() == Rol.ADMINISTRADOR) {
            return true;
        }

        if (m.getPropietario() != null && m.getPropietario().getId() != null) {
            return m.getPropietario().getId().equals(u.getId());
        }


        return false;
    }

    // lo demas

    private class PreviewErrorListener implements DomEventListener {
        @Override
        public void handleEvent(com.vaadin.flow.dom.DomEvent event) {
            preview.setSrc("/images/placeholder.png");
        }
    }

    private static class MaterialLabel implements com.vaadin.flow.component.ItemLabelGenerator<Material> {
        @Override
        public String apply(Material m) {

            if (m == null) return "";
            String t=m.getTipo() != null ? m.getTipo() : "";
            String c=m.getColor() != null ? m.getColor() : "";
            String s=(t + " " + c).trim();
            return s.isEmpty() ? "Material" : s;

        }
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        super.onDetach(detachEvent);


        try {
            visor3d.getElement().executeJs(
                    "window.tfgEditor3d && window.tfgEditor3d.dispose && window.tfgEditor3d.dispose($0);",
                    visor3d.getElement()
            );
        } catch (Exception e) {}
    }
}
