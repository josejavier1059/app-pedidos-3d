package com.jose.tfg.view;

import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.service.AdminEstadisticasService;
import com.jose.tfg.service.AdminEstadisticasService.DashboardData;
import com.jose.tfg.service.AdminEstadisticasService.EstadoMini;
import com.jose.tfg.service.AdminEstadisticasService.MaterialStockMini;
import com.jose.tfg.service.AdminEstadisticasService.MaterialUsoMini;
import com.jose.tfg.service.AdminEstadisticasService.PedidoMini;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.jose.tfg.view.componentes.BloquesVista;
import jakarta.annotation.security.RolesAllowed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;



@Route(value ="admin-estadisticas", layout= MainLayout.class)
@PageTitle("Estadisticas admin")
@RolesAllowed("ADMINISTRADOR")
public class AdminEstadisticasView extends VerticalLayout {

    private final AdminEstadisticasService adminEstadisticasService;

    private final DateTimeFormatter fmt =DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VerticalLayout bloquePrincipal;


    public AdminEstadisticasView(AdminEstadisticasService adminEstadisticasService) {
        this.adminEstadisticasService= adminEstadisticasService;

        setSizeFull();
        setPadding(false);
        setSpacing(false);
        
        addClassName("isla-pagina");

        Button refrescar =BloquesVista.botonSecundario("Refrescar");
        refrescar.addClickListener(e -> pintar());


        HorizontalLayout cabecera =new HorizontalLayout(BloquesVista.titulo("Panel de administrador"), refrescar);
        cabecera.setWidthFull();
        cabecera.expand(cabecera.getComponentAt(0));
        cabecera.setAlignItems(Alignment.CENTER);
        cabecera.addClassName("admin-cabecera");


        Span subtitulo = BloquesVista.subtitulo("Resumen general de pedidos, pagos, producción, materiales y soporte.");

        bloquePrincipal= new VerticalLayout();
        bloquePrincipal.setPadding(false);
        bloquePrincipal.setSpacing(true);
        bloquePrincipal.setWidthFull();
        bloquePrincipal.addClassName("admin-dashboard");


        add(cabecera, subtitulo, bloquePrincipal);

        pintar();
    }

    private void pintar() {
        DashboardData data =adminEstadisticasService.cargar();


        bloquePrincipal.removeAll();

        Div tarjetas1= filaTarjetas(
                tarjeta("Pedidos totales",String.valueOf(data.getTotalPedidos()),"Pedidos creados en la plataforma","info"),
                tarjeta("Pedidos hoy", String.valueOf(data.getPedidosHoy()), "Actividad del día actual", "bien"),
                tarjeta("Ingresos totales", euros(data.getIngresosTotales()),"Importe acumulado", "aviso"),
                tarjeta("Ingresos del mes", euros(data.getIngresosMes()), "Importe del mes actual", "error")
        );




        Div tarjetas2 =filaTarjetas(
                tarjeta("Pendientes", String.valueOf(data.getPedidosPendientes()),"Pedidos esperando avance", "aviso"),
                tarjeta("Listos para imprimir", String.valueOf(data.getListosImprimir()), "Archivos preparados", "bien"),
                tarjeta("En producción", String.valueOf(data.getEnProduccion()),"Pedidos trabajando", "info"),
                tarjeta("Cancelados", String.valueOf(data.getCancelados()), "Pedidos no continuados", "error")
        );

        Div tarjetas3= filaTarjetas(
                tarjeta("Pagos pendientes",String.valueOf(data.getPagosPendientes()),"Checkout sin completar", "aviso"),
                tarjeta("Pagos fallidos", String.valueOf(data.getPagosFallidos()), "Requieren revisión", "error"),
                tarjeta("Ticket medio", euros(data.getTicketMedio()), "Media por pedido", "morado"),
                tarjeta("Clientes",String.valueOf(data.getTotalClientes()),"Usuarios con rol cliente", "info")
        );



        Div tarjetas4 =filaTarjetas(
                tarjeta("STL pendientes", String.valueOf(data.getStlPendientes()), "Aún no generados", "aviso"),
                tarjeta("STL con error", String.valueOf(data.getStlError()), "Necesitan desbloqueo", "error"),
                tarjeta("STL generados",String.valueOf(data.getStlGenerados()),"Archivos listos", "bien"),
                tarjeta("Stock bajo", String.valueOf(data.getStockBajo()), "Materiales a revisar", "aviso")
        );



        Div tarjetas5=filaTarjetas(
                tarjeta("Chats abiertos", String.valueOf(data.getChatsAbiertos()), "Conversaciones activas", "info"),
                tarjeta("Chats pendientes staff", String.valueOf(data.getChatsPendientesStaff()),"Esperando respuesta interna", "aviso"),
                tarjeta("Pendientes cliente", String.valueOf(data.getChatsPendientesCliente()), "Esperando al cliente", "morado"),
                tarjeta("Mensajes sin leer staff", String.valueOf(data.getMensajesSinLeerStaff()),"Revisión pendiente", "error")
        );



        Div tarjetas6= filaTarjetas(
                tarjeta("Etiquetas generadas",String.valueOf(data.getEtiquetasGeneradas()), "Etiquetas de envío creadas", "info"),
                tarjeta("Envíos en modo test",String.valueOf(data.getEnviosModoTest()),"Shippo en entorno demo", "aviso"),
                tarjeta("Empleados/admin", String.valueOf(data.getTotalEmpleados()), "Usuarios internos", "bien"),
                tarjeta("Nota envíos", "Simulado", "Flujo preparado para demostración", "gris")
        );




        bloquePrincipal.add(
                tarjetas1,
                tarjetas2,
                tarjetas3,
                tarjetas4,
                tarjetas5,
                tarjetas6,
                seccionGraficasEstados(data),
                seccionGraficasMateriales(data),
                seccionPedidos(data),
                seccionChatsYEnvios(data)
        );
    }





