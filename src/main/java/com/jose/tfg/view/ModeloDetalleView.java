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
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.dom.DomEventListener;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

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

    private final Paragraph info =new Paragraph("");

    private final Image preview =new Image("","preview");
    private final Div visor3d=new Div();

    private final Button btnVer3d = new Button("Ver 3D");

    private final ComboBox<Material> comboMaterial =new ComboBox<Material>("Material");
    private final ComboBox<ResolucionImpresion> comboResolucion =new ComboBox<ResolucionImpresion>("Resolución");
    private final Checkbox checkSoportes=new Checkbox("Soportes");

    private final IntegerField campoCantidad= new IntegerField("Cantidad");

    private final Span costeUnit=new Span("-");
    private final Span costeLinea=new Span("-");
    private final Span volReal = new Span("-");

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

        setPadding(true);
        setSpacing(true);

        setWidthFull();

        badgeVis.getStyle().set("padding","4px 10px")
                .set("border-radius","999px").set("background", "var(--lumo-contrast-10pct)")
                .set("font-size","12px").set("opacity","0.9");

        HorizontalLayout cab =new HorizontalLayout(titulo,badgeVis);
        cab.setWidthFull();

        cab.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        cab.expand(titulo);

        preview.setWidth("320px");
        preview.getStyle().set("border-radius","12px");

        preview.getStyle().set("box-shadow", "0 6px 18px rgba(0,0,0,.08)");
        preview.getStyle().set("background","var(--lumo-contrast-5pct)");

        //  el placeholder por si acaso falla
        preview.getElement().addEventListener("error", new PreviewErrorListener());

        visor3d.setWidthFull();
        visor3d.setHeight("420px");

        visor3d.getStyle().set("border-radius","14px")
                .set("overflow", "hidden").set("border","1px solid var(--lumo-contrast-10pct)")
                .set("box-shadow", "0 6px 18px rgba(0,0,0,.06)");
        visor3d.setVisible(false);

        btnVer3d.getStyle().set("margin-top","8px");



        btnVer3d.addClickListener(new Ver3dClick());


        comboMaterial.setWidth("320px");


        comboMaterial.setItemLabelGenerator(new MaterialLabel());


        comboResolucion.setItems(ResolucionImpresion.values());
        comboResolucion.setWidth("170px");
        comboResolucion.setValue(ResolucionImpresion.MEDIA);


        campoCantidad.setMin(1);
        campoCantidad.setStepButtonsVisible(true);
        campoCantidad.setValue(1);
        campoCantidad.setWidth("130px");


        comboMaterial.addValueChangeListener(e -> recalcularCoste());
        comboResolucion.addValueChangeListener(e -> recalcularCoste());
        checkSoportes.addValueChangeListener(e -> recalcularCoste());
        campoCantidad.addValueChangeListener(e -> recalcularCoste());

        HorizontalLayout fila1=new HorizontalLayout(comboMaterial,comboResolucion, campoCantidad);

        fila1.setWidthFull();
        fila1.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.END);
        fila1.setFlexGrow(1,comboMaterial);

        HorizontalLayout fila2 =new HorizontalLayout(checkSoportes);

        fila2.setWidthFull();

        HorizontalLayout filaCoste= new HorizontalLayout(
                new Span("Unitario:"), costeUnit,
                new Span(" | Línea:"),costeLinea);

        HorizontalLayout filaVol =new HorizontalLayout(
                new Span("Volumen (real):"),volReal
        );

        filaVol.getStyle().set("margin-top", "4px");
        filaVol.getStyle().set("opacity","0.9");

        filaCoste.getStyle().set("margin-top", "6px");

        filaCoste.getStyle().set("opacity","0.9");

        acciones.setPadding(false);
        acciones.setSpacing(true);
        acciones.getStyle().set("margin-top", "10px");

        add(cab, preview,btnVer3d, visor3d,info, fila1, fila2,filaCoste, filaVol, acciones);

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

        Modelo3d m=repo.findById(id).orElse(null);

        if (m == null) {
            event.rerouteTo("catalogo");
            return;
        }

        if (!puedeVerModelo(m)) {
            Notification.show("No tienes permisos para ver este modelo", 2500,Position.MIDDLE);
            event.rerouteTo("catalogo");
            return;
        }

        modeloActual =m;

        titulo.setText(m.getNombre() != null ? m.getNombre() : ("Modelo #" + m.getId()));

        VisibilidadModelo vis =m.getVisibilidad();

        badgeVis.setText(vis != null ? vis.name() : "-");

        preview.setSrc("/files/preview/" + m.getId());


        info.setText("Visibilidad: " + (vis != null ? vis.name() : "-"));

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

        Button editar =new Button("Modificar modelo");
        editar.addClickListener(new EditarClick(m.getId()));



        Button anadir =new Button("Añadir al carrito");
        anadir.getStyle().set("font-weight", "600");
        anadir.addClickListener(new AnadirClick());




        Button volver = new Button("Volver");
        volver.addClickListener(new VolverClick());



        HorizontalLayout filaAcc =new HorizontalLayout(stl, editar, anadir,volver);

        filaAcc.setWidthFull();
        filaAcc.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        filaAcc.getStyle().set("gap","10px");



        acciones.add(filaAcc);

        recalcularCoste();

        if (visor3d.isVisible()) {
            init3dReadOnly();
        }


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

        Float vol = modeloActual.getVolumenCm3();

        BigDecimal unit;
        BigDecimal lin;
        BigDecimal volEf;

        try {

            volEf = costeService.calcularVolumenEfectivoCm3(vol, jsonActual);
            unit =costeService.calcularUnitario(vol, mat, res,sop, jsonActual);
            lin =costeService.calcularLinea(unit,cant);

        } catch (Exception e) {

            unit=null;
            lin = null;
            volEf = null;
        }


        if (unit == null || lin == null || volEf == null) {

            costeUnit.setText("-");
            costeLinea.setText("-");
            volReal.setText("-");
            return;
        }


        costeUnit.setText(nf.format(unit) + " €");
        costeLinea.setText(nf.format(lin) + " €");
        volReal.setText(nf.format(volEf) + " cm³");

    }

    private class AnadirClick implements com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>> {
        @Override
        public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> event) {
            anadirCarrito();
        }
    }

    private void anadirCarrito() {

        if (modeloActual == null) return;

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

        Float volBase = modeloActual.getVolumenCm3();

        BigDecimal volEfBd = costeService.calcularVolumenEfectivoCm3(volBase, jsonActual);
        Float volEf = (volEfBd != null ? volEfBd.floatValue() : volBase);
        BigDecimal unit= costeService.calcularUnitario(volBase,mat,res, sop, jsonActual);
        BigDecimal lin=costeService.calcularLinea(unit, cant);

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


        if (m.getVisibilidad() == VisibilidadModelo.PUBLICO) {
            return true;
        }

        Usuario u;

        try { u = usuarioActual(); }
        catch (Exception e) { return false; }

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
