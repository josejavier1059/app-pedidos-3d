package com.jose.tfg.view;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.EtiquetaEnvio;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.EnvioDemoService;
import com.jose.tfg.service.PedidoService;
import com.jose.tfg.service.ShippoRateInfo;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;




@Route(value="empleado/envio/:id", layout= MainLayout.class)
@PageTitle("Envío / Etiqueta")
@RolesAllowed({"EMPLEADO","ADMINISTRADOR"})
public class EmpleadoEnvioView extends VerticalLayout implements BeforeEnterObserver {


    private final PedidoService pedidoService;

    private final EnvioDemoService envioDemoService;

    public EmpleadoEnvioView(PedidoService pedidoService, EnvioDemoService envioDemoService) {
        this.pedidoService= pedidoService;

        this.envioDemoService=envioDemoService;

        setPadding(true);
        setSpacing(true);
    }



    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        removeAll();


        Long pedidoId= event.getRouteParameters().get("id").map(Long::valueOf).orElse(null);
        if (pedidoId == null) {
            add(new Span("Falta id de pedido"));
            return;
        }

        Usuario yo= usuarioActual();

        Pedido p =pedidoService.verPedidoSiPermite(yo, pedidoId);

        if (p == null) {

            Span s=new Span("No tienes permiso (o no existe).");
            s.getStyle().set("color", "crimson");
            add(s);
            return;

        }



        boolean puedo = (yo.getRol() == Rol.ADMINISTRADOR)
                || (yo.getRol() == Rol.EMPLEADO && p.getEmpleadoAsignado() != null && p.getEmpleadoAsignado().getId().equals(yo.getId()));

        if (!puedo) {

            Span s = new Span("Este pedido no está asignado a ti");
            s.getStyle().set("color","crimson");
            add(s);
            return;

        }


        H2 t= new H2("Envío del pedido #" + p.getId());


        EtiquetaEnvio actual =envioDemoService.etiquetaDePedidoSiPermite(yo, p.getId());
        if (actual == null) actual = new EtiquetaEnvio();

        TextField nombre = new TextField("Nombre destinatario");
        nombre.setWidthFull();
        nombre.setValue(v(actual.getNombreDestinatario()));




        TextArea direccion = new TextArea("Dirección entrega");
        direccion.setWidthFull();
        direccion.setValue(v(actual.getDireccionEntrega()));

        TextField cp = new TextField("Código postal");
        cp.setWidth("220px");
        cp.setValue(v(actual.getCodigoPostal()));



        TextField ciudad = new TextField("Ciudad");
        ciudad.setWidth("260px");
        ciudad.setValue(v(actual.getCiudad()));

        TextField provincia = new TextField("Provincia");
        provincia.setWidth("260px");
        provincia.setValue(v(actual.getProvincia()));



        HorizontalLayout fila1 = new HorizontalLayout(cp, ciudad, provincia);
        fila1.setSpacing(true);

        NumberField peso = new NumberField("Peso (kg)");
        peso.setStep(0.1);
        peso.setWidth("180px");
        if (actual.getPesoKg() != null) peso.setValue(actual.getPesoKg());




        NumberField largo =new NumberField("Largo (cm)");
        largo.setStep(1);
        largo.setWidth("180px");
        if (actual.getLargoCm() != null) largo.setValue(actual.getLargoCm());

        NumberField ancho = new NumberField("Ancho (cm)");
        ancho.setStep(1);
        ancho.setWidth("180px");
        if (actual.getAnchoCm() != null) ancho.setValue(actual.getAnchoCm());

        NumberField alto= new NumberField("Alto (cm)");
        alto.setStep(1);
        alto.setWidth("180px");
        if (actual.getAltoCm() != null) alto.setValue(actual.getAltoCm());

        HorizontalLayout fila2 = new HorizontalLayout(peso,largo, ancho, alto);
        fila2.setSpacing(true);


        Span estado = new Span();
        if (actual.getUrlPdf() == null || actual.getUrlPdf().isBlank()) {
            estado.setText("Aún no hay etiqueta generada.");
        } else {
            estado.setText("Etiqueta creada (test=" + actual.isModoTest() + ")"
                    + (actual.getCodigoSeguimiento() != null ? " | Tracking: " + actual.getCodigoSeguimiento() : ""));
        }
        estado.getStyle().set("opacity","0.85");




        ComboBox<ShippoRateInfo> tarifas =new ComboBox<>("Tarifas disponibles");
        tarifas.setWidthFull();
        tarifas.setItemLabelGenerator(ShippoRateInfo::textoBonito);
        tarifas.setPlaceholder("Pulsa 'Buscar tarifas' para cargar opciones");

