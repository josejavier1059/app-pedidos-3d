package com.jose.tfg.view;

import java.time.LocalDateTime;
import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.*;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.ChatService;
import com.jose.tfg.service.CheckoutService;
import com.jose.tfg.service.EnvioDemoService;
import com.jose.tfg.service.IncidenciaService;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import java.time.format.DateTimeFormatter;
import java.util.List;
import com.jose.tfg.view.componentes.BloquesVista;


@Route(value = "pedido/:id", layout =MainLayout.class)
@PageTitle("Pedido")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class PedidoDetalleView extends VerticalLayout implements BeforeEnterObserver {

    private final PedidoService pedidoService;

    private final EnvioDemoService envioDemoService;
    private final ChatService chatService;
    private final IncidenciaService incidenciaService;
    private final CheckoutService checkoutService;
    private final DateTimeFormatter fmt= DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private Usuario usuarioChatActual;
    private ConversacionChat conversacionChatActual;
    private Div listaChatPedido;
    private LocalDateTime ultimaActividadVistaPedido;

    public PedidoDetalleView(PedidoService pedidoService,
                             EnvioDemoService envioDemoService,ChatService chatService,
                             IncidenciaService incidenciaService,CheckoutService checkoutService) {
        this.pedidoService =pedidoService;
        this.envioDemoService= envioDemoService;
        this.chatService = chatService;
        this.incidenciaService = incidenciaService;
        this.checkoutService = checkoutService;
        addClassName("isla-pagina");
        setPadding(false);
        setSpacing(false);
        setWidthFull();

    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {

        removeAll();

        Long id =null;
        try {
            id =Long.valueOf(event.getRouteParameters().get("id").orElse("0"));
        } catch (Exception ignored) { }

        if (id == null || id <= 0) {
            Span s = new Span("ID de pedido inválido.");
            s.getStyle().set("color","crimson");
            add(s);
            return;
        }

        Usuario yo= usuarioActual();



        Pedido pedido =pedidoService.verPedidoSiPermite(yo, id);

        if (pedido == null) {

            Span s= new Span("No tienes permiso para ver este pedido (o no existe).");
            s.getStyle().set("color","crimson");
            add(s);
            return;

        }

        ConversacionChat conversacionPedido = chatService.obtenerOcrearConversacionPedido(pedido);
        chatService.marcarLeidos(conversacionPedido.getId(), yo);

        PagoEstado estadoPagoDetalle = pedidoService.getEstadoPagoPedido(pedido.getId());

        String textoEstado = (yo.getRol() == Rol.CLIENTE)
                ? pedidoService.getEstadoTextoCliente(pedido)
                : (pedido.getEstado() != null ? pedido.getEstado().name() : "-");

        Div cabeceraPedido = construirCabeceraPedido(pedido, yo, estadoPagoDetalle, textoEstado);

        boolean puedeOperarComoEmpleado =
                yo.getRol() ==Rol.ADMINISTRADOR
                        || (yo.getRol() == Rol.EMPLEADO
                        && pedido.getEmpleadoAsignado() != null
                        && pedido.getEmpleadoAsignado().getId().equals(yo.getId()));

        VerticalLayout bloqueEstado =new VerticalLayout();
        bloqueEstado.setPadding(false);
        bloqueEstado.setSpacing(true);

        if (puedeOperarComoEmpleado || (yo.getRol() == Rol.EMPLEADO && pedido.getEmpleadoAsignado() == null)) {
            bloqueEstado.add(construirBloqueAccionesEmpleado(pedido, yo));
        }

        if (yo.getRol() == Rol.CLIENTE) {

            HorizontalLayout filaCliente = new HorizontalLayout();
            filaCliente.setSpacing(true);

            if (pedidoService.puedeClientePagarPedido(pedido, yo)) {
                Button pagarAhora= new Button("Pagar con Stripe", e -> {
                    try {
                        String url = checkoutService.reintentarPagoStripe(yo, pedido.getId());
                        UI.getCurrent().getPage().setLocation(url);
                    } catch (Exception ex) {
                        Notification.show("No pude iniciar el pago: " + ex.getMessage(),
                                4000,Notification.Position.TOP_CENTER);
                    }
                });
                pagarAhora.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                filaCliente.add(pagarAhora);
            }

            if (pedidoService.puedeClienteCancelarPedido(pedido, yo)) {
                Button cancelarPedido=new Button("Cancelar pedido", e -> {
                    try {
                        pedidoService.cancelarPedidoCliente(pedido.getId(), yo);
                        Notification.show("Pedido cancelado.", 3000, Notification.Position.TOP_CENTER);
                        UI.getCurrent().navigate("pedido/" + pedido.getId());
                    } catch (Exception ex) {
                        Notification.show("No pude cancelar el pedido: " + ex.getMessage(),
                                4000, Notification.Position.TOP_CENTER);
                    }
                });
                cancelarPedido.addThemeVariants(ButtonVariant.LUMO_ERROR);
                filaCliente.add(cancelarPedido);
            }

            bloqueEstado.add(filaCliente);
        }



        Button btnEnvio = null;
        if (puedeOperarComoEmpleado) {
            btnEnvio = new Button("Envío / Etiqueta", e -> UI.getCurrent().navigate("empleado/envio/" + pedido.getId()));
        }

        Button btnLocalizar = new Button("Localizar", e -> UI.getCurrent().navigate("pedido/" + pedido.getId() + "/localizar"));
        btnLocalizar.setEnabled(
                envioDemoService.tieneSeguimientoSiPermite(
                        yo,
                        pedido.getId()
                )
        );

        Button btnVerIncidencias = new Button("Ver incidencias", e ->
                UI.getCurrent().navigate("incidencias?pedido=" + pedido.getId()));

        HorizontalLayout filaExtra = new HorizontalLayout();
        filaExtra.setSpacing(true);
        filaExtra.setPadding(false);
        filaExtra.addClassName("fila-acciones-pedido");
        filaExtra.setWidthFull();
        if (btnEnvio != null) filaExtra.add(btnEnvio);
        filaExtra.add(btnLocalizar);
        filaExtra.add(btnVerIncidencias);

        if (yo.getRol() == Rol.CLIENTE && pedidoService.puedeClienteAbrirIncidencia(pedido, yo)) {
            Button abrirIncidencia = new Button("Abrir incidencia", e ->
                    UI.getCurrent().navigate("pedido/" + pedido.getId() + "/incidencia/nueva"));
            filaExtra.add(abrirIncidencia);
        }

        Grid<PedidoItem> grid =new Grid<>(PedidoItem.class,false);

        grid.addColumn(new ComponentRenderer<Component, PedidoItem>(it -> {
            Long mid = it.getModelo() != null ? it.getModelo().getId() : null;
            Image img = new Image(mid != null ? ("/files/preview/" + mid) : "", "mini");
            img.setWidth("64px");
            img.setHeight("64px");
            img.getStyle().set("object-fit","cover");
            img.getStyle().set("border-radius","10px");
            return img;
        })).setHeader("Mini").setAutoWidth(true).setFlexGrow(0);

        grid.addColumn(it -> it.getModelo() !=null ? it.getModelo().getNombre() : "-")
                .setHeader("Modelo").setAutoWidth(true).setFlexGrow(1);

        grid.addColumn(it -> {
            if (it.getMaterial() ==null) return "-";
            return it.getMaterial().getTipo() + " / " + it.getMaterial().getColor();
        }).setHeader("Material").setAutoWidth(true);

        grid.addColumn(PedidoItem::getCantidad).setHeader("Cant.").setAutoWidth(true);

        grid.addColumn(it -> it.getPrecioLinea() !=null ? (it.getPrecioLinea().setScale(2) + " €") : "-")
                .setHeader("Precio").setAutoWidth(true);

        grid.addColumn(it -> it.getEstadoGeneracion() !=null ? it.getEstadoGeneracion().name() : "-")
                .setHeader("Gen. STL").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(it -> {

            Button verModelo = new Button("Ver modelo", e -> {

                if (it == null) return;

                if (yo.getRol() == Rol.CLIENTE) {

                    if (it.getModelo() == null) {
                        Notification.show("Modelo no disponible", 2500, Notification.Position.MIDDLE);
                        return;
                    }

                    if (it.getModelo().isEliminado()) {
                        Notification.show("Este modelo ya no está disponible como ficha pública, pero el pedido se conserva.", 3000, Notification.Position.MIDDLE);
                        return;
                    }

                    UI.getCurrent().navigate("modelo/" + it.getModelo().getId());
                    return;
                }

                if (it.getId() != null) {
                    UI.getCurrent().navigate("empleado/item/" + it.getId());
                } else if (it.getModelo() != null) {
                    UI.getCurrent().navigate("modelo/" + it.getModelo().getId());
                }
            });

            Button aplicarJson = new Button("Generar STL final", e -> {
                try {
                    pedidoService.aplicarJsonAlStl(it.getId(), yo);
                    Notification.show("STL final generado correctamente.", 2500, Notification.Position.TOP_CENTER);
                    UI.getCurrent().navigate("pedido/" + pedido.getId());
                } catch (Exception ex) {
                    Notification.show("No pude generar el STL final: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
                }
            });

            Button generar = new Button("Marcar STL listo", e -> {
                try {
                    pedidoService.marcarStlGenerado(it.getId(), yo);
                    Notification.show("Item marcado como listo.", 2500, Notification.Position.TOP_CENTER);
                    UI.getCurrent().navigate("pedido/" + pedido.getId());
                } catch (Exception ex) {
                    Notification.show("No pude marcar listo: " + ex.getMessage(), 3500, Notification.Position.TOP_CENTER);
                }
            });

            Button error = new Button("Marcar error", e -> {
                try {
                    pedidoService.marcarErrorGeneracion(it.getId(), yo, "Error manual desde pedido");
                    Notification.show("Item marcado con error.", 2500, Notification.Position.TOP_CENTER);
                    UI.getCurrent().navigate("pedido/" + pedido.getId());
                } catch (Exception ex) {
                    Notification.show("No pude marcar error: " + ex.getMessage(), 3500, Notification.Position.TOP_CENTER);
                }
            });

            Button reintentar = new Button("Quitar error / reintentar", e -> {
                try {
                    pedidoService.reintentarGeneracionItem(it.getId(), yo);
                    Notification.show("Item preparado para reintento.", 3000, Notification.Position.TOP_CENTER);
                    UI.getCurrent().navigate("pedido/" + pedido.getId());
                } catch (Exception ex) {
                    Notification.show("No pude reintentar: " + ex.getMessage(),
                            4000, Notification.Position.TOP_CENTER);
                }
            });

            Button descargar = new Button("Descargar STL", e -> {
                try {
                    if (it.getStlGeneradoRuta() == null || it.getStlGeneradoRuta().isBlank()) {
                        Notification.show("Este item aún no tiene STL final generado.", 2500, Notification.Position.TOP_CENTER);
                        return;
                    }

                    UI.getCurrent().getPage().open("/files/pedido-item/" + it.getId() + "/stl-final");
                } catch (Exception ex) {
                    Notification.show("No se pudo abrir el STL final: " + ex.getMessage(), 3500, Notification.Position.TOP_CENTER);
                }
            });

            aplicarJson.setVisible(puedeOperarComoEmpleado);
            generar.setVisible(puedeOperarComoEmpleado);
            error.setVisible(puedeOperarComoEmpleado);
            reintentar.setVisible(puedeOperarComoEmpleado && it.getEstadoGeneracion() == EstadoGeneracionStl.ERROR);
            descargar.setVisible(puedeOperarComoEmpleado);
            descargar.setEnabled(it.getStlGeneradoRuta() != null && !it.getStlGeneradoRuta().isBlank());

            HorizontalLayout fila =new HorizontalLayout(verModelo, aplicarJson, generar, error, reintentar, descargar);
            fila.setSpacing(true);
            fila.setPadding(false);
            return fila;

        })).setHeader("Acciones").setAutoWidth(true).setFlexGrow(0);

        grid.setItems(pedido.getItems());

        VerticalLayout bloqueChat = construirBloqueChatPedido(conversacionPedido, yo);
        VerticalLayout bloqueIncidencias = construirBloqueIncidenciasPedido(pedido, yo);

        VerticalLayout bloqueHistorial = new VerticalLayout();
        bloqueHistorial.setSpacing(true);
        bloqueHistorial.setPadding(false);
        bloqueHistorial.addClassName("bloque-pedido");
        Div hHist = new Div();
        hHist.setText("Historial de estados");
        hHist.addClassName("titulo-bloque-pedido");

        Grid<PedidoEstadoHistorial> gridHist = new Grid<>(PedidoEstadoHistorial.class, false);
        gridHist.addColumn(h -> h.getFecha() != null ? h.getFecha().format(fmt) : "-")
                .setHeader("Fecha").setAutoWidth(true);
        gridHist.addColumn(h -> h.getEstadoAnterior() != null ? h.getEstadoAnterior().name() : "-")
                .setHeader("Antes").setAutoWidth(true);
        gridHist.addColumn(h -> h.getEstadoNuevo() != null ? h.getEstadoNuevo().name() : "-")
                .setHeader("Después").setAutoWidth(true);
        gridHist.addColumn(h -> h.getUsuario() != null ? h.getUsuario().getNombre() : "Sistema")
                .setHeader("Quién").setAutoWidth(true);
        gridHist.addColumn(h -> h.getOrigen() != null ? h.getOrigen() : "-")
                .setHeader("Origen").setAutoWidth(true);
        gridHist.addColumn(h -> h.getMotivo() != null ? h.getMotivo() : "-")
                .setHeader("Motivo").setFlexGrow(1);

        gridHist.setItems(pedidoService.listarHistorial(pedido.getId(), yo));

        bloqueHistorial.add(hHist, gridHist);

        Button volver = new Button("Volver", e -> {
            if (yo.getRol() == Rol.CLIENTE) UI.getCurrent().navigate("mis-pedidos");
            else if (yo.getRol() == Rol.EMPLEADO) UI.getCurrent().navigate("mis-trabajos");
            else UI.getCurrent().navigate("pedidos");
        });

        Div bloqueItems= new Div();
        bloqueItems.addClassName("bloque-pedido");
        Div tituloItems = new Div();
        tituloItems.setText("Modelos del pedido");
        tituloItems.addClassName("titulo-bloque-pedido");
        bloqueItems.add(tituloItems, grid);
        Div bloqueExtra = new Div();
        bloqueExtra.addClassName("bloque-pedido");
        bloqueExtra.add(filaExtra);


        Div progresoPedido= construirProgresoPedido(pedido);


        add(cabeceraPedido,progresoPedido, bloqueEstado,bloqueExtra, bloqueItems, bloqueIncidencias, bloqueHistorial, bloqueChat, volver);
    }




    private Div construirCabeceraPedido(Pedido pedido, Usuario yo, PagoEstado estadoPago, String textoEstado) {

        Div caja =new Div();

        caja.addClassName("detalle-pedido-cabecera");

        Div arriba = new Div();
        arriba.addClassName("detalle-pedido-arriba");


        Div zonaTitulo= new Div();

        Span titulo = new Span("Pedido #" + pedido.getId());

        titulo.addClassName("detalle-pedido-titulo");

        Span subtitulo = new Span("Creado el " + fechaPedido(pedido));
        subtitulo.addClassName("detalle-pedido-subtitulo");


        zonaTitulo.add(titulo,subtitulo);



        Div chips =new Div();
        chips.addClassName("detalle-pedido-chips");
        chips.add(chipEstadoPedido(pedido,textoEstado));
        chips.add(chipPagoPedido(estadoPago));


        arriba.add(zonaTitulo, chips);

        Div datos=new Div();
        datos.addClassName("detalle-pedido-datos");

        datos.add(
                datoCabecera("Total", totalPedido(pedido)),
                datoCabecera("Items",numeroItemsPedido(pedido)),
                datoCabecera("Asignado a", empleadoPedido(pedido)),
                datoCabecera("Último cambio",ultimoCambioPedido(pedido))
        );

        caja.add(arriba, datos);
        return caja;

    }

    private Div datoCabecera(String titulo, String valor) {

        Div caja= new Div();
        caja.addClassName("detalle-pedido-dato");


        Span t =new Span(titulo);

        Span v = new Span();

        v.getElement().setProperty("innerHTML","<strong>" + escaparHtml(valor) + "</strong>");

        caja.add(t,v);
        return caja;
    }

    private Span chipEstadoPedido(Pedido pedido, String textoEstado) {

        if (pedido ==null || pedido.getEstado() == null) {
            return BloquesVista.estado("Sin estado", "info");
        }

        if (pedido.getEstado() == PedidoEstado.CANCELADO) {

            return BloquesVista.estado(textoEstado,"error");
        }


        if (pedido.getEstado() == PedidoEstado.BLOQUEADO) {
            return BloquesVista.estado(textoEstado, "aviso");
        }


        if (pedido.getEstado()== PedidoEstado.FINALIZADO || pedido.getEstado() == PedidoEstado.ENVIADO) {
            return BloquesVista.estado(textoEstado, "bien");

        }

        return BloquesVista.estado(textoEstado,"info");

    }

    private Span chipPagoPedido(PagoEstado estadoPago) {

        if (estadoPago== null) {
            return BloquesVista.estado("Pago pendiente", "aviso");
        }

        if (estadoPago == PagoEstado.PAGADO) {
            return BloquesVista.estado("Pago pagado","bien");
        }

        if (estadoPago == PagoEstado.FALLIDO || estadoPago == PagoEstado.CANCELADO) {
            return BloquesVista.estado("Pago " + estadoPago.name().toLowerCase(), "error");
        }



        if (estadoPago == PagoEstado.REEMBOLSADO) {
            return BloquesVista.estado("Pago reembolsado", "info");
        }

        return BloquesVista.estado("Pago pendiente", "aviso");
    }

    private String fechaPedido(Pedido pedido) {

        if (pedido.getFechaCreacion()== null) {
            return "-";

        }

        return pedido.getFechaCreacion().format(fmt);
    }

    private String totalPedido(Pedido pedido) {

        if (pedido.getPrecioTotal() == null) {
            return "-";
        }

        return pedido.getPrecioTotal().setScale(2) + " €";
    }

    private String numeroItemsPedido(Pedido pedido) {

        if (pedido.getItems() == null) {
            return "0";
        }

        return String.valueOf(pedido.getItems().size());

    }

    private String empleadoPedido(Pedido pedido) {

        if (pedido.getEmpleadoAsignado()== null) {
            return "Sin asignar";
        }

        if (pedido.getEmpleadoAsignado().getNombre() == null || pedido.getEmpleadoAsignado().getNombre().isBlank()) {
            return "Empleado asignado";
        }

        return pedido.getEmpleadoAsignado().getNombre();
    }

    private String ultimoCambioPedido(Pedido pedido) {

        if (pedido.getFechaUltimoCambioEstado() == null) {
            return "-";
        }

        return pedido.getFechaUltimoCambioEstado().format(fmt);
    }

    private String escaparHtml(String texto) {


        if (texto == null) {
            return "";

        }

        return texto
                .replace("&", "&amp;")
                .replace("<", "&lt;").replace(">", "&gt;");
    }



    private Div construirProgresoPedido(Pedido pedido) {

        Div bloque = new Div();

        bloque.addClassName("progreso-pedido");
        Div titulo= new Div();
        titulo.setText("Progreso del pedido");
        titulo.addClassName("progreso-pedido-titulo");


        Div linea =new Div();
        linea.addClassName("progreso-pedido-linea");

        int pasoActual = pasoActualPedido(pedido);
        boolean cancelado = pedido.getEstado() == PedidoEstado.CANCELADO;

        linea.add(
                crearPasoPedido(1, "Pedido creado", "El pedido ha sido registrado.",pasoActual, cancelado),
                crearPasoPedido(2, "Archivos", "Preparación o revisión de modelos STL.", pasoActual, cancelado),
                crearPasoPedido(3, "Impresión","El pedido está en proceso de impresión.", pasoActual,cancelado),
                crearPasoPedido(4, "Finalizado", "La impresión o preparación ha terminado.", pasoActual, cancelado),
                crearPasoPedido(5, "Enviado", "El pedido ya tiene salida o seguimiento.", pasoActual, cancelado)
        );

        bloque.add(titulo,linea);

        return bloque;
    }



    private Div crearPasoPedido(int numero, String nombre, String texto, int pasoActual, boolean cancelado) {

        Div caja= new Div();

        caja.addClassName("paso-pedido");

        if (cancelado) {
            caja.addClassName("paso-cancelado");
        } else if (numero < pasoActual) {
            caja.addClassName("paso-hecho");
        } else if (numero ==pasoActual) {
            caja.addClassName("paso-actual");
        } else {
            caja.addClassName("paso-pendiente");
        }


        Span num= new Span(String.valueOf(numero));
        num.addClassName("paso-pedido-numero");
        Span titulo = new Span(nombre);
        titulo.addClassName("paso-pedido-nombre");


        Span desc = new Span(texto);
        desc.addClassName("paso-pedido-texto");

        caja.add(num,titulo, desc);

        return caja;
    }

    private int pasoActualPedido(Pedido pedido) {

        if (pedido== null || pedido.getEstado() == null) {
            return 1;
        }



        PedidoEstado estado =pedido.getEstado();


        if (estado == PedidoEstado.PENDIENTE) {
            return 1;
        }

        if (estado == PedidoEstado.ASIGNADO) {
            return 1;
        }

        if (estado == PedidoEstado.PREPARANDO_ARCHIVOS) {
            return 2;
        }

        if (estado == PedidoEstado.BLOQUEADO) {
            return 2;
        }

        if (estado == PedidoEstado.IMPRIMIENDO) {
            return 3;
        }

        if (estado == PedidoEstado.FINALIZADO) {
            return 4;
        }


        if (estado == PedidoEstado.ENVIADO) {
            return 5;
        }

        if (estado == PedidoEstado.CANCELADO) {
            return 1;
        }

        return 1;
        
    }




    private VerticalLayout construirBloqueAccionesEmpleado(Pedido pedido, Usuario yo) {

        VerticalLayout caja = new VerticalLayout();
        caja.setPadding(true);
        caja.setSpacing(true);
        caja.getStyle().set("border", "1px solid var(--lumo-contrast-10pct)");
        caja.getStyle().set("border-radius", "12px");
        caja.getStyle().set("background", "var(--lumo-base-color)");

        Span titulo = new Span("Acciones del pedido");
        titulo.getStyle().set("font-weight", "700");
        titulo.getStyle().set("font-size", "1.05rem");

        Span ayudaEstado = new Span(descripcionEstadoEmpleado(pedido));
        ayudaEstado.getStyle().set("opacity", "0.85");

        List<PedidoAccion> acciones = pedidoService.accionesDisponibles(pedido.getId(), yo);

        TextField txtMotivo = new TextField("Motivo");
        txtMotivo.setWidth("360px");
        txtMotivo.setPlaceholder("Solo hace falta para bloquear o cancelar");

        HorizontalLayout filaBotones = new HorizontalLayout();
        filaBotones.setSpacing(true);
        filaBotones.setPadding(false);
        filaBotones.setWrap(true);

        if (acciones.isEmpty()) {
            Span sinAcciones = new Span("Ahora mismo no hay acciones manuales disponibles para este pedido.");
            sinAcciones.getStyle().set("opacity", "0.8");
            filaBotones.add(sinAcciones);
        } else {
            for (PedidoAccion accion : acciones) {
                VerticalLayout bloqueAccion = new VerticalLayout();
                bloqueAccion.setPadding(false);
                bloqueAccion.setSpacing(false);
                bloqueAccion.setWidth(null);
                bloqueAccion.getStyle().set("padding", "8px 12px");
                bloqueAccion.getStyle().set("border", "1px solid var(--lumo-contrast-10pct)");
                bloqueAccion.getStyle().set("border-radius", "10px");
                bloqueAccion.getStyle().set("background", "var(--lumo-contrast-5pct)");

                Button btn = new Button(textoBotonAccion(accion), e -> {
                    try {
                        pedidoService.ejecutarAccion(
                                pedido.getId(),
                                yo,
                                accion,
                                txtMotivo.getValue()
                        );
                        Notification.show("Acción aplicada.", 2500, Notification.Position.TOP_CENTER);
                        UI.getCurrent().navigate("pedido/" + pedido.getId());
                    } catch (Exception ex) {
                        Notification.show("No pude aplicar la acción: " + ex.getMessage(),
                                4000, Notification.Position.TOP_CENTER);
                    }
                });

                if (esAccionPrincipal(accion)) {
                    btn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                }

                if (esAccionPeligrosa(accion)) {
                    btn.addThemeVariants(ButtonVariant.LUMO_ERROR);
                }

                Span desc = new Span(descripcionAccion(accion));
                desc.getStyle().set("font-size", "0.9rem");
                desc.getStyle().set("opacity", "0.82");
                desc.getStyle().set("max-width", "260px");

                bloqueAccion.add(btn, desc);
                filaBotones.add(bloqueAccion);
            }
        }

        Button recalcular = new Button("Recalcular desde items", e -> {
            try {
                pedidoService.recalcularEstadoPedidoDesdeItems(
                        pedido.getId(),
                        yo,
                        "Recalculo manual desde la vista del pedido"
                );
                Notification.show("Estado recalculado.", 2500, Notification.Position.TOP_CENTER);
                UI.getCurrent().navigate("pedido/" + pedido.getId());
            } catch (Exception ex) {
                Notification.show("No pude recalcular: " + ex.getMessage(),
                        4000, Notification.Position.TOP_CENTER);
            }
        });

        Span ayudaMotivo = new Span("Consejo: usa el motivo solo cuando bloquees o canceles, para que quede claro en el historial.");
        ayudaMotivo.getStyle().set("font-size", "0.9rem");
        ayudaMotivo.getStyle().set("opacity", "0.8");

        caja.add(titulo, ayudaEstado, txtMotivo, ayudaMotivo, filaBotones, recalcular);
        return caja;
    }

    private String textoBotonAccion(PedidoAccion accion) {
        return switch (accion) {
            case ASIGNARME -> "Asignarme pedido";
            case MARCAR_PREPARANDO_ARCHIVOS -> "Pasar a preparación de archivos";
            case MARCAR_IMPRIMIENDO -> "Marcar imprimiendo";
            case MARCAR_FINALIZADO -> "Marcar finalizado";
            case MARCAR_ENVIADO -> "Marcar enviado";
            case BLOQUEAR -> "Bloquear pedido";
            case REABRIR -> "Reabrir pedido";
            case CANCELAR -> "Cancelar pedido";
        };
    }



    private String descripcionAccion(PedidoAccion accion) {
        return switch (accion) {
            case ASIGNARME -> "Reserva este pedido para trabajarlo tú y dejarlo asignado a tu nombre.";
            case MARCAR_PREPARANDO_ARCHIVOS -> "Usa esta acción cuando ya empiece la fase de generación o revisión de los STL finales.";
            case MARCAR_IMPRIMIENDO -> "Pásalo a imprimiendo cuando todos los STL finales estén correctos y listos para fabricar.";
            case MARCAR_FINALIZADO -> "Marca el pedido como finalizado cuando la impresión haya terminado correctamente.";
            case MARCAR_ENVIADO -> "Úsalo solo cuando el paquete ya tenga etiqueta y realmente haya salido.";
            case BLOQUEAR -> "Detén el flujo del pedido por una incidencia, duda o problema técnico.";
            case REABRIR -> "Recoloca el pedido en el punto correcto del flujo cuando el problema ya se haya resuelto.";
            case CANCELAR -> "Cancela el pedido. Es una acción fuerte y conviene dejar un motivo claro.";
        };
    }

    private boolean esAccionPrincipal(PedidoAccion accion) {
        return accion == PedidoAccion.ASIGNARME
                || accion == PedidoAccion.MARCAR_PREPARANDO_ARCHIVOS
                || accion == PedidoAccion.MARCAR_IMPRIMIENDO
                || accion == PedidoAccion.MARCAR_FINALIZADO
                || accion == PedidoAccion.MARCAR_ENVIADO
                || accion == PedidoAccion.REABRIR;
    }

    private boolean esAccionPeligrosa(PedidoAccion accion) {
        return accion == PedidoAccion.BLOQUEAR || accion == PedidoAccion.CANCELAR;
    }

    private String descripcionEstadoEmpleado(Pedido pedido) {

        if (pedido == null || pedido.getEstado() == null) {
            return "Estado no disponible.";
        }

        return switch (pedido.getEstado()) {
            case PENDIENTE ->
                    "El pedido está esperando a que alguien se lo asigne. Solo debería cogerse cuando el pago esté confirmado.";
            case ASIGNADO ->
                    "El pedido ya tiene responsable. El siguiente paso normal es entrar en preparación de archivos.";
            case PREPARANDO_ARCHIVOS ->
                    "Aquí se generan o validan los STL finales. Cuando todos estén listos, el pedido podrá pasar a imprimiendo.";
            case IMPRIMIENDO ->
                    "Los archivos ya están preparados y el pedido está en fase de impresión. Cuando acabe, podrás marcarlo como finalizado.";
            case FINALIZADO ->
                    "La impresión ha terminado. Si el envío ya está preparado, el siguiente paso es marcarlo como enviado.";
            case ENVIADO ->
                    "El pedido ya salió. Aquí normalmente no hace falta hacer más acciones manuales.";
            case CANCELADO ->
                    "El pedido fue cancelado. Ya no debería seguir avanzando en el flujo normal.";
            case BLOQUEADO ->
                    "El pedido está parado por una incidencia o revisión pendiente. Puedes reabrirlo cuando el problema se haya resuelto.";
        };
    }



    private VerticalLayout construirBloqueChatPedido(ConversacionChat conversacion, Usuario yo) {

        this.usuarioChatActual = yo;
        this.conversacionChatActual = conversacion;
        this.ultimaActividadVistaPedido = null;
        VerticalLayout bloque = new VerticalLayout();
        bloque.setSpacing(true);
        bloque.setPadding(false);

        bloque.addClassName("bloque-pedido");

        Div h = new Div();
        h.setText("Chat del pedido");
        h.addClassName("titulo-bloque-pedido");

        listaChatPedido = new Div();
        listaChatPedido.setWidthFull();
        listaChatPedido.getStyle().set("border", "1px solid var(--lumo-contrast-10pct)");
        listaChatPedido.getStyle().set("border-radius", "10px");
        listaChatPedido.getStyle().set("padding", "12px");
        listaChatPedido.getStyle().set("background", "var(--lumo-base-color)");
        listaChatPedido.getStyle().set("max-height", "420px");
        listaChatPedido.getStyle().set("overflow", "auto");

        refrescarMensajesPedido(listaChatPedido, conversacion, yo);

        TextArea texto = new TextArea("Escribir mensaje");
        texto.setWidthFull();
        texto.setMinHeight("120px");

        Button enviar = new Button("Enviar", e -> {
            try {
                chatService.enviarMensajePedido(conversacion, yo, texto.getValue());
                chatService.marcarLeidos(conversacion.getId(), yo);
                texto.clear();
                refrescarMensajesPedido(listaChatPedido, conversacion, yo);
                Notification.show("Mensaje enviado.", 2500, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("No pude enviar el mensaje: " + ex.getMessage(), 3500, Notification.Position.TOP_CENTER);
            }
        });

        bloque.add(h, listaChatPedido, texto, enviar);
        return bloque;
    }

    private VerticalLayout construirBloqueIncidenciasPedido(Pedido pedido, Usuario yo) {

        VerticalLayout bloque = new VerticalLayout();
        bloque.setSpacing(true);
        bloque.setPadding(false);
        bloque.addClassName("bloque-pedido");



        Div h = new Div();
        h.setText("Incidencias del pedido");
        h.addClassName("titulo-bloque-pedido");


        Grid<Incidencia> grid = new Grid<>(Incidencia.class, false);
        grid.addColumn(Incidencia::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(i -> i.getTipo() != null ? i.getTipo().name() : "-").setHeader("Tipo").setAutoWidth(true);
        grid.addColumn(i -> i.getEstado() != null ? i.getEstado().name() : "-").setHeader("Estado").setAutoWidth(true);
        grid.addColumn(i -> i.getCreadoEn() != null ? i.getCreadoEn().format(fmt) : "-").setHeader("Fecha").setAutoWidth(true);
        grid.addColumn(i -> i.getMotivo() != null ? i.getMotivo() : "-").setHeader("Motivo").setFlexGrow(1);

        try {
            grid.setItems(incidenciaService.listarPorPedidoSiPermite(pedido.getId(), yo));
        } catch (Exception ex) {
            grid.setItems(List.of());
        }

        bloque.add(h, grid);
        return bloque;
    }


    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);

        UI ui = attachEvent.getUI();
        ui.setPollInterval(5000);

        ui.addPollListener(e -> {
            if (listaChatPedido != null && conversacionChatActual != null && usuarioChatActual != null) {
                boolean hayCambios = chatService.hayCambiosDesde(
                        conversacionChatActual.getId(),
                        ultimaActividadVistaPedido
                );

                if (hayCambios) {
                    refrescarMensajesPedido(listaChatPedido, conversacionChatActual, usuarioChatActual);
                }
            }
        });
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        UI ui = detachEvent.getUI();
        ui.setPollInterval(-1);
        super.onDetach(detachEvent);
    }

    private void refrescarMensajesPedido(Div lista, ConversacionChat conversacion, Usuario yo) {
        lista.removeAll();

        List<Mensaje> mensajes = chatService.listarMensajes(conversacion.getId());

        if (mensajes.isEmpty()) {
            lista.add(new Span("Aún no hay mensajes."));
        } else {
            for (Mensaje m : mensajes) {
                Div caja = new Div();
                String nombre = m.getRemitente() != null ? m.getRemitente().getNombre() : "Usuario";
                String fecha = m.getTimestamp() != null ? m.getTimestamp().format(fmt) : "-";

                caja.setText("[" + fecha + "] " + nombre + ": " + m.getContenido());
                caja.getStyle().set("padding", "8px 10px");
                caja.getStyle().set("margin-bottom", "8px");
                caja.getStyle().set("border-radius", "8px");
                caja.getStyle().set("background",
                        m.getRemitente() != null && m.getRemitente().getId().equals(yo.getId())
                                ? "var(--lumo-primary-color-10pct)"
                                : "var(--lumo-contrast-5pct)");
                lista.add(caja);
            }
        }
        ultimaActividadVistaPedido = chatService.obtenerUltimaActividadConversacion(conversacion.getId());
        lista.getElement().executeJs("this.scrollTop = this.scrollHeight;");
    }


    private Usuario usuarioActual() {
        Object p = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}
