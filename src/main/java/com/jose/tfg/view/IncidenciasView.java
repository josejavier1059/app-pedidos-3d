package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.EstadoIncidencia;
import com.jose.tfg.model.Incidencia;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.IncidenciaService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.html.Div;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;



@Route(value= "incidencias", layout = MainLayout.class)
@PageTitle("Incidencias")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class IncidenciasView extends VerticalLayout implements BeforeEnterObserver {




    private final IncidenciaService incidenciaService;


    private final DateTimeFormatter fmt= DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public IncidenciasView(IncidenciaService incidenciaService) 
    {
        this.incidenciaService =incidenciaService;
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        addClassName("isla-pagina");
    }



    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        removeAll();
        Usuario yo= usuarioActual();

        Long pedidoFiltroTmp = null;



        Map<String, List<String>> params =event.getLocation().getQueryParameters().getParameters();
        if (params.containsKey("pedido") && !params.get("pedido").isEmpty()) {
            try {
                pedidoFiltroTmp = Long.valueOf(params.get("pedido").get(0));
            } catch (Exception ignored) { }
        }



        final Long pedidoFiltro = pedidoFiltroTmp;

        String textoTitulo;
        
        String textoAyuda;
        if (pedidoFiltro != null && pedidoFiltro > 0) {
            textoTitulo ="Incidencias del pedido #" + pedidoFiltro;
            textoAyuda ="Consulta las incidencias abiertas sobre este pedido y accede al pedido para continuar la conversación.";
        } else {
            textoTitulo = yo.getRol() == Rol.CLIENTE ? "Mis incidencias" : "Gestión de incidencias";
            textoAyuda = yo.getRol() == Rol.CLIENTE
                    ? "Aquí puedes revisar las incidencias que has abierto en tus pedidos."
                    : "Revisa las incidencias de los clientes y actualiza su estado cuando corresponda.";
        }



        Grid<Incidencia> grid= new Grid<>(Incidencia.class, false);
        grid.addColumn(Incidencia::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(i -> i.getPedido() != null ? i.getPedido().getId() : null).setHeader("Pedido").setAutoWidth(true);
        grid.addColumn(i -> textoTipo(i)).setHeader("Tipo").setAutoWidth(true);
        grid.addColumn(i -> textoEstado(i.getEstado())).setHeader("Estado").setAutoWidth(true);
        grid.addColumn(i -> i.getCreadoEn() != null ? i.getCreadoEn().format(fmt) : "-").setHeader("Creada").setAutoWidth(true);
        grid.addColumn(i -> i.getMotivo() != null ? i.getMotivo() : "-").setHeader("Motivo").setFlexGrow(1);
        grid.addClassName("tabla-incidencias");



        VerticalLayout panel =new VerticalLayout();
        panel.setWidthFull();

        panel.setPadding(false);
        panel.setSpacing(true);
        panel.addClassName("incidencia-panel-detalle");
        panel.add(avisoSeleccion());

        grid.addSelectionListener(ev -> {

            panel.removeAll();
            Incidencia inc =ev.getFirstSelectedItem().orElse(null);
            if (inc != null) {
                panel.add(bloqueDetalle(inc, yo));
            } else {
                panel.add(avisoSeleccion());
            }
        });


        List<Incidencia> lista;
        try {
            if (pedidoFiltro !=null && pedidoFiltro > 0) {
                lista = incidenciaService.listarPorPedidoSiPermite(pedidoFiltro, yo);
            } else {
                lista= incidenciaService.listarParaUsuario(yo);
            }
        } catch (Exception ex) 
        {
            Span s = new Span("No se pudieron cargar las incidencias: " + ex.getMessage());
            s.addClassName("mensaje-error-vista");
            add(BloquesVista.titulo(textoTitulo), s);

            return;
        }



        grid.setItems(lista);
        grid.setWidthFull();

        Button volverPedido = null;
        if (pedidoFiltro != null && pedidoFiltro > 0) {
            volverPedido = BloquesVista.botonSecundario("Volver al pedido");
            volverPedido.addClickListener(e -> UI.getCurrent().navigate("pedido/" + pedidoFiltro));
        }

        Button ayudaChat = BloquesVista.botonSecundario("Ir a ayuda");
        ayudaChat.addClickListener(e -> UI.getCurrent().navigate("ayuda"));

        HorizontalLayout accionesCabecera = new HorizontalLayout();
        accionesCabecera.setPadding(false);
        accionesCabecera.setSpacing(true);
        accionesCabecera.addClassName("incidencias-acciones-cabecera");
        if (volverPedido != null) {
            accionesCabecera.add(volverPedido);
        }
        accionesCabecera.add(ayudaChat);

        Div cabecera = new Div();
        cabecera.addClassName("incidencias-cabecera");

        cabecera.add(BloquesVista.titulo(textoTitulo), BloquesVista.subtitulo(textoAyuda));
        cabecera.add(accionesCabecera);

        if (lista.isEmpty()) {
            Div vacio =new Div();
            vacio.addClassName("incidencias-vacio");
            vacio.add(new Span(pedidoFiltro != null && pedidoFiltro > 0
                    ? "Este pedido no tiene incidencias registradas."
                    : "Todavía no hay incidencias para mostrar."));
            add(cabecera,vacio);
            return;
        }

        HorizontalLayout fila= new HorizontalLayout(grid, panel);
        fila.setWidthFull();
        fila.setAlignItems(Alignment.START);
        fila.setSpacing(true);
        fila.addClassName("incidencias-layout");

        add(cabecera,fila);
    }



    private VerticalLayout bloqueDetalle(Incidencia inc, Usuario yo) {
        VerticalLayout box= new VerticalLayout();
        box.setSpacing(true);
        box.setPadding(false);
        box.addClassName("incidencia-detalle-card");

        Div arriba= new Div();
        arriba.addClassName("incidencia-detalle-arriba");



        Span titulo = new Span("Incidencia #" + inc.getId());
        titulo.addClassName("incidencia-detalle-titulo");

        Span estado = BloquesVista.estado(textoEstado(inc.getEstado()), tipoChipEstado(inc.getEstado()));
        arriba.add(titulo,estado);

        Div datos = new Div();
        datos.addClassName("incidencia-datos");
        datos.add(
                dato("Pedido", "#" + (inc.getPedido() != null ? inc.getPedido().getId() : "-")),
                dato("Tipo", textoTipo(inc)),
                dato("Fecha", inc.getCreadoEn() != null ? inc.getCreadoEn().format(fmt) : "-"),
                dato("Motivo", inc.getMotivo() != null ? inc.getMotivo() : "-")
        );


        Span notaChat= new Span("La comunicación de esta incidencia se hace desde el chat del pedido.");
        notaChat.addClassName("incidencia-nota");

        Long pedidoIdTmp =inc.getPedido() != null ? inc.getPedido().getId() : null;

        final Long pedidoId = pedidoIdTmp;


        Button verPedido= BloquesVista.botonPrincipal("Ver pedido");
        verPedido.addClickListener(e -> {
            if (pedidoId != null) {
                UI.getCurrent().navigate("pedido/" + pedidoId);
            }
        });



        Button irChatPedido=BloquesVista.botonSecundario("Ir al chat del pedido");
        irChatPedido.addClickListener(e -> {
            if (pedidoId != null) {
                UI.getCurrent().navigate("pedido/" + pedidoId);
            }
        });



        HorizontalLayout filaBotones = new HorizontalLayout(verPedido, irChatPedido);
        filaBotones.setSpacing(true);

        filaBotones.setPadding(false);
        filaBotones.setAlignItems(FlexComponent.Alignment.CENTER);
        filaBotones.addClassName("incidencia-acciones");

        box.add(arriba, datos, notaChat, filaBotones);

        if (yo.getRol() != Rol.CLIENTE) {

            ComboBox<EstadoIncidencia> combo = new ComboBox<>("Cambiar estado");
            combo.setItems(EstadoIncidencia.values());
            combo.setValue(inc.getEstado());
            combo.setWidth("240px");

            Button guardar= BloquesVista.botonPrincipal("Guardar estado");
            guardar.addClickListener(e -> {
                try {
                    incidenciaService.cambiarEstado(inc.getId(), combo.getValue(), yo);
                    Notification.show("Estado actualizado.", 2500, Notification.Position.TOP_CENTER);
                    UI.getCurrent().getPage().reload();
                } catch (Exception ex) {
                    Notification.show("No pude actualizar la incidencia: " + ex.getMessage(), 4000,Notification.Position.TOP_CENTER);
                }
            });

            HorizontalLayout gestion = new HorizontalLayout(combo, guardar);
            gestion.setAlignItems(FlexComponent.Alignment.END);
            gestion.setPadding(false);
            gestion.setSpacing(true);
            gestion.addClassName("incidencia-gestion");

            box.add(gestion);
        }


        return box;
    }


    private Div avisoSeleccion() {
        Div aviso =new Div();
        aviso.addClassName("incidencia-seleccion-vacia");
        aviso.add(new Span("Selecciona una incidencia para ver el detalle."));
        return aviso;
    }


    private Div dato(String etiqueta,String valor) {
        Div caja= new Div();
        caja.addClassName("incidencia-dato");

        Span t =new Span(etiqueta);
        Span v =new Span(valor != null ? valor : "-");

        caja.add(t,v);
        return caja;
    }


    private String textoTipo(Incidencia inc) {
        if (inc == null || inc.getTipo() == null) return "-";
        return inc.getTipo().name().replace("_", " ");
    }

    private String textoEstado(EstadoIncidencia estado) {
        if (estado == null) return "-";
        return estado.name().replace("_", " ");
    }

    private String tipoChipEstado(EstadoIncidencia estado) {
        if (estado == EstadoIncidencia.CERRADA) return "bien";
        if (estado == EstadoIncidencia.EN_PROCESO) return "aviso";
        return "info";
    }


    private Usuario usuarioActual() {

        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails sud) return sud.getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}
