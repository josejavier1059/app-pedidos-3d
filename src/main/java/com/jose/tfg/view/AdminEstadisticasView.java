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
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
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
        setPadding(true);
        setSpacing(true);

        H2 titulo = new H2("Panel de administrador");
        Paragraph subtitulo = new Paragraph("Resumen general de pedidos, pagos, produccion, materiales y soporte");

        subtitulo.getStyle().set("margin-top", "0").set("opacity", "0.8");

        Button refrescar =new Button("Refrescar", e -> pintar());


        HorizontalLayout cabecera =new HorizontalLayout(titulo, refrescar);
        cabecera.setWidthFull();
        cabecera.expand(titulo);
        cabecera.setAlignItems(Alignment.CENTER);


        bloquePrincipal= new VerticalLayout();
        bloquePrincipal.setPadding(false);
        bloquePrincipal.setSpacing(true);
        bloquePrincipal.setWidthFull();


        add(cabecera, subtitulo, bloquePrincipal);

        pintar();
    }

    private void pintar() {
        DashboardData data =adminEstadisticasService.cargar();


        bloquePrincipal.removeAll();

        Div tarjetas1= filaTarjetas(
                tarjeta("Pedidos totales",String.valueOf(data.getTotalPedidos()),"#eef6ff"),
                tarjeta("Pedidos hoy", String.valueOf(data.getPedidosHoy()), "#eefaf0"),
                tarjeta("Ingresos totales", euros(data.getIngresosTotales()),"#fff8e8"),
                tarjeta("Ingresos del mes", euros(data.getIngresosMes()), "#fff1f1")
        );




        Div tarjetas2 =filaTarjetas(
                tarjeta("Pendientes", String.valueOf(data.getPedidosPendientes()),"#fff5e6"),
                tarjeta("Listos para imprimir", String.valueOf(data.getListosImprimir()), "#eefaf0"),
                tarjeta("En produccion", String.valueOf(data.getEnProduccion()),"#eef6ff"),
                tarjeta("Cancelados", String.valueOf(data.getCancelados()), "#fdf0f0")
        );

        Div tarjetas3= filaTarjetas(
                tarjeta("Pagos pendientes",String.valueOf(data.getPagosPendientes()),"#fff5e6"),
                tarjeta("Pagos fallidos", String.valueOf(data.getPagosFallidos()), "#fdf0f0"),
                tarjeta("Ticket medio", euros(data.getTicketMedio()), "#f7f4ff"),
                tarjeta("Clientes",String.valueOf(data.getTotalClientes()),"#eef6ff")
        );



        Div tarjetas4 =filaTarjetas(
                tarjeta("STL pendientes", String.valueOf(data.getStlPendientes()), "#fff5e6"),
                tarjeta("STL con error", String.valueOf(data.getStlError()), "#fdf0f0"),
                tarjeta("STL generados",String.valueOf(data.getStlGenerados()),"#eefaf0"),
                tarjeta("Stock bajo", String.valueOf(data.getStockBajo()), "#fff8e8")
        );



        Div tarjetas5=filaTarjetas(
                tarjeta("Chats abiertos", String.valueOf(data.getChatsAbiertos()), "#eef6ff"),
                tarjeta("Chats pendientes staff", String.valueOf(data.getChatsPendientesStaff()),"#fff5e6"),
                tarjeta("Pendientes cliente", String.valueOf(data.getChatsPendientesCliente()), "#f7f4ff"),
                tarjeta("Mensajes sin leer staff", String.valueOf(data.getMensajesSinLeerStaff()),"#fdf0f0")
        );



        Div tarjetas6= filaTarjetas(
                tarjeta("Etiquetas generadas",String.valueOf(data.getEtiquetasGeneradas()), "#eef6ff"),
                tarjeta("Envios en modo test",String.valueOf(data.getEnviosModoTest()),"#fff8e8"),
                tarjeta("Empleados/admin", String.valueOf(data.getTotalEmpleados()), "#eefaf0"),
                tarjeta("Nota envios", "Simulado", "#f8f8f8")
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
        cont.getStyle()
                .set("display", "grid")
                .set("grid-template-columns","repeat(auto-fit, minmax(350px, 1fr))")
                .set("gap", "16px")
                .set("width", "100%");


        Div cajaPedidos=cajaSeccion("Reparto de pedidos por estado");
        cajaPedidos.add(graficaEstados(data.getRepartoPedidos(), "pedido"));



        Div cajaPagos = cajaSeccion("Reparto de pagos por estado");
        cajaPagos.add(graficaEstados(data.getRepartoPagos(), "pago"));


        cont.add(cajaPedidos,cajaPagos);
        return cont;
    }



    private Div seccionGraficasMateriales(DashboardData data) {
        Div cont= new Div();
        cont.getStyle()
                .set("display", "grid")
                .set("grid-template-columns","repeat(auto-fit, minmax(350px, 1fr))")
                .set("gap", "16px")
                .set("width", "100%");

        Div cajaStock =cajaSeccion("Materiales con stock bajo");
        cajaStock.add(graficaStock(data.getMaterialesBajoStock()));

        Div cajaUso=cajaSeccion("Materiales más usados");

        cajaUso.add(graficaUsoMateriales(data.getMaterialesMasUsados()));



        cont.add(cajaStock, cajaUso);
        return cont;
    }




    private Div seccionPedidos(DashboardData data) {
        Div caja= cajaSeccion("Pedidos recientes");

        Grid<PedidoMini> grid=new Grid<>(PedidoMini.class, false);
        grid.addColumn(PedidoMini::getId).setHeader("#").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(p -> p.getFecha() != null ? p.getFecha().format(fmt) : "-").setHeader("Fecha").setAutoWidth(true);
        grid.addColumn(PedidoMini::getCliente).setHeader("Cliente").setAutoWidth(true);
        grid.addColumn(PedidoMini::getEstado).setHeader("Estado").setAutoWidth(true);
        grid.addColumn(p -> euros(p.getTotal())).setHeader("Total").setAutoWidth(true);
        grid.addColumn(PedidoMini::getAsignadoA).setHeader("Asignado a").setAutoWidth(true);
        grid.addComponentColumn(p -> new Button("Ver", e -> UI.getCurrent().navigate("pedido/" + p.getId())))
                .setHeader("")
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.setItems(data.getUltimosPedidos());

        grid.setWidthFull();

        caja.add(grid);


        return caja;
    }



    private Div seccionChatsYEnvios(DashboardData data) {

        Div caja=cajaSeccion("Soporte y envíos");
        caja.add(
                textoLinea("Chats abiertos",String.valueOf(data.getChatsAbiertos())),
                textoLinea("Pendientes de staff", String.valueOf(data.getChatsPendientesStaff())),
                textoLinea("Mensajes sin leer para staff", String.valueOf(data.getMensajesSinLeerStaff())),
                textoLinea("Etiquetas generadas",String.valueOf(data.getEtiquetasGeneradas())),
                textoLinea("Etiquetas en modo test", String.valueOf(data.getEnviosModoTest()))
        );


        Paragraph nota = new Paragraph("La parte de envios aqui es intencionalmente simple ya que es too simulado a causa de no ser un comercio real");

        nota.getStyle().set("margin-bottom", "0").set("opacity", "0.8");

        caja.add(nota);

        return caja;
    }



    private Div graficaEstados(List<EstadoMini> datos,String tipo) {
        Div cont=new Div();

        cont.getStyle().set("width","100%");

        int max= datos.stream()
                .map(EstadoMini::getTotal)
                .max(Comparator.naturalOrder())
                .orElse(1);


        for (EstadoMini item : datos) {
            String color = colorEstado(item.getNombre(), tipo);
            cont.add(filaBarra(item.getNombre(), String.valueOf(item.getTotal()),item.getTotal(), max, color, ""));
        }



        if (datos.isEmpty()) {
            cont.add(new Span("Sin datos"));
        }

        return cont;


    }

    private Div graficaStock(List<MaterialStockMini> datos) {
        Div cont =new Div();
        cont.getStyle().set("width", "100%");

        float max = datos.stream()
                .map(MaterialStockMini::getStockGramos)
                .max(Float::compare)
                .orElse(1f);

        for (MaterialStockMini item : datos) {
            String extra = euros(item.getPrecioCm3()) + " / cm³";
            cont.add(filaBarra(item.getMaterial(), redondear1(item.getStockGramos()) + " g",
                    item.getStockGramos(), max, "#ffb347", extra));
        }



        if (datos.isEmpty()) {
            cont.add(new Span("No hay materiales en nivel bajo de stock."));
        }

        return cont;
    }






    private Div graficaUsoMateriales(List<MaterialUsoMini> datos) {

        Div cont=new Div();
        cont.getStyle().set("width", "100%");


        int max=datos.stream()
                .map(MaterialUsoMini::getUnidades)
                .max(Integer::compare)
                .orElse(1);

        for (MaterialUsoMini item : datos) {
            String extra =euros(item.getIngresos());
            cont.add(filaBarra(item.getMaterial(), item.getUnidades() + " uds",
                    item.getUnidades(), max, "#7dcfff", extra));
        }




        if (datos.isEmpty()) {
            cont.add(new Span("Sin datos de uso."));
        }

        return cont;
    }





    private Div filaBarra(String nombre,String valor, double numero, double max,String color, String extraDerecha) {
        Div wrap =new Div();
        wrap.getStyle()
                .set("margin-bottom", "14px");

        Div top=new Div();
        top.getStyle()
                .set("display", "flex")
                .set("justify-content", "space-between")
                .set("align-items", "center")
                .set("gap", "10px")
                .set("margin-bottom", "6px");


        Div izq = new Div();
        izq.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column");

        Span sNombre = new Span(nombre);
        sNombre.getStyle().set("font-weight", "600");

        Span sExtra=new Span(extraDerecha == null ? "" : extraDerecha);
        sExtra.getStyle().set("font-size", "0.82rem").set("opacity", "0.75");



        izq.add(sNombre);
        if (extraDerecha != null && !extraDerecha.isBlank()) {
            izq.add(sExtra);
        }

        Span sValor = new Span(valor);
        sValor.getStyle().set("font-weight", "700");

        top.add(izq, sValor);

        Div fondo =new Div();
        fondo.getStyle()
                .set("width", "100%")
                .set("height", "14px")
                .set("background", "#edf1f7")
                .set("border-radius", "999px")
                .set("overflow", "hidden");



        double pct= 0;
        if (max > 0) {
            pct = (numero / max) * 100.0;
        }
        if (pct < 6 && numero > 0) {
            pct=6;
        }



        Div barra=new Div();
        barra.getStyle()
                .set("height","100%")
                .set("width", pct + "%")
                .set("background",color)
                .set("border-radius", "999px")
                .set("transition", "width 0.25s ease");

        fondo.add(barra);
        wrap.add(top,fondo);
        return wrap;

    }




    private String colorEstado(String estado,String tipo) {
        if ("pedido".equals(tipo)) {
            if ("IMPRIMIENDO".equals(estado)) return "#7adf9b";
            if ("PENDIENTE".equals(estado)) return "#ffb347";
            if ("FINALIZADO".equals(estado)) return "#7dcfff";
            if ("ASIGNADO".equals(estado)) return "#b388ff";
            if ("CANCELADO".equals(estado)) return "#ff8f8f";
            if ("ENVIADO".equals(estado)) return "#5ec7b7";
            if ("PREPARANDO_ARCHIVOS".equals(estado)) return "#ffd86b";
        }




        if ("pago".equals(tipo)) {
            if ("PAGADO".equals(estado)) return "#7adf9b";
            if ("PENDIENTE".equals(estado)) return "#ffb347";
            if ("FALLIDO".equals(estado)) return "#ff8f8f";
            if ("REEMBOLSADO".equals(estado)) return "#b388ff";
            if ("CANCELADO".equals(estado)) return "#bdbdbd";
        }




        return "#8eb8ff";
    }





    private Div filaTarjetas(Div... tarjetas) {
        Div fila=new Div();
        fila.getStyle()
                .set("display", "grid")
                .set("grid-template-columns","repeat(auto-fit, minmax(190px, 1fr))")
                .set("gap", "14px")
                .set("width", "100%");
        fila.add(tarjetas);
        return fila;
    }



    private Div tarjeta(String titulo,String valor,String fondo) {
        Div card =new Div();
        card.getStyle()
                .set("background",fondo)
                .set("border-radius", "12px")
                .set("padding", "14px 16px")
                .set("box-shadow", "0 1px 6px rgba(0,0,0,0.08)")
                .set("border","1px solid #e6e6e6");

        Span t= new Span(titulo);
        t.getStyle().set("display", "block").set("font-size", "0.92rem").set("opacity", "0.8");

        Span v = new Span(valor);
        v.getStyle().set("display", "block").set("font-size", "1.65rem").set("font-weight", "700").set("margin-top", "8px");


        card.add(t,v);
        return card;
    }




    private Div cajaSeccion(String titulo) {
        Div caja= new Div();
        caja.getStyle()
                .set("background","#ffffff")
                .set("border-radius", "12px")
                .set("padding", "14px")
                .set("box-shadow","0 1px 6px rgba(0,0,0,0.08)")
                .set("border", "1px solid #e9e9e9")
                .set("width", "100%");

        H3 h3= new H3(titulo);
        h3.getStyle().set("margin-top", "0");
        caja.add(h3);
        return caja;
    }




    private HorizontalLayout textoLinea(String etiqueta,String valor) {
        Span izq =new Span(etiqueta + ":");
        izq.getStyle().set("font-weight", "600");

        Span der = new Span(valor);

        HorizontalLayout fila= new HorizontalLayout(izq,der);
        fila.setSpacing(true);
        fila.setPadding(false);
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