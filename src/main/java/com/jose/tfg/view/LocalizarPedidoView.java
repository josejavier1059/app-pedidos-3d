package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.TrackingCheckpoint;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.EnvioDemoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.IFrame;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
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
        setPadding(true);

        setSpacing(true);
    }



    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        removeAll();

        Long pedidoId = event.getRouteParameters().get("id").map(Long::valueOf).orElse(null);
        if (pedidoId == null) {
            add(new Span("Falta id de pedido."));
            return;
        }

        Usuario yo=usuarioActual();

        List<TrackingCheckpoint> cps= envioDemoService.checkpointsSiPermite(yo, pedidoId);

        H2 t = new H2("Seguimiento del pedido #" + pedidoId);



        if (cps.isEmpty()) {
            Span s = new Span("Aún no hay seguimiento (o no tienes permiso)");
            s.getStyle().set("opacity","0.85");
            add(t, s, new com.vaadin.flow.component.button.Button("Volver", e -> UI.getCurrent().navigate("pedido/" + pedidoId)));
            return;
        }



        TrackingCheckpoint ultimo= cps.get(cps.size() - 1);
        Span info = new Span("Última actualización: " + (ultimo.getFecha() != null ? ultimo.getFecha().format(fmt) : "-")
                + " | " + (ultimo.getTitulo() != null ? ultimo.getTitulo() : "—"));

        IFrame mapa =new IFrame();
        mapa.setWidth("100%");
        mapa.setHeight("420px");
        actualizarMapa(mapa,ultimo);



        Grid<TrackingCheckpoint> grid= new Grid<>(TrackingCheckpoint.class, false);
        grid.addColumn(c -> c.getFecha() != null ? c.getFecha().format(fmt) : "-").setHeader("Fecha").setAutoWidth(true);
        grid.addColumn(TrackingCheckpoint::getTitulo).setHeader("Estado").setAutoWidth(true);
        grid.addColumn(TrackingCheckpoint::getCiudadQuery).setHeader("Ciudad").setAutoWidth(true);
        grid.addColumn(TrackingCheckpoint::getDetalle).setHeader("Detalle").setFlexGrow(1);

        grid.setItems(cps);

        grid.asSingleSelect().addValueChangeListener(e -> {
            TrackingCheckpoint sel = e.getValue();
            if (sel != null) actualizarMapa(mapa, sel);
        });


        add(t, info, mapa, grid,new com.vaadin.flow.component.button.Button("Volver", e -> UI.getCurrent().navigate("pedido/" + pedidoId)));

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

    private Usuario usuarioActual() {
        Object p= SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}