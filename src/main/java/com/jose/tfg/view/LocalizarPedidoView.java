package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.TrackingCheckpoint;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.EnvioDemoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.IFrame;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.button.Button;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.format.DateTimeFormatter;
import java.util.List;



@Route(value="pedido/:id/localizar", layout = MainLayout.class)
@PageTitle("Localizar pedido")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class LocalizarPedidoView extends VerticalLayout implements BeforeEnterObserver {


    private final EnvioDemoService envioDemoService;


    private final DateTimeFormatter fmt= DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public LocalizarPedidoView(EnvioDemoService envioDemoService) {

        this.envioDemoService =envioDemoService;
        addClassName("isla-pagina");
        setPadding(false);

        setSpacing(false);
        setWidthFull();
    }



    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        removeAll();

        Long pedidoId = event.getRouteParameters().get("id").map(Long::valueOf).orElse(null);
        if (pedidoId == null) {
            add(BloquesVista.estado("Falta el id de pedido.", "error"));
            return;
        }

        Usuario yo=usuarioActual();

        List<TrackingCheckpoint> cps= envioDemoService.checkpointsSiPermite(yo, pedidoId);

        add(
                BloquesVista.titulo("Seguimiento del pedido #" + pedidoId),
                BloquesVista.subtitulo("Consulta el último punto conocido del envío y el historial de movimientos registrados.")
        );



        if (cps.isEmpty()) {
            Div vacio = new Div();
            vacio.addClassName("tracking-vacio");

            vacio.add(
                    BloquesVista.estado("Sin seguimiento disponible", "aviso"),
                    new Span("Aún no hay seguimiento para este pedido, o no tienes permiso para verlo.")
            );

            add(vacio, volverPedido(pedidoId));
            return;
        }



        TrackingCheckpoint ultimo= cps.get(cps.size() - 1);

        Div resumen = crearResumen(ultimo, cps.size());

        IFrame mapa =new IFrame();
        mapa.setWidth("100%");
        mapa.setHeight("420px");
        mapa.addClassName("tracking-mapa");
        actualizarMapa(mapa,ultimo);



        Grid<TrackingCheckpoint> grid= new Grid<>(TrackingCheckpoint.class, false);
        grid.addClassName("tracking-grid");
        grid.addColumn(c -> c.getFecha() != null ? c.getFecha().format(fmt) : "-").setHeader("Fecha").setAutoWidth(true);
        grid.addColumn(TrackingCheckpoint::getTitulo).setHeader("Estado").setAutoWidth(true);
        grid.addColumn(c -> texto(c.getCiudadQuery())).setHeader("Ciudad").setAutoWidth(true);
        grid.addColumn(c -> texto(c.getDetalle())).setHeader("Detalle").setFlexGrow(1);

        grid.setItems(cps);

        grid.asSingleSelect().addValueChangeListener(e -> {
            TrackingCheckpoint sel = e.getValue();
            if (sel != null) actualizarMapa(mapa, sel);
        });

        Div panelMapa = BloquesVista.tarjetaConContenido("Mapa", "Selecciona una fila del historial para mover el mapa a ese punto.", mapa);
        panelMapa.addClassName("tracking-panel");

        Div panelHistorial = BloquesVista.tarjetaConContenido("Historial del envío", "Movimientos registrados para el pedido.", grid);
        
        panelHistorial.addClassName("tracking-panel");

        Div layout = new Div();
        layout.addClassName("tracking-layout");
        layout.add(resumen, panelMapa, panelHistorial);

        add(layout, volverPedido(pedidoId));

    }


    private Div crearResumen(TrackingCheckpoint ultimo,int total) {
        Div panel =new Div();
        panel.addClassName("tracking-resumen");

        panel.add(BloquesVista.estado("Última actualización", "info"));

        Span titulo =new Span(texto(ultimo.getTitulo()));
        titulo.addClassName("tracking-resumen-titulo");

        Span fecha = new Span(ultimo.getFecha() != null ? ultimo.getFecha().format(fmt) : "Fecha no disponible");
        fecha.addClassName("tracking-resumen-fecha");

        Span detalle = new Span(texto(ultimo.getDetalle()));
        detalle.addClassName("tracking-resumen-detalle");

        panel.add(titulo, fecha, detalle);
        panel.add(linea("Ciudad", texto(ultimo.getCiudadQuery())));
        panel.add(linea("Puntos registrados", String.valueOf(total)));

        return panel;
    }


    private Div linea(String etiqueta,String valor) {
        Div fila = new Div();
        fila.addClassName("tracking-linea");

        Span e =new Span(etiqueta);
        e.addClassName("tracking-linea-etiqueta");

        Span v= new Span(valor);
        v.addClassName("tracking-linea-valor");

        fila.add(e,v);
        return fila;
    }


    private Button volverPedido(Long pedidoId) {
        Button volver = BloquesVista.botonSecundario("Volver al pedido");
        volver.addClickListener(e -> UI.getCurrent().navigate("pedido/" + pedidoId));
        return volver;
    }


    private void actualizarMapa(IFrame mapa,TrackingCheckpoint c) {
        if (c.getLat() == null || c.getLon() == null) {
            mapa.setSrc("https://www.openstreetmap.org/export/embed.html");
            return;
        }

        double lat= c.getLat();
        double lon = c.getLon();
        double d = 0.08;
        double left =lon - d;
        double right = lon + d;
        double top= lat + d;
        double bottom = lat - d;


        String src = "https://www.openstreetmap.org/export/embed.html?bbox="
                + left + "%2C" + bottom + "%2C" + right + "%2C" + top
                + "&layer=mapnik&marker=" + lat + "%2C" + lon;

        mapa.setSrc(src);

    }

    private String texto(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    private Usuario usuarioActual() {
        Object p= SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}
