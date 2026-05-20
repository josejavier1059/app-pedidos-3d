package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.CheckoutService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.jose.tfg.view.componentes.BloquesVista;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

@Route(value="pago/cancelado", layout = MainLayout.class)
@PageTitle("Pago cancelado")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class PagoCanceladoView extends VerticalLayout implements BeforeEnterObserver {

    private final CheckoutService checkoutService;

    public PagoCanceladoView(CheckoutService checkoutService) {

        this.checkoutService =checkoutService;

        setPadding(false);


        setSpacing(false);
        setWidthFull();
        addClassName("isla-pagina");
    }


    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        removeAll();

        Map<String, List<String>> params = event.getLocation().getQueryParameters().getParameters();

        String sessionId =null;
        Long pedidoId = null;
        boolean reintento = false;

        if (params.containsKey("session_id") && !params.get("session_id").isEmpty()) {
            sessionId =params.get("session_id").get(0);
        }


        if (params.containsKey("pedido_id") && !params.get("pedido_id").isEmpty()) {
            try {
                pedidoId = Long.valueOf(params.get("pedido_id").get(0));
            } catch (Exception ignored) { }
        }

        if (params.containsKey("reintento") && !params.get("reintento").isEmpty()) {
            reintento = "1".equals(params.get("reintento").get(0));
        }

        String mensaje;

        try {
            if (!reintento && pedidoId != null) {
                checkoutService.marcarCheckoutCancelado(usuarioActual(), pedidoId, sessionId);
                mensaje = "El pago no se completó. Tu pedido sigue pendiente para que puedas pagarlo más tarde desde Mis pedidos.";
            } else {
                checkoutService.marcarCancelado(usuarioActual(), sessionId);
                mensaje = "El pago no se completó. Tu pedido sigue pendiente para que puedas intentarlo más tarde.";
            }
        } catch (Exception ignored) {
            if (!reintento && pedidoId != null) {
                mensaje = "El pago no se completó. Tu pedido sigue pendiente.";
            } else {
                mensaje = "El pago no se completó.";
            }
        }

        pintarCancelado(pedidoId, reintento, mensaje);
    }



    private void pintarCancelado(Long pedidoId, boolean reintento,String mensaje) {


        Div caja =new Div();

        caja.addClassNames("isla-card", "pago-card", "pago-card-aviso");

        Span chip = BloquesVista.estado("Pago cancelado", "aviso");
        Span titulo =new Span("No se ha realizado el pago");
        titulo.addClassName("pago-titulo");

        Span texto =new Span(mensaje);
        texto.addClassName("pago-texto");

        Div resumen =new Div();
        resumen.addClassName("pago-resumen");

        resumen.add(linea("Resultado","Pago no completado"));

        if (pedidoId != null) {
            resumen.add(linea("Pedido", "#" + pedidoId));
        }

        resumen.add(linea("Estado", pedidoId !=null ? "Pendiente" : "Sin confirmar"));

        Span ayuda =new Span("Puedes volver a intentarlo más tarde. Si llegaste a autorizar el pago y tienes dudas, revisa primero tus pedidos antes de repetirlo.");
        ayuda.addClassName("pago-ayuda");

        HorizontalLayout acciones =new HorizontalLayout();

        acciones.setPadding(false);
        acciones.setSpacing(true);
        acciones.addClassName("pago-acciones");

        if (!reintento && pedidoId != null) {
            Button volver = BloquesVista.botonPrincipal("Ir a mis pedidos");
            volver.addClickListener(e -> UI.getCurrent().navigate("mis-pedidos"));
            acciones.add(volver);
        } else if (pedidoId != null) {
            Long finalPedidoId = pedidoId;
            Button volver = BloquesVista.botonPrincipal("Volver al pedido");
            volver.addClickListener(e -> UI.getCurrent().navigate("pedido/" + finalPedidoId));
            acciones.add(volver);
        } else {
            Button volver =BloquesVista.botonPrincipal("Ir a mis pedidos");
            volver.addClickListener(e -> UI.getCurrent().navigate("mis-pedidos"));
            acciones.add(volver);
        }


        Button carrito =BloquesVista.botonSecundario("Volver al carrito");
        
        carrito.addClickListener(e -> UI.getCurrent().navigate("carrito"));



        Button inicio =BloquesVista.botonSecundario("Inicio");
        inicio.addClickListener(e -> UI.getCurrent().navigate("inicio"));

        acciones.add(carrito, inicio);

        caja.add(chip,titulo, texto, resumen, ayuda,acciones);
        add(caja);
    }



    private Div linea(String etiqueta,String valor) {
        Div fila =new Div();
        fila.addClassName("pago-linea");

        Span e =new Span(etiqueta);
        e.addClassName("pago-linea-etiqueta");

        Span v =new Span(valor);
        v.addClassName("pago-linea-valor");

        fila.add(e, v);
        return fila;
    }



    private Usuario usuarioActual() {

        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {

            return ((SecurityUserDetails) p).getUsuario();
            
        }

        throw new RuntimeException("No hay usuario autenticado");
    }
}
