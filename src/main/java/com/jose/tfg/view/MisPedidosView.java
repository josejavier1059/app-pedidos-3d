package com.jose.tfg.view;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.PagoEstado;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CheckoutService;
import com.jose.tfg.service.EnvioDemoService;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.jose.tfg.model.PedidoEstado;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;



@Route(value = "mis-pedidos", layout = MainLayout.class)
@PageTitle("Mis pedidos")
@RolesAllowed({"CLIENTE"})
public class MisPedidosView extends VerticalLayout implements AfterNavigationObserver {

    private final PedidoService pedidoService;
    private final EnvioDemoService envioDemoService;
    private final CheckoutService checkoutService;

    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Div listaPedidos = new Div();

    public MisPedidosView(PedidoService pedidoService,EnvioDemoService envioDemoService,
                          CheckoutService checkoutService) {

        this.pedidoService= pedidoService;
        this.envioDemoService = envioDemoService;
        this.checkoutService = checkoutService;

        addClassName("isla-pagina");
        addClassName("pagina-con-pie");
        setPadding(false);
        setSpacing(false);
        setWidthFull();

        add(
                BloquesVista.titulo("Mis pedidos"),
                BloquesVista.subtitulo("Consulta el estado de tus pedidos, pagos y envíos.")
        );

        listaPedidos.addClassName("lista-pedidos-cliente");

        add(listaPedidos);
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        refrescar();
    }

    private void refrescar() {

        listaPedidos.removeAll();

        List<Pedido> pedidos = pedidoService.listarPedidosUsuario(usuarioActual());

        if (pedidos ==null || pedidos.isEmpty()) {

            listaPedidos.add(crearVacio());
            return;
        }

        for (Pedido p : pedidos) {
            listaPedidos.add(crearCardPedido(p));
        }
    }

    private Div crearCardPedido(Pedido p) {

        Div card= new Div();

        card.addClassName("card-pedido-cliente");

        Div cabecera = new Div();
        cabecera.addClassName("cabecera-pedido-cliente");

        Div tituloZona = new Div();

        Span titulo = new Span("Pedido #" + p.getId());
        titulo.addClassName("titulo-pedido-cliente");

        Span fecha = new Span(fechaPedido(p));
        fecha.addClassName("fecha-pedido-cliente");

        tituloZona.add(titulo, fecha);

        Div chips=new Div();

        chips.addClassName("chips-pedido-cliente");
        chips.add(chipEstadoPedido(p));
        chips.add(chipPago(p));


        cabecera.add(tituloZona,chips);

        Div datos= new Div();


        datos.addClassName("datos-pedido-cliente");

        datos.add(
                dato("Total", totalPedido(p)),
                dato("Items",numeroItems(p)),
                dato("Seguimiento", textoSeguimiento(p))
        );

        Div acciones= crearAcciones(p);

        card.add(cabecera, datos,acciones);

        return card;
    }

    private Div crearAcciones(Pedido p) {

        Div fila = new Div();
        fila.addClassName("acciones-pedido-cliente");

        Button ver = BloquesVista.botonPrincipal("Ver detalle");
        ver.addClickListener(e -> UI.getCurrent().navigate("pedido/" + p.getId()));

        fila.add(ver);

        if (pedidoService.puedeClientePagarPedido(p, usuarioActual())) {

            Button pagar = BloquesVista.botonPrincipal("Pagar");
            pagar.addClickListener(e -> {
                pagar.setEnabled(false);

                try {
                    String url =checkoutService.reintentarPagoStripe(usuarioActual(), p.getId());
                    UI.getCurrent().getPage().setLocation(url);

                } catch (Exception ex) {
                    pagar.setEnabled(true);
                    Notification.show("No pude iniciar el pago: " + ex.getMessage(),
                            4000, Notification.Position.TOP_CENTER);
                }
            });

            fila.add(pagar);

        }

        if (pedidoService.puedeClienteCancelarPedido(p, usuarioActual())) {
            Button cancelar= BloquesVista.botonSecundario("Cancelar");
            cancelar.addClickListener(e -> confirmarCancelacion(p));


            fila.add(cancelar);

        }

        Button localizar =BloquesVista.botonSecundario("Localizar");

        localizar.setEnabled(
                envioDemoService.tieneSeguimientoSiPermite(
                        usuarioActual(),
                        p.getId()
                )
        );
        localizar.addClickListener(e -> UI.getCurrent().navigate("pedido/" + p.getId() + "/localizar"));

        fila.add(localizar);

        return fila;

    }