    private Div seccionGraficasEstados(DashboardData data) {
        Div cont =new Div();
        cont.addClassName("admin-dos-columnas");


        Div cajaPedidos=cajaSeccion("Reparto de pedidos por estado");
        cajaPedidos.add(graficaEstados(data.getRepartoPedidos(), "pedido"));



        Div cajaPagos = cajaSeccion("Reparto de pagos por estado");
        cajaPagos.add(graficaEstados(data.getRepartoPagos(), "pago"));


        cont.add(cajaPedidos,cajaPagos);
        return cont;
    }



    private Div seccionGraficasMateriales(DashboardData data) {
        Div cont= new Div();
        cont.addClassName("admin-dos-columnas");

        Div cajaStock =cajaSeccion("Materiales con stock bajo");
        cajaStock.add(graficaStock(data.getMaterialesBajoStock()));

        Div cajaUso=cajaSeccion("Materiales más usados");

        cajaUso.add(graficaUsoMateriales(data.getMaterialesMasUsados()));



        cont.add(cajaStock, cajaUso);
        return cont;
    }




    private Div seccionPedidos(DashboardData data) {
        Div caja= cajaSeccion("Pedidos recientes");
        caja.addClassName("admin-tabla-card");

        Grid<PedidoMini> grid=new Grid<>(PedidoMini.class, false);
        grid.addColumn(PedidoMini::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(p -> p.getFecha() != null ? p.getFecha().format(fmt) : "-").setHeader("Fecha").setAutoWidth(true);
        grid.addColumn(PedidoMini::getCliente).setHeader("Cliente").setAutoWidth(true);
        grid.addColumn(PedidoMini::getEstado).setHeader("Estado").setAutoWidth(true);
        grid.addColumn(p -> euros(p.getTotal())).setHeader("Total").setAutoWidth(true);
        grid.addColumn(PedidoMini::getAsignadoA).setHeader("Asignado a").setAutoWidth(true);
        grid.addComponentColumn(p -> {
                    Button ver =BloquesVista.botonSecundario("Ver");
                    ver.addClickListener(e -> UI.getCurrent().navigate("pedido/" + p.getId()));
                    return ver;
                })
                .setHeader("")
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.setItems(data.getUltimosPedidos());

        grid.setWidthFull();
        grid.addClassName("admin-grid");

        caja.add(grid);


        return caja;
    }



    private Div seccionChatsYEnvios(DashboardData data) {

        Div caja=cajaSeccion("Soporte y envíos");
        caja.addClassName("admin-soporte-card");
        caja.add(
                textoLinea("Chats abiertos",String.valueOf(data.getChatsAbiertos())),
                textoLinea("Pendientes de staff", String.valueOf(data.getChatsPendientesStaff())),
                textoLinea("Mensajes sin leer para staff", String.valueOf(data.getMensajesSinLeerStaff())),
                textoLinea("Etiquetas generadas",String.valueOf(data.getEtiquetasGeneradas())),
                textoLinea("Etiquetas en modo test", String.valueOf(data.getEnviosModoTest()))
        );


        Paragraph nota = new Paragraph("La parte de envíos aquí se mantiene simple porque el flujo está pensado para una demo y no para un comercio real.");

        nota.addClassName("admin-nota");

        caja.add(nota);

        return caja;
    }



    private Div graficaEstados(List<EstadoMini> datos,String tipo) {
        Div cont=new Div();

        cont.addClassName("admin-grafica");

        int max= datos.stream()
                .map(EstadoMini::getTotal)
                .max(Comparator.naturalOrder())
                .orElse(1);



        for (EstadoMini item : datos) {
            String color = colorEstado(item.getNombre(), tipo);
            cont.add(filaBarra(item.getNombre(), String.valueOf(item.getTotal()),item.getTotal(), max, color, ""));
        }



        if (datos.isEmpty()) {
            Span vacio =new Span("Sin datos");
            vacio.addClassName("admin-vacio");
            cont.add(vacio);
        }

        return cont;


    }

    private Div graficaStock(List<MaterialStockMini> datos) {
        Div cont =new Div();
        cont.addClassName("admin-grafica");

        float max = datos.stream()
                .map(MaterialStockMini::getStockGramos)
                .max(Float::compare)
                .orElse(1f);

        for (MaterialStockMini item : datos) {
            String extra = euros(item.getPrecioCm3()) + " / cm³";
            cont.add(filaBarra(item.getMaterial(), redondear1(item.getStockGramos()) + " g",
                    item.getStockGramos(), max, "#f59e0b", extra));
        }



        if (datos.isEmpty()) {
            Span vacio =new Span("No hay materiales en nivel bajo de stock.");
            vacio.addClassName("admin-vacio");
            cont.add(vacio);
        }

        return cont;
    }






    private Div graficaUsoMateriales(List<MaterialUsoMini> datos) {

        Div cont=new Div();
        cont.addClassName("admin-grafica");


        int max=datos.stream()
                .map(MaterialUsoMini::getUnidades)
                .max(Integer::compare)
                .orElse(1);

        for (MaterialUsoMini item : datos) {
            String extra =euros(item.getIngresos());
            cont.add(filaBarra(item.getMaterial(), item.getUnidades() + " uds",
                    item.getUnidades(), max, "#2563eb", extra));
        }




        if (datos.isEmpty()) {
            Span vacio =new Span("Sin datos de uso.");
            vacio.addClassName("admin-vacio");
            cont.add(vacio);
        }

        return cont;
    }





    private Div filaBarra(String nombre,String valor, double numero, double max,String color, String extraDerecha) {
        Div wrap =new Div();
        wrap.addClassName("admin-barra-wrap");

        Div top=new Div();
        top.addClassName("admin-barra-top");


        Div izq = new Div();
        izq.addClassName("admin-barra-textos");

        Span sNombre = new Span(nombre);
        sNombre.addClassName("admin-barra-nombre");

        Span sExtra=new Span(extraDerecha == null ? "" : extraDerecha);
        sExtra.addClassName("admin-barra-extra");



        izq.add(sNombre);
        if (extraDerecha != null && !extraDerecha.isBlank()) {
            izq.add(sExtra);
        }

        Span sValor = new Span(valor);
        sValor.addClassName("admin-barra-valor");

        top.add(izq, sValor);

        Div fondo =new Div();
        fondo.addClassName("admin-barra-fondo");



        double pct= 0;
        if (max > 0) {
            pct = (numero / max) * 100.0;
        }
        if (pct < 6 && numero > 0) {
            pct=6;
        }



        Div barra=new Div();
        barra.addClassName("admin-barra");
        barra.getStyle()
                .set("width", pct + "%")
                .set("background",color);

        fondo.add(barra);
        wrap.add(top,fondo);
        return wrap;

    }




    private String colorEstado(String estado,String tipo) {
        if ("pedido".equals(tipo)) {
            if ("IMPRIMIENDO".equals(estado)) return "#16a34a";
            if ("PENDIENTE".equals(estado)) return "#f59e0b";
            if ("FINALIZADO".equals(estado)) return "#2563eb";
            if ("ASIGNADO".equals(estado)) return "#7c3aed";
            if ("CANCELADO".equals(estado)) return "#dc2626";
            if ("ENVIADO".equals(estado)) return "#0f766e";
            if ("PREPARANDO_ARCHIVOS".equals(estado)) return "#d97706";
        }




        if ("pago".equals(tipo)) {
            if ("PAGADO".equals(estado)) return "#16a34a";
            if ("PENDIENTE".equals(estado)) return "#f59e0b";
            if ("FALLIDO".equals(estado)) return "#dc2626";
            if ("REEMBOLSADO".equals(estado)) return "#7c3aed";
            if ("CANCELADO".equals(estado)) return "#6b7280";
        }




        return "#2563eb";
    }





    private Div filaTarjetas(Div... tarjetas) {
        Div fila=new Div();
        fila.addClassName("admin-tarjetas");
        fila.add(tarjetas);
        return fila;
    }



    private Div tarjeta(String titulo,String valor,String texto,String tipo) {
        Div card =new Div();
        card.addClassNames("admin-stat-card", "admin-stat-" + tipo);

        Span t= new Span(titulo);
        t.addClassName("admin-stat-titulo");

        Span v = new Span(valor);
        v.addClassName("admin-stat-valor");

        Span tx =new Span(texto);
        tx.addClassName("admin-stat-texto");


        card.add(t,v,tx);
        return card;
    }




    private Div cajaSeccion(String titulo) {
        Div caja= new Div();
        caja.addClassName("admin-seccion");

        H3 h3= new H3(titulo);
        h3.addClassName("admin-seccion-titulo");
        caja.add(h3);
        return caja;
    }




    private HorizontalLayout textoLinea(String etiqueta,String valor) {
        Span izq =new Span(etiqueta + ":");
        izq.addClassName("admin-linea-etiqueta");

        Span der = new Span(valor);
        der.addClassName("admin-linea-valor");

        HorizontalLayout fila= new HorizontalLayout(izq,der);
        fila.setSpacing(true);
        fila.setPadding(false);
        fila.addClassName("admin-linea");
        return fila;


    }



    private String euros(BigDecimal n) {
        BigDecimal v = n != null ? n : BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP) + " €";
    }



    private String redondear1(float n) {
        return BigDecimal.valueOf(n).setScale(1, RoundingMode.HALF_UP).toString();
    }
}
