package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.PedidoEstado;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import com.jose.tfg.model.PedidoAccion;
import com.jose.tfg.view.componentes.BloquesVista;
import com.jose.tfg.view.componentes.EstadosVista;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import java.math.RoundingMode;


@Route(value = "pedidos", layout =MainLayout.class)
@PageTitle("Pedidos")
@RolesAllowed({"EMPLEADO","ADMINISTRADOR"})
public class PedidosColaView extends VerticalLayout {

    private final PedidoService pedidoService;

    private final DateTimeFormatter fmt =DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Grid<Pedido> grid;

    private Checkbox soloSinAsignar;
    private ComboBox<PedidoEstado> filtroEstado;

    private Span textoResultados = new Span();

    public PedidosColaView(PedidoService pedidoService) {
        this.pedidoService =pedidoService;

        addClassName("isla-pagina");
        setPadding(false);


        setSpacing(false);
        setWidthFull();

        add(
                BloquesVista.titulo("Pedidos en cola"),
                BloquesVista.subtitulo("Revisa los pedidos pendientes, filtra por estado y asígnate trabajos disponibles.")
        );

        construirFiltros();
        construirGrid();

        add(textoResultados, grid);

        refrescar();
    }

    private void construirFiltros() {

        soloSinAsignar =new Checkbox("Solo sin asignar");
        soloSinAsignar.setValue(true);

        filtroEstado =new ComboBox<>("Estado");
        filtroEstado.setItems(PedidoEstado.values());
        filtroEstado.setClearButtonVisible(true);
        filtroEstado.setPlaceholder("Todos");
        filtroEstado.setWidth("220px");

        Button refrescar = BloquesVista.botonSecundario("Refrescar");
        refrescar.addClickListener(e -> refrescar());

        Button limpiar= BloquesVista.botonSecundario("Limpiar");

        limpiar.addClickListener(e -> {
            soloSinAsignar.setValue(true);
            filtroEstado.clear();
            refrescar();

        });

        soloSinAsignar.addValueChangeListener(e -> refrescar());
        filtroEstado.addValueChangeListener(e -> refrescar());

        HorizontalLayout barra = new HorizontalLayout(soloSinAsignar, filtroEstado, refrescar, limpiar);
        barra.addClassName("barra-pedidos-cola");
        barra.setWidthFull();
        barra.setSpacing(true);
        barra.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.END);
        barra.getStyle().set("flex-wrap", "wrap");

        textoResultados.addClassName("texto-pedidos-cola");

        add(barra);
    }

    private void construirGrid() {

        grid =new Grid<>(Pedido.class, false);
        grid.addClassName("tabla-pedidos-cola");
        grid.setWidthFull();

        grid.addColumn(p -> "#" + p.getId()).setHeader("Pedido").setAutoWidth(true).setFlexGrow(0);

        grid.addColumn(p -> p.getFechaCreacion() != null ? p.getFechaCreacion().format(fmt) : "-")
                .setHeader("Fecha").setAutoWidth(true);


        grid.addColumn(new ComponentRenderer<>(p -> {
            Div caja = new Div();

            Span nombre = new Span(nombreCliente(p));
            nombre.addClassName("cliente-cola");

            Span email = new Span(emailCliente(p));
            email.addClassName("cliente-cola-email");

            caja.add(nombre, email);

            return caja;
        })).setHeader("Cliente").setAutoWidth(true).setFlexGrow(1);

        grid.addColumn(new ComponentRenderer<>(p -> {
            String estado= p.getEstado() !=null ? p.getEstado().name() : "";
            return EstadosVista.pedido(estado);
        })).setHeader("Estado").setAutoWidth(true);



        grid.addColumn(p -> totalPedido(p))
                .setHeader("Total").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(p -> {
            Span span;

            if (p.getEmpleadoAsignado() ==null) {
                span = new Span("Sin asignar");
                span.addClassName("sin-asignar-cola");
            } else {
                span= new Span(nombreEmpleado(p));

                span.addClassName("asignado-cola");
            }


            return span;
        })).setHeader("Asignado a").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(p -> crearAcciones(p)))
                .setHeader("Acciones")
                .setAutoWidth(true).setFlexGrow(0);
    }

    private Div crearAcciones(Pedido p) {

        Div fila= new Div();

        fila.addClassName("acciones-cola");

        Button ver =BloquesVista.botonPrincipal("Ver");


        ver.addClickListener(e -> UI.getCurrent().navigate("pedido/" + p.getId()));

        fila.add(ver);

        Button asignar = BloquesVista.botonSecundario("Asignarme");

        asignar.addClickListener(e -> {
            try {
                Pedido actualizado = pedidoService.asignarmePedido(p.getId(), usuarioActual());

                if (actualizado.getEmpleadoAsignado() != null
                        && actualizado.getEmpleadoAsignado().getId().equals(usuarioActual().getId())) {

                    Notification.show("Pedido #" + p.getId() + " asignado.", 2500, Notification.Position.TOP_CENTER);

                } else {
                    Notification.show("Ese pedido ya estaba asignado.", 2500, Notification.Position.TOP_CENTER);
                }

                refrescar();

            } catch (Exception ex) {
                Notification.show("No pude asignar: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });

        boolean sinAsignar = p.getEmpleadoAsignado() == null;

        boolean puedeAsignar =sinAsignar
                && pedidoService.accionesDisponibles(p.getId(), usuarioActual()).contains(PedidoAccion.ASIGNARME);

        asignar.setVisible(sinAsignar);

        asignar.setEnabled(puedeAsignar);

        if (sinAsignar && !puedeAsignar) {
            asignar.setText("Pago pendiente");
        }

        fila.add(asignar);

        return fila;

    }

    private void refrescar() {

        List<Pedido> base;

        if (soloSinAsignar.getValue() !=null && soloSinAsignar.getValue()) {
            base =pedidoService.listarSinAsignar();
        } else {
            base=pedidoService.listarTodosOrdenFecha();
        }

        PedidoEstado est = filtroEstado.getValue();

        if (est != null) {

            List<Pedido> filtrada =new ArrayList<>();

            for (Pedido p : base) {
                if (p.getEstado()== est) filtrada.add(p);
            }
            base=filtrada;

        }

        textoResultados.setText(base.size() + " pedido(s) encontrado(s)");
        grid.setItems(base);
    }

    private String nombreCliente(Pedido p) {

        if (p.getCliente() ==null) {

            return "Cliente";

        }

        if (p.getCliente().getNombre() !=null && !p.getCliente().getNombre().isBlank()) {
            return p.getCliente().getNombre();
        }


        return "Cliente";
    }

    private String emailCliente(Pedido p) {


        if (p.getCliente()== null || p.getCliente().getEmail() == null) {
            return "-";
        }


        return p.getCliente().getEmail();
    }



    private String nombreEmpleado(Pedido p) {

        if (p.getEmpleadoAsignado() == null) {
            return "Sin asignar";
        }

        if (p.getEmpleadoAsignado().getNombre() !=null && !p.getEmpleadoAsignado().getNombre().isBlank()) {
            return p.getEmpleadoAsignado().getNombre();
        }


        return "Empleado";
    }


    private String totalPedido(Pedido p) {

        if (p.getPrecioTotal() == null) {
            return "-";
        }

        return p.getPrecioTotal().setScale(2, RoundingMode.HALF_UP) + " €";
    }

    private Usuario usuarioActual() {

        Object p = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}