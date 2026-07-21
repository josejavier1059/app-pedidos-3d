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
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.html.Div;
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

        addClassName("isla-pagina");
        setPadding(false);
        setSpacing(false);
        setWidthFull();
    }



    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        removeAll();


        Long pedidoId= event.getRouteParameters().get("id").map(Long::valueOf).orElse(null);
        if (pedidoId == null) {
            add(BloquesVista.estado("Falta id de pedido", "error"));
            return;
        }

        Usuario yo= usuarioActual();

        Pedido p =pedidoService.verPedidoSiPermite(yo, pedidoId);

        if (p == null) {

            add(BloquesVista.titulo("Envío del pedido"),
                    BloquesVista.estado("No tienes el permiso o el pedido no existe.", "error"));
            return;

        }



        boolean puedo = (yo.getRol() == Rol.ADMINISTRADOR)
                || (yo.getRol() == Rol.EMPLEADO && p.getEmpleadoAsignado() != null && p.getEmpleadoAsignado().getId().equals(yo.getId()));

        if (!puedo) {

            add(BloquesVista.titulo("Envío del pedido #" + p.getId()),
                    BloquesVista.estado("Este pedido no está asignado a ti", "error"),
                    volverPedido(p));
            return;

        }


        add(
                BloquesVista.titulo("Envío del pedido #" + p.getId()),
                BloquesVista.subtitulo("Prepara los datos de entrega, consulta tarifas y genera la etiqueta de envío en modo demo/test.")
        );


        EtiquetaEnvio actual= envioDemoService.datosInicialesDePedidoSiPermite(yo, p.getId());
        if (actual == null) actual = new EtiquetaEnvio();

        TextField nombre = new TextField("Nombre destinatario");
        nombre.setWidthFull();
        nombre.setMaxLength(100);
        nombre.setValue(v(actual.getNombreDestinatario()));




        TextArea direccion = new TextArea("Dirección entrega");
        direccion.setWidthFull();
        direccion.setMaxLength(500);
        direccion.setValue(v(actual.getDireccionEntrega()));
        direccion.setMinHeight("120px");

        TextField cp = new TextField("Código postal");
        cp.setMaxLength(5);
        cp.setWidth("220px");
        cp.setValue(v(actual.getCodigoPostal()));




        TextField ciudad = new TextField("Ciudad");
        ciudad.setMaxLength(50);
        ciudad.setWidth("260px");
        ciudad.setValue(v(actual.getCiudad()));

        TextField provincia = new TextField("Provincia");
        provincia.setMaxLength(80);
        provincia.setWidth("260px");
        provincia.setValue(v(actual.getProvincia()));



        HorizontalLayout fila1 = new HorizontalLayout(cp, ciudad, provincia);
        fila1.setSpacing(true);
        fila1.addClassName("envio-fila-form");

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
        fila2.addClassName("envio-fila-form");


        Span estado = estadoEtiqueta(actual);
        boolean etiquetaGenerada=envioDemoService.etiquetaGeneradaSiPermite(
                        yo,p.getId());

        boolean seguimientoDisponible=envioDemoService.tieneSeguimientoSiPermite(yo,p.getId());



        ComboBox<ShippoRateInfo> tarifas =new ComboBox<>("Tarifas disponibles");
        tarifas.setWidthFull();
        tarifas.setItemLabelGenerator(ShippoRateInfo::textoBonito);
        tarifas.setPlaceholder("Pulsa 'Buscar tarifas' para cargar opciones");

        Span infoTarifas = new Span();
        infoTarifas.addClassName("envio-ayuda");

        Button guardar =BloquesVista.botonSecundario("Guardar datos");
        guardar.addClickListener(e -> {
            try {

                EtiquetaEnvio datos =leerDatosFormulario(nombre, direccion, cp, ciudad, provincia, peso, largo, ancho, alto);
                envioDemoService.guardarBorradorEtiqueta(yo,p.getId(), datos);
                Notification.show("Guardado.", 2000, Notification.Position.TOP_CENTER);

            } catch (Exception ex) {
                Notification.show("No pude guardar: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
            }
        });


        Button buscarTarifas = BloquesVista.botonSecundario("Buscar tarifas");
        buscarTarifas.addClickListener(e -> {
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



        Button generar= BloquesVista.botonPrincipal("Generar etiqueta con la tarifa elegida");
        generar.addClickListener(e -> {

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


        if (etiquetaGenerada) {

            nombre.setReadOnly(true);
            direccion.setReadOnly(true);
            cp.setReadOnly(true);

            ciudad.setReadOnly(true);
            provincia.setReadOnly(true);
            peso.setReadOnly(true);
            largo.setReadOnly(true);
            ancho.setReadOnly(true);
            alto.setReadOnly(true);
            guardar.setEnabled(false);
            buscarTarifas.setEnabled(false);
            generar.setEnabled(false);
            tarifas.setEnabled(false);


            infoTarifas.setText(
                    "La etiqueta ya está generada. " + "Sus datos quedan bloqueados"
            );
        }

        HorizontalLayout acciones =new HorizontalLayout(guardar, buscarTarifas, generar);
        acciones.setSpacing(true);
        acciones.addClassName("envio-acciones");

        Anchor abrir = null;


        EtiquetaEnvio rec= envioDemoService.etiquetaDePedidoSiPermite(yo, p.getId());
        if (rec != null && rec.getUrlPdf() != null && !rec.getUrlPdf().isBlank()) {

            abrir = new Anchor(rec.getUrlPdf(), "Abrir etiqueta");
            abrir.setTarget("_blank");
            abrir.addClassName("envio-link-etiqueta");

        }

        Button verSeguimiento = BloquesVista.botonSecundario("Ver seguimiento");
        verSeguimiento.setEnabled(seguimientoDisponible);
        verSeguimiento.addClickListener(e -> UI.getCurrent().navigate("pedido/" + p.getId() + "/localizar"));

        Button volver = volverPedido(p);

        Div panelDireccion= panel("Datos del destinatario", "Estos datos se guardan como borrador antes de consultar tarifas.", nombre,direccion,fila1);
        
        Div panelPaquete = panel("Paquete", "Introduce peso y dimensiones en kg y cm. Son los datos que se enviarán a Shippo.", fila2);
        Div panelTarifas = panel("Etiqueta y tarifas", "Primero guarda o revisa los datos, después busca tarifas y genera la etiqueta.", estado, tarifas, infoTarifas, acciones);

        Div resumen = resumen(actual, p);

        Div layout = new Div();
        layout.addClassName("envio-layout");
        layout.add(panelDireccion, panelPaquete, panelTarifas, resumen);

        add(layout);

        Div accionesFinales = new Div();
        accionesFinales.addClassName("envio-acciones-finales");

        if (abrir !=null) accionesFinales.add(abrir);
        accionesFinales.add(verSeguimiento, volver);


        add(accionesFinales);
    }


    private Div panel(String titulo,String texto, com.vaadin.flow.component.Component... contenido) {
        Div panel =BloquesVista.tarjetaConContenido(titulo,texto,contenido);
        panel.addClassName("envio-panel");
        return panel;
    }


    private Span estadoEtiqueta(EtiquetaEnvio actual){
        if (actual== null) {
            return BloquesVista.estado(
                    "Aún no hay etiqueta generada",
                    "aviso");
        }

        boolean tienePdf=actual.getUrlPdf() != null && !actual.getUrlPdf().isBlank();

        boolean tieneTracking=actual.getCodigoSeguimiento() != null && !actual
                        .getCodigoSeguimiento().isBlank();

        boolean tieneIdentificadorShippo =(
                        actual.getShippoShipmentId() != null&& !actual
                                .getShippoShipmentId().isBlank())
                        || (actual.getShippoTransactionId() != null&& !actual
                                .getShippoTransactionId().isBlank());

        if (!tienePdf&& !tieneTracking && tieneIdentificadorShippo){
            return BloquesVista.estado(
                    "Etiqueta registrada en Shippo, pendiente de PDF o seguimiento",
                    "aviso"
            );
        }

        if (!tienePdf && !tieneTracking) {

            return BloquesVista.estado(
                    "Aún no hay etiqueta generada",
                    "aviso"
            );
        }

        String texto = "Etiqueta creada";


        if (tieneTracking){
            texto += "  Tracking: " + actual.getCodigoSeguimiento();
        }

        return BloquesVista.estado(texto + "  test=" + actual.isModoTest(), "bien");
    }


    private Div resumen(EtiquetaEnvio e,Pedido p) {
        Div panel= new Div();
        panel.addClassName("envio-resumen");

        Div titulo = new Div();
        titulo.setText("Resumen del envío");
        titulo.addClassName("envio-resumen-titulo");

        panel.add(titulo);
        panel.add(linea("Pedido", "#" + p.getId()));

        panel.add(linea("Destinatario", texto(e.getNombreDestinatario())));
        panel.add(linea("Ciudad", texto(e.getCiudad())));
        panel.add(linea("Provincia", texto(e.getProvincia())));
        panel.add(linea("Seguimiento", texto(e.getCodigoSeguimiento())));

        Span nota= new Span("La etiqueta generada queda asociada al pedido y el cliente podrá consultar el seguimiento desde su detalle.");
        nota.addClassName("envio-nota");
        panel.add(nota);

        return panel;
    }


    private Div linea(String etiqueta,String valor) {

        Div fila =new Div();

        fila.addClassName("envio-resumen-linea");

        Span e= new Span(etiqueta);
        e.addClassName("envio-resumen-etiqueta");

        Span v =new Span(valor);

    
        v.addClassName("envio-resumen-valor");

        fila.add(e,v);
        return fila;
    }


    private Button volverPedido(Pedido p) {
        Button volver = BloquesVista.botonSecundario("Volver al pedido");
        volver.addClickListener(e -> UI.getCurrent().navigate("pedido/" + p.getId()));
        return volver;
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

    private String texto(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }




    private Usuario usuarioActual() {
        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails sud) return sud.getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}