    private void confirmarCancelacion(Pedido p) {

        ConfirmDialog dialog= new ConfirmDialog();


        dialog.setHeader("Cancelar pedido");
        dialog.setText("¿Seguro que quieres cancelar este pedido?");
        dialog.setCancelable(true);
        dialog.setCancelText("Volver");
        dialog.setConfirmText("Cancelar pedido");

        dialog.addConfirmListener(e -> {
            try {
                pedidoService.cancelarPedidoCliente(p.getId(), usuarioActual());
                Notification.show("Pedido cancelado.", 3000, Notification.Position.TOP_CENTER);
                refrescar();

            } catch (Exception ex) {

                Notification.show("No pude cancelar el pedido: " + ex.getMessage(),
                        4000, Notification.Position.TOP_CENTER);
            }
        });

        dialog.open();
    }

    private Div dato(String titulo,String valor) {

        Div caja = new Div();
        caja.addClassName("dato-pedido-cliente");

        Span t= new Span(titulo);

        Span v = new Span(valor);

        v.getElement().setProperty("innerHTML", "<strong>" + escapar(valor) + "</strong>");

        caja.add(t,v);

        return caja;
    }

    private Span chipEstadoPedido(Pedido p) {

        String texto = pedidoService.getEstadoTextoCliente(p);

        if (p.getEstado() ==PedidoEstado.CANCELADO) {

            return BloquesVista.estado(texto, "error");

        }


        if (p.getEstado() == PedidoEstado.ENVIADO || p.getEstado() == PedidoEstado.FINALIZADO) {
            return BloquesVista.estado(texto, "bien");
        }



        if (p.getEstado()== PedidoEstado.BLOQUEADO) {
            return BloquesVista.estado(texto, "aviso");
        }

        return BloquesVista.estado(texto,"info");

    }


    private Span chipPago(Pedido p) {

        PagoEstado ep = pedidoService.getEstadoPagoPedido(p.getId());

        if (ep == PagoEstado.PAGADO) {

            return BloquesVista.estado("Pago pagado", "bien");
        }

        if (ep ==PagoEstado.FALLIDO || ep == PagoEstado.CANCELADO) {
            return BloquesVista.estado("Pago " + ep.name().toLowerCase(), "error");
        }


        if (ep == PagoEstado.REEMBOLSADO) {
            return BloquesVista.estado("Pago reembolsado", "info");
        }

        return BloquesVista.estado("Pago pendiente", "aviso");
    }

    private String fechaPedido(Pedido p) {

        if (p.getFechaCreacion() == null) {
            return "Fecha no disponible";
        }

        return p.getFechaCreacion().format(fmt);
    }

    private String totalPedido(Pedido p) {

        if (p.getPrecioTotal() ==null) {
            return "-";
        }

        return p.getPrecioTotal().setScale(2, RoundingMode.HALF_UP) + " €";
    }

    private String numeroItems(Pedido p) {

        if (p.getItems() == null) {
            return "0";
        }

        return String.valueOf(p.getItems().size());

    }

    private String textoSeguimiento(Pedido p) {

        if (envioDemoService.tieneSeguimientoSiPermite(
                usuarioActual(),
                p.getId()
        )) {
            return "Disponible";
        }

        return "Pendiente";
    }

    private Div crearVacio() {


        Div caja= new Div();

        caja.addClassName("pedidos-vacio");

        Span texto = new Span("Todavía no tienes pedidos. Puedes crear uno desde el catálogo o subiendo un modelo.");
        texto.getStyle().set("display","block");

        texto.getStyle().set("margin-bottom", "16px");

        Button catalogo = BloquesVista.botonPrincipal("Ir al catálogo");
        catalogo.addClickListener(e -> UI.getCurrent().navigate("catalogo"));


        caja.add(texto,catalogo);

        return caja;
    }

    private String escapar(String texto) {

        if (texto ==null) {
            return "";
        }

        return texto.replace("&","&amp;")
                .replace("<", "&lt;").replace(">", "&gt;");
    }

    private Usuario usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth ==null || auth.getPrincipal() == null) {
            throw new RuntimeException("No hay usuario autenticado");
        }

        Object p =auth.getPrincipal();
        if (p instanceof SecurityUserDetails sud) return sud.getUsuario();

        throw new RuntimeException("Principal inesperado: " + p.getClass().getName());
    }
}