        Span infoTarifas = new Span();
        infoTarifas.getStyle().set("opacity", "0.8");

        Button guardar =new Button("Guardar datos", e -> {
            try {

                EtiquetaEnvio datos =leerDatosFormulario(nombre, direccion, cp, ciudad, provincia, peso, largo, ancho, alto);
                envioDemoService.guardarBorradorEtiqueta(yo,p.getId(), datos);
                Notification.show("Guardado.", 2000, Notification.Position.TOP_CENTER);

            } catch (Exception ex) {
                Notification.show("No pude guardar: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
            }
        });


        Button buscarTarifas =new Button("Buscar tarifas", e -> {
            try {
                EtiquetaEnvio datos = leerDatosFormulario(nombre, direccion, cp, ciudad, provincia, peso, largo, ancho, alto);
                List<ShippoRateInfo> lista = envioDemoService.buscarTarifas(yo, p.getId(), datos);

                tarifas.setItems(lista);

                if (!lista.isEmpty()) {
                    tarifas.setValue(lista.get(0));
                    infoTarifas.setText("Shippo devolvió " + lista.size() + " tarifa(s). Elige una.");
                } else {
                    tarifas.clear();
                    infoTarifas.setText("No hay tarifas disponibles para ese envío.");
                }

                Notification.show("Tarifas cargadas.", 2000, Notification.Position.TOP_CENTER);

            } catch (Exception ex) {
                tarifas.clear();
                infoTarifas.setText("");
                Notification.show("No pude buscar tarifas: " + ex.getMessage(), 6000, Notification.Position.TOP_CENTER);
            }
        });



        Button generar= new Button("Generar etiqueta con la tarifa elegida", e -> {

            try {
                ShippoRateInfo seleccionada = tarifas.getValue();
                if (seleccionada == null) {
                    throw new RuntimeException("Primero busca tarifas y elige una");
                }

                EtiquetaEnvio datos = leerDatosFormulario(nombre, direccion, cp, ciudad, provincia, peso, largo, ancho, alto);

                envioDemoService.generarEtiquetaConRate(yo, p.getId(), datos, seleccionada.getRateId());

                Notification.show("Etiqueta generada. Si el carrier falló, se creó una etiqueta local de respaldo.", 3500, Notification.Position.TOP_CENTER);
                UI.getCurrent().getPage().reload();

            } catch (Exception ex) {
                Notification.show("No pude generar: " + ex.getMessage(),7000, Notification.Position.TOP_CENTER);
            }
        });



        HorizontalLayout acciones =new HorizontalLayout(guardar, buscarTarifas, generar);
        acciones.setSpacing(true);

        Anchor abrir = null;


        EtiquetaEnvio rec= envioDemoService.etiquetaDePedidoSiPermite(yo, p.getId());
        if (rec != null && rec.getUrlPdf() != null && !rec.getUrlPdf().isBlank()) {

            abrir = new Anchor(rec.getUrlPdf(), "Abrir etiqueta");
            abrir.setTarget("_blank");

            Span tip = new Span("La etiqueta se abre en una pestaña nueva.");

            tip.getStyle().set("opacity", "0.75");
            add(tip);

        }

        Button verSeguimiento = new Button("Ver seguimiento", e -> UI.getCurrent().navigate("pedido/" + p.getId() + "/localizar"));
        Button volver = new Button("Volver al pedido", e -> UI.getCurrent().navigate("pedido/" + p.getId()));

        add(t, nombre, direccion, fila1, fila2, estado, tarifas, infoTarifas, acciones);

        if (abrir != null) add(new HorizontalLayout(abrir, verSeguimiento));
        else add(verSeguimiento);

        add(volver);
    }

    private EtiquetaEnvio leerDatosFormulario(TextField nombre,TextArea direccion,
                                              TextField cp,TextField ciudad,TextField provincia,
                                              NumberField peso,NumberField largo,NumberField ancho,NumberField alto) {

        EtiquetaEnvio datos =new EtiquetaEnvio();
        datos.setNombreDestinatario(nombre.getValue());
        datos.setDireccionEntrega(direccion.getValue());
        datos.setCodigoPostal(cp.getValue());
        datos.setCiudad(ciudad.getValue());
        datos.setProvincia(provincia.getValue());
        datos.setPesoKg(peso.getValue());
        datos.setLargoCm(largo.getValue());
        datos.setAnchoCm(ancho.getValue());
        datos.setAltoCm(alto.getValue());


        return datos;

    }




    private String v(String s) {
        return s == null ? "" : s;
    }




    private Usuario usuarioActual() {
        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails sud) return sud.getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}