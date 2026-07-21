package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.EnvioDemoService;
import com.jose.tfg.service.PedidoService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.format.DateTimeFormatter;
import java.util.List;
import com.jose.tfg.model.PedidoEstado;
import com.jose.tfg.view.componentes.BloquesVista;
import com.jose.tfg.view.componentes.EstadosVista;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import java.math.RoundingMode;
import java.util.ArrayList;


@Route(value = "mis-trabajos", layout = MainLayout.class)
@PageTitle("Mis pedidos asignados")
@RolesAllowed({"EMPLEADO","ADMINISTRADOR"})
public class MisPedidosAsignadosView extends VerticalLayout {

    private final PedidoService pedidoService;
    private final EnvioDemoService envioDemoService;

    private final DateTimeFormatter fmt=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Grid<Pedido> grid;
    private ComboBox<PedidoEstado> filtroEstado;

    private Span textoResultados =new Span();


    private List<Pedido> pedidosBase= new ArrayList<>();

    public MisPedidosAsignadosView(PedidoService pedidoService, EnvioDemoService envioDemoService) {

        this.pedidoService =pedidoService;
        this.envioDemoService = envioDemoService;

        addClassName("isla-pagina");
        setPadding(false);
        setSpacing(false);
        setWidthFull();

        add(
                BloquesVista.titulo("Mis trabajos"),
                BloquesVista.subtitulo("Pedidos que tienes asignados para preparar, imprimir o enviar.")
        );

        construirFiltros();
        construirGrid();



        add(textoResultados,grid);

        refrescar();
    }

    private void construirFiltros() {

        filtroEstado= new ComboBox<>("Estado");
        filtroEstado.setItems(PedidoEstado.values());
        filtroEstado.setClearButtonVisible(true);
        filtroEstado.setPlaceholder("Todos");
        filtroEstado.setWidth("220px");
        Button refrescar =BloquesVista.botonSecundario("Refrescar");
        refrescar.addClickListener(e -> refrescar());
        Button limpiar= BloquesVista.botonSecundario("Limpiar");
        limpiar.addClickListener(e -> {

            filtroEstado.clear();
            refrescar();

        });

        filtroEstado.addValueChangeListener(e -> aplicarFiltros());

        HorizontalLayout barra = new HorizontalLayout(filtroEstado, refrescar, limpiar);
        barra.addClassName("barra-trabajos-empleado");
        barra.setWidthFull();
        barra.setSpacing(true);
        barra.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.END);
        barra.getStyle().set("flex-wrap", "wrap");

        textoResultados.addClassName("texto-trabajos-empleado");


        add(barra);

    }

    private void construirGrid() {

        grid= new Grid<>(Pedido.class, false);
        grid.addClassName("tabla-trabajos-empleado");

        grid.setWidthFull();

        grid.addColumn(p -> "#" + p.getId()).setHeader("Pedido").setAutoWidth(true).setFlexGrow(0);



        grid.addColumn(p -> p.getFechaCreacion() != null ? p.getFechaCreacion().format(fmt) : "-")
                .setHeader("Fecha")
                .setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(p -> {
            String estado = p.getEstado() != null ? p.getEstado().name() : "";
            return EstadosVista.pedido(estado);
        })).setHeader("Estado").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(p -> {
            Div caja= new Div();

            Span nombre = new Span(nombreCliente(p));
            nombre.addClassName("cliente-trabajo");
            Span email =new Span(emailCliente(p));
            email.addClassName("cliente-trabajo-email");


            caja.add(nombre,email);

            return caja;
        })).setHeader("Cliente").setAutoWidth(true).setFlexGrow(1);

        grid.addColumn(p -> totalPedido(p)).setHeader("Total").setAutoWidth(true);

        grid.addColumn(new ComponentRenderer<>(p -> crearAcciones(p))).setHeader("Acciones")
                .setAutoWidth(true).setFlexGrow(0);
    }

    private Div crearAcciones(Pedido p) {

        Div fila =new Div();

        fila.addClassName("acciones-trabajo");


        Button ver = BloquesVista.botonPrincipal("Abrir");
        ver.addClickListener(e -> UI.getCurrent().navigate("pedido/" + p.getId()));


        Button envio= BloquesVista.botonSecundario("Envío");
        envio.addClickListener(e -> UI.getCurrent().navigate("empleado/envio/" + p.getId()));

        Button localizar =BloquesVista.botonSecundario("Seguimiento");
        localizar.setEnabled(
                envioDemoService.tieneSeguimientoSiPermite(
                        usuarioActual(),
                        p.getId()
                )
        );
        localizar.addClickListener(e -> UI.getCurrent().navigate("pedido/" + p.getId() + "/localizar"));

        fila.add(ver, envio,localizar);


        return fila;


    }

    private void refrescar() {
        Usuario u=usuarioActual();


        pedidosBase= pedidoService.listarAsignadosA(u);
        aplicarFiltros();
    }

    private void aplicarFiltros() {

        PedidoEstado estado =filtroEstado.getValue();

        List<Pedido> filtrados = new ArrayList<>();

        for (Pedido p : pedidosBase) {

            if (estado != null && p.getEstado() != estado) {
                continue;
            }

            filtrados.add(p);
        }

        textoResultados.setText(filtrados.size() + " trabajo(s) encontrado(s)");

        grid.setItems(filtrados);
    }

    private String nombreCliente(Pedido p) {

        if (p.getCliente() == null) {
            return "Cliente";
        }

        if (p.getCliente().getNombre() != null && !p.getCliente().getNombre().isBlank()) {
            return p.getCliente().getNombre();
        }

        return "Cliente";
    }

    private String emailCliente(Pedido p) {

        if (p.getCliente() == null || p.getCliente().getEmail() == null) {
            return "-";
        }

        return p.getCliente().getEmail();
    }

    private String totalPedido(Pedido p) {

        if (p.getPrecioTotal() == null) {
            return "-";
        }

        return p.getPrecioTotal().setScale(2, RoundingMode.HALF_UP) + " €";
    }

    private Usuario usuarioActual() {
        Object p =SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof SecurityUserDetails) return ((SecurityUserDetails) p).getUsuario();
        throw new RuntimeException("No hay usuario autenticado");
    }
}